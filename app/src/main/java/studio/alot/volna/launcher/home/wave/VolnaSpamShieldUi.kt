package studio.alot.volna.launcher.home.wave

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import studio.alot.volna.launcher.R
import studio.alot.volna.launcher.core.AppEntry
import studio.alot.volna.launcher.core.AppSpamFilterMode
import studio.alot.volna.launcher.core.AutoSpamPromptCandidate
import studio.alot.volna.launcher.core.ClassifiedSpamNotification
import kotlinx.coroutines.delay
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.LauncherNotificationHub
import studio.alot.volna.launcher.core.RecentSpamSwipeUndo
import studio.alot.volna.launcher.core.VolnaSpamKind
import studio.alot.volna.launcher.core.VolnaSpamShieldEngine
import studio.alot.volna.launcher.core.WaveLauncherState
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.VolnaCloseCrossGlyph
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.theme.specularGlass
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Specular-Glass Home Spam Filter Capsule shown across `Волна`, `Компакт`, `Стекло`, and Foldables
 * whenever `spamItems` is non-empty — even if there are 0 regular notifications on Home!
 *
 * Gives instant visual confirmation that Volna's Spam Shield caught promo/clickbait noise,
 * keeps 100% of items safe in Android's system shade until explicitly cleared, and provides 1-tap
 * symmetric controls to rescue a specific notification type or an entire app back onto Home.
 */
