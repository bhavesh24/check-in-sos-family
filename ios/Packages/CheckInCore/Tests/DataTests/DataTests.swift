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
        #expect(try await checkIns.submit(CheckInAnswers(physical: .good, mood: .pleasant))
            == CheckInResult(score: 76, familyNotified: false))
        #expect(try await checkIns.submit(CheckInAnswers(physical: .ill, mood: .happy))
            == CheckInResult(score: 70, familyNotified: false))
        #expect(try await checkIns.submit(CheckInAnswers(physical: .ill, mood: .anxious))
            == CheckInResult(score: 38, familyNotified: true))
    }
}

@Suite struct OfflineFirstTryTests {
    @Test func eachKindOfRequestFailsOnceThenWorks() async throws {
        let source = MockDataSource(offlineFirstTry: true)
        let lovedOnes = LovedOneRepositoryImpl(source: source)
        let checkIns = CheckInRepositoryImpl(source: source)
        let answers = CheckInAnswers(physical: .good, mood: .pleasant)
        await #expect(throws: DomainError.offline) { try await lovedOnes.lovedOnes() }
        await #expect(throws: DomainError.offline) { try await lovedOnes.status(personId: "p-1") }
        await #expect(throws: DomainError.offline) { try await lovedOnes.timeline(personId: "p-1") }
        await #expect(throws: DomainError.offline) { try await checkIns.submit(answers) }

        #expect(try await lovedOnes.lovedOnes().count == 3)
        #expect(try await lovedOnes.status(personId: "p-1").recentScores.count == 7)
        #expect(try await lovedOnes.timeline(personId: "p-1").count == 8)
        #expect(try await checkIns.submit(answers).score == 76)
    }
}
