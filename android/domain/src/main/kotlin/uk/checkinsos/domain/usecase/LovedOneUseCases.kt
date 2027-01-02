package uk.checkinsos.domain.usecase

import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.LovedOne
import uk.checkinsos.domain.model.LovedOneStatus
import uk.checkinsos.domain.model.TimelinePage
import uk.checkinsos.domain.repository.LovedOneRepository

class GetLovedOnes(private val lovedOnes: LovedOneRepository) {
    suspend operator fun invoke(): List<LovedOne> = lovedOnes.lovedOnes()
}

/** Latest check-in and recent scores of one loved one. */
class GetLovedOneStatus(private val lovedOnes: LovedOneRepository) {
    suspend operator fun invoke(personId: String): LovedOneStatus = lovedOnes.status(personId)
}

/** Timeline events, oldest first: the latest ones, or those before an earlier page's `before`. */
class GetTimeline(private val lovedOnes: LovedOneRepository) {
    suspend operator fun invoke(personId: String, before: String? = null): TimelinePage =
        lovedOnes.timeline(personId, before).let { page -> page.copy(events = page.events.sortedBy { it.date }) }
}

/** Starts following whoever made the code. Returns their id. */
class FollowLovedOne(private val lovedOnes: LovedOneRepository) {
    suspend operator fun invoke(code: String): String = lovedOnes.follow(code.trim())
}

/** Chooses how many hours without a check-in this user is alerted after. */
class SetMissedAfter(private val lovedOnes: LovedOneRepository) {
    suspend operator fun invoke(personId: String, hours: Int) = lovedOnes.setMissedAfter(personId, hours)
}

/** Stops following someone. Someone who is no longer linked counts as done. */
class StopFollowing(private val lovedOnes: LovedOneRepository) {
    suspend operator fun invoke(personId: String) {
        try {
            lovedOnes.stopFollowing(personId)
        } catch (_: DomainException.NotFound) {
        }
    }
}
