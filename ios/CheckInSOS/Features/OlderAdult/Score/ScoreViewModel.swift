import Domain
import Observation

/// Result of a check-in. Below 70 the family is alerted.
@MainActor @Observable
final class ScoreViewModel {
    let score: Int
    let familyNotified: Bool
    let step = 2
    let totalSteps = FlowSteps.olderAdult
    let notificationText = "We're letting your family know you may need them."
    let reassuranceText = "You're doing well today."

    /// Ring colour: green when good, then deepening reds for 50–69, 30–49 and 0–29.
    var band: ScoreBand { ScoreBand(score: score) }

    /// Shown when the score is good, in place of the family message.
    var showsReassurance: Bool { ScoreCalculator.isGood(score) }

    private let onDone: () -> Void

    init(score: Int, familyNotified: Bool, onDone: @escaping () -> Void) {
        self.score = score
        self.familyNotified = familyNotified
        self.onDone = onDone
    }

    func done() { onDone() }
}
