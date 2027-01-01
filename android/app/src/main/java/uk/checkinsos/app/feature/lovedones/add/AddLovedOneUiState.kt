package uk.checkinsos.app.feature.lovedones.add

/** The code is kept after an error. */
data class AddLovedOneUiState(
    val code: String = "",
    val isSending: Boolean = false,
    /** What is wrong with the code. */
    val codeError: String? = null,
    val errorMessage: String? = null,
) {
    val canSubmit: Boolean get() = !isSending && code.isNotBlank()
}
