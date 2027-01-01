package uk.checkinsos.domain.service

/** Which scores are good. The server works out the scores; the apps only use this to choose colours and copy. */
object ScoreThreshold {
    /** Scores at or above this are good. Lower ones alert the family. */
    const val GOOD = 70

    fun isGood(score: Int): Boolean = score >= GOOD
}
