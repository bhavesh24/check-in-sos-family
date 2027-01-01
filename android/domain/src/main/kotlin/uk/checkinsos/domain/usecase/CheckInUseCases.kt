package uk.checkinsos.domain.usecase

import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.repository.CheckInRepository

/** Sends the user's check-in and returns what the server decided. */
class SubmitCheckIn(private val checkIns: CheckInRepository) {
    suspend operator fun invoke(answers: CheckInAnswers): CheckInResult = checkIns.submit(answers)
}
