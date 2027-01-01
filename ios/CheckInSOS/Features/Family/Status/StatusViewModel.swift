import Domain
import Foundation
import Observation

/// Current status of one loved one: latest score, last check-in and recent scores. Reloads on every appearance.
@MainActor @Observable
final class StatusViewModel {
    private(set) var status: LovedOneStatus?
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

    init(personId: String, getStatus: GetLovedOneStatus, time: any TimeProvider, timeZone: TimeZone,
         onTimeline: @escaping (String) -> Void) {
        self.personId = personId
        self.getStatus = getStatus
        self.time = time
        self.timeZone = timeZone
        self.onTimeline = onTimeline
    }

    func load() async {
        do {
            status = try await getStatus(personId: personId)
            errorMessage = nil
        } catch {
            errorMessage = DisplayText.genericError
        }
    }

    func openTimeline() { onTimeline(personId) }
}
