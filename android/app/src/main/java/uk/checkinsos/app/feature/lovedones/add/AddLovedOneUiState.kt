package uk.checkinsos.app.feature.lovedones.add

/** The code is kept after an error. */
data class AddLovedOneUiState(
    val code: String = "",
    val isSending: Boolean = false,
    /** What is wrong with the code. */
    val codeError: String? = null,
    val errorMessage: String? = null,
    /** Goes up with every failure, so the same message twice still scrolls into view. */
    val errorCount: Int = 0,
) {
    val canSubmit: Boolean get() = !isSending && code.isNotBlank()
}
