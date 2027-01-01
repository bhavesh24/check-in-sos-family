import Domain
import Foundation

/// Stands in for the server, seeded with `MockFixtures`. The API replaces it behind the same repositories.
public actor MockDataSource {
    private let now: Date
    private let statuses: [LovedOneStatus]
    private let events: [String: [TimelineEvent]]
    private let offlineFirstTry: Bool
    private var tried: Set<String> = []
    private var members: [FamilyMember]
    private var checkIns: [UUID: CheckInResult] = [:]
    private var invitesMade = 0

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
        members = MockFixtures.family.map { FamilyMember(id: $0.id, name: $0.name, since: date($0.daysAgo * 24 * 60)) }
        self.now = now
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

    func family() throws -> [FamilyMember] {
        try connect()
        return members
    }

    func remove(linkId: String) throws {
        try connect()
        guard let index = members.firstIndex(where: { $0.id == linkId }) else { throw DomainError.notFound(linkId) }
        members.remove(at: index)
    }

    /// Lasts a week, like the server's. The codes start again once they run out.
    func createInvite() throws -> Invite {
        try connect()
        defer { invitesMade += 1 }
        return Invite(code: MockFixtures.inviteCodes[invitesMade % MockFixtures.inviteCodes.count],
                      expiresAt: now.addingTimeInterval(7 * 24 * 3600))
    }

    /// A low score alerts the family, if there is any. The same `id` gives the first result again.
    func submit(_ answers: CheckInAnswers, id: UUID) throws -> CheckInResult {
        try connect()
        if let sent = checkIns[id] { return sent }
        let score = ScoreCalculator.score(answers)
        let result = CheckInResult(score: score, familyNotified: !ScoreThreshold.isGood(score) && !members.isEmpty)
        checkIns[id] = result
        return result
    }
}
