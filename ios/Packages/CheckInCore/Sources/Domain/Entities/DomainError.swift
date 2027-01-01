public enum DomainError: Error, Equatable, Sendable {
    case notFound(String)
    /// No connection, or no answer in time.
    case offline
    /// The code is unknown, used or expired.
    case inviteNotFound
    /// The user tried their own code.
    case ownInvite
    case tooManyTries
}
