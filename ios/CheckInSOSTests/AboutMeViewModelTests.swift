import Domain
import Foundation
import Testing
@testable import CheckInSOS

@MainActor @Suite struct HomeViewModelTests {
    @Test func optionsMatchSpecOrderAndIds() {
        let recorder = Recorder<HomeCard>()
        let vm = HomeViewModel(onSelect: recorder.record)
        #expect(vm.options.map(\.title) == ["Check in", "My family", "Loved ones"])
        #expect(vm.options.map(\.id) == ["home.checkIn", "home.family", "home.lovedOnes"])
        #expect(vm.options.map(\.description) == [
            "Do your daily check-in", "Choose who is told if you need help", "See how your loved ones are doing",
        ])
        #expect(vm.options.map(\.card.flow) == [.aboutMe, .aboutMe, .lovedOnes])
        vm.select(.lovedOnes)
        #expect(recorder.values == [.lovedOnes])
    }

    @Test func routerMapsCardsToFirstScreens() {
        #expect(AppRouter.route(for: .checkIn) == .checkIn)
        #expect(AppRouter.route(for: .family) == .family)
        #expect(AppRouter.route(for: .lovedOnes) == .lovedOnes)
    }

    @Test func unlinkedPersonPopsToTheListOnlyIfItIsOpen() {
        let router = AppRouter()
        router.path = [.lovedOnes, .status(personId: "p-1"), .timeline(personId: "p-1")]
        router.popToLovedOnes(from: .timeline(personId: "p-1"))
        #expect(router.path == [.lovedOnes])
        router.popToRoot()
        router.popToLovedOnes(from: .timeline(personId: "p-1"))
        #expect(router.path.isEmpty)
    }

    @Test func scoreTakesThePlaceOfTheCheckIn() {
        let router = AppRouter()
        router.push(.checkIn)
        router.replace(.checkIn, with: .score(score: 38, familyNotified: true))
        #expect(router.path == [.score(score: 38, familyNotified: true)]) // so Back goes Home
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

@MainActor @Suite struct CheckInViewModelTests {
    let submitted = Recorder<CheckInResult>()

    func makeVM(_ store: FakeStore = FakeStore(), physical: PhysicalWellbeing? = nil, mood: Mood? = nil) -> CheckInViewModel {
        let vm = CheckInViewModel(submitCheckIn: SubmitCheckIn(checkIns: store), onSubmitted: submitted.record)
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

    @Test func sendingAgainUsesTheSameIdAndANewCheckInADifferentOne() async {
        let store = FakeStore()
        await store.setFailure(.offline)
        let vm = makeVM(store, physical: .good, mood: .pleasant)
        await vm.submit()
        await store.setFailure(nil)
        await vm.submit()
        await makeVM(store, physical: .good, mood: .pleasant).submit()
        let ids = await store.attemptedIds
        #expect(ids.count == 3)
        #expect(ids[0] == ids[1] && ids[1] != ids[2])
    }

    @Test func answerCopyAndTestIds() {
        #expect(PhysicalWellbeing.allCases.map(\.title) == ["Fine", "Good", "Ill", "Very sick"])
        #expect(PhysicalWellbeing.verySick.testID == "checkIn.physical.verySick")
        #expect(Mood.allCases.map(\.title) == ["Happy", "Pleasant", "Anxious", "Depressed"])
        #expect(Mood.depressed.testID == "checkIn.mood.depressed")
    }
}

@MainActor @Suite struct ScoreViewModelTests {
    func makeVM(_ score: Int, familyNotified: Bool, region: String? = "GB", onAddFamily: @escaping () -> Void = {},
                onDone: @escaping () -> Void = {}) -> ScoreViewModel {
        ScoreViewModel(score: score, familyNotified: familyNotified, region: region, onAddFamily: onAddFamily, onDone: onDone)
    }

    @Test func aLowScoreSaysWhoWasTold() {
        let told = makeVM(69, familyNotified: true)
        #expect(told.showsFamilyNotified && !told.showsNoFamily && !told.showsReassurance)

        let adding = Recorder<Void>()
        let nobody = makeVM(69, familyNotified: false, onAddFamily: { adding.record(()) })
        #expect(nobody.showsNoFamily && !nobody.showsFamilyNotified && !nobody.showsReassurance)
        #expect(nobody.noFamilyText == "Nobody was told, because you haven't added any family yet.")
        nobody.addFamily()
        #expect(adding.values.count == 1)

        let good = makeVM(70, familyNotified: false)
        #expect(good.showsReassurance && !good.showsFamilyNotified && !good.showsNoFamily)
    }

    @Test func urgentHelpFollowsThePhonesRegion() {
        let uk = "If you need urgent help, call 999. For medical advice, call 111."
        let elsewhere = "If you need urgent help, call your local emergency number."
        #expect(makeVM(69, familyNotified: true).urgentHelpText == uk)
        #expect(makeVM(0, familyNotified: false).urgentHelpText == uk)
        #expect(makeVM(38, familyNotified: true, region: "IE").urgentHelpText == elsewhere)
        #expect(makeVM(38, familyNotified: true, region: nil).urgentHelpText == elsewhere)
        #expect(makeVM(70, familyNotified: false).urgentHelpText == nil)
    }

    @Test func scoreAndDone() {
        let done = Recorder<Void>()
        let vm = makeVM(38, familyNotified: true, onDone: { done.record(()) })
        #expect(vm.notificationText == "We're letting your family know you may need them.")
        #expect(vm.reassuranceText == "You're doing well today.")
        #expect(vm.step == 2 && vm.totalSteps == 2)
        #expect(vm.band == .moderate && !vm.showsReassurance)
        let ring = { (score: Int) in makeVM(score, familyNotified: false) }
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
        #expect(DisplayText.day(t0, timeZone: .gmt) == "15 Jan 2026")
        #expect(DisplayText.day(t0.addingTimeInterval(16 * 3600), timeZone: TimeZone(identifier: "Asia/Tokyo")!) == "16 Jan 2026")
        #expect(DisplayText.lastCheckIn(nil, now: t0, timeZone: .gmt) == "No check-in yet")
        #expect(StepProgress.text(step: 2, total: 4) == "Step 2 of 4")
    }
}
