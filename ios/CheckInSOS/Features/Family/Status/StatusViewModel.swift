import Domain
import Foundation
import Observation

/// Current status of one loved one: latest score, last check-in and recent scores. Reloads on every appearance.
@MainActor @Observable
final class StatusViewModel {
    private(set) var adult: OlderAdult?
    private(set) var history: [ScoreRecord] = []
    private(set) var errorMessage: String?

    let scoreCaption = "Current score"
    let trendTitle = "Recent check-ins"

    var title: String { adult?.name ?? "" }
    var band: ScoreBand? { adult?.latestScore.map(ScoreBand.init(score:)) }
    var lastCheckInText: String {
        DisplayText.lastCheckIn(adult?.lastCheckIn, now: time.now(), timeZone: timeZone)
    }

    /// The chart needs at least two points to show a trend.
    var showsTrend: Bool { history.count >= 2 }
    var trendAccessibilityText: String {
        "\(trendTitle): " + history.map { String($0.score) }.joined(separator: ", ")
    }

    private let olderAdultId: String
    private let getStatus: GetLovedOneStatus
    private let getScoreHistory: GetScoreHistory
    private let time: any TimeProvider
    private let timeZone: TimeZone
    private let onTimeline: (String) -> Void

    init(olderAdultId: String, getStatus: GetLovedOneStatus, getScoreHistory: GetScoreHistory,
         time: any TimeProvider, timeZone: TimeZone,
         onTimeline: @escaping (String) -> Void) {
        self.olderAdultId = olderAdultId
        self.getStatus = getStatus
        self.getScoreHistory = getScoreHistory
        self.time = time
        self.timeZone = timeZone
        self.onTimeline = onTimeline
    }

    func load() async {
        do {
            adult = try await getStatus(olderAdultId: olderAdultId)
            history = try await getScoreHistory(olderAdultId: olderAdultId)
            errorMessage = nil
        } catch {
            errorMessage = DisplayText.genericError
        }
    }

    func openTimeline() { onTimeline(olderAdultId) }
}
