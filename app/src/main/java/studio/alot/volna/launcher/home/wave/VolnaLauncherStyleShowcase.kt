package studio.alot.volna.launcher.home.wave

import studio.alot.volna.launcher.theme.volnaTintedGlassSurface

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.WaveFocusProfile
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.theme.LocalIsDarkTheme
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.VolnaDialogHeader
import studio.alot.volna.launcher.theme.VolnaDialogPrimaryButton
import studio.alot.volna.launcher.theme.VolnaDialogSecondaryButton
import studio.alot.volna.launcher.theme.VolnaGlassDialog
import studio.alot.volna.launcher.theme.VolnaGlassTextField
import studio.alot.volna.launcher.theme.VolnaSelectBadge
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import java.time.LocalTime

private val ALL_DAY_CODES = listOf("mon", "tue", "wed", "thu", "fri", "sat", "sun")
private val WEEKDAY_CODES = setOf("mon", "tue", "wed", "thu", "fri")
private val WEEKEND_CODES = setOf("sat", "sun")
private val DEFAULT_WORK_NAMES = setOf("Работа", "Work", "Travail", "العمل", "")
private val DEFAULT_REST_NAMES = setOf("Вечер", "Отдых", "Evening", "Rest", "Soir", "Repos", "المساء", "راحة", "")

@Composable
fun resolveFocusProfileDisplayTitle(prof: WaveFocusProfile?): String {
    if (prof == null) return stringResource(R.string.profile_all)
    return when (prof.id) {
        "all" -> stringResource(R.string.profile_all)
        "work" -> if (prof.name in DEFAULT_WORK_NAMES) stringResource(R.string.profile_work) else prof.name
        "evening" -> if (prof.name in DEFAULT_REST_NAMES) stringResource(R.string.profile_evening) else prof.name
        else -> prof.name.ifBlank { prof.id }
    }
}

fun expandCanonicalDayCodes(days: List<String>): Set<String> {
    if (days.isEmpty()) return ALL_DAY_CODES.toSet()
    val out = mutableSetOf<String>()
    days.forEach { token ->
        when (token) {
            "weekdays" -> out.addAll(WEEKDAY_CODES)
            "weekends" -> out.addAll(WEEKEND_CODES)
            in ALL_DAY_CODES -> out.add(token)
        }
    }
    return if (out.isEmpty()) ALL_DAY_CODES.toSet() else out
}

fun compressCanonicalDayCodes(selected: Set<String>): List<String> {
    return when {
        selected.size >= 7 || selected.isEmpty() -> emptyList()
        selected == WEEKDAY_CODES -> listOf("weekdays")
        selected == WEEKEND_CODES -> listOf("weekends")
        else -> ALL_DAY_CODES.filter { it in selected }
    }
}

@Composable
fun formatFocusDaysSummary(days: List<String>): String {
    val expanded = expandCanonicalDayCodes(days)
    return when {
        expanded.size >= 7 -> stringResource(R.string.focus_days_everyday)
        expanded == WEEKDAY_CODES -> stringResource(R.string.focus_days_weekdays)
        expanded == WEEKEND_CODES -> stringResource(R.string.focus_days_weekends)
        else -> {
            val labels = mapOf(
                "mon" to stringResource(R.string.focus_day_mon),
                "tue" to stringResource(R.string.focus_day_tue),
                "wed" to stringResource(R.string.focus_day_wed),
                "thu" to stringResource(R.string.focus_day_thu),
                "fri" to stringResource(R.string.focus_day_fri),
                "sat" to stringResource(R.string.focus_day_sat),
                "sun" to stringResource(R.string.focus_day_sun),
            )
            ALL_DAY_CODES.filter { it in expanded }.mapNotNull { labels[it] }.joinToString(", ")
        }
    }
}

@Composable
fun formatFocusScheduleTag(prof: WaveFocusProfile): String {
    val from = prof.from
    val to = prof.to
    if (from.isNullOrBlank() || to.isNullOrBlank()) {
        return stringResource(R.string.focus_schedule_off_label)
    }
    return "$from–$to · ${formatFocusDaysSummary(prof.days)}"
}

private fun parseMinutesSafe(hhmm: String?, fallbackMinutes: Int): Int {
    if (hhmm.isNullOrBlank() || !hhmm.contains(':')) return fallbackMinutes
    val h = hhmm.substringBefore(':').toIntOrNull() ?: return fallbackMinutes
    val m = hhmm.substringAfter(':').toIntOrNull() ?: return fallbackMinutes
    if (h == 24 && m == 0) return 0
    return (h.coerceIn(0, 23) * 60 + m.coerceIn(0, 59))
}

