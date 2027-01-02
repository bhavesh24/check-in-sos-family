package uk.checkinsos.app.feature.aboutme.invite

/** A code for one family member. */
data class InviteUiState(
    val code: String? = null,
    /** "Works once, until 22 Jan, 09:00". */
    val expiresText: String = "",
    val isMaking: Boolean = false,
    val errorMessage: String? = null,
    /** Goes up with every failure, so the same message twice still scrolls into view. */
    val errorCount: Int = 0,
) {
    /** Only while there is no code to show yet. */
    val isLoading: Boolean get() = isMaking && code == null

    /** "Share code" and "Make another code". */
    val canUseButtons: Boolean get() = code != null && !isMaking

    /** "Try again" is for the first code. After that, "Make another code" does the same. */
    val canRetry: Boolean get() = errorMessage != null && code == null
    val shareText: String get() = "Follow me on Check-in Family with this code: ${code.orEmpty()}"
}
