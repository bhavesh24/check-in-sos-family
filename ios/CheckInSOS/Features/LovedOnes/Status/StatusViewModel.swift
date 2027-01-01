import Domain
import Foundation
import Observation

/// Current status of one loved one: latest score, last check-in and recent scores. Reloads on every appearance.
@MainActor @Observable
final class StatusViewModel {
    private(set) var status: LovedOneStatus?
    /// True while there is nothing to show yet, and after "Try again". Other reloads are quiet.
    private(set) var isLoading = false
    private(set) var errorMessage: String? {
        didSet { if errorMessage != nil { errorCount += 1 } }
    }
    /// Goes up with every failure, so the same message twice still scrolls into view.
    private(set) var errorCount = 0

    /// "Try again" reloads, so it isn't offered when saving or stopping failed.
    private(set) var canRetry = false
    /// True while the hours are being saved or following is being stopped.
    private(set) var isBusy = false
    /// Shows the "Stop following …?" question.
    var isConfirmingStop = false

    static let missedAfterChoices = [6, 12, 18, 24, 36, 48, 72]
    let missedAfterTitle = "Tell me if they don't check in for"
    var missedAfterHours: Int? { status?.lovedOne.missedAfterHours }
    var missedAfterText: String { missedAfterHours.map(Self.hoursText) ?? "" }
    var stopTitle: String { "Stop following \(title)?" }
    let stopMessage = "You won't see their scores or be told if they need help."
    static func hoursText(_ hours: Int) -> String { "\(hours) hours" }

    let scoreCaption = "Latest score"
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

    /// How often the hours were saved, so a reload asked for before a save can't bring the old ones back.
    private var hoursSaved = 0

    private let personId: String
    private let getStatus: GetLovedOneStatus
    private let saveMissedAfter: SetMissedAfter
    private let stopFollowing: StopFollowing
    private let time: any TimeProvider
    private let timeZone: TimeZone
    private let onTimeline: (String) -> Void
    private let onUnlinked: () -> Void

    init(personId: String, getStatus: GetLovedOneStatus, setMissedAfter: SetMissedAfter,
         stopFollowing: StopFollowing, time: any TimeProvider, timeZone: TimeZone,
         onTimeline: @escaping (String) -> Void, onUnlinked: @escaping () -> Void) {
        self.personId = personId
        self.getStatus = getStatus
        saveMissedAfter = setMissedAfter
        self.stopFollowing = stopFollowing
        self.time = time
        self.timeZone = timeZone
        self.onTimeline = onTimeline
        self.onUnlinked = onUnlinked
    }

    func load() async {
        isLoading = status == nil || canRetry
        errorMessage = nil
        canRetry = false
        defer { isLoading = false }
        do {
            let savedBefore = hoursSaved
            var latest = try await getStatus(personId: personId)
            if hoursSaved != savedBefore, let missedAfterHours { latest.lovedOne.missedAfterHours = missedAfterHours }
            status = latest
        } catch DomainError.notFound {
            onUnlinked()
        } catch {
            errorMessage = DisplayText.error(error)
            canRetry = true
        }
    }

    /// Saves when this user is alerted. The old hours stay until it has worked.
    func setMissedAfter(_ hours: Int) async {
        guard hours != missedAfterHours else { return }
        await change {
            try await saveMissedAfter(personId: personId, hours: hours)
            status?.lovedOne.missedAfterHours = hours
            hoursSaved += 1
        }
    }

    func askToStop() {
        if !isBusy { isConfirmingStop = true }
    }

    func confirmStop() async {
        isConfirmingStop = false
        await change {
            try await stopFollowing(personId: personId)
            onUnlinked()
        }
    }

    private func change(_ action: () async throws -> Void) async {
        guard !isBusy else { return }
        isBusy = true
        errorMessage = nil
        canRetry = false
        defer { isBusy = false }
        do {
            try await action()
        } catch DomainError.notFound {
            onUnlinked()
        } catch {
            errorMessage = DisplayText.error(error)
        }
    }

    func openTimeline() { onTimeline(personId) }
}
