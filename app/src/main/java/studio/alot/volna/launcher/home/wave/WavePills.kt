package studio.alot.volna.launcher.home.wave

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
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
import studio.alot.volna.launcher.core.AudioReflexController
import studio.alot.volna.launcher.core.AudioReflexState
import studio.alot.volna.launcher.core.BankTransferKind
import studio.alot.volna.launcher.core.BankTransferShortcuts
import studio.alot.volna.launcher.core.BankTransferTarget
import studio.alot.volna.launcher.core.ClipboardAnalyzer
import studio.alot.volna.launcher.core.NormalizedBankCard
import studio.alot.volna.launcher.home.glass.SearchGlyph
import studio.alot.volna.launcher.core.AiAssistantTarget
import studio.alot.volna.launcher.core.ClipboardInsight
import studio.alot.volna.launcher.core.ConnectedDeviceBridgeState
import studio.alot.volna.launcher.core.ExternalRouters
import studio.alot.volna.launcher.core.HapticsEngine
import studio.alot.volna.launcher.core.LauncherNotificationHub
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import studio.alot.volna.launcher.core.MapGlyphStyle
import studio.alot.volna.launcher.core.MapProviderTarget
import studio.alot.volna.launcher.core.NormalizedLocation
import studio.alot.volna.launcher.core.DeepLinkAppTarget
import studio.alot.volna.launcher.core.EmailClientTarget
import studio.alot.volna.launcher.core.NormalizedEmail
import studio.alot.volna.launcher.core.NormalizedSocialHandle
import studio.alot.volna.launcher.core.SocialHandleTarget
import studio.alot.volna.launcher.core.NormalizedPhone
import studio.alot.volna.launcher.core.PhoneMessengerTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import studio.alot.volna.launcher.core.NowPlayingState
import studio.alot.volna.launcher.core.ResolvedContact
import studio.alot.volna.launcher.core.StickyPinItem
import studio.alot.volna.launcher.core.WaveStateRepository
import studio.alot.volna.launcher.core.openApp
import studio.alot.volna.launcher.core.rememberAppIcon
import studio.alot.volna.launcher.home.glass.CloseGlyph
import studio.alot.volna.launcher.theme.MutedFrostText
import studio.alot.volna.launcher.theme.adaptivePrimaryTextColor
import studio.alot.volna.launcher.plugins.VolnaClipboardPluginActionsRow
import studio.alot.volna.launcher.theme.adaptiveIconJewelFrame
import studio.alot.volna.launcher.theme.ephemeralLiveGlass
import studio.alot.volna.launcher.theme.specularGlass
import kotlinx.coroutines.launch

/**
 * Complete Phone Hub Card (`Позвонить` | `SMS` | `MAX` | `Telegram` | `WhatsApp` | `Контакт`).
 * Includes an explicit `×` close button when [onDismiss] is provided (for the 5-minute Clipboard Pill).
 */
@Composable
private fun EnvelopeMailGlyph(size: androidx.compose.ui.unit.Dp, color: Color) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = (w * 0.115f).coerceAtLeast(1.4.dp.toPx())
        val top = h * 0.20f
        val bot = h * 0.80f
        val left = w * 0.08f
        val right = w * 0.92f
        drawRoundRect(
            color = color,
            topLeft = Offset(left, top),
            size = Size(right - left, bot - top),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
            style = Stroke(width = sw),
        )
        drawLine(
            color = color,
            start = Offset(left + w * 0.05f, top + h * 0.06f),
            end = Offset(w * 0.50f, h * 0.54f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.50f, h * 0.54f),
            end = Offset(right - w * 0.05f, top + h * 0.06f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Smart Email Hub Card for both Clipboard (`WaveClipboardPill`) and Universal Search (`WaveUniversalSearchOverlay`):
 * - Discovers all installed email clients (`Gmail`, `Яндекс Почта`, `Почта Mail.ru`, `Outlook`, `Thunderbird`, `Proton`, `Spark`, etc.)
 *   and offers 1-tap direct compose with the recipient pre-filled, plus Contact lookup/save and 1-tap Copy!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaveEmailHubCard(
    email: NormalizedEmail,
    contact: ResolvedContact? = null,
    accent: Color,
    modifier: Modifier = Modifier,
    isFromClipboard: Boolean = false,
    onOpenSettings: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    onActionTriggered: () -> Unit = {},
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val mailCyan = Color(0xFF38BDF8)
    val shape = RoundedCornerShape(20.dp)
    val appIconPx = with(density) { 18.dp.roundToPx() }
    val waveState by WaveStateRepository.state.collectAsState()

    val emailTargets by produceState<List<Pair<EmailClientTarget, ImageBitmap?>>>(
        initialValue = emptyList(),
        waveState.customNames,
    ) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            ExternalRouters.detectInstalledEmailClients(
                context = context,
                customNames = waveState.customNames,
            ).map { client ->
                val bmp = client.packageName?.let { pkg ->
                    runCatching { pm.getApplicationIcon(pkg).toBitmap(appIconPx, appIconPx).asImageBitmap() }.getOrNull()
                }
                client to bmp
            }
        }
    }

    val headerDisplayName = contact?.displayName?.takeIf { it.isNotBlank() }
        ?: email.headerName.takeIf { it.isNotBlank() }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .ephemeralLiveGlass(shape, accentTint = mailCyan, fillAlpha = 0.74f, cornerRadiusDp = 20.dp)
            .padding(start = 15.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
            .testTag("email-hub-card"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (contact?.avatar != null) {
                Image(
                    bitmap = contact.avatar,
                    contentDescription = contact.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(34.dp).clip(CircleShape),
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(mailCyan.copy(alpha = 0.18f)),
                ) {
                    EnvelopeMailGlyph(size = 15.dp, color = mailCyan)
                }
            }

            Column(Modifier.weight(1f)) {
                if (headerDisplayName != null) {
                    Text(
                        text = headerDisplayName,
                        color = primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = email.address,
                        color = MutedFrostText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Text(
                        text = email.address,
                        color = primaryText,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.email_send_via_header),
                        color = MutedFrostText,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                    )
                }
            }

            if (onOpenSettings != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onOpenSettings()
                        },
                ) {
                    SlidersVectorGlyph(size = 13.dp, color = primaryText)
                }
            }
            if (onDismiss != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onDismiss()
                        }
                        .testTag("email-clipboard-close-btn"),
                ) {
                    CloseGlyph(size = 10.dp, color = primaryText)
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            emailTargets.forEach { (clientTarget, iconBmp) ->
                val tintColor = Color(clientTarget.brandColorArgb)
                PhoneActionChip(
                    label = clientTarget.label,
                    tag = clientTarget.testTag,
                    tint = tintColor,
                    glyph = {
                        if (iconBmp != null) {
                            Image(
                                bitmap = iconBmp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)),
                            )
                        } else {
                            EnvelopeMailGlyph(size = 14.dp, color = tintColor)
                        }
                    },
                ) {
                    ExternalRouters.composeEmailInClient(context, clientTarget, email)
                    onActionTriggered()
                }
            }

            PhoneActionChip(
                label = stringResource(R.string.phone_contact),
                tag = "email-hub-contact",
                tint = accent,
                glyph = { UserContactGlyph(size = 14.dp, color = primaryText) },
            ) {
                ExternalRouters.openOrSaveEmailContact(context, email, contact)
                onActionTriggered()
            }

            if (!isFromClipboard) {
                PhoneActionChip(
                    label = stringResource(R.string.email_copy_action),
                    tag = "email-hub-copy",
                    tint = mailCyan,
                    glyph = { EnvelopeMailGlyph(size = 13.5.dp, color = mailCyan) },
                ) {
                    HapticsEngine.stage1Snap(context)
                    ClipboardAnalyzer.copyInternal(context, "Email", email.address)
                    Toast.makeText(context, context.getString(R.string.copied, email.address), Toast.LENGTH_SHORT).show()
                    onActionTriggered()
                }
            }
        }
    }
}