@Composable
fun VolnaSpamSwipeUndoBanner(
    undo: RecentSpamSwipeUndo?,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    if (undo == null) return
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val shieldTint = Color(0xFFF59E0B)

    LaunchedEffect(undo.actionId) {
        delay(4500L)
        VolnaSpamShieldEngine.dismissRecentSpamSwipeUndo(undo.actionId)
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .specularGlass(
                shape = RoundedCornerShape(15.dp),
                accentTint = shieldTint,
                fillAlpha = 0.66f,
                cornerRadiusDp = 15.dp,
            )
            .padding(horizontal = 11.dp, vertical = 7.dp),
    ) {
        ShieldPrivateGlyph(size = 13.dp, color = shieldTint)
        Text(
            text = stringResource(R.string.spam_swipe_undo_bar_fmt, undo.appLabel),
            color = primaryText.copy(alpha = 0.94f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = 0.22f))
                .border(0.8.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(50))
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    VolnaSpamShieldEngine.undoRecentSpamSwipe(context, undo.actionId)
                }
                .padding(horizontal = 10.dp, vertical = 4.5.dp),
        ) {
            Text(
                text = stringResource(R.string.spam_swipe_undo_btn),
                color = accent,
                fontSize = 11.3.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(primaryText.copy(alpha = 0.08f))
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    VolnaSpamShieldEngine.dismissRecentSpamSwipeUndo(undo.actionId)
                },
        ) {
            VolnaCloseCrossGlyph(size = 8.dp, color = MutedFrostText)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VolnaSpamFilterCapsule(
    spamItems: List<ClassifiedSpamNotification>,
    allApps: List<AppEntry>,
    customNames: Map<String, String>,
    accent: Color,
    onOpenSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val recentUndo by VolnaSpamShieldEngine.recentSwipeUndo.collectAsState()
    val capsuleUndo = recentUndo?.takeIf { it.surface == "capsule" }
    if (spamItems.isEmpty() && capsuleUndo == null) return

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        if (capsuleUndo != null) {
            VolnaSpamSwipeUndoBanner(
                undo = capsuleUndo,
                accent = accent,
            )
        }
        if (spamItems.isNotEmpty()) {
            VolnaSpamFilterCapsuleBody(
                spamItems = spamItems,
                allApps = allApps,
                customNames = customNames,
                accent = accent,
                onOpenSettings = onOpenSettings,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VolnaSpamFilterCapsuleBody(
    spamItems: List<ClassifiedSpamNotification>,
    allApps: List<AppEntry>,
    customNames: Map<String, String>,
    accent: Color,
    onOpenSettings: (() -> Unit)? = null,
) {

    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()
    val shieldTint = Color(0xFFF59E0B)
    var expanded by remember { mutableStateOf(false) }

    val appByPkg = remember(allApps) { allApps.distinctBy { it.packageName }.associateBy { it.packageName } }
    val miniIconPx = remember(density) { with(density) { 20.dp.roundToPx() } }
    val distinctPkgs = remember(spamItems) { spamItems.map { it.item.packageName }.distinct().take(3) }
    val clearableKeys = remember(spamItems) {
        spamItems.map { it.item }.filterNot { it.isOngoing }.map { it.key }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .specularGlass(
                shape = RoundedCornerShape(18.dp),
                accentTint = accent,
                fillAlpha = if (expanded) 0.68f else 0.54f,
                cornerRadiusDp = 18.dp,
            )
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .padding(horizontal = 12.dp, vertical = 8.5.dp)
            .testTag("volna-spam-filter-capsule"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    expanded = !expanded
                },
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(shieldTint.copy(alpha = 0.16f))
                    .border(0.8.dp, shieldTint.copy(alpha = 0.42f), CircleShape),
            ) {
                ShieldPrivateGlyph(size = 13.5.dp, color = shieldTint)
            }

            if (distinctPkgs.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    distinctPkgs.forEach { pkg ->
                        key(pkg) {
                            val bmp = appByPkg[pkg]?.let { rememberAppIcon(it, miniIconPx) }
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(5.dp)),
                                )
                            }
                        }
                    }
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.spam_capsule_title_fmt, spamItems.size),
                    color = primaryText.copy(alpha = 0.94f),
                    fontSize = 12.6.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.spam_capsule_sub_safe),
                    color = MutedFrostText,
                    fontSize = 10.6.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (onOpenSettings != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.16f))
                        .border(0.8.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(50))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onOpenSettings()
                        }
                        .padding(horizontal = 9.dp, vertical = 4.5.dp),
                ) {
                    Text(
                        text = stringResource(R.string.notif_detox_action_chip),
                        color = accent,
                        fontSize = 11.2.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            Text(
                text = if (expanded) "▴" else "▾",
                color = if (expanded) accent else MutedFrostText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
            exit = fadeOut(tween(120)) + shrinkVertically(waveSpring()),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
            ) {
                if (clearableKeys.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(shieldTint.copy(alpha = 0.16f))
                                .border(0.75.dp, shieldTint.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    LauncherNotificationHub.dismissMany(clearableKeys)
                                    Toast.makeText(context, R.string.spam_capsule_cleared_toast, Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 10.dp, vertical = 5.5.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.spam_capsule_clear_all_fmt, clearableKeys.size),
                                color = primaryText,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.spam_capsule_hide_btn),
                            color = accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    HapticsEngine.stage1Snap(context)
                                    expanded = false
                                }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                spamItems.take(16).forEach { classified ->
                    key(classified.item.key) {
                        val app = appByPkg[classified.item.packageName]
                        val appLabel = customNames[classified.item.packageName]
                            ?: app?.label
                            ?: classified.item.packageName.substringAfterLast('.')
                        val iconBmp = app?.let { rememberAppIcon(it, miniIconPx) }
                        VolnaSpamCaughtItemCard(
                            classified = classified,
                            appLabel = appLabel,
                            appIcon = iconBmp,
                            accent = accent,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact inline strip shown inside an expanded app row (`WaveFavoriteAppRow`) whenever that app
 * has hidden spam items filtered out of its visible badge/stack.
 */
@Composable
fun VolnaInlineAppSpamStrip(
    hiddenSpamItems: List<ClassifiedSpamNotification>,
    appLabel: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    if (hiddenSpamItems.isEmpty()) return
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val shieldTint = Color(0xFFF59E0B)
    var expanded by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(primaryText.copy(alpha = 0.055f))
            .border(0.75.dp, shieldTint.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    expanded = !expanded
                },
        ) {
            ShieldPrivateGlyph(size = 12.5.dp, color = shieldTint)
            Text(
                text = stringResource(R.string.spam_capsule_inline_row_fmt, hiddenSpamItems.size),
                color = primaryText.copy(alpha = 0.88f),
                fontSize = 11.8.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(if (expanded) R.string.spam_capsule_hide_btn else R.string.spam_capsule_show_btn),
                color = accent,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
            exit = fadeOut(tween(120)) + shrinkVertically(waveSpring()),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                hiddenSpamItems.take(10).forEach { classified ->
                    key(classified.item.key) {
                        VolnaSpamCaughtItemCard(
                            classified = classified,
                            appLabel = appLabel,
                            appIcon = null,
                            accent = accent,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VolnaSpamCaughtItemCard(
    classified: ClassifiedSpamNotification,
    appLabel: String,
    appIcon: androidx.compose.ui.graphics.ImageBitmap?,
    accent: Color,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val shieldTint = Color(0xFFF59E0B)
    val item = classified.item
    val kind = classified.evaluation.kind
    val shortKindText = stringResource(kind.shortChipRes)
    val shortApp = remember(appLabel) { appLabel.take(16) }
    val timeStr = remember(item.postTimeMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.postTimeMs))
    }
    val rescuedToastText = stringResource(R.string.spam_rescued_toast_fmt, appLabel)

    Column(
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(primaryText.copy(alpha = 0.055f))
            .border(0.7.dp, primaryText.copy(alpha = 0.11f), RoundedCornerShape(12.dp))
            .clickable {
                HapticsEngine.stage1Snap(context)
                VolnaSpamShieldEngine.recordNotificationOpened(context, item)
                LauncherNotificationHub.fireNotificationClick(
                    context = context,
                    intent = item.contentIntent,
                    notificationKey = item.key,
                    autoCancel = item.autoCancel,
                    fallbackPackage = item.packageName,
                    shortcutId = item.shortcutId,
                    userHandle = item.userHandle,
                )
            }
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (appIcon != null) {
                Image(
                    bitmap = appIcon,
                    contentDescription = null,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(5.dp)),
                )
            }
            Text(
                text = appLabel,
                color = primaryText.copy(alpha = 0.92f),
                fontSize = 11.8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(shieldTint.copy(alpha = 0.18f))
                    .padding(horizontal = 6.dp, vertical = 1.5.dp),
            ) {
                Text(
                    text = shortKindText,
                    color = shieldTint,
                    fontSize = 9.8.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = timeStr,
                color = MutedFrostText,
                fontSize = 10.5.sp,
                softWrap = false,
            )
            if (!item.isOngoing) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(21.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            LauncherNotificationHub.dismiss(item.key)
                        },
                ) {
                    VolnaCloseCrossGlyph(size = 7.5.dp, color = MutedFrostText)
                }
            }
        }

        if (item.title.isNotBlank()) {
            Text(
                text = item.title,
                color = primaryText,
                fontSize = 12.4.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (item.text.isNotBlank()) {
            Text(
                text = item.text,
                color = primaryText.copy(alpha = 0.86f),
                fontSize = 11.8.sp,
                lineHeight = 15.2.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            if (kind != VolnaSpamKind.MANUAL_RULE) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(accent.copy(alpha = 0.18f))
                        .border(0.75.dp, accent.copy(alpha = 0.44f), RoundedCornerShape(9.dp))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            VolnaSpamShieldEngine.allowTypeOnScreen(
                                context = context,
                                packageName = item.packageName,
                                kind = kind,
                                sampleItem = item,
                            )
                            Toast.makeText(context, rescuedToastText, Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 8.5.dp, vertical = 4.5.dp),
                ) {
                    Text(
                        text = stringResource(R.string.spam_rescue_type_fmt, shortKindText),
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(primaryText.copy(alpha = 0.08f))
                    .border(0.7.dp, primaryText.copy(alpha = 0.16f), RoundedCornerShape(9.dp))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        VolnaSpamShieldEngine.setAppMode(
                            context = context,
                            packageName = item.packageName,
                            mode = AppSpamFilterMode.ALLOW_ALL,
                        )
                        Toast.makeText(context, rescuedToastText, Toast.LENGTH_SHORT).show()
                    }
                    .padding(horizontal = 8.5.dp, vertical = 4.5.dp),
            ) {
                Text(
                    text = stringResource(R.string.spam_rescue_all_app_fmt, shortApp),
                    color = primaryText.copy(alpha = 0.92f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(primaryText.copy(alpha = 0.055f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        VolnaSpamShieldEngine.rescueSingleNotification(context, item)
                        Toast.makeText(context, rescuedToastText, Toast.LENGTH_SHORT).show()
                    }
                    .padding(horizontal = 8.dp, vertical = 4.5.dp),
            ) {
                Text(
                    text = stringResource(R.string.spam_rescue_one_btn),
                    color = MutedFrostText,
                    fontSize = 10.8.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

/**
 * Calm 1-line micro-prompt surfaced right after the user dismisses 3 promo-suspicious notifications
 * from the same app channel via `×`, offering 1-tap automatic folding into the Spam Capsule.
 */
@Composable
fun VolnaAutoSpamPromptBanner(
    candidate: AutoSpamPromptCandidate?,
    allApps: List<AppEntry>,
    customNames: Map<String, String>,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    if (candidate == null) return
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val shieldTint = Color(0xFFF59E0B)
    val appLabel = remember(candidate.packageName, allApps, customNames) {
        customNames[candidate.packageName]
            ?: allApps.firstOrNull { it.packageName == candidate.packageName }?.label
            ?: candidate.packageName.substringAfterLast('.')
    }
    val pushedToast = stringResource(R.string.spam_pushed_toast_fmt, appLabel)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .specularGlass(RoundedCornerShape(16.dp), accentTint = shieldTint, fillAlpha = 0.62f, cornerRadiusDp = 16.dp)
            .padding(horizontal = 11.dp, vertical = 7.5.dp),
    ) {
        ShieldPrivateGlyph(size = 13.5.dp, color = shieldTint)
        Text(
            text = stringResource(R.string.spam_auto_prompt_fmt, appLabel),
            color = primaryText.copy(alpha = 0.92f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(accent.copy(alpha = 0.22f))
                .border(0.8.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(50))
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    WaveStateRepository.update(context) { st ->
                        val next = VolnaSpamShieldEngine.applyPushTypeToSpam(
                            state = st,
                            packageName = candidate.packageName,
                            kind = candidate.kind,
                        )
                        VolnaSpamShieldEngine.applyDismissAutoPrompt(next, candidate.channelKey)
                    }
                    Toast.makeText(context, pushedToast, Toast.LENGTH_SHORT).show()
                }
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = stringResource(R.string.spam_auto_prompt_yes),
                color = accent,
                fontSize = 11.3.sp,
                fontWeight = FontWeight.Bold,
                softWrap = false,
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(primaryText.copy(alpha = 0.08f))
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    WaveStateRepository.update(context) { st ->
                        VolnaSpamShieldEngine.applyDismissAutoPrompt(st, candidate.channelKey)
                    }
                },
        ) {
            VolnaCloseCrossGlyph(size = 8.dp, color = MutedFrostText)
        }
    }
}

/**
 * Reusable 3-way app spam filter policy selector (`Показывать всё | Умный фильтр | Всё в спам`)
 * used in App Long-Press Context Sheets, the Spam & Channels Studio dialog, and Settings.
 */
@Composable
fun VolnaAppSpamModeSelector(
    packageName: String,
    waveState: WaveLauncherState,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val shieldTint = Color(0xFFF59E0B)
    val currentMode = remember(packageName, waveState.appSpamFilterModes) {
        VolnaSpamShieldEngine.resolveAppMode(packageName, waveState)
    }

    val options = listOf(
        AppSpamFilterMode.ALLOW_ALL to stringResource(R.string.spam_mode_allow_all),
        AppSpamFilterMode.SMART to stringResource(R.string.spam_mode_smart),
        AppSpamFilterMode.SPAM_ALL to stringResource(R.string.spam_mode_spam_all),
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(primaryText.copy(alpha = 0.055f))
            .padding(2.5.dp),
    ) {
        options.forEach { (mode, label) ->
            val selected = currentMode == mode
            val tint = when (mode) {
                AppSpamFilterMode.ALLOW_ALL -> accent
                AppSpamFilterMode.SMART -> primaryText
                AppSpamFilterMode.SPAM_ALL -> shieldTint
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.5.dp))
                    .background(
                        when {
                            !selected -> Color.Transparent
                            mode == AppSpamFilterMode.SMART -> primaryText.copy(alpha = 0.13f)
                            else -> tint.copy(alpha = 0.22f)
                        },
                    )
                    .then(
                        if (selected) {
                            Modifier.border(
                                width = 0.8.dp,
                                color = if (mode == AppSpamFilterMode.SMART) primaryText.copy(alpha = 0.24f) else tint.copy(alpha = 0.52f),
                                shape = RoundedCornerShape(8.5.dp),
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        VolnaSpamShieldEngine.setAppMode(context, packageName, mode)
                    }
                    .padding(vertical = 5.5.dp, horizontal = 4.dp),
            ) {
                Text(
                    text = label,
                    color = when {
                        !selected -> primaryText.copy(alpha = 0.72f)
                        mode == AppSpamFilterMode.SMART -> primaryText
                        else -> tint
                    },
                    fontSize = 11.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                )
            }
        }
    }
}
