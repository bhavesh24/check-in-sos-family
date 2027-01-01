import Domain
import Foundation
import Testing
@testable import CheckInSOS

@MainActor @Suite struct HomeViewModelTests {
    @Test func optionsMatchSpecOrderAndIds() {
        let recorder = Recorder<AppFlow>()
        let vm = HomeViewModel(onSelect: recorder.record)
        #expect(vm.options.map(\.title) == ["Old age adult", "Concerned family"])
        #expect(vm.options.map(\.id) == ["home.role.olderAdult", "home.role.family"])
        #expect(vm.options.map(\.description) == ["Do your daily check-in", "See how your loved ones are doing"])
        vm.select(.lovedOnes)
        #expect(recorder.values == [.lovedOnes])
    }

    @Test func routerMapsFlowsToFirstScreens() {
        #expect(AppRouter.route(for: .aboutMe) == .assessment)
        #expect(AppRouter.route(for: .lovedOnes) == .lovedOnes)
    }

    @Test func unlinkedPersonPopsToTheListOnlyIfItIsOpen() {
        let router = AppRouter()
        router.path = [.lovedOnes, .status(personId: "p-1"), .timeline(personId: "p-1")]
        router.popToLovedOnes()
        #expect(router.path == [.lovedOnes])
        router.popToRoot()
        router.popToLovedOnes()
        #expect(router.path.isEmpty)
    }

    @Test func routerPushAndPopToRoot() {
        let router = AppRouter()
        router.push(.lovedOnes)
        router.push(.status(personId: "p-1"))
        #expect(router.path == [.lovedOnes, .status(personId: "p-1")])
        router.popToRoot()
        #expect(router.path.isEmpty)
    }
}

@MainActor @Suite struct AssessmentViewModelTests {
    let submitted = Recorder<CheckInResult>()

    func makeVM(_ store: FakeStore = FakeStore(), physical: PhysicalWellbeing? = nil, mood: Mood? = nil) -> AssessmentViewModel {
        let vm = AssessmentViewModel(submitCheckIn: SubmitCheckIn(checkIns: store), onSubmitted: submitted.record)
        if let physical { vm.select(physical) }
        if let mood { vm.select(mood) }
        return vm
    }

    @Test func submitDisabledUntilBothSectionsAnswered() async {
        let store = FakeStore()
        let vm = makeVM(store)
        #expect(!vm.canSubmit)
        vm.select(PhysicalWellbeing.good)
        #expect(!vm.canSubmit)
        await vm.submit()
        #expect(await store.submitted.isEmpty)
        vm.select(Mood.pleasant)
        #expect(vm.canSubmit)
        #expect(vm.step == 1 && vm.totalSteps == 2)
    }

    @Test func submitDisabledWithOnlyAMood() {
        #expect(!makeVM(mood: .pleasant).canSubmit)
    }

    @Test func sendsTheLatestAnswersAndReportsTheResult() async {
        let result = CheckInResult(score: 38, familyNotified: true)
        let store = FakeStore(result: result)
        let vm = makeVM(store, physical: .fine, mood: .happy)
        vm.select(PhysicalWellbeing.ill)
        vm.select(Mood.anxious)
        await vm.submit()
        #expect(await store.submitted == [CheckInAnswers(physical: .ill, mood: .anxious)])
        #expect(submitted.values == [result])
        #expect(!vm.isSubmitting)
    }

    @Test func secondTapWhileSendingIsIgnored() async {
        let store = FakeStore()
        await store.hold()
        let vm = makeVM(store, physical: .good, mood: .pleasant)
        let first = Task { await vm.submit() }
        while await store.waiting.isEmpty { await Task.yield() }
        #expect(vm.isSubmitting && !vm.canSubmit)

        let second = Task { await vm.submit() }
        await Task.yield()
        await store.release()
        await first.value
        await second.value
        #expect(submitted.values.count == 1)
        #expect(await store.submitted.count == 1)
        #expect(!vm.isSubmitting && vm.canSubmit)
    }

