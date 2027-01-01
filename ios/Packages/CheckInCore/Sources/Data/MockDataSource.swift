import Domain
import Foundation

/// Stands in for the server, seeded with `MockFixtures`. The API replaces it behind the same repositories.
public actor MockDataSource {
    private let statuses: [LovedOneStatus]
    private let events: [String: [TimelineEvent]]
    private let offlineFirstTry: Bool
    private var tried: Set<String> = []

    /// - Parameters:
    ///   - now: reference time the seeded check-ins are relative to.
    ///   - offlineFirstTry: for UI tests: each kind of request fails once, then works.
    public init(now: Date = MockFixtures.fixedNow, offlineFirstTry: Bool = false) {
        func date(_ minutesBefore: Int) -> Date { now.addingTimeInterval(-Double(minutesBefore) * 60) }
        var statuses: [LovedOneStatus] = []
        var events: [String: [TimelineEvent]] = [:]
        for person in MockFixtures.lovedOnes {
            let scores = person.scores.enumerated().map { index, score in
                let daysAgo = person.scores.count - 1 - index
                return ScoreRecord(score: score, date: date(person.checkInMinutesBefore + daysAgo * 24 * 60))
            }
            statuses.append(LovedOneStatus(
                lovedOne: LovedOne(id: person.id, name: person.name, lastCheckIn: scores.last), recentScores: scores))

            var kinds: [(TimelineEventKind, Date)] = []
            for record in scores {
                kinds.append((.score(record.score), record.date))
                if !ScoreThreshold.isGood(record.score) { kinds.append((.lowScoreAlert, record.date)) }
            }
            kinds += person.missedMinutesBefore.map { (.missedCheckInAlert, date($0)) }
            events[person.id] = kinds.enumerated().map { index, event in
                TimelineEvent(id: "\(person.id)-event-\(index + 1)", date: event.1, kind: event.0)
            }
        }
        self.statuses = statuses
        self.events = events
        self.offlineFirstTry = offlineFirstTry
    }

    private func connect(for request: String = #function) throws {
        if offlineFirstTry, tried.insert(request).inserted { throw DomainError.offline }
    }

    func lovedOnes() throws -> [LovedOne] {
        try connect()
        return statuses.map(\.lovedOne)
    }

    func status(personId: String) throws -> LovedOneStatus {
        try connect()
        guard let status = statuses.first(where: { $0.lovedOne.id == personId }) else {
            throw DomainError.notFound(personId)
        }
        return status
    }

    func timeline(personId: String) throws -> [TimelineEvent] {
        try connect()
        guard let events = events[personId] else { throw DomainError.notFound(personId) }
        return events
    }

    /// The user already has family (see docs/screens.md), so every low score alerts someone.
    func submit(_ answers: CheckInAnswers) throws -> CheckInResult {
        try connect()
        let score = ScoreCalculator.score(answers)
        return CheckInResult(score: score, familyNotified: !ScoreThreshold.isGood(score))
    }
}
