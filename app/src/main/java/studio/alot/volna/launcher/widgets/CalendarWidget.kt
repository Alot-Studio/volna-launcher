package studio.alot.volna.launcher.widgets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.VolnaCalendarAgendaBridge
import studio.alot.volna.launcher.core.WidgetConfig
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Today's date on a Specular-Glass card, enriched with the next upcoming event when READ_CALENDAR is granted. */
object CalendarWidget : LauncherWidget {
    override val type = "calendar"

    @Composable
    override fun Content(config: WidgetConfig) {
        val context = LocalContext.current
        val today = produceState(LocalDate.now()) {
            while (true) {
                value = LocalDate.now()
                delay(60_000 - System.currentTimeMillis() % 60_000)
            }
        }.value
        val granted by VolnaCalendarAgendaBridge.permissionGranted.collectAsState()
        val events by VolnaCalendarAgendaBridge.upcomingEvents.collectAsState()
        val nextEvent = if (granted) events.firstOrNull() else null
        val locale = Locale.getDefault()

        WidgetCard {
            Column(
                Modifier
                    .fillMaxSize()
                    .clickable {
                        if (nextEvent != null) {
                            VolnaCalendarAgendaBridge.openCalendarEvent(context, nextEvent)
                        } else {
                            VolnaCalendarAgendaBridge.openCalendarAtTime(context)
                        }
                    }
                    .padding(16.dp),
            ) {
                Text(
                    today.dayOfWeek.getDisplayName(TextStyle.FULL, locale).uppercase(locale),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(today.dayOfMonth.toString(), color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Light)
                Spacer(Modifier.weight(1f))
                if (nextEvent != null) {
                    val timeBadge = VolnaCalendarAgendaBridge.formatCompactEventTime(
                        event = nextEvent,
                        nowMs = System.currentTimeMillis(),
                        tomorrowShortWord = stringResource(R.string.cal_tomorrow_short),
                        allDayWord = stringResource(R.string.cal_all_day),
                    )
                    Text(
                        text = "$timeBadge · ${nextEvent.title}",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        today.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale)),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