    @Test func retryAfterFailureClearsTheError() async {
        let store = FakeStore()
        await store.setFailing(true)
        let vm = makeVM(store, physical: .good, mood: .pleasant)
        await vm.submit()
        #expect(submitted.values.isEmpty)
        #expect(vm.errorMessage == DisplayText.genericError)
        #expect(vm.canSubmit)

        await store.setFailing(false)
        await vm.submit()
        #expect(vm.errorMessage == nil)
        #expect(submitted.values.count == 1)
    }

    @Test func offlineKeepsTheAnswers() async {
        let store = FakeStore()
        await store.setFailure(.offline)
        let vm = makeVM(store, physical: .good, mood: .pleasant)
        await vm.submit()
        #expect(vm.errorMessage == DisplayText.offlineError)
        #expect(vm.physical == .good && vm.mood == .pleasant && vm.canSubmit)
    }

    @Test func answerCopyAndTestIds() {
        #expect(PhysicalWellbeing.allCases.map(\.title) == ["Fine", "Good", "Ill", "Very sick"])
        #expect(PhysicalWellbeing.verySick.testID == "assessment.physical.verySick")
        #expect(Mood.allCases.map(\.title) == ["Happy", "Pleasant", "Anxious", "Depressed"])
        #expect(Mood.depressed.testID == "assessment.mood.depressed")
    }
}

@MainActor @Suite struct ScoreViewModelTests {
    @Test func scoreAndDone() {
        let done = Recorder<Void>()
        let vm = ScoreViewModel(score: 38, familyNotified: true, onDone: { done.record(()) })
        #expect(vm.notificationText == "We're letting your family know you may need them.")
        #expect(vm.reassuranceText == "You're doing well today.")
        #expect(vm.step == 2 && vm.totalSteps == 2)
        #expect(vm.band == .moderate && !vm.showsReassurance)
        let ring = { (score: Int) in ScoreViewModel(score: score, familyNotified: false, onDone: {}) }
        #expect([100, 70, 69, 50, 49, 30, 29, 0].map { ring($0).band } ==
                [.good, .good, .mild, .mild, .moderate, .moderate, .severe, .severe])
        #expect(ring(70).showsReassurance && !ring(69).showsReassurance)
        #expect(ScoreNumeral.accessibilityLabel(for: 38) == "Score 38 out of 100")
        #expect(ScoreNumeral.accessibilityLabel(for: nil) == "No score yet")
        vm.done()
        #expect(done.values.count == 1)
    }

    @Test func checkInTimesUseLocalDaysAndThe24HourClock() {
        func text(_ hoursBefore: Double, _ zone: TimeZone = .gmt) -> String {
            DisplayText.checkIn(t0.addingTimeInterval(-hoursBefore * 3600), now: t0, timeZone: zone)
        }
        // Now is 15 Jan, 09:00 UTC (18:00 in Tokyo).
        #expect(text(18) == "Yesterday, 15:00") // under 24 hours ago, but the day before
        #expect(text(42) == "13 Jan, 15:00")
        #expect(text(17, TimeZone(identifier: "Asia/Tokyo")!) == "Today, 01:00") // still 14 Jan in UTC
    }

    @Test func sharedCopy() {
        #expect(DisplayText.error(DomainError.offline) == "Can't connect. Check your internet and try again.")
        #expect(DisplayText.error(TestFailure()) == "Something went wrong. Please try again.")
        #expect(DisplayText.score(76) == "Score 76")
        #expect(DisplayText.score(nil) == "No score yet")
        #expect(DisplayText.initials("Margaret Wilson") == "MW")
        #expect(DisplayText.initials("Tom J Hughes") == "TH")
        #expect(DisplayText.initials("cher") == "C")
        #expect(DisplayText.lastCheckIn(nil, now: t0, timeZone: .gmt) == "No check-in yet")
        #expect(StepProgress.text(step: 2, total: 4) == "Step 2 of 4")
    }
}
