import Testing
@testable import CheckInSOS

/// Answers can arrive after the user has gone somewhere else. They must not move the screen that is open now.
@MainActor @Suite struct AppRouterTests {
    let router = AppRouter()

    @Test func aScreenIsReplacedOnlyWhileItIsOpen() {
        router.path = [.lovedOnes, .addLovedOne]
        router.replace(.addLovedOne, with: .status(personId: "p-4"))
        #expect(router.path == [.lovedOnes, .status(personId: "p-4")])

        router.path = [.lovedOnes] // went back before the answer
        router.replace(.addLovedOne, with: .status(personId: "p-4"))
        #expect(router.path == [.lovedOnes])

        router.path = []
        router.replace(.checkIn, with: .score(score: 76, familyNotified: false))
        #expect(router.path.isEmpty)
    }

    @Test func leavingSomeoneClosesOnlyTheirScreens() {
        router.path = [.lovedOnes, .status(personId: "p-1"), .timeline(personId: "p-1")]
        router.popToLovedOnes(from: .status(personId: "p-1"))
        #expect(router.path == [.lovedOnes])

        router.path = [.lovedOnes, .status(personId: "p-2")] // went on to someone else
        router.popToLovedOnes(from: .status(personId: "p-1"))
        #expect(router.path == [.lovedOnes, .status(personId: "p-2")])
    }
}