private fun formatMinutesHhMm(totalMinutes: Int): String {
    val wrapped = ((totalMinutes % 1440) + 1440) % 1440
    val h = wrapped / 60
    val m = wrapped % 60
    return "%02d:%02d".format(h, m)
}

/**
 * Visual 24-Hour Schedule Strip showing Work (`accent`), Rest (`violet-amber`), and current local time needle.
 */
@Composable
fun Focus24hTimelineStrip(
    profiles: List<WaveFocusProfile>,
    accent: Color,
    primaryText: Color,
    modifier: Modifier = Modifier,
) {
    val work = profiles.firstOrNull { it.id == "work" }
    val rest = profiles.firstOrNull { it.id == "evening" }
    val restColor = Color(0xFFA78BFA)
    val nowTime = remember { LocalTime.now() }
    val nowMin = nowTime.hour * 60 + nowTime.minute

    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(primaryText.copy(alpha = 0.07f))
                .border(0.75.dp, primaryText.copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                fun drawInterval(fromStr: String?, toStr: String?, color: Color) {
                    if (fromStr.isNullOrBlank() || toStr.isNullOrBlank()) return
                    val start = parseMinutesSafe(fromStr, -1)
                    val end = parseMinutesSafe(toStr, -1)
                    if (start < 0 || end < 0) return
                    if (start == end) {
                        drawRect(color = color, topLeft = Offset.Zero, size = size)
                    } else if (start < end) {
                        val x0 = size.width * (start / 1440f)
                        val x1 = size.width * (end / 1440f)
                        drawRect(color = color, topLeft = Offset(x0, 0f), size = Size((x1 - x0).coerceAtLeast(2f), size.height))
                    } else {
                        // Overnight span: [start..1440] + [0..end]
                        val xStart = size.width * (start / 1440f)
                        val xEnd = size.width * (end / 1440f)
                        drawRect(color = color, topLeft = Offset(xStart, 0f), size = Size((size.width - xStart).coerceAtLeast(2f), size.height))
                        if (xEnd > 0.5f) {
                            drawRect(color = color, topLeft = Offset.Zero, size = Size(xEnd, size.height))
                        }
                    }
                }

                drawInterval(rest?.from, rest?.to, restColor.copy(alpha = 0.42f))
                drawInterval(work?.from, work?.to, accent.copy(alpha = 0.52f))

                // Subtle 6h grid dividers (06:00, 12:00, 18:00)
                listOf(0.25f, 0.50f, 0.75f).forEach { frac ->
                    val gx = size.width * frac
                    drawLine(
                        color = primaryText.copy(alpha = 0.16f),
                        start = Offset(gx, 0f),
                        end = Offset(gx, size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                }

                // Current local time indicator needle
                val needleX = (size.width * (nowMin / 1440f)).coerceIn(1f, (size.width - 1f).coerceAtLeast(1f))
                drawLine(
                    color = primaryText.copy(alpha = 0.90f),
                    start = Offset(needleX, 0f),
                    end = Offset(needleX, size.height),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
        ) {
            listOf("00:00", "06:00", "12:00", "18:00", "24:00").forEach { tick ->
                Text(text = tick, color = MutedFrostText, fontSize = 10.sp)
            }
        }

        Text(
            text = stringResource(R.string.focus_timeline_caption),
            color = MutedFrostText,
            fontSize = 11.sp,
            lineHeight = 14.5.sp,
        )
    }
}

/**
 * Unified Specular Glass Schedule & Interval Editor for `Работа` and `Отдых` profiles:
 * - Custom profile title, schedule enable toggle, tactile Start/End time steppers + quick presets,
 *   7-day circular weekday selector + 1-tap `Будни` / `Выходные` / `Каждый день` presets,
 *   and 1-tap activation of `Автоматически по расписанию`.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VolnaFocusScheduleDialog(
    profile: WaveFocusProfile,
    currentlyAutoMode: Boolean,
    accent: Color,
    onDismiss: () -> Unit,
    onSave: (updated: WaveFocusProfile, enableAutoMode: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val initialTitle = resolveFocusProfileDisplayTitle(profile)

    val defaultFrom = if (profile.id == "work") 9 * 60 else 20 * 60
    val defaultTo = if (profile.id == "work") 18 * 60 else 7 * 60

    var customTitle by remember(profile.id, initialTitle) { mutableStateOf(initialTitle) }
    var scheduleEnabled by remember(profile.id) { mutableStateOf(!profile.from.isNullOrBlank() && !profile.to.isNullOrBlank()) }
    var startMin by remember(profile.id) { mutableIntStateOf(parseMinutesSafe(profile.from, defaultFrom)) }
    var endMin by remember(profile.id) { mutableIntStateOf(parseMinutesSafe(profile.to, defaultTo)) }
    var editingEnd by remember { mutableIntStateOf(0) } // 0 = start, 1 = end
    var selectedDays by remember(profile.id) {
        mutableStateOf(
            if (profile.from == null && profile.id == "work") WEEKDAY_CODES else expandCanonicalDayCodes(profile.days),
        )
    }
    var switchToAuto by remember(currentlyAutoMode) { mutableStateOf(true) }

    val activeMinutes = if (editingEnd == 0) startMin else endMin
    fun updateActiveMinutes(nextRaw: Int) {
        val wrapped = ((nextRaw % 1440) + 1440) % 1440
        if (editingEnd == 0) startMin = wrapped else endMin = wrapped
    }

    val dayLabels = listOf(
        "mon" to stringResource(R.string.focus_day_mon),
        "tue" to stringResource(R.string.focus_day_tue),
        "wed" to stringResource(R.string.focus_day_wed),
        "thu" to stringResource(R.string.focus_day_thu),
        "fri" to stringResource(R.string.focus_day_fri),
        "sat" to stringResource(R.string.focus_day_sat),
        "sun" to stringResource(R.string.focus_day_sun),
    )

    val presetTimes = if (editingEnd == 0) {
        if (profile.id == "work") listOf(8 * 60, 9 * 60, 10 * 60, 11 * 60)
        else listOf(18 * 60, 19 * 60, 20 * 60, 21 * 60, 22 * 60)
    } else {
        if (profile.id == "work") listOf(17 * 60, 18 * 60, 19 * 60, 20 * 60)
        else listOf(6 * 60, 7 * 60, 8 * 60, 9 * 60, 23 * 60 + 30)
    }

    VolnaGlassDialog(
        onDismissRequest = onDismiss,
        accent = accent,
        maxWidth = 430.dp,
    ) {
        VolnaDialogHeader(
            title = stringResource(R.string.focus_schedule_dialog_title, initialTitle),
            accent = accent,
            onClose = onDismiss,
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            VolnaGlassTextField(
                value = customTitle,
                onValueChange = { customTitle = it },
                placeholder = initialTitle,
                label = stringResource(R.string.focus_schedule_profile_name_label),
                accent = accent,
                modifier = Modifier.fillMaxWidth(),
            )

            // Schedule enabled toggle row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (scheduleEnabled) accent.copy(alpha = 0.14f) else primaryText.copy(alpha = 0.045f))
                    .border(
                        width = 0.9.dp,
                        color = if (scheduleEnabled) accent.copy(alpha = 0.45f) else primaryText.copy(alpha = 0.11f),
                        shape = RoundedCornerShape(14.dp),
                    )
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        scheduleEnabled = !scheduleEnabled
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                VolnaSelectBadge(selected = scheduleEnabled, accent = accent)
                Text(
                    text = stringResource(R.string.focus_schedule_enabled_toggle),
                    color = primaryText,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
            }

            if (scheduleEnabled) {
                // Start / End Selector Cards
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    listOf(
                        Triple(0, stringResource(R.string.focus_schedule_start_label), formatMinutesHhMm(startMin)),
                        Triple(1, stringResource(R.string.focus_schedule_end_label), formatMinutesHhMm(endMin)),
                    ).forEach { (idx, label, timeVal) ->
                        val active = editingEnd == idx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (active) accent.copy(alpha = 0.18f) else primaryText.copy(alpha = 0.05f))
                                .border(
                                    width = if (active) 1.4.dp else 0.85.dp,
                                    color = if (active) accent.copy(alpha = 0.72f) else primaryText.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(16.dp),
                                )
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    editingEnd = idx
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                        ) {
                            Text(
                                text = label,
                                color = if (active) accent else MutedFrostText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = timeVal,
                                color = if (active) accent else primaryText,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // Tactile Hour & 15-Minute Stepper Bar + Quick Presets
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(primaryText.copy(alpha = 0.045f))
                        .border(0.8.dp, primaryText.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        listOf(
                            "-1ч" to -60,
                            "-15м" to -15,
                        ).forEach { (lbl, delta) ->
                            TimeStepPill(text = lbl, primaryText = primaryText, modifier = Modifier.weight(1f)) {
                                HapticsEngine.stage1Snap(context)
                                updateActiveMinutes(activeMinutes + delta)
                            }
                        }

                        Text(
                            text = formatMinutesHhMm(activeMinutes),
                            color = accent,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp),
                        )

                        listOf(
                            "+15м" to 15,
                            "+1ч" to 60,
                        ).forEach { (lbl, delta) ->
                            TimeStepPill(text = lbl, primaryText = primaryText, modifier = Modifier.weight(1f)) {
                                HapticsEngine.stage1Snap(context)
                                updateActiveMinutes(activeMinutes + delta)
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        presetTimes.forEach { pMin ->
                            val isChosen = activeMinutes == pMin
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isChosen) accent.copy(alpha = 0.22f) else primaryText.copy(alpha = 0.06f))
                                    .border(
                                        width = 0.75.dp,
                                        color = if (isChosen) accent.copy(alpha = 0.58f) else primaryText.copy(alpha = 0.11f),
                                        shape = RoundedCornerShape(50),
                                    )
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        updateActiveMinutes(pMin)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = formatMinutesHhMm(pMin),
                                    color = if (isChosen) accent else primaryText,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    if (startMin > endMin) {
                        Text(
                            text = stringResource(R.string.focus_schedule_overnight_hint),
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                // Days of Week Selector
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(R.string.focus_schedule_days_label),
                        color = MutedFrostText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )

                    // Presets: Будни / Выходные / Каждый день
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        listOf(
                            stringResource(R.string.focus_days_weekdays) to WEEKDAY_CODES,
                            stringResource(R.string.focus_days_weekends) to WEEKEND_CODES,
                            stringResource(R.string.focus_days_everyday) to ALL_DAY_CODES.toSet(),
                        ).forEach { (presetLabel, targetSet) ->
                            val matches = selectedDays == targetSet
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (matches) accent.copy(alpha = 0.20f) else primaryText.copy(alpha = 0.055f))
                                    .border(
                                        width = 0.85.dp,
                                        color = if (matches) accent.copy(alpha = 0.58f) else primaryText.copy(alpha = 0.11f),
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        selectedDays = targetSet
                                    }
                                    .padding(horizontal = 4.dp),
                            ) {
                                Text(
                                    text = presetLabel,
                                    color = if (matches) accent else primaryText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // 7 Individual Day Pills (Пн..Вс)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        dayLabels.forEach { (code, shortLabel) ->
                            val on = code in selectedDays
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (on) accent.copy(alpha = 0.24f) else primaryText.copy(alpha = 0.045f))
                                    .border(
                                        width = if (on) 1.15.dp else 0.75.dp,
                                        color = if (on) accent.copy(alpha = 0.68f) else primaryText.copy(alpha = 0.11f),
                                        shape = RoundedCornerShape(11.dp),
                                    )
                                    .clickable {
                                        HapticsEngine.stage1Snap(context)
                                        val next = if (on && selectedDays.size > 1) selectedDays - code else selectedDays + code
                                        selectedDays = next
                                    },
                            ) {
                                Text(
                                    text = shortLabel,
                                    color = if (on) accent else MutedFrostText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                if (!currentlyAutoMode) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (switchToAuto) accent.copy(alpha = 0.12f) else primaryText.copy(alpha = 0.04f))
                            .border(
                                width = 0.85.dp,
                                color = if (switchToAuto) accent.copy(alpha = 0.40f) else primaryText.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                switchToAuto = !switchToAuto
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        VolnaSelectBadge(selected = switchToAuto, accent = accent)
                        Text(
                            text = stringResource(R.string.focus_auto_enable_on_save),
                            color = primaryText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            VolnaDialogSecondaryButton(
                text = stringResource(R.string.cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
            )
            VolnaDialogPrimaryButton(
                text = stringResource(R.string.save),
                accent = accent,
                onClick = {
                    val cleanTitle = customTitle.trim().ifEmpty { initialTitle }
                    val updated = if (scheduleEnabled) {
                        profile.copy(
                            name = cleanTitle,
                            from = formatMinutesHhMm(startMin),
                            to = formatMinutesHhMm(endMin),
                            days = compressCanonicalDayCodes(selectedDays),
                        )
                    } else {
                        profile.copy(
                            name = cleanTitle,
                            from = null,
                            to = null,
                        )
                    }
                    onSave(updated, scheduleEnabled && (!currentlyAutoMode && switchToAuto))
                },
                modifier = Modifier.weight(1.2f),
            )
        }
    }
}

@Composable
private fun TimeStepPill(
    text: String,
    primaryText: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val accent = androidx.compose.material3.MaterialTheme.colorScheme.primary
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(34.dp)
            .volnaTintedGlassSurface(
                shape = RoundedCornerShape(11.dp),
                cornerRadiusDp = 11.dp,
                tint = accent,
                prominent = false,
            )
            .clickable(onClick = onClick),
    ) {
        Text(
            text = text,
            color = primaryText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Hero Architectural Wireframe Showcase in Settings → Вид и шрифт:
 * Visually illustrates all 3 launcher philosophies (Стекло, Волна Pro, Компактный)
 * with live vector phone wireframes and emphasizes instant, lossless 1-tap switching.
 */
@Composable
fun VolnaLauncherStyleShowcase(
    selectedStyle: String,
    accent: Color,
    primaryText: Color,
    onSelectStyle: (String) -> Unit,
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.launcher_mode_title),
                color = primaryText,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.16f))
                    .border(0.8.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.style_switch_instant_badge),
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        Text(
            text = stringResource(R.string.style_switch_instant_sub),
            color = MutedFrostText,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        )

        val options = listOf(
            Triple("glass", stringResource(R.string.style_glass), stringResource(R.string.style_glass_desc)),
            Triple("wave", stringResource(R.string.style_wave), stringResource(R.string.style_wave_desc)),
            Triple("simple", stringResource(R.string.style_simple), stringResource(R.string.style_simple_desc)),
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            options.forEach { (styleId, title, desc) ->
                val isSelected = selectedStyle == styleId
                val cardScale by animateFloatAsState(
                    targetValue = if (isSelected) 1.02f else 1f,
                    animationSpec = waveSpring(dampingRatio = 0.76f, stiffness = 500f),
                    label = "styleCardScale",
                )
                val shape = RoundedCornerShape(18.dp)
                val cardBg = if (isSelected) {
                    Brush.verticalGradient(
                        listOf(
                            accent.copy(alpha = if (isDark) 0.24f else 0.16f),
                            accent.copy(alpha = if (isDark) 0.10f else 0.06f),
                        ),
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            primaryText.copy(alpha = if (isDark) 0.065f else 0.045f),
                            primaryText.copy(alpha = if (isDark) 0.035f else 0.025f),
                        ),
                    )
                }
                val borderWidth = if (isSelected) 1.5.dp else 0.85.dp
                val borderColor = if (isSelected) accent.copy(alpha = 0.78f) else primaryText.copy(alpha = 0.12f)

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = cardScale
                            scaleY = cardScale
                        }
                        .clip(shape)
                        .background(cardBg)
                        .border(borderWidth, borderColor, shape)
                        .clickable {
                            if (!isSelected) {
                                HapticsEngine.stage1Snap(context)
                                onSelectStyle(styleId)
                            }
                        }
                        .padding(horizontal = 7.dp, vertical = 10.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp),
                    ) {
                        LauncherWireframeCanvas(
                            styleId = styleId,
                            selected = isSelected,
                            accent = accent,
                            primaryText = primaryText,
                            modifier = Modifier.fillMaxSize(),
                        )

                        if (isSelected) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                            ) {
                                CheckVectorGlyph(size = 10.dp, color = Color.White)
                            }
                        }
                    }

                    Text(
                        text = title,
                        color = if (isSelected) accent else primaryText,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = desc,
                        color = if (isSelected) primaryText.copy(alpha = 0.86f) else MutedFrostText,
                        fontSize = 10.5.sp,
                        lineHeight = 13.5.sp,
                        maxLines = 3,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.heightIn(min = 28.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LauncherWireframeCanvas(
    styleId: String,
    selected: Boolean,
    accent: Color,
    primaryText: Color,
    modifier: Modifier = Modifier,
) {
    val lineTone = if (selected) accent else primaryText.copy(alpha = 0.52f)
    val softFill = if (selected) accent.copy(alpha = 0.18f) else primaryText.copy(alpha = 0.08f)
    val strongFill = if (selected) accent.copy(alpha = 0.34f) else primaryText.copy(alpha = 0.16f)
    val bezelStroke = if (selected) accent.copy(alpha = 0.72f) else primaryText.copy(alpha = 0.28f)
    val screenFill = if (selected) accent.copy(alpha = 0.05f) else primaryText.copy(alpha = 0.025f)

    Canvas(modifier = modifier) {
        val phoneH = size.height * 0.96f
        val phoneW = (phoneH * 0.54f).coerceAtMost(size.width * 0.88f)
        val left = (size.width - phoneW) * 0.5f
        val top = (size.height - phoneH) * 0.5f
        val phoneCorner = CornerRadius(12.dp.toPx(), 12.dp.toPx())
        val strokePx = 1.35.dp.toPx()
        val thinPx = 1.dp.toPx()

        drawRoundRect(
            color = screenFill,
            topLeft = Offset(left, top),
            size = Size(phoneW, phoneH),
            cornerRadius = phoneCorner,
        )
        drawRoundRect(
            color = bezelStroke,
            topLeft = Offset(left, top),
            size = Size(phoneW, phoneH),
            cornerRadius = phoneCorner,
            style = Stroke(width = strokePx),
        )
        drawCircle(
            color = bezelStroke,
            radius = 1.5.dp.toPx(),
            center = Offset(left + phoneW * 0.5f, top + phoneH * 0.045f),
        )

        val padX = phoneW * 0.10f
        val innerW = phoneW - padX * 2f
        val x0 = left + padX

        when (styleId) {
            "glass" -> {
                drawRoundRect(
                    color = strongFill,
                    topLeft = Offset(x0, top + phoneH * 0.10f),
                    size = Size(innerW * 0.44f, phoneH * 0.055f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
                drawRoundRect(
                    color = softFill,
                    topLeft = Offset(x0 + innerW * 0.56f, top + phoneH * 0.108f),
                    size = Size(innerW * 0.44f, phoneH * 0.042f),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                    style = Stroke(width = thinPx),
                )

                val cardTop = top + phoneH * 0.19f
                val cardH = phoneH * 0.20f
                drawRoundRect(
                    color = softFill,
                    topLeft = Offset(x0, cardTop),
                    size = Size(innerW * 0.86f, cardH),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                )
                drawRoundRect(
                    color = lineTone.copy(alpha = 0.55f),
                    topLeft = Offset(x0, cardTop),
                    size = Size(innerW * 0.86f, cardH),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                    style = Stroke(width = thinPx),
                )
                drawRoundRect(
                    color = strongFill,
                    topLeft = Offset(x0 + innerW * 0.91f, cardTop + cardH * 0.1f),
                    size = Size(innerW * 0.13f, phoneH * 0.42f),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )

                val gridTop = top + phoneH * 0.44f
                val tileSize = innerW * 0.24f
                val tileGap = (innerW * 0.86f - tileSize * 3f) / 2f
                for (c in 0..2) {
                    val tx = x0 + c * (tileSize + tileGap)
                    drawRoundRect(
                        color = if (c == 0) strongFill else softFill,
                        topLeft = Offset(tx, gridTop),
                        size = Size(tileSize, tileSize),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                    drawRoundRect(
                        color = lineTone.copy(alpha = 0.6f),
                        topLeft = Offset(tx, gridTop),
                        size = Size(tileSize, tileSize),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                        style = Stroke(width = thinPx * 0.85f),
                    )
                    if (c == 0) {
                        val m = tileSize * 0.22f
                        val g = tileSize * 0.18f
                        for (mr in 0..1) {
                            for (mc in 0..1) {
                                drawCircle(
                                    color = lineTone,
                                    radius = m * 0.48f,
                                    center = Offset(tx + g + m * 0.5f + mc * (m + g * 0.7f), gridTop + g + m * 0.5f + mr * (m + g * 0.7f)),
                                )
                            }
                        }
                    }
                }
                val gridTop2 = gridTop + tileSize + phoneH * 0.04f
                for (c in 0..1) {
                    val tx = x0 + c * (tileSize + tileGap)
                    drawRoundRect(
                        color = softFill,
                        topLeft = Offset(tx, gridTop2),
                        size = Size(tileSize, tileSize),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                }

                val indY = top + phoneH * 0.735f
                drawCircle(color = lineTone, radius = 1.7.dp.toPx(), center = Offset(left + phoneW * 0.38f, indY))
                drawCircle(color = lineTone.copy(alpha = 0.35f), radius = 1.4.dp.toPx(), center = Offset(left + phoneW * 0.46f, indY))
                drawRoundRect(
                    color = strongFill,
                    topLeft = Offset(left + phoneW * 0.54f, indY - 2.5.dp.toPx()),
                    size = Size(phoneW * 0.22f, 5.dp.toPx()),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )

                val dockTop = top + phoneH * 0.80f
                val dockH = phoneH * 0.125f
                drawRoundRect(
                    color = softFill,
                    topLeft = Offset(x0, dockTop),
                    size = Size(innerW, dockH),
                    cornerRadius = CornerRadius(7.dp.toPx()),
                )
                drawRoundRect(
                    color = lineTone.copy(alpha = 0.65f),
                    topLeft = Offset(x0, dockTop),
                    size = Size(innerW, dockH),
                    cornerRadius = CornerRadius(7.dp.toPx()),
                    style = Stroke(width = thinPx),
                )
                val dockIcon = dockH * 0.52f
                val dockStep = innerW / 4f
                for (i in 0..3) {
                    drawRoundRect(
                        color = strongFill,
                        topLeft = Offset(x0 + dockStep * i + (dockStep - dockIcon) * 0.5f, dockTop + (dockH - dockIcon) * 0.5f),
                        size = Size(dockIcon, dockIcon),
                        cornerRadius = CornerRadius(2.5.dp.toPx()),
                    )
                }
            }

            "wave" -> {
                drawRoundRect(
                    color = strongFill,
                    topLeft = Offset(x0, top + phoneH * 0.10f),
                    size = Size(innerW * 0.48f, phoneH * 0.055f),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
                drawRoundRect(
                    color = softFill,
                    topLeft = Offset(x0, top + phoneH * 0.19f),
                    size = Size(innerW * 0.78f, phoneH * 0.15f),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                    style = Stroke(width = thinPx),
                )

                val rowStart = top + phoneH * 0.40f
                val rowStep = phoneH * 0.115f
                val iconS = phoneH * 0.072f
                val barWidths = floatArrayOf(0.46f, 0.36f, 0.42f, 0.32f)
                for (r in 0..3) {
                    val ry = rowStart + r * rowStep
                    drawRoundRect(
                        color = if (r == 1) strongFill else softFill,
                        topLeft = Offset(x0, ry),
                        size = Size(iconS, iconS),
                        cornerRadius = CornerRadius(3.dp.toPx()),
                    )
                    drawRoundRect(
                        color = if (r == 1) lineTone else lineTone.copy(alpha = 0.45f),
                        topLeft = Offset(x0 + iconS + 4.dp.toPx(), ry + iconS * 0.30f),
                        size = Size(innerW * barWidths[r], iconS * 0.38f),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                }

                val railX = left + phoneW * 0.90f
                val crestX = left + phoneW * 0.67f
                val wavePath = Path().apply {
                    moveTo(railX, top + phoneH * 0.24f)
                    lineTo(railX, top + phoneH * 0.42f)
                    cubicTo(
                        railX, top + phoneH * 0.48f,
                        crestX, top + phoneH * 0.49f,
                        crestX, top + phoneH * 0.56f,
                    )
                    cubicTo(
                        crestX, top + phoneH * 0.63f,
                        railX, top + phoneH * 0.64f,
                        railX, top + phoneH * 0.70f,
                    )
                    lineTo(railX, top + phoneH * 0.86f)
                }
                drawPath(
                    path = wavePath,
                    color = lineTone,
                    style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round),
                )
                drawCircle(
                    color = lineTone,
                    radius = 3.dp.toPx(),
                    center = Offset(crestX - 3.dp.toPx(), top + phoneH * 0.56f),
                )
            }

            else -> {
                drawRoundRect(
                    color = strongFill,
                    topLeft = Offset(left + phoneW * 0.28f, top + phoneH * 0.14f),
                    size = Size(phoneW * 0.44f, phoneH * 0.065f),
                    cornerRadius = CornerRadius(3.5.dp.toPx()),
                )
                drawRoundRect(
                    color = softFill,
                    topLeft = Offset(left + phoneW * 0.34f, top + phoneH * 0.225f),
                    size = Size(phoneW * 0.32f, phoneH * 0.03f),
                    cornerRadius = CornerRadius(2.dp.toPx()),
                )

                val cols = 4
                val tileS = innerW * 0.19f
                val gap = (innerW - tileS * cols) / (cols - 1)
                val gridBaseY = top + phoneH * 0.50f
                for (r in 0..1) {
                    for (c in 0 until cols) {
                        val tx = x0 + c * (tileS + gap)
                        val ty = gridBaseY + r * (tileS + phoneH * 0.055f)
                        drawRoundRect(
                            color = softFill,
                            topLeft = Offset(tx, ty),
                            size = Size(tileS, tileS),
                            cornerRadius = CornerRadius(3.dp.toPx()),
                        )
                        drawRoundRect(
                            color = lineTone.copy(alpha = 0.55f),
                            topLeft = Offset(tx, ty),
                            size = Size(tileS, tileS),
                            cornerRadius = CornerRadius(3.dp.toPx()),
                            style = Stroke(width = thinPx * 0.85f),
                        )
                    }
                }

                val pillTop = top + phoneH * 0.81f
                val pillH = phoneH * 0.10f
                drawRoundRect(
                    color = softFill,
                    topLeft = Offset(x0, pillTop),
                    size = Size(innerW, pillH),
                    cornerRadius = CornerRadius(8.dp.toPx()),
                )
                drawRoundRect(
                    color = lineTone.copy(alpha = 0.65f),
                    topLeft = Offset(x0, pillTop),
                    size = Size(innerW, pillH),
                    cornerRadius = CornerRadius(8.dp.toPx()),
                    style = Stroke(width = thinPx),
                )
            }
        }
    }
}

/**
 * Self-explanatory Focus Mode Dialog opened when tapping the `[Все / Работа / Отдых]` capsule
 * on the Home Screen, with inline 24h timeline AND 1-tap schedule editing right inside the dialog!
 */
@Composable
fun VolnaFocusModeExplainerDialog(
    waveState: WaveLauncherState,
    accent: Color,
    onDismiss: () -> Unit,
    onSelectMode: (String) -> Unit,
    onUpdateProfileSchedule: (updated: WaveFocusProfile, enableAutoMode: Boolean) -> Unit,
    onConfigureProfiles: () -> Unit,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()

    val workProf = waveState.profiles.firstOrNull { it.id == "work" }
    val restProf = waveState.profiles.firstOrNull { it.id == "evening" }
    var editingScheduleFor by remember { mutableStateOf<WaveFocusProfile?>(null) }

    editingScheduleFor?.let { targetProf ->
        VolnaFocusScheduleDialog(
            profile = targetProf,
            currentlyAutoMode = waveState.selectedProfileMode == "auto",
            accent = accent,
            onDismiss = { editingScheduleFor = null },
            onSave = { updated, enableAuto ->
                onUpdateProfileSchedule(updated, enableAuto)
                editingScheduleFor = null
            },
        )
        return
    }

    @Composable
    fun describeProfile(id: String): Triple<String, String?, String> {
        return when (id) {
            "work" -> {
                val p = workProf
                val title = resolveFocusProfileDisplayTitle(p)
                val schedTag = p?.let { formatFocusScheduleTag(it) }
                val configured = p != null && (p.favoritesOverride.isNotEmpty() || p.hiddenPackages.isNotEmpty() || p.mindfulPackages.isNotEmpty())
                val sub = if (configured) {
                    stringResource(R.string.focus_mode_stats_fmt, p.favoritesOverride.size, p.hiddenPackages.size, p.mindfulPackages.size)
                } else {
                    stringResource(R.string.focus_mode_unconfigured_work)
                }
                Triple(title, schedTag, sub)
            }
            "evening" -> {
                val p = restProf
                val title = resolveFocusProfileDisplayTitle(p)
                val schedTag = p?.let { formatFocusScheduleTag(it) }
                val configured = p != null && (p.favoritesOverride.isNotEmpty() || p.hiddenPackages.isNotEmpty() || p.mindfulPackages.isNotEmpty())
                val sub = if (configured) {
                    stringResource(R.string.focus_mode_stats_fmt, p.favoritesOverride.size, p.hiddenPackages.size, p.mindfulPackages.size)
                } else {
                    stringResource(R.string.focus_mode_unconfigured_evening)
                }
                Triple(title, schedTag, sub)
            }
            "auto" -> Triple(stringResource(R.string.automatic), null, stringResource(R.string.focus_mode_auto_desc))
            else -> Triple(stringResource(R.string.profile_all), null, stringResource(R.string.focus_mode_all_desc))
        }
    }

    VolnaGlassDialog(
        onDismissRequest = onDismiss,
        accent = accent,
        maxWidth = 430.dp,
    ) {
        VolnaDialogHeader(
            title = stringResource(R.string.focus_sheet_title),
            accent = accent,
            onClose = onDismiss,
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = stringResource(R.string.focus_sheet_sub),
                color = MutedFrostText,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
            )

            Focus24hTimelineStrip(
                profiles = waveState.profiles,
                accent = accent,
                primaryText = primaryText,
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf("auto", "work", "evening", "all").forEach { modeId ->
                    val selected = waveState.selectedProfileMode == modeId
                    val (modeTitle, schedTag, modeSub) = describeProfile(modeId)
                    val shape = RoundedCornerShape(16.dp)
                    val targetEditableProf = when (modeId) {
                        "work" -> workProf
                        "evening" -> restProf
                        else -> null
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(if (selected) accent.copy(alpha = 0.16f) else primaryText.copy(alpha = 0.045f))
                            .border(
                                width = if (selected) 1.2.dp else 0.8.dp,
                                color = if (selected) accent.copy(alpha = 0.62f) else primaryText.copy(alpha = 0.10f),
                                shape = shape,
                            )
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                onSelectMode(modeId)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        VolnaSelectBadge(selected = selected, accent = accent)
                        Column(
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = modeTitle,
                                    color = if (selected) accent else primaryText,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (schedTag != null && targetEditableProf != null) {
                                    Spacer(Modifier.weight(1f))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(accent.copy(alpha = 0.14f))
                                            .border(0.75.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(50))
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                editingScheduleFor = targetEditableProf
                                            }
                                            .padding(horizontal = 9.dp, vertical = 4.dp),
                                    ) {
                                        ClockSnoozeGlyph(size = 11.dp, color = accent)
                                        Text(
                                            text = schedTag,
                                            color = accent,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = modeSub,
                                color = MutedFrostText,
                                fontSize = 11.5.sp,
                                lineHeight = 15.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            VolnaDialogPrimaryButton(
                text = stringResource(R.string.focus_configure_btn),
                accent = accent,
                onClick = {
                    onDismiss()
                    onConfigureProfiles()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            VolnaDialogSecondaryButton(
                text = stringResource(R.string.done),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
