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

    private(set) var rows: [Row] = []
    private(set) var isLoaded = false
    private(set) var errorMessage: String?

    let emptyText = "No events yet"
    var isEmpty: Bool { isLoaded && rows.isEmpty }

    private let personId: String
    private let getTimeline: GetTimeline
    private let time: any TimeProvider
    private let timeZone: TimeZone

    init(personId: String, getTimeline: GetTimeline, time: any TimeProvider, timeZone: TimeZone) {
        self.personId = personId
        self.getTimeline = getTimeline
        self.time = time
        self.timeZone = timeZone
    }

    func load() async {
        do {
            let events = try await getTimeline(personId: personId)
            rows = events.enumerated().map { index, event in
                Row(id: event.id, index: index, title: event.kind.title,
                    time: DisplayText.checkIn(event.date, now: time.now(), timeZone: timeZone),
                    severity: event.kind.severity, kind: event.kind)
            }
            isLoaded = true
            errorMessage = nil
        } catch {
            errorMessage = DisplayText.genericError
        }
    }
}
