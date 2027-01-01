package uk.checkinsos.domain.model

sealed class DomainException(message: String) : Exception(message) {
    data class NotFound(val id: String) : DomainException("Not found: $id")

    /** No connection, or no answer in time. */
    class Offline : DomainException("offline")

    /** The code is unknown, used or expired. */
    class InviteNotFound : DomainException("invite not found")

    /** The user tried their own code. */
    class OwnInvite : DomainException("own invite")
    class TooManyTries : DomainException("too many tries")
}
