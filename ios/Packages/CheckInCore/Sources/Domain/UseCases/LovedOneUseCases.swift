import Foundation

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

/// Timeline events, oldest first: the latest ones, or those before an earlier page's `before`.
public struct GetTimeline: Sendable {
    let lovedOnes: any LovedOneRepository
    public init(lovedOnes: any LovedOneRepository) { self.lovedOnes = lovedOnes }
    public func callAsFunction(personId: String, before: String? = nil) async throws -> TimelinePage {
        let page = try await lovedOnes.timeline(personId: personId, before: before)
        return TimelinePage(events: page.events.sorted { $0.date < $1.date }, before: page.before)
    }
}

/// Starts following whoever made the code. Returns their id.
public struct FollowLovedOne: Sendable {
    let lovedOnes: any LovedOneRepository
    public init(lovedOnes: any LovedOneRepository) { self.lovedOnes = lovedOnes }
    public func callAsFunction(code: String) async throws -> String {
        try await lovedOnes.follow(code: code.trimmingCharacters(in: .whitespacesAndNewlines))
    }
}

/// Chooses how many hours without a check-in this user is alerted after.
public struct SetMissedAfter: Sendable {
    let lovedOnes: any LovedOneRepository
    public init(lovedOnes: any LovedOneRepository) { self.lovedOnes = lovedOnes }
    public func callAsFunction(personId: String, hours: Int) async throws {
        try await lovedOnes.setMissedAfter(personId: personId, hours: hours)
    }
}

/// Stops following someone. Someone who is no longer linked counts as done.
public struct StopFollowing: Sendable {
    let lovedOnes: any LovedOneRepository
    public init(lovedOnes: any LovedOneRepository) { self.lovedOnes = lovedOnes }
    public func callAsFunction(personId: String) async throws {
        do {
            try await lovedOnes.stopFollowing(personId: personId)
        } catch DomainError.notFound {}
    }
}