@Composable
private fun AtHandleVectorGlyph(size: androidx.compose.ui.unit.Dp, color: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = (s * 0.115f).coerceAtLeast(1.4.dp.toPx())
        val c = Offset(s * 0.50f, s * 0.50f)
        // Outer '@' arc
        drawArc(
            color = color,
            startAngle = 35f,
            sweepAngle = 295f,
            useCenter = false,
            topLeft = Offset(s * 0.10f, s * 0.10f),
            size = Size(s * 0.80f, s * 0.80f),
            style = Stroke(width = sw, cap = StrokeCap.Round),
        )
        // Inner 'a' loop
        drawCircle(
            color = color,
            radius = s * 0.19f,
            center = c,
            style = Stroke(width = sw),
        )
        // Right tail connecting inner 'a' to outer hook
        drawLine(
            color = color,
            start = Offset(s * 0.69f, s * 0.34f),
            end = Offset(s * 0.69f, s * 0.62f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Smart `@username` Social & Messenger Handle Hub Card for both Clipboard and Universal Search:
 * - Discovers installed supported messengers & social networks (`Telegram`, `ВКонтакте`, `VK Мессенджер`,
 *   `X (Twitter)`, `Instagram`, `Facebook`, `Messenger`, `Threads`, `TikTok`, `YouTube`, `GitHub`, `Twitch`, `Reddit`)
 *   and opens `@username` directly via native deep-link or profile URL!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaveSocialHandleHubCard(
    handle: NormalizedSocialHandle,
    accent: Color,
    modifier: Modifier = Modifier,
    isFromClipboard: Boolean = false,
    onOpenSettings: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    onActionTriggered: () -> Unit = {},
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val handleViolet = Color(0xFF818CF8)
    val shape = RoundedCornerShape(20.dp)
    val appIconPx = with(density) { 18.dp.roundToPx() }
    val waveState by WaveStateRepository.state.collectAsState()

    val socialTargets by produceState<List<Pair<SocialHandleTarget, ImageBitmap?>>>(
        initialValue = emptyList(),
        handle.username,
        waveState.customNames,
    ) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            ExternalRouters.detectSocialHandleTargets(
                context = context,
                handle = handle,
                customNames = waveState.customNames,
            ).map { target ->
                val bmp = target.packageName?.let { pkg ->
                    runCatching { pm.getApplicationIcon(pkg).toBitmap(appIconPx, appIconPx).asImageBitmap() }.getOrNull()
                }
                target to bmp
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .ephemeralLiveGlass(shape, accentTint = handleViolet, fillAlpha = 0.74f, cornerRadiusDp = 20.dp)
            .padding(start = 15.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
            .testTag("social-handle-hub-card"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(handleViolet.copy(alpha = 0.18f)),
            ) {
                AtHandleVectorGlyph(size = 15.5.dp, color = handleViolet)
            }

            Column(Modifier.weight(1f)) {
                Text(
                    text = handle.handleWithAt,
                    color = primaryText,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.social_handle_open_in_header),
                    color = MutedFrostText,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (onOpenSettings != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onOpenSettings()
                        },
                ) {
                    SlidersVectorGlyph(size = 13.dp, color = primaryText)
                }
            }
            if (onDismiss != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onDismiss()
                        }
                        .testTag("handle-clipboard-close-btn"),
                ) {
                    CloseGlyph(size = 10.dp, color = primaryText)
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            socialTargets.forEach { (target, iconBmp) ->
                val tintColor = Color(target.brandColorArgb)
                PhoneActionChip(
                    label = target.label,
                    tag = target.testTag,
                    tint = tintColor,
                    glyph = {
                        if (iconBmp != null) {
                            Image(
                                bitmap = iconBmp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)),
                            )
                        } else {
                            SendPlaneVectorGlyph(size = 13.5.dp, color = tintColor)
                        }
                    },
                ) {
                    ExternalRouters.openSocialHandleTarget(context, target, handle)
                    onActionTriggered()
                }
            }

            if (!isFromClipboard) {
                PhoneActionChip(
                    label = stringResource(R.string.email_copy_action),
                    tag = "handle-hub-copy",
                    tint = accent,
                    glyph = { AtHandleVectorGlyph(size = 13.5.dp, color = accent) },
                ) {
                    HapticsEngine.stage1Snap(context)
                    ClipboardAnalyzer.copyInternal(context, "Handle", handle.handleWithAt)
                    Toast.makeText(context, context.getString(R.string.copied, handle.handleWithAt), Toast.LENGTH_SHORT).show()
                    onActionTriggered()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WavePhoneHubCard(
    phone: NormalizedPhone,
    contact: ResolvedContact?,
    accent: Color,
    modifier: Modifier = Modifier,
    isFromClipboard: Boolean = false,
    onOpenSettings: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    onActionTriggered: () -> Unit = {},
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val shape = RoundedCornerShape(20.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .ephemeralLiveGlass(shape, accentTint = Color(0xFF0EA5E9), fillAlpha = 0.74f, cornerRadiusDp = 20.dp)
            .padding(start = 15.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
            .testTag("phone-hub-card"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (contact?.avatar != null) {
                Image(
                    bitmap = contact.avatar,
                    contentDescription = contact.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(34.dp).clip(CircleShape),
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                ) {
                    PhoneVectorGlyph(size = 15.dp, color = accent)
                }
            }
            Column(Modifier.weight(1f)) {
                if (contact != null) {
                    Text(
                        text = stringResource(R.string.contact_header_named, contact.displayName),
                        color = primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = phone.displayFormatted,
                        color = MutedFrostText,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                } else {
                    Text(
                        text = phone.displayFormatted,
                        color = primaryText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }

            if (onOpenSettings != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onOpenSettings()
                        }
                        .testTag("clip-open-settings-btn"),
                ) {
                    SlidersVectorGlyph(size = 13.dp, color = primaryText)
                }
            }
            if (onDismiss != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onDismiss()
                        }
                        .testTag("clipboard-close-btn"),
                ) {
                    CloseGlyph(size = 10.dp, color = primaryText)
                }
            }
        }

        val waveState by WaveStateRepository.state.collectAsState()
        val density = LocalDensity.current
        val msgIconPx = with(density) { 18.dp.roundToPx() }
        val messengerTargets by produceState<List<PhoneMessengerTarget>>(
            initialValue = emptyList(),
            waveState.phoneMessengerPackages,
            waveState.phoneAppsCustomized,
            waveState.customNames,
        ) {
            value = withContext(Dispatchers.IO) {
                ExternalRouters.detectActivePhoneMessengers(
                    context = context,
                    selectedPackages = waveState.phoneMessengerPackages,
                    customized = waveState.phoneAppsCustomized,
                    customNames = waveState.customNames,
                )
            }
        }

        val clipReact = waveState.clipboardReactions
        if (!isFromClipboard || clipReact.phoneActions) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            if ("call" in waveState.phoneSystemActions) {
                PhoneActionChip(
                    label = stringResource(R.string.phone_call),
                    tag = "phone-hub-call",
                    tint = Color(0xFF81C784),
                    glyph = { PhoneVectorGlyph(size = 14.dp, color = Color(0xFFA5D6A7)) },
                ) {
                    ExternalRouters.dialPhone(context, phone)
                    onActionTriggered()
                }
            }
            if ("sms" in waveState.phoneSystemActions) {
                PhoneActionChip(
                    label = stringResource(R.string.phone_sms),
                    tag = "phone-hub-sms",
                    tint = Color(0xFF90CAF9),
                    glyph = { SmsVectorGlyph(size = 14.dp, color = Color(0xFFBBDEFB)) },
                ) {
                    ExternalRouters.sendSms(context, phone)
                    onActionTriggered()
                }
            }
            messengerTargets.forEach { msgTarget ->
                val tintColor = Color(msgTarget.brandColorArgb)
                val msgIconBmp by produceState<ImageBitmap?>(null, msgTarget.packageName) {
                    val pkg = msgTarget.packageName
                    value = if (pkg != null) {
                        withContext(Dispatchers.IO) {
                            runCatching {
                                context.packageManager.getApplicationIcon(pkg).toBitmap(msgIconPx, msgIconPx).asImageBitmap()
                            }.getOrNull()
                        }
                    } else {
                        null
                    }
                }
                PhoneActionChip(
                    label = msgTarget.label,
                    tag = msgTarget.testTag,
                    tint = tintColor,
                    glyph = {
                        if (msgIconBmp != null) {
                            Image(
                                bitmap = msgIconBmp!!,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp).clip(RoundedCornerShape(4.dp)),
                            )
                        } else {
                            SendPlaneVectorGlyph(size = 13.dp, color = tintColor)
                        }
                    },
                ) {
                    ExternalRouters.openPhoneInMessengerTarget(context, msgTarget, phone)
                    onActionTriggered()
                }
            }
            if ("contact" in waveState.phoneSystemActions) {
                PhoneActionChip(
                    label = stringResource(R.string.phone_contact),
                    tag = "phone-hub-contact",
                    tint = accent,
                    glyph = { UserContactGlyph(size = 14.dp, color = primaryText) },
                ) {
                    ExternalRouters.openOrSaveContact(context, phone, contact)
                    onActionTriggered()
                }
            }
        }

        }

        val phoneBankTargets by produceState<List<Pair<BankTransferTarget, ImageBitmap?>>>(
            initialValue = emptyList(),
            waveState.customNames,
            clipReact.phoneBankTransfers,
            clipReact.disabledBankPackages,
        ) {
            value = if (!clipReact.phoneBankTransfers) {
                emptyList()
            } else {
                withContext(Dispatchers.IO) {
                    val pm = context.packageManager
                    BankTransferShortcuts.detectTransferTargets(
                        context = context,
                        kind = BankTransferKind.BY_PHONE,
                        customNames = waveState.customNames,
                        disabledPackages = clipReact.disabledBankPackages,
                    ).map { target ->
                        val bmp = runCatching {
                            pm.getApplicationIcon(target.packageName).toBitmap(msgIconPx, msgIconPx).asImageBitmap()
                        }.getOrNull()
                        target to bmp
                    }
                }
            }
        }

        if (phoneBankTargets.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = stringResource(R.string.phone_bank_transfer_header),
                    color = MutedFrostText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    phoneBankTargets.forEach { (bankTarget, iconBmp) ->
                        val bankTint = Color(bankTarget.brandColorArgb)
                        val chipText = if (
                            bankTarget.shortcutLabel.isNotBlank() &&
                            !bankTarget.shortcutLabel.equals(bankTarget.bankLabel, ignoreCase = true) &&
                            bankTarget.shortcutLabel.length <= 18
                        ) {
                            "${bankTarget.bankLabel} · ${bankTarget.shortcutLabel}"
                        } else {
                            bankTarget.bankLabel
                        }
                        PhoneActionChip(
                            label = chipText,
                            tag = bankTarget.testTag,
                            tint = bankTint,
                            glyph = {
                                if (iconBmp != null) {
                                    Image(
                                        bitmap = iconBmp,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp).clip(RoundedCornerShape(4.dp)),
                                    )
                                } else {
                                    BankCardVectorGlyph(size = 13.5.dp, color = bankTint)
                                }
                            },
                        ) {
                            BankTransferShortcuts.launchTransferTarget(
                                context = context,
                                target = bankTarget,
                                numberToCopy = phone.e164,
                                isCard = false,
                            )
                            onActionTriggered()
                        }
                    }
                }
            }
        }
    }
}

