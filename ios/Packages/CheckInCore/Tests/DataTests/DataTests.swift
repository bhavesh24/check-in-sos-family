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
            LovedOne(id: "p-1", name: "Margaret Wilson", lastCheckIn: ScoreRecord(score: 76, date: ago(60))),
            LovedOne(id: "p-2", name: "Arthur Patel", lastCheckIn: ScoreRecord(score: 38, date: ago(180))),
            LovedOne(id: "p-3", name: "Edith Clarke", lastCheckIn: nil),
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
        #expect(try await lovedOnes.timeline(personId: "p-1").map(\.kind) ==
                [.score(72), .score(70), .score(74), .score(68), .lowScoreAlert, .score(73), .score(78), .score(76)])
        let arthur = try await lovedOnes.timeline(personId: "p-2")
        #expect(arthur.map(\.kind) == [
            .score(74), .score(71), .score(66), .lowScoreAlert, .score(60), .lowScoreAlert, .score(52), .lowScoreAlert,
            .score(45), .lowScoreAlert, .score(38), .lowScoreAlert,
        ])
        #expect(arthur.suffix(2).map(\.date) == [ago(180), ago(180)])
        #expect(Set(arthur.map(\.id)).count == arthur.count)
    }

    @Test func edithHasOneMissedCheckIn() async throws {
        let events = try await lovedOnes.timeline(personId: "p-3")
        #expect(events.map(\.kind) == [.missedCheckInAlert])
        #expect(events.map(\.date) == [ago(360)]) // 03:00, 24 hours after the link
    }

    @Test func peopleTheUserDoesNotFollowAreNotFound() async {
        await #expect(throws: DomainError.notFound("x")) { try await lovedOnes.status(personId: "x") }
        await #expect(throws: DomainError.notFound("x")) { try await lovedOnes.timeline(personId: "x") }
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
        await #expect(throws: DomainError.offline) { try await lovedOnes.timeline(personId: "p-1") }
        await #expect(throws: DomainError.offline) { try await checkIns.submit(answers, id: UUID()) }
        await #expect(throws: DomainError.offline) { try await family.family() }
        await #expect(throws: DomainError.offline) { try await family.remove(linkId: "l-1") }
        await #expect(throws: DomainError.offline) { try await family.createInvite() }

        #expect(try await lovedOnes.lovedOnes().count == 3)
        #expect(try await lovedOnes.status(personId: "p-1").recentScores.count == 7)
        #expect(try await lovedOnes.timeline(personId: "p-1").count == 8)
        #expect(try await checkIns.submit(answers, id: UUID()).score == 76)
        #expect(try await family.family().count == 1)
        #expect(try await family.createInvite().code == "7KQ2M-X9D4R")
        try await family.remove(linkId: "l-1")
    }
}
