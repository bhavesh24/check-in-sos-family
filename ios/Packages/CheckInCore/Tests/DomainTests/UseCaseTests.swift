import Foundation
import Testing
@testable import Domain

@Suite struct SubmitCheckInTests {
    @Test func sendsTheAnswersAndReturnsWhatTheServerDecided() async throws {
        let store = FakeStore(result: CheckInResult(score: 38, familyNotified: true))
        let answers = CheckInAnswers(physical: .ill, mood: .anxious)
        let id = UUID()
        #expect(try await SubmitCheckIn(checkIns: store)(answers, id: id) == CheckInResult(score: 38, familyNotified: true))
        #expect(await store.submitted == [answers])
        #expect(await store.submittedIds == [id])
    }
}

@Suite struct FamilyUseCaseTests {
    let store = FakeStore(members: [
        FamilyMember(id: "l-1", name: "Priya Shah", since: t0), FamilyMember(id: "l-2", name: "Leo Taylor", since: t0),
    ])

    @Test func removesOnlyThatPerson() async throws {
        try await RemoveFamilyMember(family: store)(linkId: "l-1")
        #expect(try await GetFamily(family: store)().map(\.id) == ["l-2"])
    }

    @Test func someoneAlreadyRemovedCountsAsRemoved() async throws {
        try await RemoveFamilyMember(family: store)(linkId: "gone")
        await #expect(throws: DomainError.offline) { try await RemoveFamilyMember(family: store)(linkId: "offline") }
        #expect(try await GetFamily(family: store)().count == 2)
    }

    @Test func createsAnInvite() async throws {
        #expect(try await CreateInvite(family: store)() == Invite(code: "7KQ2M-X9D4R", expiresAt: t0))
    }
}

@Suite struct LovedOneUseCaseTests {
    static let margaret = LovedOneStatus(
        lovedOne: LovedOne(id: "p-1", name: "Margaret", lastCheckIn: ScoreRecord(score: 76, date: t0)),
        recentScores: [ScoreRecord(score: 76, date: t0)])
    static let arthur = LovedOneStatus(lovedOne: LovedOne(id: "p-2", name: "Arthur", lastCheckIn: nil), recentScores: [])

    @Test func lovedOnesAndStatus() async throws {
        let store = FakeStore(statuses: [Self.margaret, Self.arthur])
        #expect(try await GetLovedOnes(lovedOnes: store)().map(\.id) == ["p-1", "p-2"])
        #expect(try await GetLovedOneStatus(lovedOnes: store)(personId: "p-2") == Self.arthur)
        await #expect(throws: DomainError.notFound("x")) { try await GetLovedOneStatus(lovedOnes: store)(personId: "x") }
    }

    @Test func timelineIsOldestFirstWithACheckInBeforeItsAlert() async throws {
        let store = FakeStore(events: [
            "p-1": [
                TimelineEvent(id: "c", date: t0, kind: .missedCheckInAlert),
                TimelineEvent(id: "a", date: t0.addingTimeInterval(-60), kind: .score(30)),
                TimelineEvent(id: "b", date: t0.addingTimeInterval(-60), kind: .lowScoreAlert),
            ],
            "p-2": [TimelineEvent(id: "d", date: t0, kind: .score(80))],
        ])
        #expect(try await GetTimeline(lovedOnes: store)(personId: "p-1").map(\.id) == ["a", "b", "c"])
    }
}
