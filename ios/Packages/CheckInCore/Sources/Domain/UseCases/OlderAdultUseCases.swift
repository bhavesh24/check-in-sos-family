/// Scores a check-in, stores it, and alerts the family when the score is below 70.
public struct SubmitAssessment: Sendable {
    let olderAdults: any OlderAdultRepository
    let timeline: any TimelineRepository
    let time: any TimeProvider

    public init(olderAdults: any OlderAdultRepository, timeline: any TimelineRepository, time: any TimeProvider) {
        self.olderAdults = olderAdults
        self.timeline = timeline
        self.time = time
    }

    public func callAsFunction(olderAdultId: String, assessment: Assessment) async throws -> AssessmentResult {
        let score = ScoreCalculator.score(assessment)
        let now = time.now()
        try await olderAdults.recordScore(olderAdultId: olderAdultId, score: score, at: now)
        try await timeline.append(olderAdultId: olderAdultId, kind: .score(score), date: now)

        guard !ScoreCalculator.isGood(score) else { return AssessmentResult(score: score, familyNotified: false) }
        try await timeline.append(olderAdultId: olderAdultId, kind: .lowScoreAlert, date: now)
        return AssessmentResult(score: score, familyNotified: true)
    }
}
