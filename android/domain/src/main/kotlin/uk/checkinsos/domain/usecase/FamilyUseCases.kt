package uk.checkinsos.domain.usecase

import uk.checkinsos.domain.model.DomainException
import uk.checkinsos.domain.model.FamilyMember
import uk.checkinsos.domain.model.Invite
import uk.checkinsos.domain.repository.FamilyRepository

/** Who is told if the user may need help. */
class GetFamily(private val family: FamilyRepository) {
    suspend operator fun invoke(): List<FamilyMember> = family.family()
}

/** Stops sharing with a family member. Someone who was already removed counts as removed. */
class RemoveFamilyMember(private val family: FamilyRepository) {
    suspend operator fun invoke(linkId: String) {
        try {
            family.remove(linkId)
        } catch (_: DomainException.NotFound) {
        }
    }
}

/** Makes a code that lets one family member follow the user. */
class CreateInvite(private val family: FamilyRepository) {
    suspend operator fun invoke(): Invite = family.createInvite()
}
