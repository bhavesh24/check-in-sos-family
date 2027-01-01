import Domain
import Foundation
import Testing
@testable import CheckInSOS

@MainActor @Suite struct MyFamilyViewModelTests {
    let store = FakeStore(members: [
        FamilyMember(id: "l-1", name: "Priya Shah", since: t0.addingTimeInterval(-14 * 24 * 3600)),
        FamilyMember(id: "l-2", name: "Leo Taylor", since: t0.addingTimeInterval(16 * 3600)),
    ])
    let invited = Recorder<Void>()

    func makeVM(_ store: FakeStore? = nil, timeZone: TimeZone = .gmt) -> MyFamilyViewModel {
        let store = store ?? self.store
        return MyFamilyViewModel(getFamily: GetFamily(family: store), removeFamilyMember: RemoveFamilyMember(family: store),
                                 timeZone: timeZone, onInvite: { invited.record(()) })
    }

    @Test func showsWhoIsToldAndSinceWhen() async {
        let vm = makeVM(timeZone: TimeZone(identifier: "Asia/Tokyo")!)
        await vm.load()
        #expect(vm.family.map(\.name) == ["Priya Shah", "Leo Taylor"])
        #expect(vm.family.map(vm.sinceText(for:)) == ["Since 1 Jan 2026", "Since 16 Jan 2026"]) // the phone's time zone
        #expect(!vm.isEmpty)
        vm.invite()
        #expect(invited.values.count == 1)
    }

    @Test func emptyOnlyAfterASuccessfulLoad() async {
        let store = FakeStore()
        let vm = makeVM(store)
        #expect(!vm.isEmpty)
        await store.setFailing(true)
        await vm.load()
        #expect(!vm.isEmpty && vm.errorMessage == DisplayText.genericError && vm.canRetry)
        await store.setFailing(false)
        await vm.load()
        #expect(vm.isEmpty && vm.errorMessage == nil && !vm.canRetry)
        #expect(vm.emptyText == "You haven't added any family yet.")
    }

    @Test func removingAsksFirst() async throws {
        let vm = makeVM()
        await vm.load()
        try #require(vm.family.count == 2)
        vm.askToRemove(vm.family[0])
        #expect(vm.isConfirmingRemove)
        #expect(vm.removeTitle == "Remove Priya Shah?")
        #expect(vm.removeMessage == "They won't see your scores or be told if you need help.")
        #expect(vm.family.count == 2) // nothing happens until it is confirmed

        vm.isConfirmingRemove = false
        await vm.confirmRemove()
        #expect(vm.family.map(\.id) == ["l-2"])
        #expect(vm.errorMessage == nil)
        await vm.load()
        #expect(vm.family.map(\.id) == ["l-2"])
    }

    @Test func failedRemoveKeepsThePersonAndCanBeRepeated() async throws {
        let vm = makeVM()
        await vm.load()
        try #require(vm.family.count == 2)
        await store.setFailure(.offline)
        vm.askToRemove(vm.family[1])
        await vm.confirmRemove()
        #expect(vm.errorMessage == DisplayText.offlineError)
        #expect(!vm.canRetry && !vm.isRemoving) // "Try again" is only for a list that failed to load
        #expect(vm.family.count == 2)

        await store.setFailure(nil)
        vm.askToRemove(vm.family[1])
        await vm.confirmRemove()
        #expect(vm.errorMessage == nil)
        #expect(vm.family.map(\.id) == ["l-1"])
    }

    @Test func nothingElseCanBePressedWhileRemoving() async throws {
        let vm = makeVM()
        await vm.load()
        try #require(vm.family.count == 2)
        vm.askToRemove(vm.family[0])
        await whileWaiting(store, vm.confirmRemove) {
            #expect(vm.isRemoving && vm.errorMessage == nil)
            vm.askToRemove(vm.family[1]) // ignored
            vm.invite() // ignored
        }
        #expect(!vm.isRemoving)
        #expect(vm.family.map(\.id) == ["l-2"])
        #expect(invited.values.isEmpty)
    }

    @Test func loadingShowsUntilThereIsSomethingToShowAndOnRetry() async {
        let vm = makeVM()
        await store.setFailure(.offline)
        await whileWaiting(store, vm.load) { #expect(vm.isLoading) }
        #expect(!vm.isLoading && vm.errorMessage == DisplayText.offlineError)

        await store.setFailure(nil)
        await whileWaiting(store, vm.load) { #expect(vm.isLoading && vm.errorMessage == nil) }
        #expect(!vm.isLoading)

        await whileWaiting(store, vm.load) { #expect(!vm.isLoading) } // coming back reloads quietly
    }
}

@MainActor @Suite struct InviteViewModelTests {
    let store = FakeStore()

    func makeVM(timeZone: TimeZone = .gmt) -> InviteViewModel {
        InviteViewModel(createInvite: CreateInvite(family: store), time: FixedTimeProvider(t0), timeZone: timeZone)
    }

    @Test func showsACodeToShare() async {
        let vm = makeVM(timeZone: TimeZone(identifier: "Asia/Tokyo")!)
        #expect(vm.code == nil && !vm.canUseButtons)
        await vm.load()
        #expect(vm.code == "CODE-1")
        #expect(vm.expiresText == "Works once, until 22 Jan, 18:00") // the phone's time zone
        #expect(vm.shareText == "Follow me on Check-in Family with this code: CODE-1")
        #expect(vm.canUseButtons)
    }

    @Test func comingBackKeepsTheSameCode() async {
        let vm = makeVM()
        await vm.load()
        await vm.load()
        #expect(vm.code == "CODE-1")
        #expect(await store.invitesMade == 1)
    }

    @Test func anotherCodeReplacesTheFirst() async {
        let vm = makeVM()
        await vm.load()
        await whileWaiting(store, vm.makeAnother) {
            #expect(vm.code == "CODE-1" && !vm.canUseButtons && !vm.isLoading)
        }
        #expect(vm.code == "CODE-2" && vm.canUseButtons)
        #expect(vm.shareText.hasSuffix("CODE-2"))
    }

    @Test func aSecondTapWhileMakingACodeIsIgnored() async {
        let vm = makeVM()
        await vm.load()
        await whileWaiting(store, { async let first: Void = vm.makeAnother(); await vm.makeAnother(); await first }) {}
        #expect(await store.invitesMade == 2)
    }

    @Test func failingToMakeAnotherKeepsTheCode() async {
        let vm = makeVM()
        await vm.load()
        await store.setFailure(.offline)
        await vm.makeAnother()
        #expect(vm.errorMessage == DisplayText.offlineError)
        #expect(vm.code == "CODE-1" && vm.canUseButtons && !vm.canRetry) // the button itself is the way to try again
        await store.setFailure(nil)
        await vm.makeAnother()
        #expect(vm.errorMessage == nil && vm.code == "CODE-2")
    }

    @Test func theFirstCodeCanBeTriedAgain() async {
        let vm = makeVM()
        await store.setFailure(.offline)
        await whileWaiting(store, vm.load) { #expect(vm.isLoading) }
        #expect(vm.errorMessage == DisplayText.offlineError && vm.canRetry && !vm.isLoading && !vm.canUseButtons)
        await store.setFailure(nil)
        await whileWaiting(store, vm.load) { #expect(vm.isLoading && vm.errorMessage == nil) }
        #expect(vm.code == "CODE-1" && !vm.canRetry)
    }
}
