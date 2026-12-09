package com.thescene.app.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.thescene.app.data.Event
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Fmt {
    private val zone: ZoneId get() = ZoneId.systemDefault()
    private val timeFmt = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val weekdayFmt = DateTimeFormatter.ofPattern("EEEE", Locale.US)
    private val shortDayFmt = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US)
    private val longDayFmt = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US)

    fun today(): LocalDate = LocalDate.now(zone)
    fun date(ms: Long): LocalDate = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
    fun time(ms: Long): String = Instant.ofEpochMilli(ms).atZone(zone).format(timeFmt)

    fun dayLabel(day: LocalDate): String {
        val today = today()
        return when {
            day == today -> "Today"
            day == today.plusDays(1) -> "Tomorrow"
            day.isBefore(today.plusDays(7)) && day.isAfter(today) -> day.format(weekdayFmt)
            else -> day.format(shortDayFmt)
        }
    }

    fun longDate(ms: Long): String = date(ms).format(longDayFmt)

    fun timeRange(start: Long, end: Long): String {
        val nextDay = date(end) != date(start)
        return "${time(start)} – ${time(end)}${if (nextDay) " (next day)" else ""}"
    }

    /** "Happening now · until 9:00 PM" or "Tomorrow · 7:00 PM". */
    fun whenShort(event: Event, now: Long = System.currentTimeMillis()): String =
        if (event.isLive(now)) "Happening now · until ${time(event.endAt)}"
        else "${dayLabel(date(event.startAt))} · ${time(event.startAt)}"

    fun ago(ms: Long, now: Long = System.currentTimeMillis()): String {
        val minutes = (now - ms) / 60_000
        return when {
            minutes < 1 -> "just now"
            minutes < 60 -> "${minutes}m ago"
            minutes < 60 * 24 -> "${minutes / 60}h ago"
            else -> "${minutes / (60 * 24)}d ago"
        }
    }
}

fun deepLink(eventId: String) = "thescene://event/$eventId"

fun shareEvent(context: Context, event: Event) {
    val text = buildString {
        appendLine("${event.title} (${event.orgName})")
        appendLine("${Fmt.dayLabel(Fmt.date(event.startAt))}, ${Fmt.timeRange(event.startAt, event.endAt)}")
        appendLine("📍 ${event.location}")
        if (event.freeFood) appendLine("🍕 Free food")
        appendLine()
        append("Wanna go? Open it in The Scene: ${deepLink(event.id)}")
    }
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, event.title)
        .putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(send, "Send to friends"))
}

fun addToCalendar(context: Context, event: Event) {
    val intent = Intent(Intent.ACTION_INSERT)
        .setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.startAt)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endAt)
        .putExtra(CalendarContract.Events.TITLE, event.title)
        .putExtra(CalendarContract.Events.EVENT_LOCATION, event.location)
        .putExtra(CalendarContract.Events.DESCRIPTION, "${event.description}\n\n${deepLink(event.id)}")
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        context.toast("No calendar app found")
    }
}

fun Context.toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

/** Runs repository calls from the UI and turns failures into a toast. */
class ActionRunner(private val scope: CoroutineScope, private val context: Context) {
    fun run(
        success: String? = null,
        onSuccess: () -> Unit = {},
        onFinally: () -> Unit = {},
        block: suspend () -> Unit,
    ) {
        scope.launch {
            try {
                block()
                success?.let { context.toast(it) }
                onSuccess()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                context.toast(e.message ?: "Something went wrong. Try again.")
            } finally {
                onFinally()
            }
        }
    }
}

@Composable
fun rememberActionRunner(): ActionRunner {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    return remember(scope, context) { ActionRunner(scope, context) }
}
