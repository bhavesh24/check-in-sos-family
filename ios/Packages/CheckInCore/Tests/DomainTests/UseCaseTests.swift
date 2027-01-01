import Foundation
import Testing
@testable import Domain

@Suite struct SubmitAssessmentTests {
    let store = FakeStore(adults: [adult("oa-1", "Margaret", score: nil)])
    var submit: SubmitAssessment {
        SubmitAssessment(olderAdults: store, timeline: store, time: FixedTimeProvider(t0))
    }

    @Test func goodScoreDoesNotNotify() async throws {
        let result = try await submit(olderAdultId: "oa-1", assessment: Assessment(physical: .good, mood: .pleasant))
        #expect(result == AssessmentResult(score: 76, familyNotified: false))
        #expect(try await store.olderAdult(id: "oa-1").latestScore == 76)
        #expect(try await store.olderAdult(id: "oa-1").lastCheckIn == t0)
        #expect(await store.history == [ScoreRecord(score: 76, date: t0)])
        #expect(await store.kinds() == [.score(76)])
    }

    @Test func lowScoreAlertsFamily() async throws {
        let result = try await submit(olderAdultId: "oa-1", assessment: Assessment(physical: .ill, mood: .anxious))
        #expect(result == AssessmentResult(score: 38, familyNotified: true))
        #expect(await store.kinds() == [.score(38), .lowScoreAlert])
        #expect(await store.events.map(\.date) == [t0, t0])
    }

    @Test func unknownOlderAdultThrows() async {
        await #expect(throws: DomainError.notFound("nope")) {
            try await submit(olderAdultId: "nope", assessment: Assessment(physical: .fine, mood: .happy))
        }
        #expect(await store.events.isEmpty)
    }
}

@Suite struct FamilyUseCaseTests {
    let store = FakeStore(adults: [adult("oa-1", "Margaret", score: 76), adult("oa-2", "Arthur", score: 38)])

    @Test func lovedOnesAndStatus() async throws {
        #expect(try await GetLovedOnes(olderAdults: store)().map(\.id) == ["oa-1", "oa-2"])
        #expect(try await GetLovedOneStatus(olderAdults: store)(olderAdultId: "oa-2").latestScore == 38)
    }

    @Test func scoreHistoryIsTheLatestSevenOldestFirst() async throws {
        for day in 0..<9 { // stored newest first, so the use case has to sort
            try await store.recordScore(olderAdultId: "oa-1", score: 60 + day, at: t0.addingTimeInterval(-Double(day) * 86_400))
        }
        let history = try await GetScoreHistory(olderAdults: store)(olderAdultId: "oa-1")
        #expect(history.map(\.score) == [66, 65, 64, 63, 62, 61, 60])
        #expect(history.last?.date == t0)
    }

    @Test func timelineIsSortedOldestFirst() async throws {
        _ = try await store.append(olderAdultId: "oa-1", kind: .lowScoreAlert, date: t0)
        _ = try await store.append(olderAdultId: "oa-1", kind: .score(30), date: t0.addingTimeInterval(-60))
        _ = try await store.append(olderAdultId: "oa-2", kind: .missedCheckInAlert, date: t0)
        let events = try await GetTimeline(timeline: store)(olderAdultId: "oa-1")
        #expect(events.map(\.kind) == [.score(30), .lowScoreAlert])
    }
}
