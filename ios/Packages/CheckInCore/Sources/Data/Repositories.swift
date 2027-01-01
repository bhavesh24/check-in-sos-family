import Domain
import Foundation

public struct OlderAdultRepositoryImpl: OlderAdultRepository {
    let source: MockDataSource
    public init(source: MockDataSource) { self.source = source }

    public func lovedOnes() async throws -> [OlderAdult] { await source.allOlderAdults() }
    public func olderAdult(id: String) async throws -> OlderAdult { try await source.olderAdult(id: id) }

    public func recordScore(olderAdultId: String, score: Int, at date: Date) async throws {
        try await source.recordScore(olderAdultId: olderAdultId, score: score, at: date)
    }

    public func scoreHistory(olderAdultId: String) async throws -> [ScoreRecord] {
        try await source.scoreHistory(olderAdultId: olderAdultId)
    }
}

public struct TimelineRepositoryImpl: TimelineRepository {
    let source: MockDataSource
    public init(source: MockDataSource) { self.source = source }

    public func events(olderAdultId: String) async throws -> [TimelineEvent] {
        await source.events(olderAdultId: olderAdultId)
    }

    @discardableResult
    public func append(olderAdultId: String, kind: TimelineEventKind, date: Date) async throws -> TimelineEvent {
        await source.appendEvent(olderAdultId: olderAdultId, kind: kind, date: date)
    }
}
