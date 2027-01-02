import Foundation
import Testing
@testable import Data
import Domain

/// The mock data matches docs/screens.md ("Mock data").
@Suite struct MockDataTests {
    let now = MockFixtures.fixedNow
    let lovedOnes = LovedOneRepositoryImpl(source: MockDataSource())
    let checkIns = CheckInRepositoryImpl(source: MockDataSource())

    /// Minutes before "now".
    func ago(_ minutes: Double) -> Date { now.addingTimeInterval(-minutes * 60) }

    @Test func lovedOnesMatchTheSpec() async throws {
        #expect(ISO8601DateFormatter().string(from: now) == "2026-01-15T09:00:00Z")
        #expect(try await lovedOnes.lovedOnes() == [
            LovedOne(id: "p-1", name: "Margaret Wilson", lastCheckIn: ScoreRecord(score: 76, date: ago(60)), missedAfterHours: 24),
            LovedOne(id: "p-2", name: "Arthur Patel", lastCheckIn: ScoreRecord(score: 38, date: ago(180)), missedAfterHours: 24),
            LovedOne(id: "p-3", name: "Edith Clarke", lastCheckIn: nil, missedAfterHours: 24),
        ])
    }

    @Test func statusHasOneScoreADayOldestFirst() async throws {
        let margaret = try await lovedOnes.status(personId: "p-1")
        #expect(margaret.lovedOne.name == "Margaret Wilson")
        #expect(margaret.recentScores.map(\.score) == [72, 70, 74, 68, 73, 78, 76])
        #expect(margaret.recentScores.map(\.date) == (0...6).reversed().map { ago(60 + Double($0) * 1440) })
        #expect(try await lovedOnes.status(personId: "p-2").recentScores.map(\.score) == [74, 71, 66, 60, 52, 45, 38])
        #expect(try await lovedOnes.status(personId: "p-3").recentScores.isEmpty)
    }

    @Test func everyLowScoreHasAnAlertAtTheSameTime() async throws {
        #expect(try await lovedOnes.timeline(personId: "p-1", before: nil).events.map(\.kind) ==
                [.score(72), .score(70), .score(74), .score(68), .lowScoreAlert, .score(73), .score(78), .score(76)])
        let arthur = try await lovedOnes.timeline(personId: "p-2", before: nil).events
        #expect(arthur.map(\.kind) == [
            .score(74), .score(71), .score(66), .lowScoreAlert, .score(60), .lowScoreAlert, .score(52), .lowScoreAlert,
            .score(45), .lowScoreAlert, .score(38), .lowScoreAlert,
        ])
        #expect(arthur.suffix(2).map(\.date) == [ago(180), ago(180)])
        #expect(Set(arthur.map(\.id)).count == arthur.count)
    }

    @Test func edithHasOneMissedCheckIn() async throws {
        let events = try await lovedOnes.timeline(personId: "p-3", before: nil).events
        #expect(events.map(\.kind) == [.missedCheckInAlert])
        #expect(events.map(\.date) == [ago(360)]) // 03:00, 24 hours after the link
    }

    @Test func peopleTheUserDoesNotFollowAreNotFound() async {
        await #expect(throws: DomainError.notFound("x")) { try await lovedOnes.status(personId: "x") }
        await #expect(throws: DomainError.notFound("x")) { try await lovedOnes.timeline(personId: "x", before: nil) }
        await #expect(throws: DomainError.notFound("x")) { try await lovedOnes.setMissedAfter(personId: "x", hours: 6) }
        await #expect(throws: DomainError.notFound("x")) { try await lovedOnes.stopFollowing(personId: "x") }
    }

    @Test func aCodeFromJoanAddsHer() async throws {
        #expect(try await lovedOnes.follow(code: "abcde i2345") == "p-4") // however it is typed
        #expect(try await lovedOnes.lovedOnes().last
            == LovedOne(id: "p-4", name: "Joan Price", lastCheckIn: nil, missedAfterHours: 24))
        #expect(try await lovedOnes.status(personId: "p-4").recentScores.isEmpty)
        #expect(try await lovedOnes.timeline(personId: "p-4", before: nil) == TimelinePage(events: [], before: nil))
        await #expect(throws: DomainError.inviteNotFound) { try await lovedOnes.follow(code: "ABCDE-12345") } // works once
        #expect(try await lovedOnes.lovedOnes().count == 4)
    }

    @Test func otherCodesAreRefused() async {
        await #expect(throws: DomainError.ownInvite) { try await lovedOnes.follow(code: "7KQ2M-X9D4R") }
        await #expect(throws: DomainError.ownInvite) { try await lovedOnes.follow(code: "3fht8w6pzn") }
        await #expect(throws: DomainError.inviteNotFound) { try await lovedOnes.follow(code: "ABCDE-12346") }
    }

    @Test func missedCheckInHoursAreKeptForThatPerson() async throws {
        try await lovedOnes.setMissedAfter(personId: "p-2", hours: 48)
        #expect(try await lovedOnes.status(personId: "p-2").lovedOne.missedAfterHours == 48)
        #expect(try await lovedOnes.lovedOnes().map(\.missedAfterHours) == [24, 48, 24])
    }

    @Test func stoppingRemovesThePerson() async throws {
        try await lovedOnes.stopFollowing(personId: "p-1")
        #expect(try await lovedOnes.lovedOnes().map(\.id) == ["p-2", "p-3"])
        await #expect(throws: DomainError.notFound("p-1")) { try await lovedOnes.timeline(personId: "p-1", before: nil) }
    }

    @Test func smallPagesGoBackToTheFirstEvent() async throws {
        let lovedOnes = LovedOneRepositoryImpl(source: MockDataSource(timelinePageSize: 5))
        var pages: [TimelinePage] = [try await lovedOnes.timeline(personId: "p-2", before: nil)]
        while let before = pages.last?.before, pages.count < 9 {
            pages.append(try await lovedOnes.timeline(personId: "p-2", before: before))
        }
        #expect(pages.map(\.events.count) == [5, 5, 2])
        #expect(pages.reversed().flatMap(\.events) == (try await self.lovedOnes.timeline(personId: "p-2", before: nil).events))
    }

    @Test func onlyALowCheckInTellsTheFamily() async throws {
        #expect(try await checkIns.submit(CheckInAnswers(physical: .good, mood: .pleasant), id: UUID())
            == CheckInResult(score: 76, familyNotified: false))
        #expect(try await checkIns.submit(CheckInAnswers(physical: .ill, mood: .happy), id: UUID())
            == CheckInResult(score: 70, familyNotified: false))
        #expect(try await checkIns.submit(CheckInAnswers(physical: .ill, mood: .anxious), id: UUID())
            == CheckInResult(score: 38, familyNotified: true))
    }

    @Test func nobodyIsToldWithoutFamily() async throws {
        let source = MockDataSource()
        try await FamilyRepositoryImpl(source: source).remove(linkId: "l-1")
        #expect(try await CheckInRepositoryImpl(source: source).submit(CheckInAnswers(physical: .ill, mood: .anxious), id: UUID())
            == CheckInResult(score: 38, familyNotified: false))
    }

    @Test func sendingTheSameCheckInAgainGivesTheFirstResult() async throws {
        let id = UUID()
        let first = try await checkIns.submit(CheckInAnswers(physical: .ill, mood: .anxious), id: id)
        #expect(try await checkIns.submit(CheckInAnswers(physical: .fine, mood: .happy), id: id) == first)
        #expect(try await checkIns.submit(CheckInAnswers(physical: .fine, mood: .happy), id: UUID()).score == 100)
    }

    @Test func familyMatchesTheSpecAndCanBeRemoved() async throws {
        let family = FamilyRepositoryImpl(source: MockDataSource())
        #expect(try await family.family() == [FamilyMember(id: "l-1", name: "Priya Shah", since: ago(14 * 1440))]) // 1 Jan 2026
        await #expect(throws: DomainError.notFound("x")) { try await family.remove(linkId: "x") }
        try await family.remove(linkId: "l-1")
        #expect(try await family.family().isEmpty)
    }

    @Test func invitesLastAWeekAndAnotherOneIsDifferent() async throws {
        let family = FamilyRepositoryImpl(source: MockDataSource())
        let expiry = ago(-7 * 1440) // 22 Jan, 09:00
        #expect(try await family.createInvite() == Invite(code: "7KQ2M-X9D4R", expiresAt: expiry))
        #expect(try await family.createInvite() == Invite(code: "3FHT8-W6PZN", expiresAt: expiry))
    }
}

