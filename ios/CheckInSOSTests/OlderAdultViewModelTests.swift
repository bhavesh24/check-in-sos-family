import Domain
import Testing
@testable import CheckInSOS

@MainActor @Suite struct HomeViewModelTests {
    @Test func optionsMatchSpecOrderAndIds() {
        let recorder = Recorder<Role>()
        let vm = HomeViewModel(onSelect: recorder.record)
        #expect(vm.options.map(\.title) == ["Old age adult", "Concerned family"])
        #expect(vm.options.map(\.id) == ["home.role.olderAdult", "home.role.family"])
        #expect(vm.options.map(\.description) == ["Do your daily check-in", "See how your loved ones are doing"])
        vm.select(.family)
        #expect(recorder.values == [.family])
    }

    @Test func routerMapsRolesToFirstScreens() {
        #expect(AppRouter.route(for: .olderAdult) == .assessment)
        #expect(AppRouter.route(for: .family) == .lovedOnes)
    }

    @Test func routerPushAndPopToRoot() {
        let router = AppRouter()
        router.push(.lovedOnes)
        router.push(.status(olderAdultId: "oa-1"))
        #expect(router.path == [.lovedOnes, .status(olderAdultId: "oa-1")])
        router.popToRoot()
        #expect(router.path.isEmpty)
    }
}

@MainActor @Suite struct AssessmentViewModelTests {
    let store = FakeStore()
    let submitted = Recorder<AssessmentResult>()

    func makeVM() -> AssessmentViewModel {
        AssessmentViewModel(
            submitAssessment: SubmitAssessment(olderAdults: store, timeline: store, time: FixedTimeProvider(t0)),
            olderAdultId: "oa-1", onSubmitted: submitted.record)
    }

    @Test func submitDisabledUntilBothSectionsAnswered() async {
        let vm = makeVM()
        #expect(!vm.canSubmit)
        vm.select(PhysicalWellbeing.good)
        #expect(!vm.canSubmit)
        await vm.submit()
        #expect(submitted.values.isEmpty)
        vm.select(Mood.pleasant)
        #expect(vm.canSubmit)
        #expect(vm.step == 1 && vm.totalSteps == 2)
    }

    @Test func goodAnswersScore76WithoutNotification() async {
        let vm = makeVM()
        vm.select(PhysicalWellbeing.good)
        vm.select(Mood.pleasant)
        await vm.submit()
        #expect(submitted.values == [AssessmentResult(score: 76, familyNotified: false)])
        #expect(!vm.isSubmitting)
    }

    @Test func unwellAnswersScore38AndNotify() async {
        let vm = makeVM()
        vm.select(PhysicalWellbeing.ill)
        vm.select(Mood.anxious)
        await vm.submit()
        #expect(submitted.values == [AssessmentResult(score: 38, familyNotified: true)])
    }

    @Test func failureShowsError() async {
        await store.setFailing(true)
        let vm = makeVM()
        vm.select(PhysicalWellbeing.fine)
        vm.select(Mood.happy)
        await vm.submit()
        #expect(submitted.values.isEmpty)
        #expect(vm.errorMessage == DisplayText.genericError)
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

    @Test func sharedCopy() {
        #expect(DisplayText.score(76) == "Score 76")
        #expect(DisplayText.score(nil) == "No score yet")
        #expect(DisplayText.initials("Margaret Wilson") == "MW")
        #expect(DisplayText.initials("Tom J Hughes") == "TH")
        #expect(DisplayText.initials("cher") == "C")
        #expect(DisplayText.lastCheckIn(nil, now: t0, timeZone: .gmt) == "No check-in yet")
        #expect(StepProgress.text(step: 2, total: 4) == "Step 2 of 4")
    }
}
