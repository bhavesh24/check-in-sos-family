import Domain
import Foundation
import Testing
@testable import CheckInSOS

private let tokyo = TimeZone(identifier: "Asia/Tokyo")!

@MainActor @Suite struct LovedOnesViewModelTests {
    let store = FakeStore(adults: [
        adult("oa-1", "Margaret Wilson", score: 76, lastCheckIn: t0.addingTimeInterval(-3600)),
        adult("oa-2", "Arthur Patel", score: 38, lastCheckIn: t0.addingTimeInterval(-86_400)),
        adult("oa-4", "Ada Lane", score: 50, lastCheckIn: t0.addingTimeInterval(-2 * 86_400)),
        adult("oa-3", "Edith Clarke", score: nil),
    ])

    func makeVM(timeZone: TimeZone = .gmt, onSelect: @escaping (String) -> Void = { _ in }) -> LovedOnesViewModel {
        LovedOnesViewModel(getLovedOnes: GetLovedOnes(olderAdults: store), time: FixedTimeProvider(t0),
                           timeZone: timeZone, onSelect: onSelect)
    }

    @Test func loadsRowsAndSelects() async {
        let selected = Recorder<String>()
        let vm = makeVM(onSelect: selected.record)
        await vm.load()
        #expect(vm.lovedOnes.map(\.id) == ["oa-1", "oa-2", "oa-4", "oa-3"])
        #expect(vm.lovedOnes.map(vm.subtitle(for:)) == [
            "Last check-in Today, 08:00", "Last check-in Yesterday, 09:00", "Last check-in 13 Jan, 09:00",
            "No check-in yet",
        ])
        vm.select(vm.lovedOnes[1])
        #expect(selected.values == ["oa-2"])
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
}

@MainActor @Suite struct StatusViewModelTests {
    let store = FakeStore()
    let timeline = Recorder<String>()

    func makeVM(_ id: String = "oa-1", timeZone: TimeZone = .gmt) -> StatusViewModel {
        StatusViewModel(olderAdultId: id, getStatus: GetLovedOneStatus(olderAdults: store),
                        getScoreHistory: GetScoreHistory(olderAdults: store), time: FixedTimeProvider(t0),
                        timeZone: timeZone, onTimeline: timeline.record)
    }

    @Test func loadsStatus() async {
        let vm = makeVM()
        #expect(vm.title.isEmpty)
        await vm.load()
        #expect(vm.title == "Margaret Wilson")
        #expect(vm.adult?.latestScore == 76)
        #expect(vm.scoreCaption == "Current score")
        #expect(vm.band == .good)
        #expect(vm.lastCheckInText == "No check-in yet")
        #expect(!vm.showsTrend)
    }

    @Test func loadsLastCheckInAndTrend() async throws {
        try await store.recordScore(olderAdultId: "oa-1", score: 72, at: t0.addingTimeInterval(-86_400))
        try await store.recordScore(olderAdultId: "oa-1", score: 64, at: t0.addingTimeInterval(-3600))
        let vm = makeVM()
        await vm.load()
        #expect(vm.lastCheckInText == "Last check-in Today, 08:00")
        #expect(vm.band == .mild)
        #expect(vm.showsTrend && vm.history.map(\.score) == [72, 64])
        #expect(vm.trendAccessibilityText == "Recent check-ins: 72, 64")
    }

    @Test func oneScoreShowsItsTimeButNoTrend() async throws {
        try await store.recordScore(olderAdultId: "oa-1", score: 72, at: t0.addingTimeInterval(-3600))
        let vm = makeVM(timeZone: tokyo)
        await vm.load()
        #expect(vm.history.count == 1 && !vm.showsTrend)
        #expect(vm.lastCheckInText == "Last check-in Today, 17:00")
    }

    @Test func failedReloadKeepsTheStatusUntilOneSucceeds() async throws {
        try await store.recordScore(olderAdultId: "oa-1", score: 72, at: t0)
        let vm = makeVM()
        await vm.load()
        await store.setFailing(true)
        await vm.load()
        #expect(vm.errorMessage == DisplayText.genericError)
        #expect(vm.title == "Margaret Wilson" && vm.history.count == 1)

        await store.setFailing(false)
        await vm.load()
        #expect(vm.errorMessage == nil)
    }

    @Test func navigationIntents() {
        let vm = makeVM()
        vm.openTimeline()
        #expect(timeline.values == ["oa-1"])
    }

    @Test func missingPersonShowsError() async {
        let vm = makeVM("nope")
        await vm.load()
        #expect(vm.errorMessage == DisplayText.genericError)
    }
}

@MainActor @Suite struct TimelineViewModelTests {
    @Test func rowsOldestFirstWithTimesAndColours() async throws {
        let store = FakeStore()
        _ = try await store.append(olderAdultId: "oa-2", kind: .score(76), date: t0)
        _ = try await store.append(olderAdultId: "oa-2", kind: .score(38), date: t0.addingTimeInterval(-3 * 3600))
        let vm = TimelineViewModel(olderAdultId: "oa-2", getTimeline: GetTimeline(timeline: store),
                                   timeZone: TimeZone(identifier: "UTC")!)
        await vm.load()
        #expect(vm.rows.map(\.title) == ["Score 38", "Score 76"])
        #expect(vm.rows.map(\.time) == ["06:00", "09:00"])
        #expect(vm.rows.map(\.severity) == [.critical, .ok])
        #expect(vm.rows.map(\.kind) == [.score(38), .score(76)])
        #expect(vm.rows.map(\.testID) == ["timeline.event.0", "timeline.event.1"])
        #expect(!vm.isEmpty)
    }

    @Test func emptyAndFailure() async {
        let store = FakeStore()
        let vm = TimelineViewModel(olderAdultId: "oa-3", getTimeline: GetTimeline(timeline: store), timeZone: .gmt)
        #expect(!vm.isEmpty)
        await vm.load()
        #expect(vm.isEmpty)
        #expect(vm.emptyText == "No events yet")

        await store.setFailing(true)
        let failing = TimelineViewModel(olderAdultId: "oa-3", getTimeline: GetTimeline(timeline: store), timeZone: .gmt)
        await failing.load()
        #expect(failing.errorMessage == DisplayText.genericError)
        #expect(!failing.isEmpty) // an error is not "No events yet"
    }

    @Test func failedReloadKeepsTheEventsUntilOneSucceeds() async throws {
        let store = FakeStore()
        _ = try await store.append(olderAdultId: "oa-2", kind: .score(38), date: t0)
        let vm = TimelineViewModel(olderAdultId: "oa-2", getTimeline: GetTimeline(timeline: store), timeZone: tokyo)
        await vm.load()
        await store.setFailing(true)
        await vm.load()
        #expect(vm.errorMessage == DisplayText.genericError)
        #expect(vm.rows.map(\.time) == ["18:00"]) // the phone's time zone, on a 24-hour clock

        await store.setFailing(false)
        await vm.load()
        #expect(vm.errorMessage == nil)
    }
}
