/// "Are you" — physical wellbeing answer.
public enum PhysicalWellbeing: String, CaseIterable, Sendable {
    case fine, good, ill, verySick
}

/// "Are you" — mood answer.
public enum Mood: String, CaseIterable, Sendable {
    case happy, pleasant, anxious, depressed
}

/// The two answers of a check-in.
public struct CheckInAnswers: Equatable, Sendable {
    public let physical: PhysicalWellbeing
    public let mood: Mood

    public init(physical: PhysicalWellbeing, mood: Mood) {
        self.physical = physical
        self.mood = mood
    }
}

/// What the server decided about a check-in.
public struct CheckInResult: Equatable, Sendable {
    public let score: Int
    /// At least one family member was alerted.
    public let familyNotified: Bool

    public init(score: Int, familyNotified: Bool) {
        self.score = score
        self.familyNotified = familyNotified
    }
}
