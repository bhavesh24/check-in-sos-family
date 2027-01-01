package uk.checkinsos.data

import kotlinx.coroutines.test.runTest
import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.FamilyMember
import uk.checkinsos.domain.model.Invite
import uk.checkinsos.domain.model.LovedOne
import uk.checkinsos.domain.model.Mood
import uk.checkinsos.domain.model.PhysicalWellbeing
import uk.checkinsos.domain.model.ScoreRecord
import uk.checkinsos.domain.model.TimelineEventKind.LowScoreAlert
import uk.checkinsos.domain.model.TimelineEventKind.MissedCheckInAlert
import uk.checkinsos.domain.model.TimelineEventKind.Score
import uk.checkinsos.domain.model.TimelinePage
import java.time.Instant
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** The mock data matches docs/screens.md ("Mock data"). */
class MockDataTest {
    private val now = MockFixtures.FIXED_NOW
    private val lovedOnes = LovedOneRepositoryImpl(MockDataSource())
    private val checkIns = CheckInRepositoryImpl(MockDataSource())

    /** Minutes before "now". */
    private fun ago(minutes: Long): Instant = now.minusSeconds(minutes * 60)

    @Test fun lovedOnesMatchTheSpec() = runTest {
        assertEquals(Instant.parse("2026-01-15T09:00:00Z"), now)
        assertEquals(
            listOf(
                LovedOne("p-1", "Margaret Wilson", ScoreRecord(76, ago(60)), missedAfterHours = 24),
                LovedOne("p-2", "Arthur Patel", ScoreRecord(38, ago(180)), missedAfterHours = 24),
                LovedOne("p-3", "Edith Clarke", null, missedAfterHours = 24),
            ),
            lovedOnes.lovedOnes(),
        )
    }

    @Test fun statusHasOneScoreADayOldestFirst() = runTest {
        val margaret = lovedOnes.status("p-1")
        assertEquals("Margaret Wilson", margaret.lovedOne.name)
        assertEquals(listOf(72, 70, 74, 68, 73, 78, 76), margaret.recentScores.map { it.score })
        assertEquals((6L downTo 0L).map { ago(60 + it * 1440) }, margaret.recentScores.map { it.date })
        assertEquals(listOf(74, 71, 66, 60, 52, 45, 38), lovedOnes.status("p-2").recentScores.map { it.score })
        assertTrue(lovedOnes.status("p-3").recentScores.isEmpty())
    }

    @Test fun everyLowScoreHasAnAlertAtTheSameTime() = runTest {
        assertEquals(
            listOf(Score(72), Score(70), Score(74), Score(68), LowScoreAlert, Score(73), Score(78), Score(76)),
            lovedOnes.timeline("p-1", null).events.map { it.kind },
        )
        val arthur = lovedOnes.timeline("p-2", null).events
        assertEquals(
            listOf(
                Score(74), Score(71), Score(66), LowScoreAlert, Score(60), LowScoreAlert, Score(52), LowScoreAlert,
                Score(45), LowScoreAlert, Score(38), LowScoreAlert,
            ),
            arthur.map { it.kind },
        )
        assertEquals(listOf(ago(180), ago(180)), arthur.takeLast(2).map { it.date })
        assertEquals(arthur.size, arthur.map { it.id }.toSet().size)
    }

    @Test fun edithHasOneMissedCheckIn() = runTest {
        val events = lovedOnes.timeline("p-3", null).events
        assertEquals(listOf(MissedCheckInAlert), events.map { it.kind })
        assertEquals(listOf(ago(360)), events.map { it.date }) // 03:00, 24 hours after the link
    }

    @Test fun peopleTheUserDoesNotFollowAreNotFound() = runTest {
        assertFailsWith<DomainException.NotFound> { lovedOnes.status("x") }
        assertFailsWith<DomainException.NotFound> { lovedOnes.timeline("x", null) }
        assertFailsWith<DomainException.NotFound> { lovedOnes.setMissedAfter("x", 6) }
        assertFailsWith<DomainException.NotFound> { lovedOnes.stopFollowing("x") }
    }

    @Test fun aCodeFromJoanAddsHer() = runTest {
        assertEquals("p-4", lovedOnes.follow("abcde i2345")) // however it is typed
        assertEquals(LovedOne("p-4", "Joan Price", null, missedAfterHours = 24), lovedOnes.lovedOnes().last())
        assertTrue(lovedOnes.status("p-4").recentScores.isEmpty())
        assertEquals(TimelinePage(emptyList(), before = null), lovedOnes.timeline("p-4", null))
        assertFailsWith<DomainException.InviteNotFound> { lovedOnes.follow("ABCDE-12345") } // works once
        assertEquals(4, lovedOnes.lovedOnes().size)
    }

    @Test fun otherCodesAreRefused() = runTest {
        assertFailsWith<DomainException.OwnInvite> { lovedOnes.follow("7KQ2M-X9D4R") }
        assertFailsWith<DomainException.OwnInvite> { lovedOnes.follow("3fht8w6pzn") }
        assertFailsWith<DomainException.InviteNotFound> { lovedOnes.follow("ABCDE-12346") }
    }

    @Test fun missedCheckInHoursAreKeptForThatPerson() = runTest {
        lovedOnes.setMissedAfter("p-2", 48)
        assertEquals(48, lovedOnes.status("p-2").lovedOne.missedAfterHours)
        assertEquals(listOf(24, 48, 24), lovedOnes.lovedOnes().map { it.missedAfterHours })
    }

