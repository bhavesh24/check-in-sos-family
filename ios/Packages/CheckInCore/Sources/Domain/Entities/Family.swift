import Foundation

/// Someone who is told if the user may need help, and can see their scores.
public struct FamilyMember: Equatable, Identifiable, Sendable {
    /// The id of the link between them and the user.
    public let id: String
    public let name: String
    public let since: Date

    public init(id: String, name: String, since: Date) {
        self.id = id
        self.name = name
        self.since = since
    }
}

/// A code that lets one family member follow the user.
public struct Invite: Equatable, Sendable {
    public let code: String
    public let expiresAt: Date

    public init(code: String, expiresAt: Date) {
        self.code = code
        self.expiresAt = expiresAt
    }
}
