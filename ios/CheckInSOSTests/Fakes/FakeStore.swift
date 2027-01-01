import Domain
import Foundation
@testable import CheckInSOS

let t0 = Date(timeIntervalSince1970: 1_768_467_600)

struct TestFailure: Error {}

/// Someone with these check-ins, given oldest first as (score, hours before `t0`).
func person(_ id: String, _ name: String, _ checkIns: [(score: Int, hoursAgo: Double)] = []) -> LovedOneStatus {
    let scores = checkIns.map { ScoreRecord(score: $0.score, date: t0.addingTimeInterval(-$0.hoursAgo * 3600)) }
    return LovedOneStatus(lovedOne: LovedOne(id: id, name: name, lastCheckIn: scores.last), recentScores: scores)
}

/// In-memory fake for every repository (test-only). After `setFailing(true)` every call throws.
actor FakeStore: LovedOneRepository, CheckInRepository {
    private let statuses: [LovedOneStatus]
    private let events: [String: [TimelineEvent]]
    private let result: CheckInResult
    private(set) var submitted: [CheckInAnswers] = []
    private var failing = false
    /// Check-ins waiting for `release()`. Only used after `hold()`.
    private(set) var waiting: [CheckedContinuation<Void, Never>] = []
    private var holding = false

    init(statuses: [LovedOneStatus] = [], events: [String: [TimelineEvent]] = [:],
         result: CheckInResult = CheckInResult(score: 76, familyNotified: false)) {
        self.statuses = statuses
        self.events = events
        self.result = result
    }

    func setFailing(_ value: Bool) { failing = value }
    /// Makes every check-in wait until `release()`, to test a screen while it is sending.
    func hold() { holding = true }
    func release() {
        holding = false
        waiting.forEach { $0.resume() }
        waiting = []
    }

    private func check() throws { if failing { throw TestFailure() } }

    func lovedOnes() async throws -> [LovedOne] { try check(); return statuses.map(\.lovedOne) }
    func status(personId: String) async throws -> LovedOneStatus {
        try check()
        guard let status = statuses.first(where: { $0.lovedOne.id == personId }) else { throw DomainError.notFound(personId) }
        return status
    }
    func timeline(personId: String) async throws -> [TimelineEvent] { try check(); return events[personId] ?? [] }
    func submit(_ answers: CheckInAnswers) async throws -> CheckInResult {
        if holding { await withCheckedContinuation { waiting.append($0) } }
        try check()
        submitted.append(answers)
        return result
    }
}

/// Records navigation callbacks.
@MainActor
final class Recorder<Value> {
    private(set) var values: [Value] = []
    func record(_ value: Value) { values.append(value) }
}
