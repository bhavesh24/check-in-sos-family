package uk.checkinsos.app.feature.shared

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import uk.checkinsos.domain.model.DomainException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Step counts for the multi-step flows (docs/screens.md). */
object FlowSteps {
    const val CHECK_IN = 2
}

/** Copy shared by several screens (docs/screens.md). */
object DisplayText {
    const val GENERIC_ERROR = "Something went wrong. Please try again."
    const val OFFLINE_ERROR = "Can't connect. Check your internet and try again."

    /** What `error.message` says about a failed request. */
    fun error(error: Exception): String = if (error is DomainException.Offline) OFFLINE_ERROR else GENERIC_ERROR

    /** What `redeem.error` says when a code is refused, or null if something else went wrong. */
    fun codeError(error: Exception): String? = when (error) {
        is DomainException.InviteNotFound -> "That code doesn't work. Ask for a new one."
        is DomainException.OwnInvite -> "That's your own code. Give it to a family member."
        is DomainException.TooManyTries -> "Too many tries. Please wait 15 minutes."
        else -> null
    }

    /** "Score 76" / "No score yet" — list row subtitles. */
    fun score(score: Int?): String = if (score == null) "No score yet" else "Score $score"

    /** "Last check-in Today, 08:00" / "No check-in yet". */
    fun lastCheckIn(date: Instant?, now: Instant, zone: ZoneId): String =
        if (date == null) "No check-in yet" else "Last check-in ${checkIn(date, now, zone)}"

    /** "Today, 08:00", "Yesterday, 08:00", otherwise "13 Jan, 08:00". */
    fun checkIn(date: Instant, now: Instant, zone: ZoneId): String {
        val day = date.atZone(zone).toLocalDate()
        val today = now.atZone(zone).toLocalDate()
        val time = DateTimeFormatter.ofPattern("HH:mm", Locale.UK).withZone(zone).format(date)
        return when (day) {
            today -> "Today, $time"
            today.minusDays(1) -> "Yesterday, $time"
            else -> DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.UK).withZone(zone).format(date)
        }
    }

    /** "1 Jan 2026". */
    fun day(date: Instant, zone: ZoneId): String =
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.UK).withZone(zone).format(date)

    /** "Margaret Wilson" → "MW"; a single name gives one letter. */
    fun initials(name: String): String {
        val parts = name.split(' ').filter { it.isNotEmpty() }
        return listOfNotNull(parts.firstOrNull(), parts.drop(1).lastOrNull())
            .map { it.first().uppercaseChar() }
            .joinToString("")
    }
}

/** `VERY_SICK` → `verySick`, matching the shared test IDs (e.g. `checkIn.physical.verySick`). */
val Enum<*>.camelName: String
    get() = name.lowercase().split('_').mapIndexed { i, part ->
        if (i == 0) part else part.replaceFirstChar(Char::uppercase)
    }.joinToString("")

/**
 * Base for every screen ViewModel: immutable UI state as a [StateFlow], plus one-off navigation
 * [events]. ViewModels never hold navigation callbacks (they outlive the NavController).
 */
abstract class FlowViewModel<S, E>(initial: S) : ViewModel() {
    private val mutableState = MutableStateFlow(initial)
    val state: StateFlow<S> = mutableState.asStateFlow()

    private val eventChannel = Channel<E>(Channel.BUFFERED)
    val events: Flow<E> = eventChannel.receiveAsFlow()

    protected val currentState: S get() = mutableState.value
    protected fun setState(change: (S) -> S) = mutableState.update(change)
    protected fun send(event: E) {
        eventChannel.trySend(event)
    }
}

/** Collects a ViewModel's one-off events while the screen is shown. */
@Composable
fun <E> EventEffect(events: Flow<E>, onEvent: (E) -> Unit) {
    val handler by rememberUpdatedState(onEvent)
    LaunchedEffect(events) { events.collect { handler(it) } }
}

/**
 * Calls [load] whenever the screen appears: when it opens, and on coming back to it. Rotating recreates the activity,
 * but the ViewModel and what it shows are still there, so that doesn't load again (and can't clear an error message).
 */
@Composable
fun LoadOnAppear(load: () -> Unit) {
    val activity = LocalActivity.current
    val isRotating = rememberSaveable(saver = Saver(save = { activity?.isChangingConfigurations == true }, restore = { it })) { false }
    LaunchedEffect(Unit) { if (!isRotating) load() }
}
