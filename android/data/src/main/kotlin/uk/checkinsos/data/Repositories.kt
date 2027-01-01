package uk.checkinsos.data

import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.LovedOne
import uk.checkinsos.domain.model.LovedOneStatus
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.repository.CheckInRepository
import uk.checkinsos.domain.repository.LovedOneRepository

class LovedOneRepositoryImpl(private val source: MockDataSource) : LovedOneRepository {
    override suspend fun lovedOnes(): List<LovedOne> = source.lovedOnes()
    override suspend fun status(personId: String): LovedOneStatus = source.status(personId)
    override suspend fun timeline(personId: String): List<TimelineEvent> = source.timeline(personId)
}

class CheckInRepositoryImpl(private val source: MockDataSource) : CheckInRepository {
    override suspend fun submit(answers: CheckInAnswers): CheckInResult = source.submit(answers)
}