/**
 * Bank Card Transfer Hub Card (`Перевести на карту`):
 * - Shown automatically when a valid Luhn-checked bank card number (`Мир`, `Visa`, `Mastercard`, `UnionPay`, etc.)
 *   is copied or typed in Universal Search AND at least one installed banking app exposes a card-transfer quick shortcut!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaveBankCardHubCard(
    card: NormalizedBankCard,
    accent: Color,
    modifier: Modifier = Modifier,
    onOpenSettings: (() -> Unit)? = null,
    onDismiss: (() -> Unit)? = null,
    onActionTriggered: () -> Unit = {},
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val iconPx = with(density) { 18.dp.roundToPx() }
    val waveState by WaveStateRepository.state.collectAsState()
    val clipReact = waveState.clipboardReactions
    if (!clipReact.bankCardTransfers) return

    val bankTargetsState by produceState<Pair<Boolean, List<Pair<BankTransferTarget, ImageBitmap?>>>>(
        initialValue = false to emptyList(),
        waveState.customNames,
        clipReact.bankCardTransfers,
        clipReact.disabledBankPackages,
    ) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val list = BankTransferShortcuts.detectTransferTargets(
                context = context,
                kind = BankTransferKind.BY_CARD,
                customNames = waveState.customNames,
                disabledPackages = clipReact.disabledBankPackages,
            ).map { target ->
                val bmp = runCatching {
                    pm.getApplicationIcon(target.packageName).toBitmap(iconPx, iconPx).asImageBitmap()
                }.getOrNull()
                target to bmp
            }
            true to list
        }
    }

    val loaded = bankTargetsState.first
    val cardBankTargets = bankTargetsState.second
    // Only render when at least one installed bank provides a card-transfer quick shortcut!
    if (!loaded || cardBankTargets.isEmpty()) return

    val cardEmerald = Color(0xFF26A69A)
    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = modifier
            .fillMaxWidth()
            .ephemeralLiveGlass(RoundedCornerShape(20.dp), accentTint = cardEmerald, fillAlpha = 0.74f, cornerRadiusDp = 20.dp)
            .padding(start = 15.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
            .testTag("bank-card-hub-card"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(cardEmerald.copy(alpha = 0.18f)),
            ) {
                BankCardVectorGlyph(size = 16.dp, color = cardEmerald)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = card.formattedGroups,
                    color = primaryText,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (card.networkName.isNotBlank()) {
                        stringResource(R.string.bank_card_badge_fmt, card.networkName)
                    } else {
                        stringResource(R.string.bank_card_badge_generic)
                    },
                    color = MutedFrostText,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                )
            }
            if (onOpenSettings != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onOpenSettings()
                        },
                ) {
                    SlidersVectorGlyph(size = 13.dp, color = primaryText)
                }
            }
            if (onDismiss != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onDismiss()
                        },
                ) {
                    CloseGlyph(size = 10.dp, color = primaryText)
                }
            }
        }

        Text(
            text = stringResource(R.string.bank_card_transfer_header),
            color = MutedFrostText,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            cardBankTargets.forEach { (bankTarget, iconBmp) ->
                val bankTint = Color(bankTarget.brandColorArgb)
                val chipText = if (
                    bankTarget.shortcutLabel.isNotBlank() &&
                    !bankTarget.shortcutLabel.equals(bankTarget.bankLabel, ignoreCase = true) &&
                    bankTarget.shortcutLabel.length <= 18
                ) {
                    "${bankTarget.bankLabel} · ${bankTarget.shortcutLabel}"
                } else {
                    bankTarget.bankLabel
                }
                PhoneActionChip(
                    label = chipText,
                    tag = bankTarget.testTag,
                    tint = bankTint,
                    glyph = {
                        if (iconBmp != null) {
                            Image(
                                bitmap = iconBmp,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp).clip(RoundedCornerShape(4.dp)),
                            )
                        } else {
                            BankCardVectorGlyph(size = 13.5.dp, color = bankTint)
                        }
                    },
                ) {
                    BankTransferShortcuts.launchTransferTarget(
                        context = context,
                        target = bankTarget,
                        numberToCopy = card.digits,
                        isCard = true,
                    )
                    onActionTriggered()
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClipboardWebSearchActionRow(
    queryText: String,
    accent: Color,
    onActionDone: () -> Unit,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val waveState by WaveStateRepository.state.collectAsState()
    val anonEngines = remember(waveState.searchAnonEngines) {
        ExternalRouters.resolveActiveAnonSearchEngines(waveState.searchAnonEngines)
    }

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f))
                .border(0.75.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(12.dp))
                .clickable {
                    ExternalRouters.searchNormallyInBrowser(context, queryText)
                    onActionDone()
                }
                .padding(horizontal = 11.dp, vertical = 7.dp)
                .testTag("clip-web-search-normal"),
        ) {
            SearchGlyph(size = 12.5.dp, color = accent)
            Text(
                text = stringResource(R.string.web_search_normal_btn),
                color = primaryText,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }

        anonEngines.forEach { engine ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(primaryText.copy(alpha = 0.07f))
                    .border(0.75.dp, primaryText.copy(alpha = 0.13f), RoundedCornerShape(12.dp))
                    .clickable {
                        ExternalRouters.openAnonSearchEngine(context, engine, queryText)
                        onActionDone()
                    }
                    .padding(horizontal = 10.dp, vertical = 7.dp)
                    .testTag("clip-${engine.testTag}"),
            ) {
                SearchGlyph(size = 11.5.dp, color = MutedFrostText)
                Text(
                    text = engine.defaultLabel,
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun BankCardVectorGlyph(size: androidx.compose.ui.unit.Dp = 15.dp, color: Color) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.11f
        drawRoundRect(
            color = color,
            topLeft = Offset(s * 0.08f, s * 0.20f),
            size = Size(s * 0.84f, s * 0.60f),
            cornerRadius = CornerRadius(s * 0.12f),
            style = Stroke(sw),
        )
        drawLine(
            color = color,
            start = Offset(s * 0.10f, s * 0.40f),
            end = Offset(s * 0.90f, s * 0.40f),
            strokeWidth = sw * 1.15f,
        )
        drawLine(
            color = color,
            start = Offset(s * 0.22f, s * 0.62f),
            end = Offset(s * 0.46f, s * 0.62f),
            strokeWidth = sw,
            cap = StrokeCap.Round,
        )
    }
}


/**
 * Dynamic Popular Maps & OpenStreetMap Hub Card:
 * - Automatically detects every installed map / OSM app on the phone (Yandex Maps, Yandex Navigator, 2GIS,
 *   Google Maps, Organic Maps, MAPS.ME, OsmAnd, Waze, Mapy.cz, Guru Maps, Magic Earth, HERE WeGo, Petal Maps,
 *   Locus Map, Sygic, plus any other installed `geo:`-capable app!).
 * - Distinguishes every button both visually by its real rounded app icon (or tailored geometric glyph) AND by
 *   its signature brand color palette (translucent pill tint + 1dp colored hairline border + accent dot).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaveLocationHubCard(
    location: NormalizedLocation,
    accent: Color,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null,
    onActionTriggered: () -> Unit = {},
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val iconPx = with(density) { 20.dp.roundToPx() }
    val shape = RoundedCornerShape(20.dp)

    val waveState by WaveStateRepository.state.collectAsState()
    val targetsAndIcons by produceState<Pair<List<MapProviderTarget>, Map<String, ImageBitmap>>>(
        initialValue = emptyList<MapProviderTarget>() to emptyMap(),
        iconPx,
        waveState.selectedMapPackages,
        waveState.mapAppsCustomized,
        waveState.customNames,
    ) {
        value = withContext(Dispatchers.IO) {
            val targets = ExternalRouters.detectActiveMapTargets(
                context = context,
                selectedPackages = waveState.selectedMapPackages,
                customized = waveState.mapAppsCustomized,
                customNames = waveState.customNames,
            )
            val pm = context.packageManager
            val icons = LinkedHashMap<String, ImageBitmap>(targets.size)
            for (t in targets) {
                val pkg = t.packageName ?: continue
                val bmp = runCatching {
                    pm.getApplicationIcon(pkg).toBitmap(iconPx, iconPx).asImageBitmap()
                }.getOrNull()
                if (bmp != null) icons[t.id] = bmp
            }
            targets to icons
        }
    }

    val targets = targetsAndIcons.first
    val mapIcons = targetsAndIcons.second

    Column(
        modifier = modifier
            .fillMaxWidth()
            .ephemeralLiveGlass(shape, accentTint = Color(0xFFF59E0B), fillAlpha = 0.74f, cornerRadiusDp = 20.dp)
            .padding(start = 15.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
            .testTag("location-hub-card"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f)),
            ) {
                MapPinVectorGlyph(size = 16.dp, color = accent)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = location.displayTitle,
                    color = primaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        if (location.isCoordinates) R.string.location_coordinates_badge else R.string.location_address_badge,
                    ),
                    color = MutedFrostText,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                )
            }

            if (onDismiss != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onDismiss()
                        }
                        .testTag("clipboard-location-close-btn"),
                ) {
                    CloseGlyph(size = 10.dp, color = primaryText)
                }
            }
        }

        if (targets.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                targets.forEach { target ->
                    MapProviderChip(
                        target = target,
                        appIcon = mapIcons[target.id],
                        primaryText = primaryText,
                    ) {
                        ExternalRouters.openInMapTarget(context, target, location)
                        onActionTriggered()
                    }
                }
            }
        }
    }
}

@Composable
private fun MapProviderChip(
    target: MapProviderTarget,
    appIcon: ImageBitmap?,
    primaryText: Color,
    onClick: () -> Unit,
) {
    val brandColor = Color(target.brandColorArgb)
    val chipShape = RoundedCornerShape(13.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .clip(chipShape)
            .background(brandColor.copy(alpha = 0.17f))
            .border(width = 1.dp, color = brandColor.copy(alpha = 0.46f), shape = chipShape)
            .clickable(onClick = onClick)
            .padding(start = 7.dp, end = 10.dp, top = 6.dp, bottom = 6.dp)
            .testTag(target.testTag),
    ) {
        if (appIcon != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(21.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(primaryText.copy(alpha = 0.08f)),
            ) {
                Image(
                    bitmap = appIcon,
                    contentDescription = target.label,
                    modifier = Modifier.size(19.dp).clip(RoundedCornerShape(5.dp)),
                )
            }
        } else {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(21.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brandColor.copy(alpha = 0.24f)),
            ) {
                when (target.glyphStyle) {
                    MapGlyphStyle.PIN -> MapPinVectorGlyph(size = 13.5.dp, color = brandColor)
                    MapGlyphStyle.NAV_ARROW -> MapNavArrowVectorGlyph(size = 13.5.dp, color = brandColor)
                    MapGlyphStyle.LAYERS_OSM -> MapLayersOsmVectorGlyph(size = 13.5.dp, color = brandColor)
                    MapGlyphStyle.COMPASS -> MapCompassVectorGlyph(size = 13.5.dp, color = brandColor)
                }
            }
        }

        Text(
            text = target.label,
            color = primaryText,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )

        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(brandColor),
        )
    }
}

@Composable
private fun PhoneActionChip(
    label: String,
    tag: String,
    tint: Color,
    glyph: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    val primaryText = adaptivePrimaryTextColor()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = 0.16f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp)
            .testTag(tag),
    ) {
        glyph()
        Text(
            text = label,
            color = primaryText,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

/**
 * Smart Foreground Clipboard Action Pill:
 * Stays visible for **5 minutes** or until closed via the `×` button (or horizontal swipe).
 * Re-copying the same phone number / text generates a fresh `clipKey` so it always reappears!
 */
