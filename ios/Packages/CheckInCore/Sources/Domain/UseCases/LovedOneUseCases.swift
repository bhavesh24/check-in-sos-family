public struct GetLovedOnes: Sendable {
    let lovedOnes: any LovedOneRepository
    public init(lovedOnes: any LovedOneRepository) { self.lovedOnes = lovedOnes }
    public func callAsFunction() async throws -> [LovedOne] { try await lovedOnes.lovedOnes() }
}

/// Latest check-in and recent scores of one loved one.
public struct GetLovedOneStatus: Sendable {
    let lovedOnes: any LovedOneRepository
    public init(lovedOnes: any LovedOneRepository) { self.lovedOnes = lovedOnes }
    public func callAsFunction(personId: String) async throws -> LovedOneStatus {
        try await lovedOnes.status(personId: personId)
    }
}

/// Timeline events, oldest first.
public struct GetTimeline: Sendable {
    let lovedOnes: any LovedOneRepository
    public init(lovedOnes: any LovedOneRepository) { self.lovedOnes = lovedOnes }
    public func callAsFunction(personId: String) async throws -> [TimelineEvent] {
        try await lovedOnes.timeline(personId: personId).sorted { $0.date < $1.date }
    }
}
