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
        case .score(let value): ScoreThreshold.isGood(value) ? .ok : .critical
        case .lowScoreAlert, .missedCheckInAlert: .critical
        }
    }
}

public struct TimelineEvent: Equatable, Identifiable, Sendable {
    public let id: String
    public let date: Date
    public let kind: TimelineEventKind

    public init(id: String, date: Date, kind: TimelineEventKind) {
        self.id = id
        self.date = date
        self.kind = kind
    }
}

/// Part of a timeline, oldest first.
public struct TimelinePage: Equatable, Sendable {
    public let events: [TimelineEvent]
    /// Asks for the events before these, or nil when there are none.
    public let before: String?

    public init(events: [TimelineEvent], before: String?) {
        self.events = events
        self.before = before
    }
}
