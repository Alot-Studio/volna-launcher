package studio.alot.volna.launcher.core

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
data class MeetingJoinLink(
    val url: String,
    val providerId: String,
    val label: String,
)

@Immutable
data class VolnaCalendarEvent(
    val instanceId: Long,
    val eventId: Long,
    val title: String,
    val beginMs: Long,
    val endMs: Long,
    val allDay: Boolean,
    val location: String?,
    val calendarColorArgb: Int,
    val meetingLink: MeetingJoinLink?,
)

/**
 * Privacy-first, read-only local Android Calendar bridge (`CalendarContract.Instances`).
 *
 * - Runs ONLY when the user explicitly grants optional `READ_CALENDAR` (in Onboarding or Settings).
 * - Never writes to any calendar and never transmits calendar data over the network.
 * - Extracts 1-tap join links for webinars & video meetings (Yandex Telemost, Kontur.Talk,
 *   MTS Link / Webinar.ru, SaluteJazz, VK Calls, Bizon365, GetCourse, Pruffme, Zoom,
 *   Google Meet, Microsoft Teams, Webex, Jitsi, YouTube Live, Telegram Streams, and generic webinar links).
 */
object VolnaCalendarAgendaBridge {

    private const val LOOKBACK_LIVE_BUFFER_MS = 15 * 60_000L
    private const val LOOKAHEAD_WINDOW_MS = 7 * 24 * 3_600_000L
    private const val MAX_UPCOMING_EVENTS = 6
    private const val DEFAULT_CALENDAR_COLOR = 0xFF38BDF8.toInt()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _permissionGranted = MutableStateFlow(false)
    val permissionGranted: StateFlow<Boolean> = _permissionGranted.asStateFlow()

    private val _upcomingEvents = MutableStateFlow<List<VolnaCalendarEvent>>(emptyList())
    val upcomingEvents: StateFlow<List<VolnaCalendarEvent>> = _upcomingEvents.asStateFlow()

    @Volatile
    private var observerRegistered = false
    private var calendarObserver: ContentObserver? = null

    private val URL_REGEX = Regex("https?://[^\\s<>\"'()\\[\\]]+", RegexOption.IGNORE_CASE)
    private val HTML_TAG_REGEX = Regex("<[^>]+>")

    private val WEBINAR_CUE_WORDS = listOf(
        "вебинар", "эфир", "трансляц", "созвон", "встреч", "подключ", "ссылк", "вход", "лекци", "семинар",
        "webinar", "join", "meeting", "meetup", "stream", "live", "conference", "call", "workshop",
    )

    private val IGNORED_URL_DOMAINS = listOf(
        "maps.yandex.", "yandex.ru/maps", "yandex.com/maps", "2gis.", "maps.google.", "google.com/maps",
        "goo.gl/maps", "maps.app.goo.gl", "openstreetmap.org",
        "support.google.com", "aka.ms/jointeamsmeeting", "zoom.us/test",
    )

