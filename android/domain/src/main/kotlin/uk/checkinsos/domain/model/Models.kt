package uk.checkinsos.domain.model

import java.time.Instant

/** "Are you" — physical wellbeing answer. */
enum class PhysicalWellbeing { FINE, GOOD, ILL, VERY_SICK }

/** "Are you" — mood answer. */
enum class Mood { HAPPY, PLEASANT, ANXIOUS, DEPRESSED }

/** The two answers of a check-in. */
data class CheckInAnswers(val physical: PhysicalWellbeing, val mood: Mood)

/** What the server decided about a check-in. [familyNotified] means at least one family member was alerted. */
data class CheckInResult(val score: Int, val familyNotified: Boolean)

/** Someone who is told if the user may need help, and can see their scores. [id] is the link between them and the user. */
data class FamilyMember(val id: String, val name: String, val since: Instant)

/** A code that lets one family member follow the user. */
data class Invite(val code: String, val expiresAt: Instant)

/** One past check-in score, for the family's "last check-in" line and trend chart. */
data class ScoreRecord(val score: Int, val date: Instant)

/**
 * Someone the user follows. [lastCheckIn] is null if they have never checked in.
 * The user is alerted after [missedAfterHours] without a check-in. Each family member has their own.
 */
data class LovedOne(val id: String, val name: String, val lastCheckIn: ScoreRecord?, val missedAfterHours: Int)

/** What Current status shows. [recentScores] are the last few check-in scores, oldest first, for the trend chart. */
data class LovedOneStatus(val lovedOne: LovedOne, val recentScores: List<ScoreRecord>)
