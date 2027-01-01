/// Sends the user's check-in and returns what the server decided.
public struct SubmitCheckIn: Sendable {
    let checkIns: any CheckInRepository
    public init(checkIns: any CheckInRepository) { self.checkIns = checkIns }
    public func callAsFunction(_ answers: CheckInAnswers) async throws -> CheckInResult {
        try await checkIns.submit(answers)
    }
}
