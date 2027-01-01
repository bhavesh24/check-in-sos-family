package uk.checkinsos.app

import uk.checkinsos.app.feature.family.lovedones.LovedOnesViewModel
import uk.checkinsos.app.feature.family.status.StatusViewModel
import uk.checkinsos.app.feature.family.timeline.TimelineViewModel
import uk.checkinsos.app.feature.home.HomeViewModel
import uk.checkinsos.app.feature.olderadult.assessment.AssessmentViewModel
import uk.checkinsos.app.feature.olderadult.score.ScoreViewModel
import uk.checkinsos.data.MockDataSource
import uk.checkinsos.data.MockFixtures
import uk.checkinsos.data.OlderAdultRepositoryImpl
import uk.checkinsos.data.TimelineRepositoryImpl
import uk.checkinsos.domain.service.FixedTimeProvider
import uk.checkinsos.domain.service.SystemTimeProvider
import uk.checkinsos.domain.service.TimeProvider
import uk.checkinsos.domain.usecase.GetLovedOneStatus
import uk.checkinsos.domain.usecase.GetLovedOnes
import uk.checkinsos.domain.usecase.GetScoreHistory
import uk.checkinsos.domain.usecase.GetTimeline
import uk.checkinsos.domain.usecase.SubmitAssessment
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * Composition root (excluded from coverage): the only presentation file that touches the Data layer.
 * Wires repositories → use cases → ViewModels by constructor injection.
 */
class AppContainer(
    source: MockDataSource,
    private val time: TimeProvider,
    private val zone: ZoneId,
    private val currentOlderAdultId: String = MockFixtures.CURRENT_OLDER_ADULT_ID,
) {
    private val olderAdults = OlderAdultRepositoryImpl(source)
    private val timeline = TimelineRepositoryImpl(source)

    fun makeHome() = HomeViewModel()
    fun makeAssessment() = AssessmentViewModel(SubmitAssessment(olderAdults, timeline, time), currentOlderAdultId)
    fun makeScore(score: Int, familyNotified: Boolean) = ScoreViewModel(score, familyNotified)

    fun makeLovedOnes() = LovedOnesViewModel(GetLovedOnes(olderAdults), time, zone)
    fun makeStatus(olderAdultId: String) =
        StatusViewModel(olderAdultId, GetLovedOneStatus(olderAdults), GetScoreHistory(olderAdults), time, zone)
    fun makeTimeline(olderAdultId: String) = TimelineViewModel(olderAdultId, GetTimeline(timeline), zone)

    companion object {
        /** One store for the app process, so data survives configuration changes. */
        val live: AppContainer by lazy {
            AppContainer(MockDataSource(Instant.now()), SystemTimeProvider, ZoneId.systemDefault())
        }

        /** UI tests: fresh mock data, the fixed clock and UTC times, so every run is deterministic. */
        fun forTesting(): AppContainer = AppContainer(
            MockDataSource(MockFixtures.FIXED_NOW), FixedTimeProvider(MockFixtures.FIXED_NOW), ZoneOffset.UTC,
        )
    }
}
