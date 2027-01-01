import Domain
import Observation

/// Result of a check-in. Below 70 it says who was told, and where to get urgent help.
@MainActor @Observable
final class ScoreViewModel {
    let score: Int
    let step = 2
    let totalSteps = FlowSteps.checkIn
    let reassuranceText = "You're doing well today."
    let notificationText = "We're letting your family know you may need them."
    let noFamilyText = "Nobody was told, because you haven't added any family yet."

    /// Ring colour: green when good, then deepening reds for 50–69, 30–49 and 0–29.
    var band: ScoreBand { ScoreBand(score: score) }

    var showsReassurance: Bool { ScoreThreshold.isGood(score) }
    var showsFamilyNotified: Bool { !showsReassurance && familyNotified }
    var showsNoFamily: Bool { !showsReassurance && !familyNotified }

    /// For every low score: the UK's numbers, or none elsewhere. The app only mentions them, and never dials.
    var urgentHelpText: String? {
        if showsReassurance { return nil }
        return region == "GB" ? "If you need urgent help, call 999. For medical advice, call 111."
                              : "If you need urgent help, call your local emergency number."
    }

    private let familyNotified: Bool
    private let region: String?
    private let onAddFamily: () -> Void
    private let onDone: () -> Void

    /// - Parameter region: the phone's region, such as "GB".
    init(score: Int, familyNotified: Bool, region: String?, onAddFamily: @escaping () -> Void, onDone: @escaping () -> Void) {
        self.score = score
        self.familyNotified = familyNotified
        self.region = region
        self.onAddFamily = onAddFamily
        self.onDone = onDone
    }

    func addFamily() { onAddFamily() }
    func done() { onDone() }
}
