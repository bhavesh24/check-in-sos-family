import Domain
import Foundation
import Testing
@testable import CheckInSOS

let t0 = Date(timeIntervalSince1970: 1_768_467_600)

struct TestFailure: Error {}

/// Someone with these check-ins, given oldest first as (score, hours before `t0`).
func person(_ id: String, _ name: String, _ checkIns: [(score: Int, hoursAgo: Double)] = []) -> LovedOneStatus {
    let scores = checkIns.map { ScoreRecord(score: $0.score, date: t0.addingTimeInterval(-$0.hoursAgo * 3600)) }
    return LovedOneStatus(lovedOne: LovedOne(id: id, name: name, lastCheckIn: scores.last, missedAfterHours: 24), recentScores: scores)
}

/// In-memory fake for every repository (test-only). After `setFailure` every call throws that error.
actor FakeStore: LovedOneRepository, CheckInRepository, FamilyRepository {
    private var statuses: [LovedOneStatus]
    private let pageSize: Int
    private(set) var codes: [String] = []
    private var events: [String: [TimelineEvent]]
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
         result: CheckInResult = CheckInResult(score: 76, familyNotified: false), members: [FamilyMember] = [], pageSize: Int = 50) {
        self.pageSize = pageSize
        self.members = members
        self.statuses = statuses
        self.events = events
        self.result = result
    }

    func setFailing(_ value: Bool) { failure = value ? TestFailure() : nil }
    func setFailure(_ error: DomainError?) { failure = error }
    func setEvents(_ new: [TimelineEvent], for personId: String) { events[personId] = new }
    /// Makes every call wait until `release()`, to test a screen while it is loading or sending.
    func hold() { holding = true }
    /// Lets new calls through, while those already waiting stay waiting.
    func stopHolding() { holding = false }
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
        let status = statuses.first { $0.lovedOne.id == personId } // the answer is fixed when asked, however late it arrives
        try await check()
        guard let status else { throw DomainError.notFound(personId) }
        return status
    }
    func timeline(personId: String, before: String?) async throws -> TimelinePage {
        try await check()
        let all = events[personId] ?? []
        let end = before.flatMap { id in all.firstIndex { $0.id == id } } ?? all.count
        let start = max(0, end - pageSize)
        return TimelinePage(events: Array(all[start..<end]), before: start > 0 ? all[start].id : nil)
    }
    func follow(code: String) async throws -> String {
        try await check()
        codes.append(code)
        return "p-4"
    }
    func setMissedAfter(personId: String, hours: Int) async throws {
        try await check()
        statuses = statuses.map { status in
            guard status.lovedOne.id == personId else { return status }
            let old = status.lovedOne
            return LovedOneStatus(lovedOne: LovedOne(id: old.id, name: old.name, lastCheckIn: old.lastCheckIn, missedAfterHours: hours),
                                  recentScores: status.recentScores)
        }
    }
    func stopFollowing(personId: String) async throws {
        try await check()
        statuses.removeAll { $0.lovedOne.id == personId }
    }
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
