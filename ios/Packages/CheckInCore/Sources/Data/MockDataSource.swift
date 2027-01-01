import Domain
import Foundation

/// Stands in for the server, seeded with `MockFixtures`. The API replaces it behind the same repositories.
public actor MockDataSource {
    private let now: Date
    private var statuses: [LovedOneStatus]
    private var events: [String: [TimelineEvent]]
    private let offlineFirstTry: Bool
    private var tried: Set<String> = []
    private var members: [FamilyMember]
    private var checkIns: [UUID: CheckInResult] = [:]
    private var invitesMade = 0
    private var joanAdded = false
    private let timelinePageSize: Int

    /// - Parameters:
    ///   - now: reference time the seeded check-ins are relative to.
    ///   - offlineFirstTry: for UI tests: each kind of request fails once, then works.
    ///   - timelinePageSize: the most events in one answer.
    public init(now: Date = MockFixtures.fixedNow, offlineFirstTry: Bool = false, timelinePageSize: Int = 50) {
        func date(_ minutesBefore: Int) -> Date { now.addingTimeInterval(-Double(minutesBefore) * 60) }
        var statuses: [LovedOneStatus] = []
        var events: [String: [TimelineEvent]] = [:]
        for person in MockFixtures.lovedOnes {
            let scores = person.scores.enumerated().map { index, score in
                let daysAgo = person.scores.count - 1 - index
                return ScoreRecord(score: score, date: date(person.checkInMinutesBefore + daysAgo * 24 * 60))
            }
            statuses.append(LovedOneStatus(
                lovedOne: LovedOne(id: person.id, name: person.name, lastCheckIn: scores.last, missedAfterHours: 24), recentScores: scores))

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
        self.timelinePageSize = timelinePageSize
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

    func timeline(personId: String, before: String?) throws -> TimelinePage {
        try connect(for: before == nil ? "timeline" : "earlier timeline")
        guard let events = events[personId] else { throw DomainError.notFound(personId) }
        let end = events.firstIndex { $0.id == before } ?? events.count
        let start = max(0, end - timelinePageSize)
        return TimelinePage(events: Array(events[start..<end]), before: start > 0 ? events[start].id : nil)
    }

    /// Joan's code works once. The user's own codes and any others are refused.
    func follow(code: String) throws -> String {
        try connect()
        let code = Self.normalised(code)
        if MockFixtures.inviteCodes.map(Self.normalised).contains(code) { throw DomainError.ownInvite }
        let joan = MockFixtures.joan
        guard code == Self.normalised(joan.code), !joanAdded else { throw DomainError.inviteNotFound }
        joanAdded = true
        statuses.append(LovedOneStatus(
            lovedOne: LovedOne(id: joan.id, name: joan.name, lastCheckIn: nil, missedAfterHours: 24), recentScores: []))
        events[joan.id] = []
        return joan.id
    }

    /// Like the server: case, spaces and dashes don't matter, and O, I and L are read as 0, 1 and 1.
    private static func normalised(_ code: String) -> String {
        String(code.uppercased().compactMap { character -> Character? in
            switch character {
            case " ", "-": nil
            case "O": "0"
            case "I", "L": "1"
            default: character
            }
        })
    }

    func setMissedAfter(personId: String, hours: Int) throws {
        try connect()
        statuses[try index(of: personId)].lovedOne.missedAfterHours = hours
    }

    func stopFollowing(personId: String) throws {
        try connect()
        statuses.remove(at: try index(of: personId))
        events[personId] = nil
    }

    private func index(of personId: String) throws -> Int {
        guard let index = statuses.firstIndex(where: { $0.lovedOne.id == personId }) else { throw DomainError.notFound(personId) }
        return index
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
