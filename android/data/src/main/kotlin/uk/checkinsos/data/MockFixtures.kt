package uk.checkinsos.data

import java.time.Instant

/** Seed values shared with iOS and docs/screens.md ("Mock data" + "Fixed values for tests"). */
object MockFixtures {
    /** Fixed clock for tests and the test AppContainer: 2026-01-15T09:00:00Z. */
    val FIXED_NOW: Instant = Instant.parse("2026-01-15T09:00:00Z")

    internal data class Person(
        val id: String,
        val name: String,
        /** One check-in a day, oldest first, the last one today. */
        val scores: List<Int>,
        /** How long before "now" today's check-in was. */
        val checkInMinutesBefore: Long,
        /** When each missed check-in alert was sent. */
        val missedMinutesBefore: List<Long> = emptyList(),
    )

    internal data class Family(val linkId: String, val name: String, val daysAgo: Long)

    /** The family who are told about the user. */
    internal val family = listOf(Family("l-1", "Priya Shah", daysAgo = 14))

    /** New invite codes, in the order they are given out. */
    internal val inviteCodes = listOf("7KQ2M-X9D4R", "3FHT8-W6PZN")

    internal data class Invited(val id: String, val name: String, val code: String)

    /** Someone who can be added with this code. */
    internal val joan = Invited("p-4", "Joan Price", "ABCDE-12345")

    /** The people the user follows, in the order shown. */
    internal val lovedOnes = listOf(
        Person("p-1", "Margaret Wilson", listOf(72, 70, 74, 68, 73, 78, 76), checkInMinutesBefore = 60),
        Person("p-2", "Arthur Patel", listOf(74, 71, 66, 60, 52, 45, 38), checkInMinutesBefore = 180),
        Person("p-3", "Edith Clarke", emptyList(), checkInMinutesBefore = 0, missedMinutesBefore = listOf(360)),
    )
}
