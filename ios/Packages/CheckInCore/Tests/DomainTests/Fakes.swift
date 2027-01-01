import Foundation
@testable import Domain

let t0 = Date(timeIntervalSince1970: 1_768_467_600)

func adult(_ id: String, _ name: String, score: Int?) -> OlderAdult {
    OlderAdult(id: id, name: name, latestScore: score)
}

/// One in-memory fake that implements every repository protocol (test-only, excluded from coverage).
actor FakeStore: OlderAdultRepository, TimelineRepository {
    var adults: [OlderAdult]
    var events: [TimelineEvent] = []
    var history: [ScoreRecord] = []

    init(adults: [OlderAdult] = []) {
        self.adults = adults
    }

    func lovedOnes() async throws -> [OlderAdult] { adults }
    func olderAdult(id: String) async throws -> OlderAdult {
        guard let a = adults.first(where: { $0.id == id }) else { throw DomainError.notFound(id) }
        return a
    }
    func recordScore(olderAdultId: String, score: Int, at date: Date) async throws {
        guard let i = adults.firstIndex(where: { $0.id == olderAdultId }) else { throw DomainError.notFound(olderAdultId) }
        adults[i].latestScore = score
        adults[i].lastCheckIn = date
        history.append(ScoreRecord(score: score, date: date))
    }
    func scoreHistory(olderAdultId: String) async throws -> [ScoreRecord] {
        return history
    }
    func events(olderAdultId: String) async throws -> [TimelineEvent] { events.filter { $0.olderAdultId == olderAdultId } }
    func append(olderAdultId: String, kind: TimelineEventKind, date: Date) async throws -> TimelineEvent {
        let e = TimelineEvent(id: "e\(events.count)", olderAdultId: olderAdultId, date: date, kind: kind)
        events.append(e)
        return e
    }
    func kinds() -> [TimelineEventKind] { events.map(\.kind) }
}
