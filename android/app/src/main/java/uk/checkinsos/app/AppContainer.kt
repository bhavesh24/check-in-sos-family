package uk.checkinsos.app

import uk.checkinsos.app.feature.family.lovedones.LovedOnesViewModel
import uk.checkinsos.app.feature.family.status.StatusViewModel
import uk.checkinsos.app.feature.family.timeline.TimelineViewModel
import uk.checkinsos.app.feature.home.HomeViewModel
import uk.checkinsos.app.feature.olderadult.assessment.AssessmentViewModel
import uk.checkinsos.app.feature.olderadult.score.ScoreViewModel
import uk.checkinsos.data.MockDataSource
import uk.checkinsos.data.MockFixtures
import uk.checkinsos.data.CheckInRepositoryImpl
import uk.checkinsos.data.LovedOneRepositoryImpl
import uk.checkinsos.domain.service.FixedTimeProvider
import uk.checkinsos.domain.service.SystemTimeProvider
import uk.checkinsos.domain.service.TimeProvider
import uk.checkinsos.domain.usecase.GetLovedOneStatus
import uk.checkinsos.domain.usecase.GetLovedOnes
import uk.checkinsos.domain.usecase.GetTimeline
import uk.checkinsos.domain.usecase.SubmitCheckIn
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
) {
    private val lovedOnes = LovedOneRepositoryImpl(source)
    private val checkIns = CheckInRepositoryImpl(source)

    fun makeHome() = HomeViewModel()
    fun makeAssessment() = AssessmentViewModel(SubmitCheckIn(checkIns))
    fun makeScore(score: Int, familyNotified: Boolean) = ScoreViewModel(score, familyNotified)

    fun makeLovedOnes() = LovedOnesViewModel(GetLovedOnes(lovedOnes), time, zone)
    fun makeStatus(personId: String) = StatusViewModel(personId, GetLovedOneStatus(lovedOnes), time, zone)
    fun makeTimeline(personId: String) = TimelineViewModel(personId, GetTimeline(lovedOnes), time, zone)

    companion object {
        /** One store for the app process, so data survives configuration changes. */
        val live: AppContainer by lazy {
            AppContainer(MockDataSource(Instant.now()), SystemTimeProvider, ZoneId.systemDefault())
        }

        /**
         * UI tests: fresh mock data, the fixed clock and UTC times, so every run is deterministic.
         * With [offlineFirstTry], each kind of request fails once, then works.
         */
        fun forTesting(offlineFirstTry: Boolean = false): AppContainer = AppContainer(
            MockDataSource(MockFixtures.FIXED_NOW, offlineFirstTry), FixedTimeProvider(MockFixtures.FIXED_NOW), ZoneOffset.UTC,
        )
    }
}
