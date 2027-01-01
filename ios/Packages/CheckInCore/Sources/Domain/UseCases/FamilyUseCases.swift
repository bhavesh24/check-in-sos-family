/// Who is told if the user may need help.
public struct GetFamily: Sendable {
    let family: any FamilyRepository
    public init(family: any FamilyRepository) { self.family = family }
    public func callAsFunction() async throws -> [FamilyMember] { try await family.family() }
}

/// Stops sharing with a family member. Someone who was already removed counts as removed.
public struct RemoveFamilyMember: Sendable {
    let family: any FamilyRepository
    public init(family: any FamilyRepository) { self.family = family }
    public func callAsFunction(linkId: String) async throws {
        do {
            try await family.remove(linkId: linkId)
        } catch DomainError.notFound {}
    }
}

/// Makes a code that lets one family member follow the user.
public struct CreateInvite: Sendable {
    let family: any FamilyRepository
    public init(family: any FamilyRepository) { self.family = family }
    public func callAsFunction() async throws -> Invite { try await family.createInvite() }
}
