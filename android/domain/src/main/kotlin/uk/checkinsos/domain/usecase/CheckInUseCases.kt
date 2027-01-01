package uk.checkinsos.domain.usecase

import uk.checkinsos.domain.model.CheckInAnswers
import uk.checkinsos.domain.model.CheckInResult
import uk.checkinsos.domain.repository.CheckInRepository
import java.util.UUID

/** Sends the user's check-in and returns what the server decided. Use the same `id` when trying again. */
class SubmitCheckIn(private val checkIns: CheckInRepository) {
    suspend operator fun invoke(id: UUID, answers: CheckInAnswers): CheckInResult = checkIns.submit(id, answers)
}
