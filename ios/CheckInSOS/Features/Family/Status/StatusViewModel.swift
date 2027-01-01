import Domain
import Foundation
import Observation

/// Current status of one loved one: latest score, last check-in and recent scores. Reloads on every appearance.
@MainActor @Observable
final class StatusViewModel {
    private(set) var status: LovedOneStatus?
    /// True while there is nothing to show yet, and after "Try again". Other reloads are quiet.
    private(set) var isLoading = false
    private(set) var errorMessage: String?

    let scoreCaption = "Current score"
    let trendTitle = "Recent check-ins"

    var title: String { status?.lovedOne.name ?? "" }
    var score: Int? { status?.lovedOne.lastCheckIn?.score }
    var band: ScoreBand? { score.map(ScoreBand.init(score:)) }
    var history: [ScoreRecord] { status?.recentScores ?? [] }
    var lastCheckInText: String {
        DisplayText.lastCheckIn(status?.lovedOne.lastCheckIn?.date, now: time.now(), timeZone: timeZone)
    }

    /// The chart needs at least two points to show a trend.
    var showsTrend: Bool { history.count >= 2 }
    var trendAccessibilityText: String {
        "\(trendTitle): " + history.map { String($0.score) }.joined(separator: ", ")
    }

    private let personId: String
    private let getStatus: GetLovedOneStatus
    private let time: any TimeProvider
    private let timeZone: TimeZone
    private let onTimeline: (String) -> Void
    private let onUnlinked: () -> Void

    init(personId: String, getStatus: GetLovedOneStatus, time: any TimeProvider, timeZone: TimeZone,
         onTimeline: @escaping (String) -> Void, onUnlinked: @escaping () -> Void) {
        self.personId = personId
        self.getStatus = getStatus
        self.time = time
        self.timeZone = timeZone
        self.onTimeline = onTimeline
        self.onUnlinked = onUnlinked
    }

    func load() async {
        isLoading = status == nil || errorMessage != nil
        errorMessage = nil
        defer { isLoading = false }
        do {
            status = try await getStatus(personId: personId)
        } catch DomainError.notFound {
            onUnlinked()
        } catch {
            errorMessage = DisplayText.error(error)
        }
    }

    func openTimeline() { onTimeline(personId) }
}
