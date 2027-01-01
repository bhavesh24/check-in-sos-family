import Domain

/// Stands in for the server, which works out the real score: turns the answers into a 0–100 score.
///
/// PLACEHOLDER FORMULA: none is specified. Weights were chosen so the prototype's
/// examples reproduce (Good + Pleasant = 76, Ill + Anxious = 38). Needs clinical input — see `docs/rules.md` in check-in-sos-backend.
enum ScoreCalculator {
    static func score(_ answers: CheckInAnswers) -> Int {
        points(for: answers.physical) + points(for: answers.mood)
    }

    static func points(for physical: PhysicalWellbeing) -> Int {
        switch physical {
        case .fine: 50
        case .good: 38
        case .ill: 20
        case .verySick: 5
        }
    }

    static func points(for mood: Mood) -> Int {
        switch mood {
        case .happy: 50
        case .pleasant: 38
        case .anxious: 18
        case .depressed: 5
        }
    }
}
