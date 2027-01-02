package uk.checkinsos.app

import uk.checkinsos.app.feature.lovedones.add.AddLovedOneViewModel
import uk.checkinsos.app.feature.lovedones.list.LovedOnesViewModel
import uk.checkinsos.app.feature.lovedones.status.StatusViewModel
import uk.checkinsos.app.feature.lovedones.timeline.TimelineViewModel
import uk.checkinsos.app.feature.home.HomeViewModel
import uk.checkinsos.app.feature.aboutme.checkin.CheckInViewModel
import uk.checkinsos.app.feature.aboutme.invite.InviteViewModel
import uk.checkinsos.app.feature.aboutme.myfamily.MyFamilyViewModel
import uk.checkinsos.app.feature.aboutme.score.ScoreViewModel
import uk.checkinsos.data.MockDataSource
import uk.checkinsos.data.MockFixtures
import uk.checkinsos.data.CheckInRepositoryImpl
import uk.checkinsos.data.FamilyRepositoryImpl
import uk.checkinsos.data.LovedOneRepositoryImpl
import uk.checkinsos.domain.service.FixedTimeProvider
import uk.checkinsos.domain.service.SystemTimeProvider
import uk.checkinsos.domain.service.TimeProvider
import uk.checkinsos.domain.usecase.CreateInvite
import uk.checkinsos.domain.usecase.FollowLovedOne
import uk.checkinsos.domain.usecase.GetFamily
import uk.checkinsos.domain.usecase.GetLovedOneStatus
import uk.checkinsos.domain.usecase.GetLovedOnes
import uk.checkinsos.domain.usecase.GetTimeline
import uk.checkinsos.domain.usecase.RemoveFamilyMember
import uk.checkinsos.domain.usecase.SetMissedAfter
import uk.checkinsos.domain.usecase.StopFollowing
import uk.checkinsos.domain.usecase.SubmitCheckIn
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

/**
 * Composition root (excluded from coverage): the only presentation file that touches the Data layer.
 * Wires repositories → use cases → ViewModels by constructor injection.
 */
class AppContainer(
    source: MockDataSource,
    private val time: TimeProvider,
    private val zone: ZoneId,
    /** The phone's region, such as "GB". Decides which urgent help numbers Score mentions. */
    private val region: () -> String,
) {
    private val lovedOnes = LovedOneRepositoryImpl(source)
    private val checkIns = CheckInRepositoryImpl(source)
    private val family = FamilyRepositoryImpl(source)

    fun makeHome() = HomeViewModel()
    fun makeCheckIn() = CheckInViewModel(SubmitCheckIn(checkIns))
    fun makeScore(score: Int, familyNotified: Boolean) = ScoreViewModel(score, familyNotified, region())
    fun makeMyFamily() = MyFamilyViewModel(GetFamily(family), RemoveFamilyMember(family), zone)
    fun makeInvite() = InviteViewModel(CreateInvite(family), time, zone)

    fun makeLovedOnes() = LovedOnesViewModel(GetLovedOnes(lovedOnes), time, zone)
    fun makeAddLovedOne() = AddLovedOneViewModel(FollowLovedOne(lovedOnes))
    fun makeStatus(personId: String) = StatusViewModel(personId, GetLovedOneStatus(lovedOnes), SetMissedAfter(lovedOnes), StopFollowing(lovedOnes), time, zone)
    fun makeTimeline(personId: String) = TimelineViewModel(personId, GetTimeline(lovedOnes), time, zone)

    companion object {
        /** One store for the app process, so data survives configuration changes. */
        val live: AppContainer by lazy {
            AppContainer(MockDataSource(Instant.now()), SystemTimeProvider, ZoneId.systemDefault()) { Locale.getDefault().country }
        }

        /**
         * UI tests: fresh mock data, the fixed clock, UTC times and the UK region, so every run is deterministic.
         * With [offlineFirstTry], each kind of request fails once, then works. With [smallPages], timelines come 5 events at a time.
         */
        fun forTesting(offlineFirstTry: Boolean = false, smallPages: Boolean = false): AppContainer = AppContainer(
            MockDataSource(MockFixtures.FIXED_NOW, offlineFirstTry, timelinePageSize = if (smallPages) 5 else 50),
            FixedTimeProvider(MockFixtures.FIXED_NOW),
            ZoneOffset.UTC,
        ) { "GB" }
    }
}
