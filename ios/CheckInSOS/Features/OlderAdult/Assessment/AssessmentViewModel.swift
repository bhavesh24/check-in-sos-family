import Domain
import Observation

/// Daily check-in: one physical answer + one mood answer, then `SubmitCheckIn`.
@MainActor @Observable
final class AssessmentViewModel {
    private(set) var physical: PhysicalWellbeing?
    private(set) var mood: Mood?
    private(set) var isSubmitting = false
    private(set) var errorMessage: String?

    let step = 1
    let totalSteps = FlowSteps.checkIn

    var canSubmit: Bool { physical != nil && mood != nil && !isSubmitting }

    private let submitCheckIn: SubmitCheckIn
    private let onSubmitted: (CheckInResult) -> Void

    init(submitCheckIn: SubmitCheckIn, onSubmitted: @escaping (CheckInResult) -> Void) {
        self.submitCheckIn = submitCheckIn
        self.onSubmitted = onSubmitted
    }

    func select(_ physical: PhysicalWellbeing) { self.physical = physical }
    func select(_ mood: Mood) { self.mood = mood }

    func submit() async {
        guard let physical, let mood, !isSubmitting else { return }
        isSubmitting = true
        errorMessage = nil
        defer { isSubmitting = false }
        do {
            onSubmitted(try await submitCheckIn(CheckInAnswers(physical: physical, mood: mood)))
        } catch {
            errorMessage = DisplayText.error(error)
        }
    }
}

extension PhysicalWellbeing {
    var title: String {
        switch self {
        case .fine: "Fine"
        case .good: "Good"
        case .ill: "Ill"
        case .verySick: "Very sick"
        }
    }

    var testID: String { "assessment.physical.\(rawValue)" }
}

extension Mood {
    var title: String {
        switch self {
        case .happy: "Happy"
        case .pleasant: "Pleasant"
        case .anxious: "Anxious"
        case .depressed: "Depressed"
        }
    }

    var testID: String { "assessment.mood.\(rawValue)" }
}
