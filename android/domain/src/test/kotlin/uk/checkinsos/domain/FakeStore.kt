package uk.checkinsos.domain

import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.LovedOneStatus
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.repository.CheckInRepository
import uk.checkinsos.domain.repository.LovedOneRepository
import java.time.Instant

val T0: Instant = Instant.parse("2026-01-15T09:00:00Z")

/** In-memory fake for every repository interface (test-only). */
class FakeStore(
    private val statuses: List<LovedOneStatus> = emptyList(),
    private val events: Map<String, List<TimelineEvent>> = emptyMap(),
    private val result: CheckInResult = CheckInResult(76, familyNotified = false),
) : LovedOneRepository, CheckInRepository {
    val submitted = mutableListOf<CheckInAnswers>()

    override suspend fun lovedOnes() = statuses.map { it.lovedOne }
    override suspend fun status(personId: String) =
        statuses.firstOrNull { it.lovedOne.id == personId } ?: throw DomainException.NotFound(personId)
    override suspend fun timeline(personId: String) = events[personId].orEmpty()
    override suspend fun submit(answers: CheckInAnswers) = result.also { submitted += answers }
}
