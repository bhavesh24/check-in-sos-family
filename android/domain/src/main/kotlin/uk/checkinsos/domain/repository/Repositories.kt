package uk.checkinsos.domain.repository

import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.model.FamilyMember
import uk.checkinsos.domain.model.Invite
import uk.checkinsos.domain.model.LovedOne
import uk.checkinsos.domain.model.LovedOneStatus
import uk.checkinsos.domain.model.TimelinePage
import java.util.UUID

/** The people the user follows. */
interface LovedOneRepository {
    /** In the order to show them. */
    suspend fun lovedOnes(): List<LovedOne>
    suspend fun status(personId: String): LovedOneStatus

    /** Check-ins, and the alerts the user got about them: the latest ones, or those before [before]. */
    suspend fun timeline(personId: String, before: String?): TimelinePage

    /** Uses a family invite code. Returns the id of the person who made it. */
    suspend fun follow(code: String): String

    /** Only changes when this user is alerted. */
    suspend fun setMissedAfter(personId: String, hours: Int)
    suspend fun stopFollowing(personId: String)
}

/** The user's own check-ins. */
interface CheckInRepository {
    /**
     * Sends a check-in. The server scores it and alerts the family.
     * Sending the same [id] again returns the first result, so a retry never checks in or alerts twice.
     */
    suspend fun submit(id: UUID, answers: CheckInAnswers): CheckInResult
}

/** The family members who are told about the user. */
interface FamilyRepository {
    /** Longest-standing first. */
    suspend fun family(): List<FamilyMember>
    suspend fun remove(linkId: String)

    /** Makes a new single-use code. Earlier codes still work. */
    suspend fun createInvite(): Invite
}
