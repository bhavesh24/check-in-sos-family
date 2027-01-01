import Domain
import Foundation
import Testing
@testable import CheckInSOS

let t0 = Date(timeIntervalSince1970: 1_768_467_600)

struct TestFailure: Error {}

/// Someone with these check-ins, given oldest first as (score, hours before `t0`).
func person(_ id: String, _ name: String, _ checkIns: [(score: Int, hoursAgo: Double)] = []) -> LovedOneStatus {
    let scores = checkIns.map { ScoreRecord(score: $0.score, date: t0.addingTimeInterval(-$0.hoursAgo * 3600)) }
    return LovedOneStatus(lovedOne: LovedOne(id: id, name: name, lastCheckIn: scores.last), recentScores: scores)
}

/// In-memory fake for every repository (test-only). After `setFailure` every call throws that error.
actor FakeStore: LovedOneRepository, CheckInRepository, FamilyRepository {
    private let statuses: [LovedOneStatus]
    private let events: [String: [TimelineEvent]]
    private let result: CheckInResult
    private(set) var submitted: [CheckInAnswers] = []
    /// The id of every check-in sent, including those that failed.
    private(set) var attemptedIds: [UUID] = []
    private var members: [FamilyMember]
    private(set) var invitesMade = 0
    private var failure: (any Error)?
    /// Calls waiting for `release()`. Only used after `hold()`.
    private(set) var waiting: [CheckedContinuation<Void, Never>] = []
    private var holding = false

    init(statuses: [LovedOneStatus] = [], events: [String: [TimelineEvent]] = [:],
         result: CheckInResult = CheckInResult(score: 76, familyNotified: false), members: [FamilyMember] = []) {
        self.members = members
        self.statuses = statuses
        self.events = events
        self.result = result
    }

    func setFailing(_ value: Bool) { failure = value ? TestFailure() : nil }
    func setFailure(_ error: DomainError?) { failure = error }
    /// Makes every call wait until `release()`, to test a screen while it is loading or sending.
    func hold() { holding = true }
    func release() {
        holding = false
        waiting.forEach { $0.resume() }
        waiting = []
    }

    private func check() async throws {
        if holding { await withCheckedContinuation { waiting.append($0) } }
        if let failure { throw failure }
    }

    func lovedOnes() async throws -> [LovedOne] { try await check(); return statuses.map(\.lovedOne) }
    func status(personId: String) async throws -> LovedOneStatus {
        try await check()
        guard let status = statuses.first(where: { $0.lovedOne.id == personId }) else { throw DomainError.notFound(personId) }
        return status
    }
    func timeline(personId: String) async throws -> [TimelineEvent] { try await check(); return events[personId] ?? [] }
    func family() async throws -> [FamilyMember] { try await check(); return members }
    func remove(linkId: String) async throws {
        try await check()
        members.removeAll { $0.id == linkId }
    }
    /// "CODE-1", "CODE-2"…, each lasting a week.
    func createInvite() async throws -> Invite {
        try await check()
        invitesMade += 1
        return Invite(code: "CODE-\(invitesMade)", expiresAt: t0.addingTimeInterval(7 * 24 * 3600))
    }
    func submit(_ answers: CheckInAnswers, id: UUID) async throws -> CheckInResult {
        attemptedIds.append(id)
        try await check()
        submitted.append(answers)
        return result
    }
}

/// Runs `load` and looks at the screen while the answer is still on its way.
@MainActor
func whileWaiting(_ store: FakeStore, _ load: @escaping @MainActor () async -> Void, _ look: () -> Void) async {
    await store.hold()
    var finished = false
    let task = Task { await load(); finished = true }
    while await store.waiting.isEmpty, !finished { await Task.yield() }
    #expect(!finished, "Nothing was sent")
    look()
    await store.release()
    await task.value
}

/// Records navigation callbacks.
@MainActor
final class Recorder<Value> {
    private(set) var values: [Value] = []
    func record(_ value: Value) { values.append(value) }
}
