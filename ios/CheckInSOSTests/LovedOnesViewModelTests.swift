import Domain
import Foundation
import Testing
@testable import CheckInSOS

private let tokyo = TimeZone(identifier: "Asia/Tokyo")!

@MainActor @Suite struct LovedOnesViewModelTests {
    let store = FakeStore(statuses: [
        person("p-1", "Margaret Wilson", [(76, 1)]),
        person("p-2", "Arthur Patel", [(38, 24)]),
        person("p-4", "Ada Lane", [(50, 48)]),
        person("p-3", "Edith Clarke"),
    ])

    func makeVM(timeZone: TimeZone = .gmt, onAdd: @escaping () -> Void = {},
                onSelect: @escaping (String) -> Void = { _ in }) -> LovedOnesViewModel {
        LovedOnesViewModel(getLovedOnes: GetLovedOnes(lovedOnes: store), time: FixedTimeProvider(t0),
                           timeZone: timeZone, onAdd: onAdd, onSelect: onSelect)
    }

    @Test func loadsRowsAndSelects() async {
        let selected = Recorder<String>()
        let vm = makeVM(onSelect: selected.record)
        await vm.load()
        #expect(vm.lovedOnes.map(\.id) == ["p-1", "p-2", "p-4", "p-3"])
        #expect(vm.lovedOnes.map(vm.subtitle(for:)) == [
            "Last check-in Today, 08:00", "Last check-in Yesterday, 09:00", "Last check-in 13 Jan, 09:00",
            "No check-in yet",
        ])
        vm.select(vm.lovedOnes[1])
        #expect(selected.values == ["p-2"])
    }

    @Test func emptyOnlyAfterASuccessfulLoadAndAddingIsAlwaysOffered() async {
        let adding = Recorder<Void>()
        let store = FakeStore()
        let vm = LovedOnesViewModel(getLovedOnes: GetLovedOnes(lovedOnes: store), time: FixedTimeProvider(t0), timeZone: .gmt,
                                    onAdd: { adding.record(()) }, onSelect: { _ in })
        await store.setFailing(true)
        await vm.load()
        #expect(!vm.isEmpty)
        await store.setFailing(false)
        await vm.load()
        #expect(vm.isEmpty)
        #expect(vm.emptyText == "You aren't following anyone yet. Ask your loved one for a code.")
        await whileWaiting(store, vm.load) { #expect(!vm.isLoading) } // an empty list is something to show
        vm.add()
        #expect(adding.values.count == 1)
    }

    @Test func failureShowsError() async {
        await store.setFailing(true)
        let vm = makeVM()
        await vm.load()
        #expect(vm.errorMessage == DisplayText.genericError)
    }

    @Test func failedReloadKeepsTheListUntilOneSucceeds() async {
        let vm = makeVM()
        await vm.load()
        await store.setFailing(true)
        await vm.load()
        #expect(vm.errorMessage == DisplayText.genericError)
        #expect(vm.lovedOnes.count == 4)

        await store.setFailing(false)
        await vm.load()
        #expect(vm.errorMessage == nil)
    }

    @Test func timesUseThePhonesTimeZone() async {
        let vm = makeVM(timeZone: tokyo)
        await vm.load()
        #expect(vm.subtitle(for: vm.lovedOnes[0]) == "Last check-in Today, 17:00")
    }

    @Test func loadingShowsUntilThereIsSomethingToShowAndOnRetry() async {
        let vm = makeVM()
        await store.setFailure(.offline)
        await whileWaiting(store, vm.load) { #expect(vm.isLoading) }
        #expect(!vm.isLoading)
        #expect(vm.errorMessage == DisplayText.offlineError)

        await store.setFailure(nil)
        await whileWaiting(store, vm.load) { #expect(vm.isLoading && vm.errorMessage == nil) }
        #expect(!vm.isLoading && vm.errorMessage == nil)

        await whileWaiting(store, vm.load) { #expect(!vm.isLoading) } // coming back reloads quietly
    }
}

@MainActor @Suite struct StatusViewModelTests {
    let store = FakeStore(statuses: [
        person("p-1", "Margaret Wilson", [(72, 24), (64, 1)]),
        person("p-2", "Arthur Patel", [(38, 1)]),
        person("p-3", "Edith Clarke"),
    ])
    let timeline = Recorder<String>()
    let unlinked = Recorder<Void>()

    func makeVM(_ id: String = "p-1", timeZone: TimeZone = .gmt) -> StatusViewModel {
        StatusViewModel(personId: id, getStatus: GetLovedOneStatus(lovedOnes: store),
                        setMissedAfter: SetMissedAfter(lovedOnes: store), stopFollowing: StopFollowing(lovedOnes: store), time: FixedTimeProvider(t0),
                        timeZone: timeZone, onTimeline: timeline.record, onUnlinked: { unlinked.record(()) })
    }

    @Test func loadsStatusAndTrend() async {
        let vm = makeVM()
        #expect(vm.title.isEmpty)
        await vm.load()
        #expect(vm.title == "Margaret Wilson")
        #expect(vm.scoreCaption == "Latest score")
        #expect(vm.score == 64 && vm.band == .mild)
        #expect(vm.lastCheckInText == "Last check-in Today, 08:00")
        #expect(vm.showsTrend && vm.history.map(\.score) == [72, 64])
        #expect(vm.trendAccessibilityText == "Recent check-ins: 72, 64")
    }

    @Test func someoneWhoNeverCheckedIn() async {
        let vm = makeVM("p-3")
        await vm.load()
        #expect(vm.title == "Edith Clarke")
        #expect(vm.score == nil && vm.band == nil && !vm.showsTrend)
        #expect(vm.lastCheckInText == "No check-in yet")
    }

    @Test func oneScoreShowsItsTimeButNoTrend() async {
        let vm = makeVM("p-2", timeZone: tokyo)
        await vm.load()
        #expect(vm.history.count == 1 && !vm.showsTrend)
        #expect(vm.lastCheckInText == "Last check-in Today, 17:00")
    }

    @Test func failedReloadKeepsTheStatusUntilOneSucceeds() async {
        let vm = makeVM()
        await vm.load()
        await store.setFailing(true)
        await vm.load()
        #expect(vm.errorMessage == DisplayText.genericError)
        #expect(vm.title == "Margaret Wilson" && vm.history.count == 2)

        await store.setFailing(false)
        await vm.load()
        #expect(vm.errorMessage == nil)
    }

    @Test func missedCheckInHoursCanBeChanged() async {
        let vm = makeVM()
        await vm.load()
        #expect(vm.missedAfterTitle == "Tell me if they don't check in for")
        #expect(vm.missedAfterText == "24 hours")
        #expect(StatusViewModel.missedAfterChoices == [6, 12, 18, 24, 36, 48, 72])
        await whileWaiting(store, { await vm.setMissedAfter(36) }) {
            #expect(vm.isBusy && vm.missedAfterText == "24 hours")
        }
        #expect(!vm.isBusy && vm.missedAfterText == "36 hours" && vm.errorMessage == nil)
        #expect(vm.history.count == 2)
        await vm.load()
        #expect(vm.missedAfterText == "36 hours")
    }

    @Test func aLateReloadKeepsHoursSavedInTheMeantime() async {
        let vm = makeVM()
        await vm.load()
        await store.hold()
        let reload = Task { await vm.load() }
        while await store.waiting.isEmpty { await Task.yield() }
        await store.stopHolding()
        await vm.setMissedAfter(6)
        #expect(vm.missedAfterText == "6 hours")
        await store.release() // still says 24
        await reload.value
        #expect(vm.missedAfterText == "6 hours")
    }

    @Test func everyFailureIsCounted() async {
        let vm = makeVM()
        await vm.load()
        #expect(vm.errorCount == 0)
        await store.setFailure(.offline)
        await vm.setMissedAfter(36)
        #expect(vm.errorCount == 1)
        await vm.confirmStop() // the same message again
        #expect(vm.errorCount == 2 && vm.errorMessage == DisplayText.offlineError)
        await vm.load()
        #expect(vm.errorCount == 3)
    }

    @Test func failingToSaveTheHoursKeepsTheOldOnes() async {
        let vm = makeVM()
        await vm.load()
        await store.setFailure(.offline)
        await vm.setMissedAfter(36)
        #expect(vm.errorMessage == DisplayText.offlineError && !vm.canRetry && !vm.isBusy)
        #expect(vm.missedAfterText == "24 hours")
        await store.setFailure(nil)
        await vm.setMissedAfter(36)
        #expect(vm.errorMessage == nil && vm.missedAfterText == "36 hours")
    }

    @Test func changingTheHoursOfSomeoneNoLongerLinkedGoesBackToTheList() async {
        let vm = makeVM()
        await vm.load()
        await store.setFailure(.notFound("p-1"))
        await vm.setMissedAfter(6)
        #expect(unlinked.values.count == 1 && vm.errorMessage == nil)
    }

    @Test func stoppingAsksFirstThenGoesBackToTheList() async throws {
        let vm = makeVM()
        await vm.load()
        vm.askToStop()
        #expect(vm.isConfirmingStop)
        #expect(vm.stopTitle == "Stop following Margaret Wilson?")
        #expect(vm.stopMessage == "You won't see their scores or be told if they need help.")
        #expect(unlinked.values.isEmpty)

        await whileWaiting(store, vm.confirmStop) {
            #expect(vm.isBusy && !vm.isConfirmingStop)
            vm.askToStop()
            #expect(!vm.isConfirmingStop) // ignored
        }
        #expect(unlinked.values.count == 1)
        #expect(try await store.lovedOnes().map(\.id) == ["p-2", "p-3"])
    }

    @Test func failingToStopStaysHere() async {
        let vm = makeVM()
        await vm.load()
        await store.setFailure(.offline)
        vm.askToStop()
        await vm.confirmStop()
        #expect(vm.errorMessage == DisplayText.offlineError && !vm.canRetry && !vm.isBusy)
        #expect(unlinked.values.isEmpty && vm.title == "Margaret Wilson")
    }

    @Test func timelineOpensForThisPerson() {
        makeVM("p-2").openTimeline()
        #expect(timeline.values == ["p-2"])
    }

    @Test func someoneNoLongerLinkedGoesBackToTheList() async {
        let vm = makeVM("nope")
        await vm.load()
        #expect(unlinked.values.count == 1)
        #expect(vm.errorMessage == nil && !vm.isLoading)
    }

    @Test func loadingShowsUntilThereIsSomethingToShowAndOnRetry() async {
        let vm = makeVM()
        await store.setFailure(.offline)
        await whileWaiting(store, vm.load) { #expect(vm.isLoading) }
        #expect(!vm.isLoading)
        #expect(vm.errorMessage == DisplayText.offlineError)

        await store.setFailure(nil)
        await whileWaiting(store, vm.load) { #expect(vm.isLoading && vm.errorMessage == nil) }
        #expect(!vm.isLoading && vm.errorMessage == nil)

        await whileWaiting(store, vm.load) { #expect(!vm.isLoading) } // coming back reloads quietly
    }
}

@MainActor @Suite struct TimelineViewModelTests {
    let store = FakeStore(events: ["p-2": [
        TimelineEvent(id: "a", date: t0.addingTimeInterval(-3 * 3600), kind: .score(38)),
        TimelineEvent(id: "b", date: t0, kind: .score(76)),
    ]])

    let unlinked = Recorder<Void>()

    func makeVM(_ id: String = "p-2", timeZone: TimeZone = .gmt) -> TimelineViewModel {
        TimelineViewModel(personId: id, getTimeline: GetTimeline(lovedOnes: store), time: FixedTimeProvider(t0),
                          timeZone: timeZone, onUnlinked: { unlinked.record(()) })
    }

    @Test func rowsOldestFirstWithTimesAndColours() async {
        let vm = makeVM()
        await vm.load()
        #expect(vm.rows.map(\.title) == ["Score 38", "Score 76"])
        #expect(vm.rows.map(\.time) == ["Today, 06:00", "Today, 09:00"])
        #expect(vm.rows.map(\.severity) == [.critical, .ok])
        #expect(vm.rows.map(\.kind) == [.score(38), .score(76)])
        #expect(vm.rows.map(\.testID) == ["timeline.event.0", "timeline.event.1"])
        #expect(!vm.isEmpty)
    }

    @Test func emptyAndFailure() async {
        let vm = makeVM("p-3")
        #expect(!vm.isEmpty)
        await vm.load()
        #expect(vm.isEmpty)
        #expect(vm.emptyText == "No events yet")

        await store.setFailing(true)
        let failing = makeVM("p-3")
        await failing.load()
        #expect(failing.errorMessage == DisplayText.genericError)
        #expect(!failing.isEmpty) // an error is not "No events yet"
    }

    @Test func showEarlierAddsTheEventsBefore() async {
        let events = (0..<5).map { TimelineEvent(id: "e\($0)", date: t0.addingTimeInterval(Double($0) * 60), kind: .score(70 + $0)) }
        let store = FakeStore(events: ["p-2": events], pageSize: 2)
        let vm = TimelineViewModel(personId: "p-2", getTimeline: GetTimeline(lovedOnes: store), time: FixedTimeProvider(t0),
                                   timeZone: .gmt, onUnlinked: {})
        #expect(!vm.canShowEarlier)
        await vm.load()
        #expect(vm.rows.map(\.title) == ["Score 73", "Score 74"] && vm.canShowEarlier)

        await store.setFailure(.offline)
        await vm.showEarlier()
        #expect(vm.errorMessage == DisplayText.offlineError && !vm.canRetry)
        #expect(vm.rows.count == 2 && vm.canShowEarlier) // the button is the way to try again

        await store.setFailure(nil)
        await whileWaiting(store, vm.showEarlier) { #expect(vm.isLoadingEarlier && !vm.isLoading && vm.errorMessage == nil) }
        #expect(vm.rows.map(\.id) == ["e1", "e2", "e3", "e4"] && !vm.isLoadingEarlier)
        #expect(vm.rows.map(\.testID).first == "timeline.event.0") // counted from the oldest shown
        #expect(vm.rows.map(\.index) == [0, 1, 2, 3])
        await vm.showEarlier()
        #expect(vm.rows.map(\.id) == ["e0", "e1", "e2", "e3", "e4"] && !vm.canShowEarlier)
        await vm.load() // brings the latest events again
        #expect(vm.rows.map(\.id) == ["e0", "e1", "e2", "e3", "e4"] && !vm.canShowEarlier)
    }

    @Test func newEventsJoinTheEarlierOnesUntilTooManyAreNew() async {
        func events(_ count: Int) -> [TimelineEvent] {
            (0..<count).map { TimelineEvent(id: "e\($0)", date: t0.addingTimeInterval(Double($0) * 60), kind: .score(70)) }
        }
        let store = FakeStore(events: ["p-2": events(5)], pageSize: 2)
        let vm = TimelineViewModel(personId: "p-2", getTimeline: GetTimeline(lovedOnes: store), time: FixedTimeProvider(t0),
                                   timeZone: .gmt, onUnlinked: {})
        await vm.load()
        await vm.showEarlier()
        await store.setEvents(events(6), for: "p-2")
        await vm.load()
        #expect(vm.rows.map(\.id) == ["e1", "e2", "e3", "e4", "e5"] && vm.canShowEarlier)

        await store.setEvents(events(9), for: "p-2") // e6 would be missing between e5 and the latest page
        await vm.load()
        #expect(vm.rows.map(\.id) == ["e7", "e8"] && vm.canShowEarlier)
        await vm.showEarlier()
        #expect(vm.rows.map(\.id) == ["e5", "e6", "e7", "e8"])
    }

    @Test func showingEarlierForSomeoneNoLongerLinkedGoesBackToTheList() async {
        let unlinked = Recorder<Void>()
        let events = (0..<3).map { TimelineEvent(id: "e\($0)", date: t0, kind: .score(70 + $0)) }
        let store = FakeStore(events: ["p-2": events], pageSize: 2)
        let vm = TimelineViewModel(personId: "p-2", getTimeline: GetTimeline(lovedOnes: store), time: FixedTimeProvider(t0),
                                   timeZone: .gmt, onUnlinked: { unlinked.record(()) })
        await vm.load()
        await store.setFailure(.notFound("p-2"))
        await vm.showEarlier()
        #expect(unlinked.values.count == 1 && vm.errorMessage == nil)
    }

    @Test func failedReloadKeepsTheEventsUntilOneSucceeds() async {
        let vm = makeVM(timeZone: tokyo)
        await vm.load()
        await store.setFailing(true)
        await vm.load()
        #expect(vm.errorMessage == DisplayText.genericError)
        #expect(vm.rows.map(\.time) == ["Today, 15:00", "Today, 18:00"]) // the phone's time zone, on a 24-hour clock

        await store.setFailing(false)
        await vm.load()
        #expect(vm.errorMessage == nil)
    }

    @Test func someoneNoLongerLinkedGoesBackToTheList() async {
        let vm = makeVM()
        await store.setFailure(.notFound("p-2"))
        await vm.load()
        #expect(unlinked.values.count == 1)
        #expect(vm.errorMessage == nil && !vm.isLoading)
    }

    @Test func loadingShowsUntilThereIsSomethingToShowAndOnRetry() async {
        let vm = makeVM()
        await store.setFailure(.offline)
        await whileWaiting(store, vm.load) { #expect(vm.isLoading) }
        #expect(!vm.isLoading)
        #expect(vm.errorMessage == DisplayText.offlineError)

        await store.setFailure(nil)
        await whileWaiting(store, vm.load) { #expect(vm.isLoading && vm.errorMessage == nil) }
        #expect(!vm.isLoading && vm.errorMessage == nil)

        await whileWaiting(store, vm.load) { #expect(!vm.isLoading) } // coming back reloads quietly
    }
}
