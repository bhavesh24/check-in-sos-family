/// Someone the user follows.
public struct LovedOne: Equatable, Identifiable, Sendable {
    public let id: String
    public let name: String
    /// Their latest check-in, or nil if they have never checked in.
    public let lastCheckIn: ScoreRecord?

    public init(id: String, name: String, lastCheckIn: ScoreRecord?) {
        self.id = id
        self.name = name
        self.lastCheckIn = lastCheckIn
    }
}

/// What Current status shows.
public struct LovedOneStatus: Equatable, Sendable {
    public let lovedOne: LovedOne
    /// The last few check-in scores, oldest first, for the trend chart.
    public let recentScores: [ScoreRecord]

    public init(lovedOne: LovedOne, recentScores: [ScoreRecord]) {
        self.lovedOne = lovedOne
        self.recentScores = recentScores
    }
}