@Suite struct OfflineFirstTryTests {
    @Test func eachKindOfRequestFailsOnceThenWorks() async throws {
        let source = MockDataSource(offlineFirstTry: true)
        let lovedOnes = LovedOneRepositoryImpl(source: source)
        let checkIns = CheckInRepositoryImpl(source: source)
        let family = FamilyRepositoryImpl(source: source)
        let answers = CheckInAnswers(physical: .good, mood: .pleasant)
        await #expect(throws: DomainError.offline) { try await lovedOnes.lovedOnes() }
        await #expect(throws: DomainError.offline) { try await lovedOnes.status(personId: "p-1") }
        await #expect(throws: DomainError.offline) { try await lovedOnes.timeline(personId: "p-1", before: nil) }
        await #expect(throws: DomainError.offline) { try await lovedOnes.timeline(personId: "p-1", before: "x") }
        await #expect(throws: DomainError.offline) { try await lovedOnes.follow(code: "ABCDE-12345") }
        await #expect(throws: DomainError.offline) { try await lovedOnes.setMissedAfter(personId: "p-1", hours: 6) }
        await #expect(throws: DomainError.offline) { try await lovedOnes.stopFollowing(personId: "p-1") }
        await #expect(throws: DomainError.offline) { try await checkIns.submit(answers, id: UUID()) }
        await #expect(throws: DomainError.offline) { try await family.family() }
        await #expect(throws: DomainError.offline) { try await family.remove(linkId: "l-1") }
        await #expect(throws: DomainError.offline) { try await family.createInvite() }

        #expect(try await lovedOnes.lovedOnes().count == 3)
        #expect(try await lovedOnes.status(personId: "p-1").recentScores.count == 7)
        #expect(try await lovedOnes.timeline(personId: "p-1", before: nil).events.count == 8)
        #expect(try await lovedOnes.follow(code: "ABCDE-12345") == "p-4")
        try await lovedOnes.setMissedAfter(personId: "p-1", hours: 6)
        try await lovedOnes.stopFollowing(personId: "p-1")
        #expect(try await checkIns.submit(answers, id: UUID()).score == 76)
        #expect(try await family.family().count == 1)
        #expect(try await family.createInvite().code == "7KQ2M-X9D4R")
        try await family.remove(linkId: "l-1")
    }
}