@Composable
fun WaveClipboardPill(
    insight: ClipboardInsight?,
    accent: Color,
    insideHorizontalPager: Boolean = false,
    onOpenClipboardSettings: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val waveState by WaveStateRepository.state.collectAsState()
    val clipReact = waveState.clipboardReactions
    val connectedBridge by LauncherNotificationHub.connectedDeviceBridge.collectAsState()
    val canPushKde = clipReact.kdeConnectPush && connectedBridge != null

    val shouldShowInsight = remember(insight, clipReact, canPushKde) {
        if (insight == null || !clipReact.enabled) {
            false
        } else {
            when (insight) {
                is ClipboardInsight.BankCard -> clipReact.bankCardTransfers
                is ClipboardInsight.Phone -> clipReact.phoneActions || clipReact.phoneBankTransfers || canPushKde
                is ClipboardInsight.Email -> clipReact.emails || canPushKde
                is ClipboardInsight.SocialHandle -> clipReact.socialHandles || canPushKde
                is ClipboardInsight.Location -> clipReact.locations || canPushKde
                is ClipboardInsight.Url -> clipReact.links || canPushKde
                is ClipboardInsight.TextSnippet -> clipReact.textAiAssistants || clipReact.textWebSearch || canPushKde
            }
        }
    }

    AnimatedVisibility(
        visible = shouldShowInsight && insight != null,
        enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
        exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
    ) {
        val current = insight ?: return@AnimatedVisibility
        val offsetX = remember(current.clipKey) { Animatable(0f) }
        val dismissPx = with(density) { 96.dp.toPx() }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = offsetX.value
                    alpha = (1f - kotlin.math.abs(offsetX.value) / (dismissPx * 1.6f)).coerceIn(0.2f, 1f)
                }
                .pointerInput(current.clipKey, insideHorizontalPager) {
                    if (insideHorizontalPager) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            if (kotlin.math.abs(offsetX.value) >= dismissPx) {
                                HapticsEngine.stage1Snap(context)
                                ClipboardAnalyzer.dismissCurrent()
                            } else {
                                scope.launch { offsetX.animateTo(0f, waveSpring()) }
                            }
                        },
                        onDragCancel = { scope.launch { offsetX.animateTo(0f, waveSpring()) } },
                    ) { change, dragAmount ->
                        change.consume()
                        scope.launch { offsetX.snapTo(offsetX.value + dragAmount) }
                    }
                }
                .testTag("clipboard-pill"),
        ) {
            Column(Modifier.fillMaxWidth()) {
                when (current) {
                is ClipboardInsight.BankCard -> {
                    WaveBankCardHubCard(
                        card = current.card,
                        accent = accent,
                        onOpenSettings = onOpenClipboardSettings,
                        onDismiss = { ClipboardAnalyzer.dismissCurrent() },
                        onActionTriggered = { ClipboardAnalyzer.dismissCurrent() },
                    )
                }

                is ClipboardInsight.Phone -> {
                    if (clipReact.phoneActions || clipReact.phoneBankTransfers) {
                        WavePhoneHubCard(
                            phone = current.phone,
                            contact = current.contact,
                            accent = accent,
                            isFromClipboard = true,
                            onOpenSettings = onOpenClipboardSettings,
                            onDismiss = { ClipboardAnalyzer.dismissCurrent() },
                            onActionTriggered = { ClipboardAnalyzer.dismissCurrent() },
                        )
                    }
                }

                is ClipboardInsight.Email -> {
                    if (clipReact.emails) {
                        WaveEmailHubCard(
                            email = current.email,
                            contact = current.contact,
                            accent = accent,
                            isFromClipboard = true,
                            onOpenSettings = onOpenClipboardSettings,
                            onDismiss = { ClipboardAnalyzer.dismissCurrent() },
                            onActionTriggered = { ClipboardAnalyzer.dismissCurrent() },
                        )
                    }
                }

                is ClipboardInsight.SocialHandle -> {
                    if (clipReact.socialHandles) {
                        WaveSocialHandleHubCard(
                            handle = current.handle,
                            accent = accent,
                            isFromClipboard = true,
                            onOpenSettings = onOpenClipboardSettings,
                            onDismiss = { ClipboardAnalyzer.dismissCurrent() },
                            onActionTriggered = { ClipboardAnalyzer.dismissCurrent() },
                        )
                    }
                }

                is ClipboardInsight.Location -> {
                    if (clipReact.locations) {
                        WaveLocationHubCard(
                            location = current.location,
                            accent = accent,
                            onDismiss = { ClipboardAnalyzer.dismissCurrent() },
                            onActionTriggered = { ClipboardAnalyzer.dismissCurrent() },
                        )
                    }
                }

                is ClipboardInsight.Url -> {
                    if (clipReact.links) {
                        val pathTail = remember(current.url) {
                            ClipboardAnalyzer.extractUrlFromText(current.url)?.pathPreview.orEmpty()
                        }
                        WaveLinkHubCard(
                            url = current.url,
                            domain = current.domain,
                            pathPreview = pathTail,
                            accent = accent,
                            onDismiss = { ClipboardAnalyzer.dismissCurrent() },
                            onActionTriggered = { ClipboardAnalyzer.dismissCurrent() },
                        )
                    }
                }

                is ClipboardInsight.TextSnippet -> {
                    if (clipReact.textAiAssistants || clipReact.textWebSearch) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .ephemeralLiveGlass(RoundedCornerShape(20.dp), accentTint = Color(0xFF6366F1), fillAlpha = 0.72f, cornerRadiusDp = 20.dp)
                                .padding(start = 15.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = current.preview,
                                    color = MutedFrostText,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Spacer(Modifier.width(6.dp))
                                if (onOpenClipboardSettings != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(primaryText.copy(alpha = 0.08f))
                                            .clickable {
                                                HapticsEngine.stage1Snap(context)
                                                onOpenClipboardSettings()
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        SlidersVectorGlyph(size = 13.dp, color = primaryText)
                                    }
                                    Spacer(Modifier.width(6.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(primaryText.copy(alpha = 0.08f))
                                        .clickable {
                                            HapticsEngine.stage1Snap(context)
                                            ClipboardAnalyzer.dismissCurrent()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CloseGlyph(size = 10.dp, color = primaryText)
                                }
                            }
                            if (clipReact.textAiAssistants) {
                                DualAiActionRow(
                                    promptText = current.fullText,
                                    onActionDone = { ClipboardAnalyzer.dismissCurrent() },
                                )
                            }
                            if (clipReact.textWebSearch) {
                                ClipboardWebSearchActionRow(
                                    queryText = current.fullText,
                                    accent = accent,
                                    onActionDone = { ClipboardAnalyzer.dismissCurrent() },
                                )
                            }
                        }
                    }
                }
            }
                if (canPushKde && connectedBridge != null) {
                    val rawClipPayload = when (current) {
                        is ClipboardInsight.BankCard -> current.card.digits
                        is ClipboardInsight.Phone -> current.phone.e164
                        is ClipboardInsight.Email -> current.email.address
                        is ClipboardInsight.SocialHandle -> current.handle.handleWithAt
                        is ClipboardInsight.Location -> current.location.rawQuery
                        is ClipboardInsight.Url -> current.url
                        is ClipboardInsight.TextSnippet -> current.fullText
                    }
                    Spacer(Modifier.size(6.dp))
                    WaveKdeConnectClipboardBridgePill(
                        bridge = connectedBridge!!,
                        rawText = rawClipPayload,
                        onSent = { ClipboardAnalyzer.dismissCurrent() },
                    )
                }
                VolnaClipboardPluginActionsRow(insight = current, accent = accent)
            }
        }
    }
}

