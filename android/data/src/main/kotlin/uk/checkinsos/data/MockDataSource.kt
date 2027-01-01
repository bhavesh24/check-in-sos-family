package uk.checkinsos.data

import uk.checkinsos.data.MockFixtures.Person
import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.FamilyMember
import uk.checkinsos.domain.model.Invite
import uk.checkinsos.domain.model.LovedOne
import uk.checkinsos.domain.model.LovedOneStatus
import uk.checkinsos.domain.model.ScoreRecord
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.model.TimelineEventKind
import uk.checkinsos.domain.service.ScoreThreshold
import java.time.Duration
import java.time.Instant
import java.util.UUID

/**
 * Stands in for the server, seeded with [MockFixtures]. The API replaces it behind the same repositories.
 *
 * @param now reference time the seeded check-ins are relative to.
 * @param offlineFirstTry for UI tests: each kind of request fails once, then works.
 */
class MockDataSource(
    private val now: Instant = MockFixtures.FIXED_NOW,
    private val offlineFirstTry: Boolean = false,
) {
    private val tried = mutableSetOf<String>()
    private val statuses = MockFixtures.lovedOnes.map { person ->
        val scores = person.scoreRecords()
        LovedOneStatus(LovedOne(person.id, person.name, scores.lastOrNull()), scores)
    }
    private var members = MockFixtures.family.map { FamilyMember(it.linkId, it.name, now.minus(Duration.ofDays(it.daysAgo))) }
    private val checkIns = mutableMapOf<UUID, CheckInResult>()
    private var invitesMade = 0
    private val events = MockFixtures.lovedOnes.associate { it.id to it.timeline() }

    private fun connect(request: String) {
        if (offlineFirstTry && tried.add(request)) throw DomainException.Offline()
    }

    fun lovedOnes(): List<LovedOne> {
        connect("lovedOnes")
        return statuses.map { it.lovedOne }
    }

    fun status(personId: String): LovedOneStatus {
        connect("status")
        return statuses.firstOrNull { it.lovedOne.id == personId } ?: throw DomainException.NotFound(personId)
    }

    fun timeline(personId: String): List<TimelineEvent> {
        connect("timeline")
        return events[personId] ?: throw DomainException.NotFound(personId)
    }

    fun family(): List<FamilyMember> {
        connect("family")
        return members
    }

    fun remove(linkId: String) {
        connect("remove")
        if (members.none { it.id == linkId }) throw DomainException.NotFound(linkId)
        members = members.filterNot { it.id == linkId }
    }

    /** Lasts a week, like the server's. The codes start again once they run out. */
    fun createInvite(): Invite {
        connect("createInvite")
        val code = MockFixtures.inviteCodes[invitesMade++ % MockFixtures.inviteCodes.size]
        return Invite(code, now.plus(Duration.ofDays(7)))
    }

    /** A low score alerts the family, if there is any. The same [id] gives the first result again. */
    fun submit(id: UUID, answers: CheckInAnswers): CheckInResult {
        connect("submit")
        return checkIns.getOrPut(id) {
            val score = ScoreCalculator.score(answers)
            CheckInResult(score, familyNotified = !ScoreThreshold.isGood(score) && members.isNotEmpty())
        }
    }

    private fun ago(minutes: Long): Instant = now.minus(Duration.ofMinutes(minutes))

    private fun Person.scoreRecords() = scores.mapIndexed { index, score ->
        val daysAgo = scores.size - 1 - index
        ScoreRecord(score, ago(checkInMinutesBefore + daysAgo * 24 * 60))
    }

    private fun Person.timeline(): List<TimelineEvent> {
        val kinds = scoreRecords().flatMap { record ->
            val alert = if (ScoreThreshold.isGood(record.score)) emptyList() else listOf(TimelineEventKind.LowScoreAlert)
            (listOf(TimelineEventKind.Score(record.score)) + alert).map { it to record.date }
        } + missedMinutesBefore.map { TimelineEventKind.MissedCheckInAlert to ago(it) }
        return kinds.mapIndexed { index, (kind, date) -> TimelineEvent("$id-event-${index + 1}", date, kind) }
    }
}
