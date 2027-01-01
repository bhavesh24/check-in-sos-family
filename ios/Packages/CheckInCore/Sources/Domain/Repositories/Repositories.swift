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
    func submit(_ answers: CheckInAnswers) async throws -> CheckInResult
}
