import Foundation
import Testing
@testable import Data
import Domain

@Suite struct MockDataTests {
    let source = MockDataSource()
    var adults: OlderAdultRepositoryImpl { OlderAdultRepositoryImpl(source: source) }
    var timeline: TimelineRepositoryImpl { TimelineRepositoryImpl(source: source) }

    @Test func seedMatchesSpec() async throws {
        let lovedOnes = try await adults.lovedOnes()
        #expect(lovedOnes.map(\.name) == ["Margaret Wilson", "Arthur Patel", "Edith Clarke"])
        #expect(lovedOnes.map(\.latestScore) == [76, 38, nil])
        #expect(MockFixtures.currentOlderAdultId == "oa-1")
        #expect(ISO8601DateFormatter().string(from: MockFixtures.fixedNow) == "2026-01-15T09:00:00Z")
    }

    @Test func seededScoreHistoryEndsAtTheLatestScore() async throws {
        let now = MockFixtures.fixedNow
        let margaret = try await adults.scoreHistory(olderAdultId: "oa-1")
        #expect(margaret.map(\.score) == [72, 70, 74, 68, 73, 78, 76])
        #expect(margaret.last?.date == now.addingTimeInterval(-3600))
        #expect(margaret.first?.date == now.addingTimeInterval(-3600 - 6 * 86_400))
        #expect(try await adults.scoreHistory(olderAdultId: "oa-2").map(\.score) == [74, 71, 66, 60, 52, 45, 38])
        #expect(try await adults.scoreHistory(olderAdultId: "oa-3").isEmpty)
        #expect(try await adults.lovedOnes().map(\.lastCheckIn) ==
                [now.addingTimeInterval(-3600), now.addingTimeInterval(-3 * 3600), nil])
    }

    @Test func seededTimelineMatchesSpec() async throws {
        let events = try await timeline.events(olderAdultId: "oa-2")
        #expect(events.map(\.kind.title) == [
            "Score 38", "You were alerted: low score",
        ])
        #expect(events.first?.date == MockFixtures.fixedNow.addingTimeInterval(-3 * 3600))
        #expect(try await timeline.events(olderAdultId: "oa-3").isEmpty)
        let added = try await timeline.append(olderAdultId: "oa-3", kind: .missedCheckInAlert, date: MockFixtures.fixedNow)
        #expect(added.id == "event-4")
        #expect(try await timeline.events(olderAdultId: "oa-3") == [added])
    }

    @Test func updatesScore() async throws {
        try await adults.recordScore(olderAdultId: "oa-3", score: 55, at: MockFixtures.fixedNow)
        #expect(try await adults.scoreHistory(olderAdultId: "oa-3") == [ScoreRecord(score: 55, date: MockFixtures.fixedNow)])
        #expect(try await adults.olderAdult(id: "oa-3").lastCheckIn == MockFixtures.fixedNow)
        #expect(try await adults.olderAdult(id: "oa-3").latestScore == 55)
    }

    @Test func missingIdsThrowNotFound() async {
        await #expect(throws: DomainError.notFound("x")) { try await adults.olderAdult(id: "x") }
        await #expect(throws: DomainError.notFound("x")) { try await adults.recordScore(olderAdultId: "x", score: 1, at: MockFixtures.fixedNow) }
        await #expect(throws: DomainError.notFound("x")) { try await adults.scoreHistory(olderAdultId: "x") }
    }

    @Test func endToEndWithRealRepositories() async throws {
        let time = FixedTimeProvider(MockFixtures.fixedNow)
        let submit = SubmitAssessment(olderAdults: adults, timeline: timeline, time: time)
        let result = try await submit(olderAdultId: MockFixtures.currentOlderAdultId,
                                      assessment: Assessment(physical: .ill, mood: .anxious))
        #expect(result.familyNotified)
        #expect(try await timeline.events(olderAdultId: "oa-1").map(\.kind).suffix(2)
                == [.score(38), .lowScoreAlert])
    }
}
