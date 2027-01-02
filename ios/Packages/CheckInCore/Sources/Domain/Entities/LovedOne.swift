/// Someone the user follows.
public struct LovedOne: Equatable, Identifiable, Sendable {
    public let id: String
    public let name: String
    /// Their latest check-in, or nil if they have never checked in.
    public let lastCheckIn: ScoreRecord?
    /// The user is alerted after this many hours without a check-in. Each family member has their own.
    public var missedAfterHours: Int

    public init(id: String, name: String, lastCheckIn: ScoreRecord?, missedAfterHours: Int) {
        self.id = id
        self.name = name
        self.lastCheckIn = lastCheckIn
        self.missedAfterHours = missedAfterHours
    }
}

/// What Current status shows.
public struct LovedOneStatus: Equatable, Sendable {
    public var lovedOne: LovedOne
    /// The last few check-in scores, oldest first, for the trend chart.
    public let recentScores: [ScoreRecord]

    public init(lovedOne: LovedOne, recentScores: [ScoreRecord]) {
        self.lovedOne = lovedOne
        self.recentScores = recentScores
    }
}
