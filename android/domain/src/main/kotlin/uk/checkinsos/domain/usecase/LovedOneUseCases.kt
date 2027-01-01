package uk.checkinsos.domain.usecase

import uk.checkinsos.domain.model.LovedOne
import uk.checkinsos.domain.model.LovedOneStatus
import uk.checkinsos.domain.model.TimelineEvent
import uk.checkinsos.domain.repository.LovedOneRepository

class GetLovedOnes(private val lovedOnes: LovedOneRepository) {
    suspend operator fun invoke(): List<LovedOne> = lovedOnes.lovedOnes()
}

/** Latest check-in and recent scores of one loved one. */
class GetLovedOneStatus(private val lovedOnes: LovedOneRepository) {
    suspend operator fun invoke(personId: String): LovedOneStatus = lovedOnes.status(personId)
}

/** Timeline events, oldest first. */
class GetTimeline(private val lovedOnes: LovedOneRepository) {
    suspend operator fun invoke(personId: String): List<TimelineEvent> =
        lovedOnes.timeline(personId).sortedBy { it.date }
}