    fun hasCalendarPermission(context: Context): Boolean = runCatching {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun refresh(context: Context) {
        val appCtx = context.applicationContext
        val granted = hasCalendarPermission(appCtx)
        _permissionGranted.value = granted
        if (!granted) {
            unregisterObserverIfNeeded(appCtx)
            if (_upcomingEvents.value.isNotEmpty()) {
                _upcomingEvents.value = emptyList()
            }
            return
        }
        ensureObserverRegistered(appCtx)
        scope.launch {
            val loaded = queryUpcomingEvents(appCtx, System.currentTimeMillis())
            _upcomingEvents.value = loaded
        }
    }

    private fun ensureObserverRegistered(appCtx: Context) {
        if (observerRegistered) return
        synchronized(this) {
            if (observerRegistered) return
            val obs = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    refresh(appCtx)
                }
            }
            val ok = runCatching {
                appCtx.contentResolver.registerContentObserver(
                    CalendarContract.CONTENT_URI,
                    true,
                    obs,
                )
                true
            }.getOrDefault(false)
            if (ok) {
                calendarObserver = obs
                observerRegistered = true
            }
        }
    }

    private fun unregisterObserverIfNeeded(appCtx: Context) {
        if (!observerRegistered) return
        synchronized(this) {
            val obs = calendarObserver
            if (obs != null) {
                runCatching { appCtx.contentResolver.unregisterContentObserver(obs) }
            }
            calendarObserver = null
            observerRegistered = false
        }
    }

    private fun queryUpcomingEvents(context: Context, nowMs: Long): List<VolnaCalendarEvent> = runCatching {
        val projection = arrayOf(
            CalendarContract.Instances._ID,
            CalendarContract.Instances.EVENT_ID,
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END,
            CalendarContract.Instances.ALL_DAY,
            CalendarContract.Instances.EVENT_LOCATION,
            CalendarContract.Instances.DESCRIPTION,
            CalendarContract.Instances.DISPLAY_COLOR,
            CalendarContract.Instances.VISIBLE,
            CalendarContract.Instances.STATUS,
            CalendarContract.Instances.SELF_ATTENDEE_STATUS,
            CalendarContract.Instances.CUSTOM_APP_URI,
        )
        val startWindow = nowMs - LOOKBACK_LIVE_BUFFER_MS
        val endWindow = nowMs + LOOKAHEAD_WINDOW_MS
        val results = ArrayList<VolnaCalendarEvent>(12)
        val seenKeys = HashSet<String>()
        val localToday = Instant.ofEpochMilli(nowMs).atZone(ZoneId.systemDefault()).toLocalDate()

        CalendarContract.Instances.query(
            context.contentResolver,
            projection,
            startWindow,
            endWindow,
        )?.use { cursor ->
            while (cursor.moveToNext()) {
                val visible = if (!cursor.isNull(9)) cursor.getInt(9) else 1
                if (visible == 0) continue
                val status = if (!cursor.isNull(10)) cursor.getInt(10) else CalendarContract.Events.STATUS_CONFIRMED
                if (status == CalendarContract.Events.STATUS_CANCELED) continue
                val attendeeStatus = if (!cursor.isNull(11)) cursor.getInt(11) else CalendarContract.Attendees.ATTENDEE_STATUS_NONE
                if (attendeeStatus == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED) continue

                val instanceId = cursor.getLong(0)
                val eventId = cursor.getLong(1)
                val rawTitle = cursor.getString(2)?.trim().orEmpty()
                if (rawTitle.isEmpty()) continue
                val rawBegin = cursor.getLong(3)
                val rawEnd = cursor.getLong(4).coerceAtLeast(rawBegin)
                val allDay = (!cursor.isNull(5) && cursor.getInt(5) != 0)

                val effectiveBeginMs: Long
                val effectiveEndMs: Long
                if (allDay) {
                    // CalendarContract stores ALL_DAY boundaries at UTC midnight.
                    val startDateUtc = Instant.ofEpochMilli(rawBegin).atZone(ZoneOffset.UTC).toLocalDate()
                    val endDateUtcExclusive = Instant.ofEpochMilli(rawEnd).atZone(ZoneOffset.UTC).toLocalDate()
                        .let { if (it.isAfter(startDateUtc)) it else startDateUtc.plusDays(1) }
                    if (!endDateUtcExclusive.isAfter(localToday)) continue
                    val sysZone = ZoneId.systemDefault()
                    effectiveBeginMs = startDateUtc.atStartOfDay(sysZone).toInstant().toEpochMilli()
                    effectiveEndMs = endDateUtcExclusive.atStartOfDay(sysZone).toInstant().toEpochMilli()
                } else {
                    if (rawEnd <= nowMs) continue
                    effectiveBeginMs = rawBegin
                    effectiveEndMs = rawEnd
                }

                val dedupKey = "${eventId}_${effectiveBeginMs}"
                if (!seenKeys.add(dedupKey)) continue

                val rawLocation = cursor.getString(6)?.trim()?.takeIf { it.isNotEmpty() }
                val rawDesc = cursor.getString(7)?.trim()?.takeIf { it.isNotEmpty() }
                val colorArgb = if (!cursor.isNull(8) && cursor.getInt(8) != 0) {
                    (0xFF000000.toInt() or (cursor.getInt(8) and 0x00FFFFFF))
                } else {
                    DEFAULT_CALENDAR_COLOR
                }
                val customUri = cursor.getString(12)?.trim()?.takeIf { it.isNotEmpty() }

                val joinLink = extractMeetingJoinLink(
                    location = rawLocation,
                    description = rawDesc,
                    customAppUri = customUri,
                    title = rawTitle,
                )
                val cleanLoc = cleanPhysicalLocation(rawLocation, joinLink)

                results += VolnaCalendarEvent(
                    instanceId = instanceId,
                    eventId = eventId,
                    title = rawTitle,
                    beginMs = effectiveBeginMs,
                    endMs = effectiveEndMs,
                    allDay = allDay,
                    location = cleanLoc,
                    calendarColorArgb = colorArgb,
                    meetingLink = joinLink,
                )
            }
        }

        results.sortedWith(
            compareBy<VolnaCalendarEvent> { ev ->
                // 0 = timed event currently live, 1 = upcoming timed / future all-day ordered by start
                if (!ev.allDay && isEventLiveNow(ev, nowMs)) 0 else 1
            }.thenBy { ev ->
                ev.beginMs
            }.thenBy { ev ->
                // On the same day, put timed meetings ahead of all-day banners
                if (ev.allDay) 1 else 0
            },
        ).take(MAX_UPCOMING_EVENTS)
    }.getOrDefault(emptyList())

    fun isEventLiveNow(event: VolnaCalendarEvent, nowMs: Long): Boolean =
        !event.allDay && nowMs >= event.beginMs && nowMs < event.endMs

    fun minutesUntilStart(event: VolnaCalendarEvent, nowMs: Long): Long =
        ((event.beginMs - nowMs) / 60_000L)

    /**
     * Pure, JVM-unit-testable parser extracting 1-tap webinar and video-call join links
     * from event location, HTML/plain description, and custom conference URI.
     */
    fun extractMeetingJoinLink(
        location: String?,
        description: String?,
        customAppUri: String? = null,
        title: String? = null,
    ): MeetingJoinLink? {
        val normalizedLoc = decodeHtmlEntitiesAndStripTags(location)
        val normalizedDesc = decodeHtmlEntitiesAndStripTags(description)
        val normalizedCustom = decodeHtmlEntitiesAndStripTags(customAppUri)

        val locUrls = extractCleanUrls(location) + extractCleanUrls(normalizedLoc)
        val customUrls = extractCleanUrls(customAppUri) + extractCleanUrls(normalizedCustom)
        val descUrls = extractCleanUrls(description) + extractCleanUrls(normalizedDesc)

        val orderedCandidates = LinkedHashSet<String>()
        locUrls.forEach { orderedCandidates.add(it) }
        customUrls.forEach { orderedCandidates.add(it) }
        descUrls.forEach { orderedCandidates.add(it) }

        if (orderedCandidates.isEmpty()) return null

        // Pass 1: Known dedicated video-call & webinar platforms (highest precision)
        for (url in orderedCandidates) {
            classifyKnownMeetingProvider(url)?.let { return it }
        }

        // Pass 2: Generic HTTPS webinar / stream link in Location, or in Description when context indicates a meeting/webinar
        val combinedContext = listOfNotNull(title, normalizedLoc, normalizedDesc)
            .joinToString(" ")
            .lowercase(Locale.ROOT)
        val hasWebinarContext = WEBINAR_CUE_WORDS.any { cue -> combinedContext.contains(cue) }

        for (url in orderedCandidates) {
            val lowerUrl = url.lowercase(Locale.ROOT)
            if (IGNORED_URL_DOMAINS.any { lowerUrl.contains(it) }) continue
            if (lowerUrl.contains("unsubscribe") || lowerUrl.contains("optout") || lowerUrl.contains("mailto:")) continue
            val isFromLocation = locUrls.contains(url)
            if (isFromLocation || hasWebinarContext) {
                val label = if (lowerUrl.contains("youtube.com") || lowerUrl.contains("youtu.be") || lowerUrl.contains("vkvideo.ru") || lowerUrl.contains("rutube.ru")) {
                    "Трансляция"
                } else {
                    "Вебинар"
                }
                return MeetingJoinLink(url = url, providerId = "webinar", label = label)
            }
        }
        return null
    }

    private fun classifyKnownMeetingProvider(url: String): MeetingJoinLink? {
        val lower = url.lowercase(Locale.ROOT)
        if (IGNORED_URL_DOMAINS.any { lower.contains(it) }) return null
        return when {
            lower.contains("telemost.yandex.") ->
                MeetingJoinLink(url, "telemost", "Телемост")
            lower.contains("ktalk.ru") ->
                MeetingJoinLink(url, "ktalk", "Контур.Толк")
            lower.contains("mts-link.ru") || lower.contains("webinar.ru") ->
                MeetingJoinLink(url, "mts_link", "МТС Линк")
            lower.contains("salutejazz.ru") || lower.contains("jazz.sber.ru") ->
                MeetingJoinLink(url, "salutejazz", "СалютДжаз")
            lower.contains("bizon365.ru") ->
                MeetingJoinLink(url, "bizon365", "Вебинар")
            lower.contains("pruffme.com") ->
                MeetingJoinLink(url, "pruffme", "Вебинар")
            lower.contains("getcourse.ru") && (lower.contains("webinar") || lower.contains("pl/teach") || lower.contains("stream") || lower.contains("room")) ->
                MeetingJoinLink(url, "getcourse", "Вебинар")
            lower.contains("calls.vk.com") || lower.contains("vk.com/call") ->
                MeetingJoinLink(url, "vk_calls", "ВК Звонки")
            lower.contains("meet.google.com/") ->
                MeetingJoinLink(url, "gmeet", "Google Meet")
            (lower.contains("zoom.us/") || lower.contains("zoom.com/")) && (lower.contains("/j/") || lower.contains("/w/") || lower.contains("/my/") || lower.contains("wc/join")) ->
                MeetingJoinLink(url, "zoom", "Zoom")
            lower.contains("teams.microsoft.com/l/meetup-join") || lower.contains("teams.live.com/meet") ->
                MeetingJoinLink(url, "teams", "Teams")
            lower.contains(".webex.com/") ->
                MeetingJoinLink(url, "webex", "Webex")
            lower.contains("meet.jit.si/") || lower.contains("jitsi.") ->
                MeetingJoinLink(url, "jitsi", "Jitsi")
            lower.contains("t.me/") && (lower.contains("livestream") || lower.contains("videochat") || lower.contains("voicechat")) ->
                MeetingJoinLink(url, "telegram", "Эфир")
            else -> null
        }
    }

    private fun decodeHtmlEntitiesAndStripTags(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw
            .replace("&amp;", "&", ignoreCase = true)
            .replace("&quot;", "\"", ignoreCase = true)
            .replace("&#39;", "'", ignoreCase = true)
            .replace("&lt;", "<", ignoreCase = true)
            .replace("&gt;", ">", ignoreCase = true)
            .replace(HTML_TAG_REGEX, " ")
    }

    private fun extractCleanUrls(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        val unescaped = raw.replace("&amp;", "&", ignoreCase = true)
        return URL_REGEX.findAll(unescaped)
            .map { m ->
                m.value.trimEnd('.', ',', ';', ':', ')', ']', '>', '\"', '\'')
            }
            .filter { it.length > 10 }
            .distinct()
            .toList()
    }

    fun cleanPhysicalLocation(rawLocation: String?, meetingLink: MeetingJoinLink?): String? {
        if (rawLocation.isNullOrBlank()) return null
        var cleaned = decodeHtmlEntitiesAndStripTags(rawLocation)
        cleaned = URL_REGEX.replace(cleaned, "").trim()
        cleaned = cleaned.trim(',', ';', '-', '·', '—', ' ').trim()
        if (cleaned.length < 2) return null
        if (meetingLink != null && cleaned.equals(meetingLink.label, ignoreCase = true)) return null
        return cleaned
    }

    fun formatEventScheduleLine(
        event: VolnaCalendarEvent,
        nowMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault(),
        todayWord: String,
        tomorrowWord: String,
        allDayWord: String,
    ): String {
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val startZoned = Instant.ofEpochMilli(event.beginMs).atZone(zoneId)
        val endZoned = Instant.ofEpochMilli(event.endMs).atZone(zoneId)
        val eventDate: LocalDate = startZoned.toLocalDate()

        val dayPrefix = when (eventDate) {
            today -> todayWord
            today.plusDays(1) -> tomorrowWord
            else -> eventDate.format(DateTimeFormatter.ofPattern("EEE, d MMM", locale))
        }

        if (event.allDay) {
            return "$dayPrefix · $allDayWord"
        }

        val timeFmt = DateTimeFormatter.ofPattern("HH:mm", locale)
        val startStr = startZoned.format(timeFmt)
        val endStr = endZoned.format(timeFmt)
        return if (eventDate == today) {
            "$startStr–$endStr"
        } else {
            "$dayPrefix · $startStr"
        }
    }

    fun formatCompactEventTime(
        event: VolnaCalendarEvent,
        nowMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault(),
        tomorrowShortWord: String,
        allDayWord: String,
    ): String {
        val today = Instant.ofEpochMilli(nowMs).atZone(zoneId).toLocalDate()
        val startZoned = Instant.ofEpochMilli(event.beginMs).atZone(zoneId)
        val eventDate = startZoned.toLocalDate()
        if (event.allDay) {
            return when (eventDate) {
                today -> allDayWord
                today.plusDays(1) -> tomorrowShortWord
                else -> eventDate.format(DateTimeFormatter.ofPattern("d MMM", locale))
            }
        }
        val startStr = startZoned.format(DateTimeFormatter.ofPattern("HH:mm", locale))
        return when (eventDate) {
            today -> startStr
            today.plusDays(1) -> "$tomorrowShortWord, $startStr"
            else -> "${eventDate.format(DateTimeFormatter.ofPattern("d MMM", locale))}, $startStr"
        }
    }

    fun openCalendarEvent(context: Context, event: VolnaCalendarEvent) {
        HapticsEngine.stage1Snap(context)
        val eventUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.eventId)
        val viewEvent = Intent(Intent.ACTION_VIEW)
            .setData(eventUri)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.beginMs)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.endMs)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(viewEvent) }.isSuccess) return
        openCalendarAtTime(context, event.beginMs)
    }

    fun openCalendarAtTime(context: Context, timeMs: Long = System.currentTimeMillis()) {
        HapticsEngine.stage1Snap(context)
        val builder: Uri.Builder = CalendarContract.CONTENT_URI.buildUpon().appendPath("time")
        ContentUris.appendId(builder, timeMs)
        val intent = Intent(Intent.ACTION_VIEW)
            .setData(builder.build())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isSuccess) return

        val fallback = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_APP_CALENDAR)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(fallback) }
    }

    fun joinMeetingLink(context: Context, link: MeetingJoinLink) {
        HapticsEngine.stage1Snap(context)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link.url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
