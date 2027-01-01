import Domain
import Foundation
import Testing
@testable import CheckInSOS

@MainActor @Suite struct AddLovedOneViewModelTests {
    let store = FakeStore()
    let followed = Recorder<String>()

    func makeVM(code: String = "") -> AddLovedOneViewModel {
        let vm = AddLovedOneViewModel(follow: FollowLovedOne(lovedOnes: store), onFollowed: followed.record)
        vm.code = code
        return vm
    }

    @Test func addNeedsACode() async {
        let vm = makeVM()
        #expect(!vm.canSubmit)
        vm.code = "  "
        #expect(!vm.canSubmit)
        await vm.submit()
        #expect(await store.codes.isEmpty)
        vm.code = "ABCDE-12345"
        #expect(vm.canSubmit)
    }

    @Test func opensThePersonOnceAdded() async {
        let vm = makeVM(code: "ABCDE-12345")
        await whileWaiting(store, vm.submit) { #expect(vm.isSending && !vm.canSubmit) }
        #expect(followed.values == ["p-4"])
        #expect(await store.codes == ["ABCDE-12345"])
        #expect(!vm.isSending)
    }

    @Test(arguments: [
        (DomainError.inviteNotFound, "That code doesn't work. Ask for a new one."),
        (.ownInvite, "That's your own code. Give it to a family member."),
        (.tooManyTries, "Too many tries. Please wait 15 minutes."),
    ])
    func aRefusedCodeSaysWhy(error: DomainError, copy: String) async {
        let vm = makeVM(code: "ABCDE-12345")
        await store.setFailure(error)
        await vm.submit()
        #expect(vm.codeError == copy && vm.errorMessage == nil && vm.errorCount == 1)
        #expect(vm.code == "ABCDE-12345" && vm.canSubmit && followed.values.isEmpty)

        await store.setFailure(.offline)
        await vm.submit()
        #expect(vm.codeError == nil && vm.errorMessage == DisplayText.offlineError && vm.errorCount == 2)

        await store.setFailure(nil)
        await vm.submit()
        #expect(vm.errorMessage == nil && followed.values == ["p-4"])
    }
}
