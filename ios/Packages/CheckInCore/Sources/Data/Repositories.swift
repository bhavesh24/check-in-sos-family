import Domain

public struct LovedOneRepositoryImpl: LovedOneRepository {
    let source: MockDataSource
    public init(source: MockDataSource) { self.source = source }

    public func lovedOnes() async throws -> [LovedOne] { try await source.lovedOnes() }
    public func status(personId: String) async throws -> LovedOneStatus { try await source.status(personId: personId) }
    public func timeline(personId: String) async throws -> [TimelineEvent] {
        try await source.timeline(personId: personId)
    }
}

public struct CheckInRepositoryImpl: CheckInRepository {
    let source: MockDataSource
    public init(source: MockDataSource) { self.source = source }

    public func submit(_ answers: CheckInAnswers) async throws -> CheckInResult { try await source.submit(answers) }
}
