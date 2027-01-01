import Foundation

public enum TimelineSeverity: String, Sendable {
    case critical, ok
}

public enum TimelineEventKind: Equatable, Sendable {
    case score(Int)
    case lowScoreAlert
    case missedCheckInAlert

    /// Copy shown on the Timeline screen (see docs/screens.md).
    public var title: String {
        switch self {
        case .score(let value): "Score \(value)"
        case .lowScoreAlert: "You were alerted: low score"
        case .missedCheckInAlert: "You were alerted: missed check-in"
        }
    }

    public var severity: TimelineSeverity {
        switch self {
        case .score(let value): ScoreCalculator.isGood(value) ? .ok : .critical
        case .lowScoreAlert, .missedCheckInAlert: .critical
        }
    }
}

public struct TimelineEvent: Equatable, Identifiable, Sendable {
    public let id: String
    public let olderAdultId: String
    public let date: Date
    public let kind: TimelineEventKind

    public init(id: String, olderAdultId: String, date: Date, kind: TimelineEventKind) {
        self.id = id
        self.olderAdultId = olderAdultId
        self.date = date
        self.kind = kind
    }
}
