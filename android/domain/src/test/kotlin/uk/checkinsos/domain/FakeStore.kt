package uk.checkinsos.domain

import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.FamilyMember
import uk.checkinsos.domain.model.Invite
import uk.checkinsos.domain.model.LovedOneStatus
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.model.TimelinePage
import uk.checkinsos.domain.repository.CheckInRepository
import uk.checkinsos.domain.repository.FamilyRepository
import uk.checkinsos.domain.repository.LovedOneRepository
import java.time.Instant
import java.util.UUID

val T0: Instant = Instant.parse("2026-01-15T09:00:00Z")

/** In-memory fake for every repository interface (test-only). */
class FakeStore(
    private var statuses: List<LovedOneStatus> = emptyList(),
    private val events: Map<String, List<TimelineEvent>> = emptyMap(),
    private val result: CheckInResult = CheckInResult(76, familyNotified = false),
    private var members: List<FamilyMember> = emptyList(),
    private val pageSize: Int = 50,
) : LovedOneRepository, CheckInRepository, FamilyRepository {
    val submitted = mutableListOf<Pair<UUID, CheckInAnswers>>()
    val followed = mutableListOf<String>()
    val missedAfter = mutableMapOf<String, Int>()

    override suspend fun lovedOnes() = statuses.map { it.lovedOne }
    override suspend fun status(personId: String) =
        statuses.firstOrNull { it.lovedOne.id == personId } ?: throw DomainException.NotFound(personId)
    override suspend fun timeline(personId: String, before: String?): TimelinePage {
        val all = events[personId].orEmpty()
        val end = all.indexOfFirst { it.id == before }.takeIf { it >= 0 } ?: all.size
        val start = maxOf(0, end - pageSize)
        return TimelinePage(all.subList(start, end), before = if (start > 0) all[start].id else null)
    }
    override suspend fun follow(code: String) = "p-4".also { followed += code }
    override suspend fun setMissedAfter(personId: String, hours: Int) {
        missedAfter[personId] = hours
    }
    override suspend fun stopFollowing(personId: String) {
        if (personId == "offline") throw DomainException.Offline()
        if (statuses.none { it.lovedOne.id == personId }) throw DomainException.NotFound(personId)
        statuses = statuses.filterNot { it.lovedOne.id == personId }
    }
    override suspend fun submit(id: UUID, answers: CheckInAnswers) = result.also { submitted += id to answers }

    override suspend fun family() = members
    override suspend fun remove(linkId: String) {
        if (linkId == "offline") throw DomainException.Offline()
        if (members.none { it.id == linkId }) throw DomainException.NotFound(linkId)
        members = members.filterNot { it.id == linkId }
    }
    override suspend fun createInvite() = Invite("7KQ2M-X9D4R", T0)
}
