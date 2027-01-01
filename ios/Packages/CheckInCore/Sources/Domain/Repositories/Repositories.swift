import Foundation

/// The current user and the loved ones they follow.
public protocol OlderAdultRepository: Sendable {
    func lovedOnes() async throws -> [OlderAdult]
    func olderAdult(id: String) async throws -> OlderAdult
    /// Stores a check-in: updates the latest score and last check-in, and appends to the score history.
    func recordScore(olderAdultId: String, score: Int, at date: Date) async throws
    /// Past check-ins, in any order.
    func scoreHistory(olderAdultId: String) async throws -> [ScoreRecord]
}

public protocol TimelineRepository: Sendable {
    func events(olderAdultId: String) async throws -> [TimelineEvent]
    @discardableResult
    func append(olderAdultId: String, kind: TimelineEventKind, date: Date) async throws -> TimelineEvent
}