    @Test fun stoppingRemovesThePerson() = runTest {
        lovedOnes.stopFollowing("p-1")
        assertEquals(listOf("p-2", "p-3"), lovedOnes.lovedOnes().map { it.id })
        assertFailsWith<DomainException.NotFound> { lovedOnes.timeline("p-1", null) }
    }

    @Test fun smallPagesGoBackToTheFirstEvent() = runTest {
        val paged = LovedOneRepositoryImpl(MockDataSource(timelinePageSize = 5))
        val pages = mutableListOf(paged.timeline("p-2", null))
        while (pages.last().before != null && pages.size < 9) pages += paged.timeline("p-2", pages.last().before)
        assertEquals(listOf(5, 5, 2), pages.map { it.events.size })
        assertEquals(lovedOnes.timeline("p-2", null).events, pages.reversed().flatMap { it.events })
    }

    @Test fun onlyALowCheckInTellsTheFamily() = runTest {
        suspend fun submit(physical: PhysicalWellbeing, mood: Mood) = checkIns.submit(UUID.randomUUID(), CheckInAnswers(physical, mood))
        assertEquals(CheckInResult(76, familyNotified = false), submit(PhysicalWellbeing.GOOD, Mood.PLEASANT))
        assertEquals(CheckInResult(70, familyNotified = false), submit(PhysicalWellbeing.ILL, Mood.HAPPY))
        assertEquals(CheckInResult(38, familyNotified = true), submit(PhysicalWellbeing.ILL, Mood.ANXIOUS))
    }

    @Test fun nobodyIsToldWithoutFamily() = runTest {
        val source = MockDataSource()
        FamilyRepositoryImpl(source).remove("l-1")
        assertEquals(
            CheckInResult(38, familyNotified = false),
            CheckInRepositoryImpl(source).submit(UUID.randomUUID(), CheckInAnswers(PhysicalWellbeing.ILL, Mood.ANXIOUS)),
        )
    }

    @Test fun sendingTheSameCheckInAgainGivesTheFirstResult() = runTest {
        val id = UUID.randomUUID()
        val best = CheckInAnswers(PhysicalWellbeing.FINE, Mood.HAPPY)
        val first = checkIns.submit(id, CheckInAnswers(PhysicalWellbeing.ILL, Mood.ANXIOUS))
        assertEquals(first, checkIns.submit(id, best))
        assertEquals(100, checkIns.submit(UUID.randomUUID(), best).score)
    }

    @Test fun familyMatchesTheSpecAndCanBeRemoved() = runTest {
        val family = FamilyRepositoryImpl(MockDataSource())
        assertEquals(listOf(FamilyMember("l-1", "Priya Shah", ago(14 * 1440))), family.family()) // 1 Jan 2026
        assertFailsWith<DomainException.NotFound> { family.remove("x") }
        family.remove("l-1")
        assertTrue(family.family().isEmpty())
    }

    @Test fun invitesLastAWeekAndAnotherOneIsDifferent() = runTest {
        val family = FamilyRepositoryImpl(MockDataSource())
        val expiry = ago(-7 * 1440) // 22 Jan, 09:00
        assertEquals(Invite("7KQ2M-X9D4R", expiry), family.createInvite())
        assertEquals(Invite("3FHT8-W6PZN", expiry), family.createInvite())
    }
}

class OfflineFirstTryTest {
    @Test fun eachKindOfRequestFailsOnceThenWorks() = runTest {
        val source = MockDataSource(offlineFirstTry = true)
        val lovedOnes = LovedOneRepositoryImpl(source)
        val checkIns = CheckInRepositoryImpl(source)
        val family = FamilyRepositoryImpl(source)
        val answers = CheckInAnswers(PhysicalWellbeing.GOOD, Mood.PLEASANT)
        assertFailsWith<DomainException.Offline> { lovedOnes.lovedOnes() }
        assertFailsWith<DomainException.Offline> { lovedOnes.status("p-1") }
        assertFailsWith<DomainException.Offline> { lovedOnes.timeline("p-1", null) }
        assertFailsWith<DomainException.Offline> { lovedOnes.timeline("p-1", "x") }
        assertFailsWith<DomainException.Offline> { lovedOnes.follow("ABCDE-12345") }
        assertFailsWith<DomainException.Offline> { lovedOnes.setMissedAfter("p-1", 6) }
        assertFailsWith<DomainException.Offline> { lovedOnes.stopFollowing("p-1") }
        assertFailsWith<DomainException.Offline> { checkIns.submit(UUID.randomUUID(), answers) }
        assertFailsWith<DomainException.Offline> { family.family() }
        assertFailsWith<DomainException.Offline> { family.remove("l-1") }
        assertFailsWith<DomainException.Offline> { family.createInvite() }

        assertEquals(3, lovedOnes.lovedOnes().size)
        assertEquals(7, lovedOnes.status("p-1").recentScores.size)
        assertEquals(8, lovedOnes.timeline("p-1", null).events.size)
        assertEquals("p-4", lovedOnes.follow("ABCDE-12345"))
        lovedOnes.setMissedAfter("p-1", 6)
        lovedOnes.stopFollowing("p-1")
        assertEquals(76, checkIns.submit(UUID.randomUUID(), answers).score)
        assertEquals(1, family.family().size)
        assertEquals("7KQ2M-X9D4R", family.createInvite().code)
        family.remove("l-1")
    }
}
