package uk.checkinsos.domain.model

import java.time.Instant

/** The two flows, one per Home card. */
enum class Role { OLDER_ADULT, FAMILY }

/** "Are you" — physical wellbeing answer. */
enum class PhysicalWellbeing { FINE, GOOD, ILL, VERY_SICK }

/** "Are you" — mood answer. */
enum class Mood { HAPPY, PLEASANT, ANXIOUS, DEPRESSED }

/** A completed daily check-in. */
data class Assessment(val physical: PhysicalWellbeing, val mood: Mood)

/** Outcome of `SubmitAssessment`. */
data class AssessmentResult(val score: Int, val familyNotified: Boolean)

/** The person who checks in daily. [latestScore] is null if they have never checked in. */
data class OlderAdult(
    val id: String,
    val name: String,
    val latestScore: Int?,
    /** When they last checked in, or null if they never have. */
    val lastCheckIn: Instant? = null,
)

/** One past check-in score, for the family's "last check-in" line and trend chart. */
data class ScoreRecord(val score: Int, val date: Instant)
