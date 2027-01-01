package uk.checkinsos.data

import uk.checkinsos.data.MockFixtures.Person
import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.LovedOne
import uk.checkinsos.domain.model.LovedOneStatus
import uk.checkinsos.domain.model.ScoreRecord
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.model.TimelineEventKind
import uk.checkinsos.domain.service.ScoreThreshold
import java.time.Duration
import java.time.Instant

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

    /** The user already has family (see docs/screens.md), so every low score alerts someone. */
    fun submit(answers: CheckInAnswers): CheckInResult {
        connect("submit")
        val score = ScoreCalculator.score(answers)
        return CheckInResult(score, familyNotified = !ScoreThreshold.isGood(score))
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
