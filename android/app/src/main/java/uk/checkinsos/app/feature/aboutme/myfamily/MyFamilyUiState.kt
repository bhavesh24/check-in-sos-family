package uk.checkinsos.app.feature.aboutme.myfamily

/** One family member. [since] is "Since 1 Jan 2026". */
data class FamilyMemberRow(val id: String, val name: String, val since: String)

/** Who is told if the user may need help. */
data class MyFamilyUiState(
    val family: List<FamilyMemberRow> = emptyList(),
    val isLoaded: Boolean = false,
    /** True while there is nothing to show yet, and after "Try again". Other reloads are quiet. */
    val isLoading: Boolean = false,
    val isRemoving: Boolean = false,
    val errorMessage: String? = null,
    /** "Try again" reloads the list, so it isn't offered when removing someone failed. */
    val canRetry: Boolean = false,
    /** Set while asking "Remove …?". */
    val memberToRemove: FamilyMemberRow? = null,
    /** Goes up with every failure, so the same message twice still scrolls into view. */
    val errorCount: Int = 0,
) {
    val isEmpty: Boolean get() = isLoaded && family.isEmpty()
    val emptyText: String get() = "You haven't added any family yet."
    val removeTitle: String get() = "Remove ${memberToRemove?.name}?"
    val removeMessage: String get() = "They won't see your scores or be told if you need help."
}
