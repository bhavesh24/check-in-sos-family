package uk.checkinsos.domain

import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.FamilyMember
import uk.checkinsos.domain.model.Invite
import uk.checkinsos.domain.model.LovedOneStatus
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.repository.CheckInRepository
import uk.checkinsos.domain.repository.FamilyRepository
import uk.checkinsos.domain.repository.LovedOneRepository
import java.time.Instant
import java.util.UUID

val T0: Instant = Instant.parse("2026-01-15T09:00:00Z")

/** In-memory fake for every repository interface (test-only). */
class FakeStore(
    private val statuses: List<LovedOneStatus> = emptyList(),
    private val events: Map<String, List<TimelineEvent>> = emptyMap(),
    private val result: CheckInResult = CheckInResult(76, familyNotified = false),
    private var members: List<FamilyMember> = emptyList(),
) : LovedOneRepository, CheckInRepository, FamilyRepository {
    val submitted = mutableListOf<Pair<UUID, CheckInAnswers>>()

    override suspend fun lovedOnes() = statuses.map { it.lovedOne }
    override suspend fun status(personId: String) =
        statuses.firstOrNull { it.lovedOne.id == personId } ?: throw DomainException.NotFound(personId)
    override suspend fun timeline(personId: String) = events[personId].orEmpty()
    override suspend fun submit(id: UUID, answers: CheckInAnswers) = result.also { submitted += id to answers }

    override suspend fun family() = members
    override suspend fun remove(linkId: String) {
        if (linkId == "offline") throw DomainException.Offline()
        if (members.none { it.id == linkId }) throw DomainException.NotFound(linkId)
        members = members.filterNot { it.id == linkId }
    }
    override suspend fun createInvite() = Invite("7KQ2M-X9D4R", T0)
}
