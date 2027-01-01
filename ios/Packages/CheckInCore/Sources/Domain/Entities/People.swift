import Foundation

/// The person who checks in daily.
public struct OlderAdult: Equatable, Identifiable, Sendable {
    public let id: String
    public var name: String
    /// Latest wellbeing score (0–100), or nil if they have never checked in.
    public var latestScore: Int?
    /// When they last checked in, or nil if they never have.
    public var lastCheckIn: Date?

    public init(id: String, name: String, latestScore: Int?, lastCheckIn: Date? = nil) {
        self.id = id
        self.name = name
        self.latestScore = latestScore
        self.lastCheckIn = lastCheckIn
    }
}
