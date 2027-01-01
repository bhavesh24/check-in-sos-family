import Domain
import Foundation

/// In-memory store seeded with `MockFixtures`. Swap for an API/Firebase data source later
/// without touching Domain or Presentation.
public actor MockDataSource {
    private var olderAdults: [OlderAdult]
    private var events: [TimelineEvent] = []
    private var scores: [String: [ScoreRecord]] = [:]
    private var nextEventId = 1

    /// - Parameter now: reference time the seeded timeline is relative to.
    public init(now: Date = MockFixtures.fixedNow) {
        olderAdults = MockFixtures.olderAdults()
        for seed in MockFixtures.scoreHistory() {
            scores[seed.olderAdultId, default: []].append(
                ScoreRecord(score: seed.score, date: now.addingTimeInterval(-Double(seed.minutesBefore) * 60)))
        }
        for index in olderAdults.indices {
            olderAdults[index].lastCheckIn = scores[olderAdults[index].id]?.last?.date
        }
        let seeds = MockFixtures.timeline()
        events = seeds.enumerated().map { index, seed in
            TimelineEvent(id: "event-\(index + 1)", olderAdultId: seed.olderAdultId,
                          date: now.addingTimeInterval(-Double(seed.minutesBefore) * 60), kind: seed.kind)
        }
        nextEventId = seeds.count + 1
    }

    // MARK: Older adults

    func allOlderAdults() -> [OlderAdult] { olderAdults }

    func olderAdult(id: String) throws -> OlderAdult {
        guard let adult = olderAdults.first(where: { $0.id == id }) else { throw DomainError.notFound(id) }
        return adult
    }

    func mutateOlderAdult(id: String, _ change: (inout OlderAdult) -> Void) throws -> OlderAdult {
        guard let index = olderAdults.firstIndex(where: { $0.id == id }) else { throw DomainError.notFound(id) }
        change(&olderAdults[index])
        return olderAdults[index]
    }

    func recordScore(olderAdultId: String, score: Int, at date: Date) throws {
        _ = try mutateOlderAdult(id: olderAdultId) {
            $0.latestScore = score
            $0.lastCheckIn = date
        }
        scores[olderAdultId, default: []].append(ScoreRecord(score: score, date: date))
    }

    func scoreHistory(olderAdultId: String) throws -> [ScoreRecord] {
        _ = try olderAdult(id: olderAdultId)
        return scores[olderAdultId] ?? []
    }

    // MARK: Timeline

    func events(olderAdultId: String) -> [TimelineEvent] { events.filter { $0.olderAdultId == olderAdultId } }

    func appendEvent(olderAdultId: String, kind: TimelineEventKind, date: Date) -> TimelineEvent {
        let event = TimelineEvent(id: "event-\(nextEventId)", olderAdultId: olderAdultId, date: date, kind: kind)
        nextEventId += 1
        events.append(event)
        return event
    }
}
