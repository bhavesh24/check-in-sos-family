import Foundation
@testable import Domain

let t0 = Date(timeIntervalSince1970: 1_768_467_600)

/// In-memory fake for every repository protocol (test-only, excluded from coverage).
actor FakeStore: LovedOneRepository, CheckInRepository {
    var statuses: [LovedOneStatus] = []
    var events: [String: [TimelineEvent]] = [:]
    var result = CheckInResult(score: 76, familyNotified: false)
    private(set) var submitted: [CheckInAnswers] = []

    init(statuses: [LovedOneStatus] = [], events: [String: [TimelineEvent]] = [:],
         result: CheckInResult = CheckInResult(score: 76, familyNotified: false)) {
        self.statuses = statuses
        self.events = events
        self.result = result
    }

    func lovedOnes() async throws -> [LovedOne] { statuses.map(\.lovedOne) }
    func status(personId: String) async throws -> LovedOneStatus {
        guard let status = statuses.first(where: { $0.lovedOne.id == personId }) else { throw DomainError.notFound(personId) }
        return status
    }
    func timeline(personId: String) async throws -> [TimelineEvent] { events[personId] ?? [] }
    func submit(_ answers: CheckInAnswers) async throws -> CheckInResult {
        submitted.append(answers)
        return result
    }
}
