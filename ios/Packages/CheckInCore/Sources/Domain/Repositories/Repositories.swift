import Foundation

/// The people the user follows.
public protocol LovedOneRepository: Sendable {
    /// In the order to show them.
    func lovedOnes() async throws -> [LovedOne]
    func status(personId: String) async throws -> LovedOneStatus
    /// Check-ins, and the alerts the user got about them.
    func timeline(personId: String) async throws -> [TimelineEvent]
}

/// The user's own check-ins.
public protocol CheckInRepository: Sendable {
    /// Sends a check-in. The server scores it and alerts the family.
    /// Sending the same `id` again returns the first result, so a retry never checks in or alerts twice.
    func submit(_ answers: CheckInAnswers, id: UUID) async throws -> CheckInResult
}

/// The family members who are told about the user.
public protocol FamilyRepository: Sendable {
    /// Longest-standing first.
    func family() async throws -> [FamilyMember]
    func remove(linkId: String) async throws
    /// Makes a new single-use code. Earlier codes still work.
    func createInvite() async throws -> Invite
}