@Composable
fun WaveKdeConnectClipboardBridgePill(
    bridge: ConnectedDeviceBridgeState,
    rawText: String,
    modifier: Modifier = Modifier,
    onSent: () -> Unit = {},
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val kdeCyan = Color(0xFF4DD0E1)
    val defaultDevice = stringResource(R.string.kde_connected_default_device)
    val targetLabel = bridge.deviceName?.takeIf { it.isNotBlank() } ?: defaultDevice

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxWidth()
            .ephemeralLiveGlass(RoundedCornerShape(16.dp), accentTint = kdeCyan, fillAlpha = 0.70f, cornerRadiusDp = 16.dp)
            .clickable {
                HapticsEngine.stage1Snap(context)
                LauncherNotificationHub.sendClipboardToConnectedBridge(context, bridge, rawText)
                Toast.makeText(
                    context,
                    context.getString(R.string.kde_clipboard_sent_toast, targetLabel),
                    Toast.LENGTH_SHORT,
                ).show()
                onSent()
            }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("kde-send-clipboard-pill"),
    ) {
        LaptopBridgeVectorGlyph(size = 16.dp, color = kdeCyan)
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.kde_send_clipboard_to_fmt, targetLabel),
            color = primaryText,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun WaveKdeConnectBottomBridgeCard(
    app: AppEntry,
    displayLabel: String,
    bridge: ConnectedDeviceBridgeState,
    iconSizeDp: Int,
    accent: Color,
    onHideFromBottom: () -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()
    val kdeTint = Color(0xFF4DD0E1)
    val effectiveIconDp = iconSizeDp.coerceIn(36, 50)
    val iconPx = with(density) { effectiveIconDp.dp.roundToPx() }
    val iconBmp = rememberAppIcon(app, iconPx)
    val headerTitle = if (!bridge.deviceName.isNullOrBlank()) {
        "$displayLabel · ${bridge.deviceName}"
    } else {
        displayLabel
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .ephemeralLiveGlass(RoundedCornerShape(20.dp), accentTint = kdeTint, fillAlpha = 0.70f, cornerRadiusDp = 20.dp)
            .combinedClickable(
                onClick = {
                    HapticsEngine.stage1Snap(context)
                    LauncherNotificationHub.fireNotificationClick(
                        context = context,
                        intent = bridge.contentIntent,
                        notificationKey = bridge.key,
                        fallbackPackage = app.packageName,
                    )
                },
                onLongClick = {
                    HapticsEngine.stage1Snap(context)
                    onLongPressApp(app)
                },
            )
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("kde-bottom-bridge-card"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(effectiveIconDp.dp)
                    .adaptiveIconJewelFrame(RoundedCornerShape((effectiveIconDp * 0.30f).coerceIn(11f, 15f).dp), kdeTint),
            ) {
                iconBmp?.let {
                    Image(
                        bitmap = it,
                        contentDescription = displayLabel,
                        modifier = Modifier.matchParentSize(),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headerTitle,
                    color = primaryText,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (bridge.statusLine.isNotBlank() && !bridge.statusLine.equals(bridge.deviceName, ignoreCase = true)) {
                    Text(
                        text = bridge.statusLine,
                        color = MutedFrostText,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(primaryText.copy(alpha = 0.08f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        onHideFromBottom()
                    }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("kde-hide-bottom-btn"),
            ) {
                Text(
                    text = stringResource(R.string.hide_bottom_notif_btn),
                    color = MutedFrostText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        if (bridge.sendFilesIntent != null || bridge.sendClipboardIntent != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (bridge.sendFilesIntent != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(13.dp))
                            .background(kdeTint.copy(alpha = 0.18f))
                            .border(0.75.dp, kdeTint.copy(alpha = 0.40f), RoundedCornerShape(13.dp))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                LauncherNotificationHub.fireActionClick(context, bridge.sendFilesIntent)
                            }
                            .padding(horizontal = 7.dp, vertical = 9.dp)
                            .testTag("kde-action-send-files"),
                    ) {
                        OpenExternalLinkGlyph(size = 12.5.dp, color = kdeTint)
                        Spacer(Modifier.width(4.5.dp))
                        Text(
                            text = stringResource(R.string.kde_send_files_short),
                            color = primaryText,
                            fontSize = 11.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (bridge.sendClipboardIntent != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(13.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .border(0.75.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(13.dp))
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                LauncherNotificationHub.fireActionClick(context, bridge.sendClipboardIntent)
                                val targetLabel = bridge.deviceName?.takeIf { it.isNotBlank() }
                                    ?: context.getString(R.string.kde_connected_default_device)
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.kde_clipboard_sent_toast, targetLabel),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                            .padding(horizontal = 7.dp, vertical = 9.dp)
                            .testTag("kde-action-send-clipboard"),
                    ) {
                        LaptopBridgeVectorGlyph(size = 13.dp, color = accent)
                        Spacer(Modifier.width(4.5.dp))
                        Text(
                            text = stringResource(R.string.kde_send_clipboard_short),
                            color = primaryText,
                            fontSize = 11.8.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LaptopBridgeVectorGlyph(size: androidx.compose.ui.unit.Dp = 15.dp, color: Color = Color.White) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val sw = s * 0.105f
        drawRoundRect(
            color = color,
            topLeft = Offset(s * 0.16f, s * 0.18f),
            size = Size(s * 0.68f, s * 0.48f),
            cornerRadius = CornerRadius(s * 0.08f),
            style = Stroke(sw),
        )
        drawLine(
            color = color,
            start = Offset(s * 0.08f, s * 0.78f),
            end = Offset(s * 0.92f, s * 0.78f),
            strokeWidth = sw * 1.15f,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
fun DualAiActionRow(
    promptText: String,
    modifier: Modifier = Modifier,
    onActionDone: () -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val primaryText = adaptivePrimaryTextColor()
    val waveState by WaveStateRepository.state.collectAsState()
    val aiTargets by produceState<List<AiAssistantTarget>>(
        initialValue = emptyList(),
        waveState.searchAiPackages,
        waveState.searchAiCustomized,
        waveState.customNames,
    ) {
        value = withContext(Dispatchers.IO) {
            ExternalRouters.detectActiveAiTargets(
                context = context,
                selectedPackages = waveState.searchAiPackages,
                customized = waveState.searchAiCustomized,
                customNames = waveState.customNames,
            )
        }
    }

    if (aiTargets.isEmpty()) return
    val iconPx = with(density) { 18.dp.roundToPx() }

    Column(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = modifier.fillMaxWidth(),
    ) {
        aiTargets.chunked(2).forEach { rowTargets ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowTargets.forEach { target ->
                    val brandColor = Color(target.brandColorArgb)
                    val appIconBmp by produceState<ImageBitmap?>(null, target.packageName) {
                        val pkg = target.packageName
                        value = if (pkg != null) {
                            withContext(Dispatchers.IO) {
                                runCatching {
                                    context.packageManager.getApplicationIcon(pkg).toBitmap(iconPx, iconPx).asImageBitmap()
                                }.getOrNull()
                            }
                        } else {
                            null
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(brandColor.copy(alpha = 0.20f))
                            .border(0.75.dp, brandColor.copy(alpha = 0.36f), RoundedCornerShape(14.dp))
                            .clickable {
                                ExternalRouters.askAiTarget(context, target, promptText)
                                onActionDone()
                            }
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                            .testTag(target.testTag),
                    ) {
                        if (appIconBmp != null) {
                            Image(
                                bitmap = appIconBmp!!,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)),
                            )
                        } else {
                            SparkleAiGlyph(size = 14.dp, color = brandColor)
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = target.label,
                            color = primaryText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (rowTargets.size == 1 && aiTargets.size > 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun WaveNowPlayingPill(
    nowPlaying: NowPlayingState?,
    onMinimize: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()

    AnimatedVisibility(
        visible = nowPlaying != null,
        enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
        exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
    ) {
        val media = nowPlaying ?: return@AnimatedVisibility
        val shape = RoundedCornerShape(20.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .ephemeralLiveGlass(shape, accentTint = media.accentTint, fillAlpha = 0.72f, cornerRadiusDp = 20.dp)
                .clickable {
                    HapticsEngine.stage1Snap(context)
                    LauncherNotificationHub.fireNotificationClick(
                        context = context,
                        intent = media.notificationIntent ?: media.sessionActivity,
                        fallbackPackage = media.packageName,
                    )
                }
                .padding(10.dp)
                .testTag("now-playing-pill"),
        ) {
            if (media.albumArt != null) {
                Image(
                    bitmap = media.albumArt,
                    contentDescription = media.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)),
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(media.accentTint.copy(alpha = 0.22f)),
                ) {
                    HeadphonesVectorGlyph(size = 20.dp, color = media.accentTint)
                }
            }

            Column(Modifier.weight(1f)) {
                Text(
                    text = media.title,
                    color = primaryText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee(),
                )
                if (media.artist.isNotEmpty()) {
                    Text(
                        text = media.artist,
                        color = MutedFrostText,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(media.accentTint.copy(alpha = 0.24f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        LauncherNotificationHub.playOrToggleMedia()
                    },
            ) {
                PlayPauseVectorGlyph(isPlaying = media.isPlaying, size = 16.dp, color = primaryText)
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.08f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        LauncherNotificationHub.skipToNextTrack()
                    },
            ) {
                SkipNextVectorGlyph(size = 15.dp, color = primaryText)
            }

            if (onMinimize != null) {
                MinimizeCardMicroButton(
                    tint = media.accentTint,
                    onClick = {
                        HapticsEngine.stage1Snap(context)
                        onMinimize()
                    },
                )
            }
        }
    }
}

@Composable
fun WaveAudioReflexPill(
    reflex: AudioReflexState?,
    audioApps: List<AppEntry>,
    accent: Color,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()

    AnimatedVisibility(
        visible = reflex != null,
        enter = fadeIn(waveSpring()) + expandVertically(waveSpring()),
        exit = fadeOut(waveSpring()) + shrinkVertically(waveSpring()),
    ) {
        val state = reflex ?: return@AnimatedVisibility
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .ephemeralLiveGlass(RoundedCornerShape(20.dp), accentTint = accent, fillAlpha = 0.72f, cornerRadiusDp = 20.dp)
                .padding(start = 15.dp, end = 12.dp, top = 10.dp, bottom = 10.dp)
                .testTag("audio-reflex-pill"),
        ) {
            HeadphonesVectorGlyph(size = 18.dp, color = accent)
            Text(
                text = state.deviceLabel,
                color = primaryText,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            val iconPx = with(LocalDensity.current) { 28.dp.roundToPx() }
            audioApps.forEach { app ->
                val bmp = rememberAppIcon(app, iconPx)
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .adaptiveIconJewelFrame(RoundedCornerShape(9.dp), accent)
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            openApp(context, app)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    bmp?.let { Image(it, contentDescription = app.label, modifier = Modifier.matchParentSize()) }
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.24f))
                    .clickable {
                        HapticsEngine.stage1Snap(context)
                        AudioReflexController.triggerOneTapResume(context)
                        onDismiss()
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(R.string.audio_connected_resume),
                    color = primaryText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun WaveStickyPinsStrip(
    pins: List<StickyPinItem>,
    accent: Color,
) {
    if (pins.isEmpty()) return
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val thresholdPx = with(density) { 80.dp.toPx() }

    Column(
        modifier = Modifier.fillMaxWidth().testTag("sticky-pins-strip"),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        pins.forEach { pin ->
            key(pin.id) {
                val scope = rememberCoroutineScope()
                val offsetX = remember { Animatable(0f) }
                var tensionFired by remember { mutableStateOf(false) }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            translationX = offsetX.value
                            alpha = (1f - (-offsetX.value / (thresholdPx * 1.5f)).coerceAtLeast(0f)).coerceIn(0.2f, 1f)
                        }
                        .pointerInput(pin.id) {
                            detectHorizontalDragGestures(
                                onDragStart = { tensionFired = false },
                                onDragEnd = {
                                    if (offsetX.value <= -thresholdPx) {
                                        HapticsEngine.stage1Snap(context)
                                        WaveStateRepository.removeStickyPin(context, pin.id)
                                    } else {
                                        scope.launch { offsetX.animateTo(0f, waveSpring()) }
                                    }
                                },
                                onDragCancel = { scope.launch { offsetX.animateTo(0f, waveSpring()) } },
                            ) { change, dragAmount ->
                                change.consume()
                                val next = (offsetX.value + dragAmount).coerceAtMost(18f)
                                if (!tensionFired && next <= -thresholdPx * 0.5f) {
                                    tensionFired = true
                                    HapticsEngine.swipeTensionTick(context)
                                }
                                scope.launch { offsetX.snapTo(next) }
                            }
                        }
                        .specularGlass(RoundedCornerShape(15.dp), accentTint = accent, fillAlpha = 0.60f, cornerRadiusDp = 15.dp)
                        .padding(horizontal = 12.dp, vertical = 9.dp)
                        .testTag("sticky-pin-item"),
                ) {
                    PinNoteVectorGlyph(size = 14.dp, color = accent)
                    Text(
                        text = pin.text,
                        color = primaryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable {
                                HapticsEngine.stage1Snap(context)
                                WaveStateRepository.removeStickyPin(context, pin.id)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        CheckVectorGlyph(size = 13.dp, color = MutedFrostText)
                    }
                }
            }
        }
    }
}

/**
 * Unified Smart Link & Deep-Link Action Card shared between Home (`WaveClipboardPill`) and Universal Search:
 * - Automatically detects installed native apps that handle the link/deep-link (`Telegram`, `YouTube`, `NouTube`,
 *   `ВКонтакте`, `Ozon`, `Диск`, `GitHub`, `tg://...`, `vk://...`, etc.) and offers 1-tap `Открыть в <App>` with real app icons!
 * - Keeps standard Browser (`В браузере` / `Открыть`) and Private (`Открыть анонимно`) buttons for HTTP(S) links.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WaveLinkHubCard(
    url: String,
    domain: String,
    accent: Color,
    modifier: Modifier = Modifier,
    pathPreview: String = "",
    onDismiss: (() -> Unit)? = null,
    onActionTriggered: () -> Unit = {},
) {
    val context = LocalContext.current
    val primaryText = adaptivePrimaryTextColor()
    val density = LocalDensity.current
    val appIconPx = with(density) { 18.dp.roundToPx() }
    val waveState by WaveStateRepository.state.collectAsState()

    val isHttpOrBareWeb = remember(url) {
        val trimmed = url.trim()
        trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true) ||
            !trimmed.contains("://")
    }

    val deepLinkApps by produceState<List<Pair<DeepLinkAppTarget, ImageBitmap?>>>(
        initialValue = emptyList(),
        url,
        waveState.customNames,
    ) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            ExternalRouters.detectDeepLinkHandlerApps(
                context = context,
                url = url,
                customNames = waveState.customNames,
            ).map { target ->
                val bmp = runCatching {
                    pm.getApplicationIcon(target.packageName).toBitmap(appIconPx, appIconPx).asImageBitmap()
                }.getOrNull()
                target to bmp
            }
        }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(9.dp),
        modifier = modifier
            .fillMaxWidth()
            .ephemeralLiveGlass(RoundedCornerShape(20.dp), accentTint = Color(0xFF38BDF8), fillAlpha = 0.72f, cornerRadiusDp = 20.dp)
            .padding(start = 15.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)
            .testTag("link-hub-card"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val primaryDeepIcon = deepLinkApps.firstOrNull()?.second
            if (primaryDeepIcon != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.14f)),
                ) {
                    Image(
                        bitmap = primaryDeepIcon,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp).clip(RoundedCornerShape(6.dp)),
                    )
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.18f)),
                ) {
                    OpenExternalLinkGlyph(size = 15.dp, color = accent)
                }
            }

            Column(Modifier.weight(1f)) {
                Text(
                    text = domain,
                    color = primaryText,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (pathPreview.isNotEmpty()) {
                    Text(
                        text = pathPreview,
                        color = MutedFrostText,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (onDismiss != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(primaryText.copy(alpha = 0.08f))
                        .clickable {
                            HapticsEngine.stage1Snap(context)
                            onDismiss()
                        }
                        .testTag("clipboard-close-btn"),
                ) {
                    CloseGlyph(size = 10.dp, color = primaryText)
                }
            }
        }

        // Primary 1-tap Native App Deep-Link Buttons (e.g. "Открыть в Telegram", "Открыть в YouTube")
        if (deepLinkApps.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                deepLinkApps.chunked(2).forEach { rowApps ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowApps.forEach { (appTarget, iconBmp) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(accent.copy(alpha = 0.24f))
                                    .border(1.dp, accent.copy(alpha = 0.48f), RoundedCornerShape(13.dp))
                                    .clickable {
                                        ExternalRouters.openDeepLinkInApp(context, appTarget, url)
                                        onActionTriggered()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 9.dp)
                                    .testTag(appTarget.testTag),
                            ) {
                                if (iconBmp != null) {
                                    Image(
                                        bitmap = iconBmp,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp).clip(RoundedCornerShape(4.dp)),
                                    )
                                } else {
                                    OpenExternalLinkGlyph(size = 13.5.dp, color = accent)
                                }
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.open_in_app_fmt, appTarget.label),
                                    color = primaryText,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Browser & Incognito Row (shown for HTTP/HTTPS & bare domains; skipped for pure custom-scheme tg:// URIs once native app is shown)
        if (isHttpOrBareWeb || deepLinkApps.isEmpty()) {
            val hasNativeDeepApp = deepLinkApps.isNotEmpty()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (hasNativeDeepApp) primaryText.copy(alpha = 0.08f) else accent.copy(alpha = 0.24f))
                        .border(
                            1.dp,
                            if (hasNativeDeepApp) primaryText.copy(alpha = 0.14f) else accent.copy(alpha = 0.45f),
                            RoundedCornerShape(13.dp),
                        )
                        .clickable {
                            if (hasNativeDeepApp && isHttpOrBareWeb) {
                                ExternalRouters.openUrlExplicitlyInBrowser(context, url)
                            } else {
                                ExternalRouters.openUrlNormally(context, url)
                            }
                            onActionTriggered()
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                        .testTag("clipboard-open-normal"),
                ) {
                    OpenExternalLinkGlyph(size = 13.5.dp, color = if (hasNativeDeepApp) primaryText else accent)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (hasNativeDeepApp) R.string.open_in_browser_btn else R.string.open_url_normal,
                        ),
                        color = primaryText,
                        fontSize = 12.5.sp,
                        fontWeight = if (hasNativeDeepApp) FontWeight.Medium else FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (isHttpOrBareWeb) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(13.dp))
                            .background(primaryText.copy(alpha = 0.08f))
                            .border(1.dp, primaryText.copy(alpha = 0.14f), RoundedCornerShape(13.dp))
                            .clickable {
                                ExternalRouters.openUrlAnonymously(context, url)
                                onActionTriggered()
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("clipboard-open-anon"),
                    ) {
                        ShieldPrivateGlyph(size = 13.5.dp, color = MutedFrostText)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.open_anonymously),
                            color = primaryText,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}
