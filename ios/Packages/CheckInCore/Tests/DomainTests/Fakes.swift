import Foundation
@testable import Domain

let t0 = Date(timeIntervalSince1970: 1_768_467_600)

/// In-memory fake for every repository protocol (test-only, excluded from coverage).
actor FakeStore: LovedOneRepository, CheckInRepository, FamilyRepository {
    var statuses: [LovedOneStatus] = []
    var events: [String: [TimelineEvent]] = [:]
    var result = CheckInResult(score: 76, familyNotified: false)
    private(set) var submitted: [CheckInAnswers] = []
    private(set) var followed: [String] = []
    private(set) var missedAfter: [String: Int] = [:]
    private let pageSize: Int
    private(set) var submittedIds: [UUID] = []
    private(set) var members: [FamilyMember]

    init(statuses: [LovedOneStatus] = [], events: [String: [TimelineEvent]] = [:],
         result: CheckInResult = CheckInResult(score: 76, familyNotified: false), members: [FamilyMember] = [], pageSize: Int = 50) {
        self.pageSize = pageSize
        self.members = members
        self.statuses = statuses
        self.events = events
        self.result = result
    }

    func lovedOnes() async throws -> [LovedOne] { statuses.map(\.lovedOne) }
    func status(personId: String) async throws -> LovedOneStatus {
        guard let status = statuses.first(where: { $0.lovedOne.id == personId }) else { throw DomainError.notFound(personId) }
        return status
    }
    func timeline(personId: String, before: String?) async throws -> TimelinePage {
        let all = events[personId] ?? []
        let end = before.flatMap { id in all.firstIndex { $0.id == id } } ?? all.count
        let start = max(0, end - pageSize)
        return TimelinePage(events: Array(all[start..<end]), before: start > 0 ? all[start].id : nil)
    }
    func follow(code: String) async throws -> String {
        followed.append(code)
        return "p-4"
    }
    func setMissedAfter(personId: String, hours: Int) async throws { missedAfter[personId] = hours }
    func stopFollowing(personId: String) async throws {
        if personId == "offline" { throw DomainError.offline }
        guard statuses.contains(where: { $0.lovedOne.id == personId }) else { throw DomainError.notFound(personId) }
        statuses.removeAll { $0.lovedOne.id == personId }
    }
    func submit(_ answers: CheckInAnswers, id: UUID) async throws -> CheckInResult {
        submittedIds.append(id)
        submitted.append(answers)
        return result
    }
    func family() async throws -> [FamilyMember] { members }
    func remove(linkId: String) async throws {
        if linkId == "offline" { throw DomainError.offline }
        guard members.contains(where: { $0.id == linkId }) else { throw DomainError.notFound(linkId) }
        members.removeAll { $0.id == linkId }
    }
    func createInvite() async throws -> Invite { Invite(code: "7KQ2M-X9D4R", expiresAt: t0) }
}
