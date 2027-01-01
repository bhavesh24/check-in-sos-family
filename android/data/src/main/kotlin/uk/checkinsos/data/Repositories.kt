package uk.checkinsos.data

import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.FamilyMember
import uk.checkinsos.domain.model.Invite
import uk.checkinsos.domain.model.LovedOne
import uk.checkinsos.domain.model.LovedOneStatus
import uk.checkinsos.domain.model.TimelinePage
import uk.checkinsos.domain.repository.CheckInRepository
import uk.checkinsos.domain.repository.FamilyRepository
import uk.checkinsos.domain.repository.LovedOneRepository
import java.util.UUID

class LovedOneRepositoryImpl(private val source: MockDataSource) : LovedOneRepository {
    override suspend fun lovedOnes(): List<LovedOne> = source.lovedOnes()
    override suspend fun status(personId: String): LovedOneStatus = source.status(personId)
    override suspend fun timeline(personId: String, before: String?): TimelinePage = source.timeline(personId, before)
    override suspend fun follow(code: String): String = source.follow(code)
    override suspend fun setMissedAfter(personId: String, hours: Int) = source.setMissedAfter(personId, hours)
    override suspend fun stopFollowing(personId: String) = source.stopFollowing(personId)
}

class CheckInRepositoryImpl(private val source: MockDataSource) : CheckInRepository {
    override suspend fun submit(id: UUID, answers: CheckInAnswers): CheckInResult = source.submit(id, answers)
}

class FamilyRepositoryImpl(private val source: MockDataSource) : FamilyRepository {
    override suspend fun family(): List<FamilyMember> = source.family()
    override suspend fun remove(linkId: String) = source.remove(linkId)
    override suspend fun createInvite(): Invite = source.createInvite()
}
