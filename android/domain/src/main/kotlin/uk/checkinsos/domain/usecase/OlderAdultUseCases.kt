package uk.checkinsos.domain.usecase

import uk.checkinsos.domain.model.Assessment
import uk.checkinsos.domain.model.AssessmentResult
import uk.checkinsos.domain.model.TimelineEventKind
import uk.checkinsos.domain.repository.OlderAdultRepository
import uk.checkinsos.domain.repository.TimelineRepository
import uk.checkinsos.domain.service.ScoreCalculator
import uk.checkinsos.domain.service.TimeProvider

/** Scores a check-in, stores it, and alerts the family when the score is below 70. */
class SubmitAssessment(
    private val olderAdults: OlderAdultRepository,
    private val timeline: TimelineRepository,
    private val time: TimeProvider,
) {
    suspend operator fun invoke(olderAdultId: String, assessment: Assessment): AssessmentResult {
        val score = ScoreCalculator.score(assessment)
        val now = time.now()
        olderAdults.recordScore(olderAdultId, score, now)
        timeline.append(olderAdultId, TimelineEventKind.Score(score), now)

        if (ScoreCalculator.isGood(score)) return AssessmentResult(score, familyNotified = false)
        timeline.append(olderAdultId, TimelineEventKind.LowScoreAlert, now)
        return AssessmentResult(score, familyNotified = true)
    }
}
