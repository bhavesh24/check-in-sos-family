import Domain
import Foundation

public struct LovedOneRepositoryImpl: LovedOneRepository {
    let source: MockDataSource
    public init(source: MockDataSource) { self.source = source }

    public func lovedOnes() async throws -> [LovedOne] { try await source.lovedOnes() }
    public func status(personId: String) async throws -> LovedOneStatus { try await source.status(personId: personId) }
    public func timeline(personId: String, before: String?) async throws -> TimelinePage {
        try await source.timeline(personId: personId, before: before)
    }
    public func follow(code: String) async throws -> String { try await source.follow(code: code) }
    public func setMissedAfter(personId: String, hours: Int) async throws {
        try await source.setMissedAfter(personId: personId, hours: hours)
    }
    public func stopFollowing(personId: String) async throws { try await source.stopFollowing(personId: personId) }
}

public struct CheckInRepositoryImpl: CheckInRepository {
    let source: MockDataSource
    public init(source: MockDataSource) { self.source = source }

    public func submit(_ answers: CheckInAnswers, id: UUID) async throws -> CheckInResult {
        try await source.submit(answers, id: id)
    }
}

public struct FamilyRepositoryImpl: FamilyRepository {
    let source: MockDataSource
    public init(source: MockDataSource) { self.source = source }

    public func family() async throws -> [FamilyMember] { try await source.family() }
    public func remove(linkId: String) async throws { try await source.remove(linkId: linkId) }
    public func createInvite() async throws -> Invite { try await source.createInvite() }
}
