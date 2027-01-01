import Domain
import Foundation
@testable import CheckInSOS

let t0 = Date(timeIntervalSince1970: 1_768_467_600)

struct TestFailure: Error {}

func adult(_ id: String, _ name: String, score: Int?, lastCheckIn: Date? = nil) -> OlderAdult {
    OlderAdult(id: id, name: name, latestScore: score, lastCheckIn: lastCheckIn)
}

/// In-memory fake for every repository (test-only). Set `failing = true` to make every call throw.
actor FakeStore: OlderAdultRepository, TimelineRepository {
    var adults: [OlderAdult]
    var events: [TimelineEvent] = []
    var history: [ScoreRecord] = []
    var failing = false
    /// Saves waiting for `release()`. Only used after `hold()`.
    private(set) var waitingSaves: [CheckedContinuation<Void, Never>] = []
    private var holding = false

    init(adults: [OlderAdult] = [adult("oa-1", "Margaret Wilson", score: 76), adult("oa-2", "Arthur Patel", score: 38)]) {
        self.adults = adults
    }

    func setFailing(_ value: Bool) { failing = value }
    /// Makes every save wait until `release()`, to test a screen while it is sending.
    func hold() { holding = true }
    func release() {
        holding = false
        waitingSaves.forEach { $0.resume() }
        waitingSaves = []
    }
    func kinds() -> [TimelineEventKind] { events.map(\.kind) }

    private func check() throws { if failing { throw TestFailure() } }

    func lovedOnes() async throws -> [OlderAdult] { try check(); return adults }
    func olderAdult(id: String) async throws -> OlderAdult {
        try check()
        guard let a = adults.first(where: { $0.id == id }) else { throw DomainError.notFound(id) }
        return a
    }
    func recordScore(olderAdultId: String, score: Int, at date: Date) async throws {
        if holding { await withCheckedContinuation { waitingSaves.append($0) } }
        try check()
        guard let i = adults.firstIndex(where: { $0.id == olderAdultId }) else { throw DomainError.notFound(olderAdultId) }
        adults[i].latestScore = score
        adults[i].lastCheckIn = date
        history.append(ScoreRecord(score: score, date: date))
    }
    func scoreHistory(olderAdultId: String) async throws -> [ScoreRecord] {
        try check()
        return history
    }
    func events(olderAdultId: String) async throws -> [TimelineEvent] {
        try check()
        return events.filter { $0.olderAdultId == olderAdultId }
    }
    func append(olderAdultId: String, kind: TimelineEventKind, date: Date) async throws -> TimelineEvent {
        try check()
        let e = TimelineEvent(id: "e\(events.count)", olderAdultId: olderAdultId, date: date, kind: kind)
        events.append(e)
        return e
    }
}

/// Records navigation callbacks.
@MainActor
final class Recorder<Value> {
    private(set) var values: [Value] = []
    func record(_ value: Value) { values.append(value) }
}
