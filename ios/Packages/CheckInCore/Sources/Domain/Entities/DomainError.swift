public enum DomainError: Error, Equatable, Sendable {
    case notFound(String)
    /// No connection, or no answer in time.
    case offline
}
