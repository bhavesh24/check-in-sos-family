package uk.checkinsos.domain.model

sealed class DomainException(message: String) : Exception(message) {
    data class NotFound(val id: String) : DomainException("Not found: $id")
}
