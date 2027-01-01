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

    func makeVM(timeZone: TimeZone = .gmt, onSelect: @escaping (String) -> Void = { _ in }) -> LovedOnesViewModel {
        LovedOnesViewModel(getLovedOnes: GetLovedOnes(lovedOnes: store), time: FixedTimeProvider(t0),
                           timeZone: timeZone, onSelect: onSelect)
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
        StatusViewModel(personId: id, getStatus: GetLovedOneStatus(lovedOnes: store), time: FixedTimeProvider(t0),
                        timeZone: timeZone, onTimeline: timeline.record, onUnlinked: { unlinked.record(()) })
    }

    @Test func loadsStatusAndTrend() async {
        let vm = makeVM()
        #expect(vm.title.isEmpty)
        await vm.load()
        #expect(vm.title == "Margaret Wilson")
        #expect(vm.scoreCaption == "Current score")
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
