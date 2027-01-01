import Domain
import Foundation
import Observation

@MainActor @Observable
final class TimelineViewModel {
    struct Row: Identifiable, Equatable {
        let id: String
        let index: Int
        let title: String
        let time: String
        let severity: TimelineSeverity
        let kind: TimelineEventKind
        var testID: String { "timeline.event.\(index)" }
    }

    private var events: [TimelineEvent] = []
    /// Asks for the events before the oldest one shown.
    private var before: String?
    private(set) var isLoaded = false
    /// True while there is nothing to show yet, and after "Try again". Other reloads are quiet.
    private(set) var isLoading = false
    private(set) var errorMessage: String? {
        didSet { if errorMessage != nil { errorCount += 1 } }
    }
    /// Goes up with every failure, so the same message twice still scrolls into view.
    private(set) var errorCount = 0

    /// "Try again" reloads, so it isn't offered when "Show earlier" failed.
    private(set) var canRetry = false
    private(set) var isLoadingEarlier = false
    var canShowEarlier: Bool { before != nil }

    /// Oldest first, counted from the oldest event shown.
    var rows: [Row] {
        events.enumerated().map { index, event in
            Row(id: event.id, index: index, title: event.kind.title,
                time: DisplayText.checkIn(event.date, now: time.now(), timeZone: timeZone),
                severity: event.kind.severity, kind: event.kind)
        }
    }

    let emptyText = "No events yet"
    var isEmpty: Bool { isLoaded && events.isEmpty }

    private let personId: String
    private let getTimeline: GetTimeline
    private let time: any TimeProvider
    private let timeZone: TimeZone
    private let onUnlinked: () -> Void

    init(personId: String, getTimeline: GetTimeline, time: any TimeProvider, timeZone: TimeZone,
         onUnlinked: @escaping () -> Void) {
        self.personId = personId
        self.getTimeline = getTimeline
        self.time = time
        self.timeZone = timeZone
        self.onUnlinked = onUnlinked
    }

    func load() async {
        isLoading = !isLoaded || canRetry
        errorMessage = nil
        canRetry = false
        defer { isLoading = false }
        do {
            let latest = try await getTimeline(personId: personId)
            // Keep earlier pages that are already shown, as long as they still join up with the latest one.
            if let first = latest.events.first, let join = events.firstIndex(where: { $0.id == first.id }) {
                events = events[..<join] + latest.events
            } else {
                events = latest.events
                before = latest.before
            }
            isLoaded = true
        } catch DomainError.notFound {
            onUnlinked()
        } catch {
            errorMessage = DisplayText.error(error)
            canRetry = true
        }
    }

    func showEarlier() async {
        guard let before, !isLoadingEarlier else { return }
        isLoadingEarlier = true
        errorMessage = nil
        canRetry = false
        defer { isLoadingEarlier = false }
        do {
            let page = try await getTimeline(personId: personId, before: before)
            events = page.events + events
            self.before = page.before
        } catch DomainError.notFound {
            onUnlinked()
        } catch {
            errorMessage = DisplayText.error(error)
        }
    }
}
