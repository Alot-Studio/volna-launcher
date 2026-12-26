package studio.alot.volna.launcher.core

import android.app.Activity
import android.app.ActivityOptions
import android.app.Notification
import java.util.Locale
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.UserHandle
import android.app.Person
import android.content.res.Resources
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.Rating
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Parcelable
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.LruCache
import android.view.ContextThemeWrapper
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.RemoteViews
import android.widget.TextView
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import studio.alot.volna.launcher.theme.extractAdaptiveAccent
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class InlineNotificationAction(
    val title: String,
    val actionIntent: PendingIntent?,
    val remoteInputs: List<RemoteInput> = emptyList(),
) {
    val supportsInlineReply: Boolean get() = remoteInputs.any { it.allowFreeFormInput }

    // android.app.RemoteInput does not override equals/hashCode, which previously caused
    // false inequality and UI flicker on every NotificationListener ranking callback!
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is InlineNotificationAction) return false
        return title == other.title &&
            supportsInlineReply == other.supportsInlineReply &&
            (actionIntent == null) == (other.actionIntent == null)
    }

    override fun hashCode(): Int {
        var result = title.hashCode()
        result = 31 * result + supportsInlineReply.hashCode()
        result = 31 * result + (actionIntent != null).hashCode()
        return result
    }
}

@Immutable
data class InlineNotificationItem(
    val key: String,
    val packageName: String,
    val title: String,
    val text: String,
    val postTimeMs: Long,
    val contentIntent: PendingIntent?,
    val autoCancel: Boolean = false,
    val shortcutId: String? = null,
    val userHandle: UserHandle? = null,
    val actions: List<InlineNotificationAction> = emptyList(),
    val channelId: String = "",
    val channelName: String = "",
    val category: String = "",
    val isConversation: Boolean = false,
    val isOngoing: Boolean = false,
    val importance: Int = NotificationManager.IMPORTANCE_DEFAULT,
) {
    private val displayMinuteBucket: Long get() = postTimeMs / 60_000L

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is InlineNotificationItem) return false
        return key == other.key &&
            packageName == other.packageName &&
            title == other.title &&
            text == other.text &&
            displayMinuteBucket == other.displayMinuteBucket &&
            autoCancel == other.autoCancel &&
            shortcutId == other.shortcutId &&
            channelId == other.channelId &&
            channelName == other.channelName &&
            category == other.category &&
            isConversation == other.isConversation &&
            isOngoing == other.isOngoing &&
            actions == other.actions
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = 31 * result + packageName.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + text.hashCode()
        result = 31 * result + displayMinuteBucket.hashCode()
        result = 31 * result + autoCancel.hashCode()
        result = 31 * result + (shortcutId?.hashCode() ?: 0)
        result = 31 * result + actions.hashCode()
        return result
    }
}

@Immutable
data class NowPlayingState(
    val packageName: String,
    val title: String,
    val artist: String,
    val isPlaying: Boolean,
    val albumArt: ImageBitmap?,
    val accentTint: Color,
    val sessionActivity: PendingIntent?,
    val notificationIntent: PendingIntent? = null,
    val likeControl: MediaFeedbackControl? = null,
    val dislikeControl: MediaFeedbackControl? = null,
)

internal sealed interface MediaFeedbackDispatchTarget {
    data class CustomActionTarget(val action: String, val extras: Bundle?) : MediaFeedbackDispatchTarget
    data class HeartRatingTarget(val currentlyLiked: Boolean) : MediaFeedbackDispatchTarget
    data class ThumbRatingTarget(val isThumbUp: Boolean, val currentlyActive: Boolean) : MediaFeedbackDispatchTarget
    data class NotificationIntentTarget(val pendingIntent: PendingIntent) : MediaFeedbackDispatchTarget
}

object LauncherNotificationHub {
    private val _byPackage = MutableStateFlow<Map<String, List<InlineNotificationItem>>>(emptyMap())
    val byPackage: StateFlow<Map<String, List<InlineNotificationItem>>> = _byPackage

    /** Always holds the latest unmarshalled Binder PendingIntent & RemoteInput tokens per notification key. */
    private val latestLiveItemsByKey = ConcurrentHashMap<String, InlineNotificationItem>()

    private val _nowPlaying = MutableStateFlow<NowPlayingState?>(null)
    val nowPlaying: StateFlow<NowPlayingState?> = _nowPlaying

    private val _activeCall = MutableStateFlow<ActiveCallOrMeetingState?>(null)
    val activeCall: StateFlow<ActiveCallOrMeetingState?> = _activeCall

    private val _recentPostCall = MutableStateFlow<RecentPostCallWidgetState?>(null)
    val recentPostCall: StateFlow<RecentPostCallWidgetState?> = _recentPostCall

    private val _activeNavigation = MutableStateFlow<ActiveNavigationState?>(null)
    val activeNavigation: StateFlow<ActiveNavigationState?> = _activeNavigation

    private val _activeDownloads = MutableStateFlow<List<ActiveDownloadItem>>(emptyList())
    val activeDownloads: StateFlow<List<ActiveDownloadItem>> = _activeDownloads

    private val _activeDeliveries = MutableStateFlow<List<ActiveRideOrDeliveryState>>(emptyList())
    val activeDeliveries: StateFlow<List<ActiveRideOrDeliveryState>> = _activeDeliveries

    private val _connectedDeviceBridge = MutableStateFlow<ConnectedDeviceBridgeState?>(null)
    val connectedDeviceBridge: StateFlow<ConnectedDeviceBridgeState?> = _connectedDeviceBridge

    /** Currently minimized live-activity session IDs (`"nav"`, `"downloads"`, `"music"`). */
    private val _collapsedLiveSessions = MutableStateFlow<Set<String>>(emptySet())
    val collapsedLiveSessions: StateFlow<Set<String>> = _collapsedLiveSessions

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected

    private data class PendingIncomingUnknownLatch(
        val phone: NormalizedPhone,
        val callerHint: String?,
        val packageName: String,
        val appName: String,
        val appIcon: ImageBitmap?,
        val firstSeenWallMs: Long,
        val wasAnswered: Boolean = false,
    )

    @Volatile
    private var pendingIncomingUnknown: PendingIncomingUnknownLatch? = null

    private val lastDismissedPostCallByIdentity = ConcurrentHashMap<String, Long>()

    @Volatile
    private var lastCallPkg: String? = null

    private fun postCallIdentityKey(state: RecentPostCallWidgetState): String =
        state.phone?.e164 ?: "name:${state.contactName.orEmpty().lowercase()}"

    fun dismissRecentPostCall() {
        val cur = _recentPostCall.value
        if (cur != null) {
            lastDismissedPostCallByIdentity[postCallIdentityKey(cur)] = maxOf(cur.detectedAtWallMs, System.currentTimeMillis())
        }
        _recentPostCall.value = null
        _collapsedLiveSessions.value = _collapsedLiveSessions.value - LiveNotificationTelemetry.SESSION_POST_CALL
    }

    fun markMissedCallHandledAndDismiss(state: RecentPostCallWidgetState) {
        lastDismissedPostCallByIdentity[postCallIdentityKey(state)] = maxOf(state.detectedAtWallMs, System.currentTimeMillis())
        if (!state.sourceNotificationKey.isNullOrBlank()) {
            dismiss(state.sourceNotificationKey)
        }
        _recentPostCall.value = null
        _collapsedLiveSessions.value = _collapsedLiveSessions.value - LiveNotificationTelemetry.SESSION_POST_CALL
    }

    fun clearExpiredRecentPostCall(nowWallMs: Long = System.currentTimeMillis()) {
        val cur = _recentPostCall.value ?: return
        if (nowWallMs >= cur.expiresAtWallMs) {
            _recentPostCall.value = null
            _collapsedLiveSessions.value = _collapsedLiveSessions.value - LiveNotificationTelemetry.SESSION_POST_CALL
        }
    }

    fun upgradePostCallIfContactSaved(e164: String, resolved: ResolvedContact) {
        val cur = _recentPostCall.value ?: return
        if (cur.phone?.e164 != e164) return
        if (cur.mode == PostCallWidgetMode.UNKNOWN_INCOMING_ENDED) {
            // Unknown answered call was just saved to Contacts -> job done, fold away cleanly!
            _recentPostCall.value = null
            _collapsedLiveSessions.value = _collapsedLiveSessions.value - LiveNotificationTelemetry.SESSION_POST_CALL
        } else if (!cur.isSavedContact) {
            // Missed call was saved to Contacts -> upgrade in place to personal contact Missed Call card!
            _recentPostCall.value = cur.copy(
                contactName = resolved.displayName,
                contactAvatar = resolved.avatar ?: cur.contactAvatar,
                contactLookupUri = resolved.lookupUri ?: cur.contactLookupUri,
                isSavedContact = true,
            )
        }
    }

    fun blockAndDismissPostCall(context: Context, phone: NormalizedPhone) {
        lastDismissedPostCallByIdentity[phone.e164] = Long.MAX_VALUE / 2
        if (pendingIncomingUnknown?.phone?.e164 == phone.e164) {
            pendingIncomingUnknown = null
        }
        val cur = _recentPostCall.value
        if (cur?.phone?.e164 == phone.e164) {
            if (!cur.sourceNotificationKey.isNullOrBlank()) {
                dismiss(cur.sourceNotificationKey)
            }
            _recentPostCall.value = null
        }
        _collapsedLiveSessions.value = _collapsedLiveSessions.value - LiveNotificationTelemetry.SESSION_POST_CALL
        WaveStateRepository.update(context) { st ->
            val merged = (st.blockedCallerNumbers + phone.e164).toList().takeLast(250).toSet()
            st.copy(blockedCallerNumbers = merged)
        }
    }

    @Volatile
    private var lastNavPkg: String? = null

    @Volatile
    private var lastMusicPkg: String? = null

    @Volatile
    internal var serviceInstance: LauncherNotificationService? = null

    @Volatile
    internal var activeMediaController: MediaController? = null

    @Volatile
    internal var activeLikeDispatch: MediaFeedbackDispatchTarget? = null

    @Volatile
    internal var activeDislikeDispatch: MediaFeedbackDispatchTarget? = null

    @Volatile
    private var optimisticTrackKey: String? = null

    @Volatile
    private var optimisticLikeOverride: Boolean? = null

    @Volatile
    private var optimisticDislikeOverride: Boolean? = null

    @Volatile
    private var optimisticUntilElapsedMs: Long = 0L

    fun setLiveSessionCollapsed(sessionId: String, collapsed: Boolean) {
        _collapsedLiveSessions.value = if (collapsed) {
            _collapsedLiveSessions.value + sessionId
        } else {
            _collapsedLiveSessions.value - sessionId
        }
    }

    private fun unwrapActivityContext(context: Context): Context {
        var cur: Context? = context
        var depth = 0
        while (cur is ContextWrapper && depth < 12) {
            if (cur is Activity) return cur
            cur = cur.baseContext
            depth++
        }
        return context
    }

    /**
     * Builds Android 14–16 (`API 34..37+`) `ActivityOptions` granting `PendingIntent` background
     * activity start privileges so tapping any notification card/pill in Volna Launcher behaves
     * identically to tapping the original notification in Android SystemUI's notification shade.
     *
     * On API 36+, `MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE` is the official Android 16 mode
     * granting BAL whenever the visible foreground launcher dispatches a notification `PendingIntent`.
     */
    fun buildNotificationClickOptionsBundle(allowAlwaysFallback: Boolean = false): Bundle? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return null
        return runCatching {
            val opts = ActivityOptions.makeBasic()
            if (Build.VERSION.SDK_INT >= 36) {
                val mode = if (allowAlwaysFallback) {
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                } else {
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE
                }
                opts.setPendingIntentBackgroundActivityStartMode(mode)
            } else {
                @Suppress("DEPRECATION")
                opts.setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                )
            }
            opts.toBundle()
        }.getOrNull()
    }

    private fun dispatchPendingIntentCompat(
        callerCtx: Context,
        pi: PendingIntent,
        fillInIntent: Intent? = null,
    ): Boolean {
        val primaryOptions = buildNotificationClickOptionsBundle(allowAlwaysFallback = false)
        val sentPrimary = runCatching {
            if (primaryOptions != null) {
                pi.send(callerCtx, 0, fillInIntent, null, null, null, primaryOptions)
            } else if (fillInIntent != null) {
                pi.send(callerCtx, 0, fillInIntent)
            } else {
                pi.send()
            }
            true
        }.getOrDefault(false)
        if (sentPrimary) return true

        if (Build.VERSION.SDK_INT >= 36) {
            val secondaryOptions = buildNotificationClickOptionsBundle(allowAlwaysFallback = true)
            val sentSecondary = runCatching {
                if (secondaryOptions != null) {
                    pi.send(callerCtx, 0, fillInIntent, null, null, null, secondaryOptions)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
            if (sentSecondary) return true
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && primaryOptions != null && fillInIntent == null) {
            return runCatching {
                pi.send(primaryOptions)
                true
            }.getOrDefault(false)
        }
        return false
    }

    /**
     * Dispatches a notification's primary `contentIntent` with full SystemUI parity:
     * - Passes unwrapped foreground `Activity` context + Android 14–16 `ActivityOptions` BAL grant.
     * - Automatically cancels `FLAG_AUTO_CANCEL` notifications upon click.
     * - Falls back cleanly to conversation shortcut or [fallbackPackage] only if [intent] was null/cancelled.
     */
    fun fireNotificationClick(
        context: Context,
        intent: PendingIntent?,
        notificationKey: String? = null,
        autoCancel: Boolean = false,
        fallbackPackage: String? = null,
        shortcutId: String? = null,
        userHandle: UserHandle? = null,
    ): Boolean {
        val callerCtx = unwrapActivityContext(context)

        // Prefer the freshest PendingIntent from live state in case the app updated its token milliseconds ago
        val liveMatch = (if (!notificationKey.isNullOrBlank()) latestLiveItemsByKey[notificationKey] else null)
            ?: if (!fallbackPackage.isNullOrBlank()) {
                val pkgItems = _byPackage.value[fallbackPackage].orEmpty()
                pkgItems.firstOrNull { it.key == notificationKey }
                    ?: if (!shortcutId.isNullOrBlank()) pkgItems.firstOrNull { it.shortcutId == shortcutId } else null
            } else {
                null
            }
        val candidateIntents = listOfNotNull(liveMatch?.contentIntent, intent).distinct()

        var sent = false
        for (pi in candidateIntents) {
            if (dispatchPendingIntentCompat(callerCtx, pi)) {
                sent = true
                break
            }
        }

        // Fallback 1: Conversation Shortcut deep-link when a notification omitted or cancelled contentIntent
        if (!sent && !fallbackPackage.isNullOrBlank() && !shortcutId.isNullOrBlank()) {
            val options = buildNotificationClickOptionsBundle()
            sent = runCatching {
                val launcherApps = callerCtx.getSystemService(LauncherApps::class.java)
                val targetUser = userHandle ?: android.os.Process.myUserHandle()
                if (launcherApps != null && launcherApps.hasShortcutHostPermission()) {
                    launcherApps.startShortcut(fallbackPackage, shortcutId, null, options, targetUser)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }

        if (sent) {
            if (autoCancel && !notificationKey.isNullOrBlank()) {
                dismiss(notificationKey)
            }
            return true
        }

        // Fallback 2: Launch target package main Activity if notification had no valid PendingIntent at all
        if (!fallbackPackage.isNullOrBlank()) {
            return runCatching {
                val launch = callerCtx.packageManager.getLaunchIntentForPackage(fallbackPackage)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (launch != null) {
                    callerCtx.startActivity(launch)
                    true
                } else {
                    false
                }
            }.getOrDefault(false)
        }
        return false
    }

    /**
     * Dispatches a notification action button's `actionIntent` with Android 14–16 `ActivityOptions`.
     */
    fun fireActionClick(
        context: Context,
        actionIntent: PendingIntent?,
        notificationKey: String? = null,
        actionTitle: String? = null,
    ): Boolean {
        val freshActionIntent = if (!notificationKey.isNullOrBlank() && !actionTitle.isNullOrBlank()) {
            latestLiveItemsByKey[notificationKey]?.actions?.firstOrNull { it.title == actionTitle }?.actionIntent
        } else {
            null
        }
        val intent = freshActionIntent ?: actionIntent ?: return false
        val callerCtx = unwrapActivityContext(context)
        return dispatchPendingIntentCompat(callerCtx, intent)
    }

    /**
     * Pushes the current clipboard text to a connected KDE Connect / Zorin Connect computer:
     * 1. Prefers KDE Connect's native notification `Send clipboard` PendingIntent (0-UI instant push!).
     * 2. Falls back to targeted `ACTION_SEND` `text/plain` share into KDE Connect if the button wasn't on the notification.
     */
    fun sendClipboardToConnectedBridge(
        context: Context,
        bridge: ConnectedDeviceBridgeState,
        rawText: String,
    ): Boolean {
        if (bridge.sendClipboardIntent != null && fireActionClick(context, bridge.sendClipboardIntent)) {
            return true
        }
        val clean = rawText.trim()
        if (clean.isNotEmpty()) {
            val share = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage(bridge.packageName)
                putExtra(Intent.EXTRA_TEXT, clean)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(share); true }.getOrDefault(false)) {
                return true
            }
        }
        return fireNotificationClick(
            context = context,
            intent = bridge.contentIntent,
            notificationKey = bridge.key,
            fallbackPackage = bridge.packageName,
        )
    }

    fun isListenerAllowed(context: Context): Boolean =
        context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)

    fun ensureComponentEnabled(context: Context) {
        val component = ComponentName(context, LauncherNotificationService::class.java)
        val pm = context.packageManager
        if (pm.getComponentEnabledSetting(component) != PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
            pm.setComponentEnabledSetting(
                component,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP,
            )
        }
    }

    fun requestRebindAndRefresh(context: Context) {
        ensureComponentEnabled(context)
        if (!isListenerAllowed(context)) return
        val instance = serviceInstance
        if (instance != null) {
            instance.forceRefreshFromForeground()
        } else {
            runCatching {
                NotificationListenerService.requestRebind(
                    ComponentName(context, LauncherNotificationService::class.java),
                )
            }
        }
    }

    fun dismiss(key: String) {
        _byPackage.value = _byPackage.value.mapValues { (_, list) -> list.filterNot { it.key == key } }
            .filterValues { it.isNotEmpty() }
        runCatching { serviceInstance?.cancelNotification(key) }
    }

    fun dismissMany(keys: Collection<String>) {
        val keySet = keys.toSet()
        if (keySet.isEmpty()) return
        _byPackage.value = _byPackage.value.mapValues { (_, list) -> list.filterNot { it.key in keySet } }
            .filterValues { it.isNotEmpty() }
        val svc = serviceInstance
        if (svc != null) {
            keySet.forEach { k -> runCatching { svc.cancelNotification(k) } }
        }
    }

    /**
     * Teleports the user directly to Android's exact Notification Channel screen (when [channelId] is available),
     * falling back gracefully to the app's Notifications Settings screen so spam channels can be disabled in 1 tap!
     */
    fun openChannelOrAppSettings(context: Context, packageName: String, channelId: String) {
        if (packageName.isBlank()) return
        if (channelId.isNotBlank()) {
            val channelIntent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                putExtra(Settings.EXTRA_CHANNEL_ID, channelId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(channelIntent); true }.getOrDefault(false)) {
                return
            }
        }
        val appNotifIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(appNotifIntent); true }.getOrDefault(false)) {
            return
        }
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun snooze(key: String, durationMs: Long = SNOOZE_1_HOUR_MS) {
        _byPackage.value = _byPackage.value.mapValues { (_, list) -> list.filterNot { it.key == key } }
            .filterValues { it.isNotEmpty() }
        runCatching { serviceInstance?.snoozeNotification(key, durationMs.coerceAtLeast(60_000L)) }
    }

    fun snoozeMany(keys: Collection<String>, durationMs: Long = SNOOZE_1_HOUR_MS) {
        val keySet = keys.toSet()
        if (keySet.isEmpty()) return
        val safeDuration = durationMs.coerceAtLeast(60_000L)
        _byPackage.value = _byPackage.value.mapValues { (_, list) -> list.filterNot { it.key in keySet } }
            .filterValues { it.isNotEmpty() }
        val svc = serviceInstance
        if (svc != null) {
            keySet.forEach { k -> runCatching { svc.snoozeNotification(k, safeDuration) } }
        }
    }

    fun durationUntilEveningMs(now: LocalDateTime = LocalDateTime.now()): Long {
        var target = now.withHour(20).withMinute(0).withSecond(0)
        if (!target.isAfter(now.plusMinutes(15))) {
            target = target.plusDays(1)
        }
        return Duration.between(now, target).toMillis().coerceAtLeast(15 * 60_000L)
    }

    fun sendInlineReply(
        context: Context,
        action: InlineNotificationAction,
        replyText: String,
        notificationKey: String? = null,
    ): Boolean {
        val freshAct = if (!notificationKey.isNullOrBlank()) {
            latestLiveItemsByKey[notificationKey]?.actions?.firstOrNull { it.title == action.title && it.supportsInlineReply }
        } else {
            null
        }
        val effectiveAct = freshAct ?: action
        val pending = effectiveAct.actionIntent ?: return false
        val clean = replyText.trim()
        if (clean.isEmpty() || effectiveAct.remoteInputs.isEmpty()) return false
        val callerCtx = unwrapActivityContext(context)
        return runCatching {
            val fillIn = Intent()
            val results = Bundle()
            for (input in effectiveAct.remoteInputs) {
                results.putCharSequence(input.resultKey, clean)
            }
            RemoteInput.addResultsToIntent(effectiveAct.remoteInputs.toTypedArray(), fillIn, results)
            dispatchPendingIntentCompat(callerCtx, pending, fillIn)
        }.getOrDefault(false)
    }

    fun playOrToggleMedia(): Boolean {
        val controller = activeMediaController ?: return false
        val state = controller.playbackState?.state
        return runCatching {
            if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
            true
        }.getOrDefault(false)
    }

    fun skipToNextTrack(): Boolean {
        val controller = activeMediaController ?: return false
        return runCatching {
            controller.transportControls.skipToNext()
            true
        }.getOrDefault(false)
    }

    fun skipToPreviousTrack(): Boolean {
        val controller = activeMediaController ?: return false
        return runCatching {
            controller.transportControls.skipToPrevious()
            true
        }.getOrDefault(false)
    }

    fun playOrToggleForPackage(targetPackage: String): Boolean {
        val active = activeMediaController
        val matched = if (active != null && active.packageName == targetPackage) {
            active
        } else {
            serviceInstance?.findControllerForPackage(targetPackage)
        } ?: return false
        val state = matched.playbackState?.state
        return runCatching {
            if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
                matched.transportControls.pause()
            } else {
                matched.transportControls.play()
            }
            true
        }.getOrDefault(false)
    }

    private fun dispatchMediaFeedbackTarget(
        context: Context,
        target: MediaFeedbackDispatchTarget,
    ): Boolean {
        val controller = activeMediaController
        return when (target) {
            is MediaFeedbackDispatchTarget.CustomActionTarget -> {
                val ctrl = controller ?: return false
                runCatching {
                    ctrl.transportControls.sendCustomAction(target.action, target.extras)
                    true
                }.getOrDefault(false)
            }
            is MediaFeedbackDispatchTarget.HeartRatingTarget -> {
                val ctrl = controller ?: return false
                runCatching {
                    val nextRating = if (target.currentlyLiked) {
                        Rating.newUnratedRating(Rating.RATING_HEART)
                    } else {
                        Rating.newHeartRating(true)
                    }
                    ctrl.transportControls.setRating(nextRating)
                    true
                }.getOrDefault(false)
            }
            is MediaFeedbackDispatchTarget.ThumbRatingTarget -> {
                val ctrl = controller ?: return false
                runCatching {
                    val nextRating = if (target.currentlyActive) {
                        Rating.newUnratedRating(Rating.RATING_THUMB_UP_DOWN)
                    } else {
                        Rating.newThumbRating(target.isThumbUp)
                    }
                    ctrl.transportControls.setRating(nextRating)
                    true
                }.getOrDefault(false)
            }
            is MediaFeedbackDispatchTarget.NotificationIntentTarget -> {
                fireActionClick(context, target.pendingIntent)
            }
        }
    }

    fun triggerMediaLike(context: Context): Boolean {
        val cur = _nowPlaying.value ?: return false
        val likeCtrl = cur.likeControl ?: return false
        val target = activeLikeDispatch ?: return false
        val nextLiked = !likeCtrl.isActive
        optimisticTrackKey = "${cur.packageName}|${cur.title}"
        optimisticLikeOverride = nextLiked
        if (nextLiked && cur.dislikeControl?.isActive == true) {
            optimisticDislikeOverride = false
        }
        optimisticUntilElapsedMs = SystemClock.elapsedRealtime() + 2_200L
        _nowPlaying.value = cur.copy(
            likeControl = likeCtrl.copy(isActive = nextLiked),
            dislikeControl = cur.dislikeControl?.let { d ->
                if (nextLiked && d.isActive) d.copy(isActive = false) else d
            },
        )
        return dispatchMediaFeedbackTarget(context, target)
    }

    fun triggerMediaDislike(context: Context): Boolean {
        val cur = _nowPlaying.value ?: return false
        val dislikeCtrl = cur.dislikeControl ?: return false
        val target = activeDislikeDispatch ?: return false
        val nextDisliked = !dislikeCtrl.isActive
        optimisticTrackKey = "${cur.packageName}|${cur.title}"
        optimisticDislikeOverride = nextDisliked
        if (nextDisliked && cur.likeControl?.isActive == true) {
            optimisticLikeOverride = false
        }
        optimisticUntilElapsedMs = SystemClock.elapsedRealtime() + 2_200L
        _nowPlaying.value = cur.copy(
            dislikeControl = dislikeCtrl.copy(isActive = nextDisliked),
            likeControl = cur.likeControl?.let { l ->
                if (nextDisliked && l.isActive) l.copy(isActive = false) else l
            },
        )
        return dispatchMediaFeedbackTarget(context, target)
    }

    internal fun updateNotifications(
        grouped: Map<String, List<InlineNotificationItem>>,
        navigation: ActiveNavigationState?,
        downloads: List<ActiveDownloadItem>,
        deliveries: List<ActiveRideOrDeliveryState> = emptyList(),
        deviceBridge: ConnectedDeviceBridgeState? = null,
        activeCall: ActiveCallOrMeetingState? = null,
        incomingUnknownCandidate: RecentPostCallWidgetState? = null,
        missedCallCandidate: RecentPostCallWidgetState? = null,
        blockedNumbers: Set<String> = emptySet(),
    ) {
        latestLiveItemsByKey.clear()
        grouped.values.forEach { list ->
            list.forEach { item -> latestLiveItemsByKey[item.key] = item }
        }
        if (_byPackage.value != grouped) {
            _byPackage.value = grouped
        }
        _activeCall.value = activeCall
        _activeNavigation.value = navigation
        _activeDownloads.value = downloads
        _activeDeliveries.value = deliveries
        _connectedDeviceBridge.value = deviceBridge

        val nowWall = System.currentTimeMillis()
        var nextCollapsed = _collapsedLiveSessions.value

        val existingPostCall = _recentPostCall.value
        if (existingPostCall != null) {
            val expiredOrBlocked = nowWall >= existingPostCall.expiresAtWallMs ||
                (existingPostCall.phone?.e164 != null && existingPostCall.phone.e164 in blockedNumbers)
            // If a Missed Call card came from a shade notification and the user cleared that notification in the shade
            // (after a 3s grace period), clean up the missed-call widget automatically too!
            val shadeCleared = existingPostCall.mode == PostCallWidgetMode.MISSED_CALL &&
                existingPostCall.sourceNotificationKey != null &&
                missedCallCandidate == null &&
                (nowWall - existingPostCall.detectedAtWallMs) > 3_500L
            if (expiredOrBlocked || shadeCleared) {
                _recentPostCall.value = null
                nextCollapsed = nextCollapsed - LiveNotificationTelemetry.SESSION_POST_CALL
            }
        }

        if (activeCall != null) {
            val inPhone = incomingUnknownCandidate?.phone
            if (incomingUnknownCandidate != null && inPhone != null && inPhone.e164 !in blockedNumbers) {
                val prevLatch = pendingIncomingUnknown
                pendingIncomingUnknown = PendingIncomingUnknownLatch(
                    phone = inPhone,
                    callerHint = incomingUnknownCandidate.callerHint ?: prevLatch?.callerHint,
                    packageName = incomingUnknownCandidate.packageName,
                    appName = incomingUnknownCandidate.appName,
                    appIcon = incomingUnknownCandidate.appIcon,
                    firstSeenWallMs = prevLatch?.takeIf { it.phone.e164 == inPhone.e164 }?.firstSeenWallMs ?: nowWall,
                    wasAnswered = prevLatch?.takeIf { it.phone.e164 == inPhone.e164 }?.wasAnswered ?: false,
                )
            } else {
                val prevLatch = pendingIncomingUnknown
                if (prevLatch != null &&
                    activeCall.packageName == prevLatch.packageName &&
                    activeCall.phase != CallPhase.DIALING &&
                    !prevLatch.wasAnswered
                ) {
                    pendingIncomingUnknown = prevLatch.copy(wasAnswered = true)
                }
            }
        } else {
            val latched = pendingIncomingUnknown
            if (latched != null) {
                pendingIncomingUnknown = null
                if (latched.phone.e164 !in blockedNumbers && (nowWall - latched.firstSeenWallMs) <= 4 * 3_600_000L) {
                    val matchingMissed = missedCallCandidate?.takeIf { it.phone?.e164 == latched.phone.e164 }
                    val emitted = if (matchingMissed != null) {
                        matchingMissed.copy(
                            callerHint = matchingMissed.callerHint ?: latched.callerHint,
                        )
                    } else {
                        RecentPostCallWidgetState(
                            sessionKey = "unknown:${latched.phone.e164}:$nowWall",
                            mode = PostCallWidgetMode.UNKNOWN_INCOMING_ENDED,
                            phone = latched.phone,
                            contactName = null,
                            callerHint = latched.callerHint,
                            missedCount = 1,
                            isSavedContact = false,
                            detectedAtWallMs = nowWall,
                            expiresAtWallMs = nowWall + LiveNotificationTelemetry.UNKNOWN_INCOMING_TTL_MS,
                            packageName = latched.packageName,
                            appName = latched.appName,
                            appIcon = latched.appIcon,
                        )
                    }
                    _recentPostCall.value = emitted
                    nextCollapsed = nextCollapsed - LiveNotificationTelemetry.SESSION_POST_CALL
                }
            }

            if (missedCallCandidate != null) {
                val mPhone = missedCallCandidate.phone?.e164
                val isBlocked = mPhone != null && mPhone in blockedNumbers
                if (!isBlocked) {
                    val idKey = postCallIdentityKey(missedCallCandidate)
                    val dismissedFloor = lastDismissedPostCallByIdentity[idKey] ?: 0L
                    if (missedCallCandidate.detectedAtWallMs > dismissedFloor) {
                        val cur = _recentPostCall.value
                        val sameCallerUpgrade = cur != null &&
                            cur.phone?.e164 != null &&
                            cur.phone.e164 == mPhone &&
                            (cur.mode != PostCallWidgetMode.MISSED_CALL || missedCallCandidate.missedCount > cur.missedCount || cur.sourceNotificationKey != missedCallCandidate.sourceNotificationKey)
                        if (cur == null ||
                            missedCallCandidate.detectedAtWallMs > cur.detectedAtWallMs + 1500L ||
                            sameCallerUpgrade
                        ) {
                            val isNewIdentity = cur == null || postCallIdentityKey(cur) != idKey
                            _recentPostCall.value = if (cur != null && cur.phone?.e164 != null && cur.phone.e164 == mPhone) {
                                missedCallCandidate.copy(
                                    callerHint = missedCallCandidate.callerHint ?: cur.callerHint,
                                )
                            } else {
                                missedCallCandidate
                            }
                            if (isNewIdentity) {
                                nextCollapsed = nextCollapsed - LiveNotificationTelemetry.SESSION_POST_CALL
                            }
                        }
                    }
                }
            }
        }

        // Auto-clear collapsed flag when a session finishes or switches app so the next call/route opens fresh!
        if (activeCall == null || (lastCallPkg != null && lastCallPkg != activeCall.packageName)) {
            nextCollapsed = nextCollapsed - LiveNotificationTelemetry.SESSION_CALL
        }
        lastCallPkg = activeCall?.packageName
        if (navigation == null || (lastNavPkg != null && lastNavPkg != navigation.packageName)) {
            nextCollapsed = nextCollapsed - LiveNotificationTelemetry.SESSION_NAVIGATION
        }
        lastNavPkg = navigation?.packageName
        if (downloads.isEmpty()) {
            nextCollapsed = nextCollapsed - LiveNotificationTelemetry.SESSION_DOWNLOADS
        }
        if (deliveries.isEmpty()) {
            nextCollapsed = nextCollapsed - LiveNotificationTelemetry.SESSION_RIDE_DELIVERY
        }
        if (nextCollapsed != _collapsedLiveSessions.value) {
            _collapsedLiveSessions.value = nextCollapsed
        }

        NotificationDots.update(grouped.keys)
    }

    internal fun updateMedia(
        state: NowPlayingState?,
        controller: MediaController?,
        likeDispatch: MediaFeedbackDispatchTarget? = null,
        dislikeDispatch: MediaFeedbackDispatchTarget? = null,
    ) {
        activeMediaController = controller
        activeLikeDispatch = likeDispatch
        activeDislikeDispatch = dislikeDispatch

        val mergedState = if (state != null) {
            val trackKey = "${state.packageName}|${state.title}"
            val nowElapsed = SystemClock.elapsedRealtime()
            if (trackKey == optimisticTrackKey && nowElapsed < optimisticUntilElapsedMs) {
                val realLike = state.likeControl?.isActive
                val realDislike = state.dislikeControl?.isActive
                if ((optimisticLikeOverride == null || realLike == optimisticLikeOverride) &&
                    (optimisticDislikeOverride == null || realDislike == optimisticDislikeOverride)
                ) {
                    optimisticUntilElapsedMs = 0L
                    optimisticLikeOverride = null
                    optimisticDislikeOverride = null
                    state
                } else {
                    state.copy(
                        likeControl = state.likeControl?.let { c ->
                            optimisticLikeOverride?.let { ov -> c.copy(isActive = ov) } ?: c
                        },
                        dislikeControl = state.dislikeControl?.let { c ->
                            optimisticDislikeOverride?.let { ov -> c.copy(isActive = ov) } ?: c
                        },
                    )
                }
            } else {
                optimisticLikeOverride = null
                optimisticDislikeOverride = null
                state
            }
        } else {
            optimisticTrackKey = null
            optimisticLikeOverride = null
            optimisticDislikeOverride = null
            null
        }

        _nowPlaying.value = mergedState
        if (mergedState == null || (lastMusicPkg != null && lastMusicPkg != mergedState.packageName)) {
            _collapsedLiveSessions.value = _collapsedLiveSessions.value - LiveNotificationTelemetry.SESSION_MUSIC
        }
        lastMusicPkg = mergedState?.packageName
    }

    internal fun updateConnection(isConnected: Boolean) {
        _connected.value = isConnected
        NotificationDots.setConnected(isConnected)
        if (!isConnected) {
            _byPackage.value = emptyMap()
            _nowPlaying.value = null
            _activeCall.value = null
            _activeNavigation.value = null
            _activeDownloads.value = emptyList()
            _activeDeliveries.value = emptyList()
            _collapsedLiveSessions.value = emptySet()
            activeMediaController = null
            activeLikeDispatch = null
            activeDislikeDispatch = null
        }
    }

    const val SNOOZE_15_MIN_MS = 15 * 60_000L
    const val SNOOZE_1_HOUR_MS = 60 * 60_000L
}

private data class RemoteViewsTelemetry(
    val texts: List<String> = emptyList(),
    val maneuverArrow: ImageBitmap? = null,
    val laneGuidanceStrip: ImageBitmap? = null,
)

class LauncherNotificationService : NotificationListenerService() {

    internal fun findControllerForPackage(pkg: String): MediaController? {
        return runCatching {
            val comp = ComponentName(this, LauncherNotificationService::class.java)
            mediaSessionManager?.getActiveSessions(comp)?.firstOrNull { it.packageName == pkg }
        }.getOrNull()
    }

    private var mediaSessionManager: MediaSessionManager? = null
    private var trackedController: MediaController? = null
    private data class MediaNotifFeedbackEntry(
        val label: String,
        val isActive: Boolean,
        val intent: PendingIntent,
    )

    private val mediaNotificationIntents = ConcurrentHashMap<String, PendingIntent>()
    private val mediaNotifLikeByPkg = ConcurrentHashMap<String, MediaNotifFeedbackEntry>()
    private val mediaNotifDislikeByPkg = ConcurrentHashMap<String, MediaNotifFeedbackEntry>()
    private val appResCache = LruCache<String, Resources>(24)
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastRefreshElapsedMs: Long = 0L
    private var refreshScheduled: Boolean = false
    private val refreshRunnable = Runnable {
        refreshScheduled = false
        lastRefreshElapsedMs = SystemClock.elapsedRealtime()
        refreshNotifications()
    }
    private val appIconCache = LruCache<String, ImageBitmap>(36)
    private val appLabelCache = LruCache<String, String>(48)
    private val anchoredOrderTimeByKey = ConcurrentHashMap<String, Long>()
    private val lastSeenTitleByKey = ConcurrentHashMap<String, String>()
    private val lastUpdateWallTimeByKey = ConcurrentHashMap<String, Long>()

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindActiveMediaController(controllers)
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = refreshMediaState()
        override fun onMetadataChanged(metadata: MediaMetadata?) = refreshMediaState()
        override fun onSessionDestroyed() {
            trackedController = null
            refreshAvailableSessions()
        }
    }

    private fun resolveCachedAppLabel(pkg: String): String {
        appLabelCache.get(pkg)?.let { return it }
        val resolved = runCatching {
            val ai = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(ai).toString().trim()
        }.getOrDefault("").ifEmpty { pkg.substringAfterLast('.') }
        appLabelCache.put(pkg, resolved)
        return resolved
    }

    private fun resolveCachedAppResources(pkg: String): Resources? {
        appResCache.get(pkg)?.let { return it }
        val res = runCatching { packageManager.getResourcesForApplication(pkg) }.getOrNull()
        if (res != null) appResCache.put(pkg, res)
        return res
    }

    private fun resolveDrawableEntryName(pkg: String, resId: Int): String {
        if (resId == 0) return ""
        return runCatching {
            resolveCachedAppResources(pkg)?.getResourceEntryName(resId).orEmpty()
        }.getOrDefault("")
    }

    private fun resolveCachedAppIcon(pkg: String): ImageBitmap? {
        appIconCache.get(pkg)?.let { return it }
        val bmp = runCatching {
            packageManager.getApplicationIcon(pkg).toBitmap(56, 56).asImageBitmap()
        }.getOrNull()
        if (bmp != null) appIconCache.put(pkg, bmp)
        return bmp
    }

    private fun scheduleCoalescedRefresh(minIntervalMs: Long = 180L) {
        val now = SystemClock.elapsedRealtime()
        val elapsed = now - lastRefreshElapsedMs
        if (elapsed >= minIntervalMs && !refreshScheduled) {
            lastRefreshElapsedMs = now
            refreshNotifications()
        } else if (!refreshScheduled) {
            refreshScheduled = true
            mainHandler.postDelayed(refreshRunnable, (minIntervalMs - elapsed).coerceIn(32L, minIntervalMs))
        }
    }

    override fun onListenerConnected() {
        LauncherNotificationHub.serviceInstance = this
        LauncherNotificationHub.updateConnection(true)
        refreshNotifications()
        startMediaTracking()
    }

    override fun onListenerDisconnected() {
        stopMediaTracking()
        LauncherNotificationHub.serviceInstance = null
        LauncherNotificationHub.updateConnection(false)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacks(refreshRunnable)
        stopMediaTracking()
        if (LauncherNotificationHub.serviceInstance === this) {
            LauncherNotificationHub.serviceInstance = null
        }
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val key = sbn?.key
        // Brand-new notification keys appear briskly (65ms); rapid in-place streaming edits coalesce calmly (210ms)!
        val isInPlaceUpdate = key != null && anchoredOrderTimeByKey.containsKey(key)
        scheduleCoalescedRefresh(minIntervalMs = if (isInPlaceUpdate) 210L else 65L)
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.key?.let { k ->
            anchoredOrderTimeByKey.remove(k)
            lastSeenTitleByKey.remove(k)
            lastUpdateWallTimeByKey.remove(k)
        }
        scheduleCoalescedRefresh(minIntervalMs = 55L)
    }

    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) {
        // Ranking updates fire frequently across the OS; coalesce gently so active text never flickers.
        scheduleCoalescedRefresh(minIntervalMs = 450L)
    }

    internal fun forceRefreshFromForeground() {
        refreshNotifications()
        refreshAvailableSessions()
    }

    /**
     * Safely inspects custom `RemoteViews` (`bigContentView` / `contentView` / `headsUpContentView`)
     * posted by navigators (Yandex Maps, Yandex Navigator, 2GIS, Google Maps) to extract:
     * - All visible `TextView` strings (distances, streets, camera warnings, ETA, chained turns, transit stops)
     * - Dynamic Maneuver Turn Arrow bitmap (when not supplied in `EXTRA_LARGE_ICON`)
     * - Horizontal Multi-Lane Guidance Strip bitmap (`[↰ | ↑ | ↑ | ↱]`).
     */
    @Suppress("DEPRECATION")
    private fun inspectNavigatorRemoteViews(notif: Notification): RemoteViewsTelemetry = runCatching {
        val rv: RemoteViews = notif.bigContentView ?: notif.contentView ?: notif.headsUpContentView
            ?: return RemoteViewsTelemetry()
        val themed = ContextThemeWrapper(this, android.R.style.Theme_DeviceDefault)
        val root = rv.apply(themed, FrameLayout(themed))
        val density = resources.displayMetrics.density.coerceAtLeast(1f)
        val minManeuverPx = (22f * density).toInt()
        val maxManeuverPx = (140f * density).toInt()
        val minLaneHeightPx = (12f * density).toInt()
        val maxLaneHeightPx = (68f * density).toInt()
        val minLaneWidthPx = (48f * density).toInt()

        val texts = ArrayList<String>(10)
        var bestArrowBmp: ImageBitmap? = null
        var bestArrowArea = 0
        var laneStripBmp: ImageBitmap? = null

        fun walk(node: View) {
            if (node.visibility != View.VISIBLE) return
            when (node) {
                is TextView -> {
                    val t = node.text?.toString()?.trim().orEmpty()
                    if (t.isNotEmpty()) texts.add(t)
                    val cd = node.contentDescription?.toString()?.trim().orEmpty()
                    if (cd.length >= 3 && !cd.equals(t, ignoreCase = true)) texts.add(cd)
                }

                is ImageView -> {
                    val cd = node.contentDescription?.toString()?.trim().orEmpty()
                    if (cd.length >= 4 && !cd.equals("icon", ignoreCase = true)) {
                        texts.add(cd)
                    }
                    val dr = node.drawable
                    if (dr != null) {
                        val w = dr.intrinsicWidth.takeIf { it > 0 } ?: node.layoutParams?.width ?: 0
                        val h = dr.intrinsicHeight.takeIf { it > 0 } ?: node.layoutParams?.height ?: 0
                        if (w > 0 && h > 0) {
                            val ratio = w.toFloat() / h.toFloat()
                            if (laneStripBmp == null &&
                                ratio >= 1.85f &&
                                w >= minLaneWidthPx &&
                                h in minLaneHeightPx..maxLaneHeightPx
                            ) {
                                val targetW = w.coerceAtMost(320)
                                val targetH = ((targetW / ratio).toInt()).coerceIn(16, 96)
                                laneStripBmp = runCatching { dr.toBitmap(targetW, targetH).asImageBitmap() }.getOrNull()
                            } else if (ratio in 0.65f..1.55f &&
                                w in minManeuverPx..maxManeuverPx &&
                                h in minManeuverPx..maxManeuverPx
                            ) {
                                val area = w * h
                                if (area > bestArrowArea) {
                                    bestArrowArea = area
                                    bestArrowBmp = runCatching { dr.toBitmap(84, 84).asImageBitmap() }.getOrNull()
                                }
                            }
                        }
                    }
                }

                is ViewGroup -> {
                    for (i in 0 until node.childCount) {
                        walk(node.getChildAt(i))
                    }
                }
            }
        }
        walk(root)
        RemoteViewsTelemetry(
            texts = texts.distinct(),
            maneuverArrow = bestArrowBmp,
            laneGuidanceStrip = laneStripBmp,
        )
    }.getOrDefault(RemoteViewsTelemetry())

    private fun extractTrafficSegmentsAndroid16(notif: Notification): List<RouteTrafficSegment> {
        if (Build.VERSION.SDK_INT < 36) return emptyList()
        return runCatching {
            val recovered = Notification.Builder.recoverBuilder(this, notif)
            val style = recovered.style as? Notification.ProgressStyle ?: return emptyList()
            val segs = style.progressSegments
            if (segs.isEmpty()) return emptyList()
            val totalLen = segs.sumOf { it.length.coerceAtLeast(1) }.toFloat().coerceAtLeast(1f)
            segs.mapNotNull { seg ->
                val col = seg.color
                if (col == 0) return@mapNotNull null
                val argb = (col.toLong() and 0xFFFFFFFFL) or 0xFF000000L
                RouteTrafficSegment(
                    weight = (seg.length.coerceAtLeast(1) / totalLen).coerceIn(0.04f, 1f),
                    colorArgb = argb,
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun refreshNotifications() {
        val active = runCatching { activeNotifications }.getOrNull() ?: return
        val ranking = runCatching { currentRanking }.getOrNull()

        // Scan active Bluetooth / Fast Pair / audio companion notifications for earbud/headset battery %
        var detectedBtBattery: String? = null
        val activeBtName = BluetoothAudioStateBridge.connectedDevice.value?.deviceName?.lowercase(Locale.ROOT).orEmpty()
        val btCompanionHints = listOf(
            "bluetooth", "bisto", "fastpair", "melody", "songpal", "smartcenter",
            "soundcore", "wearable", "buds", "earphone", "headphone", "airpods", "iconnect",
        )
        val pctRegex = Regex("""\b(100|[1-9]?\d)\s*%""")
        for (sbn in active) {
            val pkgLow = sbn.packageName.lowercase(Locale.ROOT)
            val ex = sbn.notification?.extras ?: continue
            val tStr = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val bStr = ex.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
            val sStr = ex.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString().orEmpty()
            val combined = "$tStr $bStr $sStr"
            val matchesBtPkg = btCompanionHints.any { pkgLow.contains(it) } ||
                (pkgLow == "com.google.android.gms" && (
                    combined.contains("buds", ignoreCase = true) ||
                        combined.contains("bluetooth", ignoreCase = true) ||
                        (activeBtName.length >= 3 && combined.lowercase(Locale.ROOT).contains(activeBtName))
                    )) ||
                (activeBtName.length >= 3 && tStr.lowercase(Locale.ROOT).contains(activeBtName))
            if (matchesBtPkg) {
                val found = pctRegex.findAll(combined).map { it.groupValues[1] + "%" }.distinct().take(2).toList()
                if (found.isNotEmpty()) {
                    detectedBtBattery = found.joinToString(" · ")
                    break
                }
            }
        }
        BluetoothAudioStateBridge.updateNotificationBatteryHint(detectedBtBattery)

        val nonSummaryGroupCounts = HashMap<String, Int>()
        val groupSummaryIntents = HashMap<String, PendingIntent>()
        for (sbn in active) {
            val notif = sbn.notification ?: continue
            val isSummary = notif.flags and Notification.FLAG_GROUP_SUMMARY != 0
            val gk = sbn.groupKey
            if (!gk.isNullOrEmpty()) {
                if (isSummary) {
                    notif.contentIntent?.let { groupSummaryIntents[gk] = it }
                } else {
                    nonSummaryGroupCounts[gk] = (nonSummaryGroupCounts[gk] ?: 0) + 1
                }
            }
        }

        val items = ArrayList<InlineNotificationItem>(active.size)
        val liveDownloads = ArrayList<ActiveDownloadItem>(4)
        val liveDeliveries = ArrayList<ActiveRideOrDeliveryState>(3)
        var bestActiveCall: ActiveCallOrMeetingState? = null
        var bestIncomingUnknownCandidate: RecentPostCallWidgetState? = null
        var bestMissedCallCandidate: RecentPostCallWidgetState? = null
        var bestNavigation: ActiveNavigationState? = null
        var bestDeviceBridge: ConnectedDeviceBridgeState? = null
        var mediaIntentUpdated = false
        val scanNowWallMs = System.currentTimeMillis()
        val contactsPermGranted = ContactResolver.hasContactsPermission(this)
        val blockedCallerSet = WaveStateRepository.state.value.blockedCallerNumbers

        for (sbn in active) {
            if (sbn.packageName == packageName || sbn.packageName == "android" || sbn.packageName == "com.android.systemui") continue
            val notif = sbn.notification ?: continue

            val isSummary = notif.flags and Notification.FLAG_GROUP_SUMMARY != 0
            if (isSummary && (nonSummaryGroupCounts[sbn.groupKey] ?: 0) > 0) continue

            // Capture original media notification contentIntent + fallback Like/Dislike Notification.Actions!
            if (notif.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) == true) {
                notif.contentIntent?.let { pi ->
                    if (mediaNotificationIntents.put(sbn.packageName, pi) !== pi) {
                        mediaIntentUpdated = true
                    }
                }
                var foundNotifLike: MediaNotifFeedbackEntry? = null
                var foundNotifDislike: MediaNotifFeedbackEntry? = null
                notif.actions?.forEach { act ->
                    val actPi = act.actionIntent ?: return@forEach
                    val actTitle = act.title?.toString()?.trim().orEmpty()
                    val iconResId = runCatching { act.getIcon()?.resId ?: 0 }.getOrDefault(0)
                    val iconName = resolveDrawableEntryName(sbn.packageName, iconResId)
                    val classified = LiveNotificationTelemetry.classifyMediaFeedbackAction(
                        actionId = "",
                        title = actTitle,
                        iconEntryName = iconName,
                    )
                    if (classified != null) {
                        val entry = MediaNotifFeedbackEntry(
                            label = actTitle,
                            isActive = classified.isActive,
                            intent = actPi,
                        )
                        when (classified.kind) {
                            MediaFeedbackKind.LIKE -> if (foundNotifLike == null) foundNotifLike = entry
                            MediaFeedbackKind.DISLIKE -> if (foundNotifDislike == null) foundNotifDislike = entry
                        }
                    }
                }
                val prevLike = if (foundNotifLike != null) {
                    mediaNotifLikeByPkg.put(sbn.packageName, foundNotifLike)
                } else {
                    mediaNotifLikeByPkg.remove(sbn.packageName)
                }
                val prevDislike = if (foundNotifDislike != null) {
                    mediaNotifDislikeByPkg.put(sbn.packageName, foundNotifDislike)
                } else {
                    mediaNotifDislikeByPkg.remove(sbn.packageName)
                }
                if (prevLike?.isActive != foundNotifLike?.isActive ||
                    (prevLike == null) != (foundNotifLike == null) ||
                    prevDislike?.isActive != foundNotifDislike?.isActive ||
                    (prevDislike == null) != (foundNotifDislike == null)
                ) {
                    mediaIntentUpdated = true
                }
                continue
            }

            val extras = notif.extras ?: Bundle.EMPTY
            val titleBig = extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()?.trim()
            val rawTitle = (titleBig?.takeIf { it.isNotEmpty() }
                ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()).orEmpty()
            val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()
            val summaryText = extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()?.trim().orEmpty()
            val infoText = extras.getCharSequence(Notification.EXTRA_INFO_TEXT)?.toString()?.trim().orEmpty()
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            val rawText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
            val textLinesArr = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf { s -> s.isNotEmpty() } }.orEmpty()
            val plainBody = listOfNotNull(bigText, rawText, textLinesArr.lastOrNull()).firstOrNull { it.isNotEmpty() }.orEmpty()

            val progressMax = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
            val progressCur = extras.getInt(Notification.EXTRA_PROGRESS, 0)
            val progressIndet = extras.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
            val isOngoingLike = sbn.isOngoing || (notif.flags and Notification.FLAG_FOREGROUND_SERVICE != 0)
            val isAutoCancel = (notif.flags and Notification.FLAG_AUTO_CANCEL) != 0

            val quickActions = notif.actions
                ?.filter { it.remoteInputs.isNullOrEmpty() }
                ?.mapNotNull { act ->
                    val actTitle = act.title?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                    LiveQuickAction(
                        title = actTitle,
                        actionIntent = act.actionIntent,
                        isDestructive = LiveNotificationTelemetry.isDestructiveActionTitle(actTitle),
                    )
                }.orEmpty().take(2)

            // 0. Live Phone Call, VoIP & Video Conference (Phone Dialers, Yandex Telemost, Google Meet, Zoom, Telegram/WA/MAX/VK calls)
            val templateName = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
            val isCallStyle = templateName == "android.app.Notification\$CallStyle" || extras.containsKey("android.callType")
            val usesChronometer = extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) &&
                !extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)
            val rawCallActionPairs = ArrayList<Pair<String, PendingIntent?>>(5)
            notif.actions
                ?.filter { it.remoteInputs.isNullOrEmpty() }
                ?.forEach { act ->
                    val t = act.title?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: return@forEach
                    rawCallActionPairs.add(t to act.actionIntent)
                }
            if (isCallStyle) {
                @Suppress("DEPRECATION")
                fun extraPendingIntent(key: String): PendingIntent? = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        extras.getParcelable(key, PendingIntent::class.java)
                    } else {
                        extras.getParcelable(key) as? PendingIntent
                    }
                }.getOrNull()

                val existingRoles = rawCallActionPairs.map { LiveNotificationTelemetry.classifyCallAction(it.first).first }
                if (CallActionRole.ANSWER !in existingRoles) {
                    extraPendingIntent("android.answerIntent")?.let { rawCallActionPairs.add("Ответить" to it) }
                }
                if (CallActionRole.HANG_UP !in existingRoles) {
                    val declinePi = extraPendingIntent("android.declineIntent")
                    val hangUpPi = extraPendingIntent("android.hangUpIntent")
                    when {
                        hangUpPi != null -> rawCallActionPairs.add("Завершить" to hangUpPi)
                        declinePi != null -> rawCallActionPairs.add("Отклонить" to declinePi)
                    }
                }
            }

            val (callExtraTitle, callPersonUri) = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    @Suppress("DEPRECATION")
                    val person = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        extras.getParcelable(Notification.EXTRA_CALL_PERSON, Person::class.java)
                    } else {
                        extras.getParcelable(Notification.EXTRA_CALL_PERSON) as? Person
                    }
                    (person?.name?.toString()?.trim().orEmpty()) to (person?.uri?.trim().orEmpty())
                } else {
                    "" to ""
                }
            }.getOrDefault("" to "")
            val effectiveCallTitle = rawTitle.ifEmpty { callExtraTitle }

            if (LiveNotificationTelemetry.isCallOrMeetingNotification(
                    packageName = sbn.packageName,
                    category = notif.category,
                    isOngoing = isOngoingLike,
                    isCallStyle = isCallStyle,
                    usesChronometer = usesChronometer,
                    title = effectiveCallTitle,
                    text = plainBody,
                    subText = subText,
                    actionTitles = rawCallActionPairs.map { it.first },
                )
            ) {
                if (bestActiveCall == null || sbn.postTime >= bestActiveCall.postTimeMs) {
                    val appLabel = resolveCachedAppLabel(sbn.packageName)
                    val parsedCall = LiveNotificationTelemetry.parseCallOrMeetingFields(
                        packageName = sbn.packageName,
                        fallbackAppName = appLabel,
                        title = effectiveCallTitle,
                        text = plainBody,
                        subText = subText,
                        callTypeExtra = extras.getInt("android.callType", 0),
                        isVideoExtra = extras.getBoolean("android.callIsVideo", false),
                        actionTitles = rawCallActionPairs.map { it.first },
                    )
                    val nowWallMs = System.currentTimeMillis()
                    val nowElapsedMs = SystemClock.elapsedRealtime()
                    val rawWhen = notif.`when`
                    val resolvedChronometerWallMs: Long? = if (usesChronometer && rawWhen > 0L) {
                        when {
                            rawWhen in (nowWallMs - 24 * 3_600_000L)..(nowWallMs + 60_000L) -> rawWhen
                            rawWhen in 1L..nowElapsedMs && nowElapsedMs < 100_000_000_000L -> nowWallMs - (nowElapsedMs - rawWhen)
                            else -> null
                        }
                    } else {
                        null
                    }
                    val personAvatar = runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            @Suppress("DEPRECATION")
                            val person = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                extras.getParcelable(Notification.EXTRA_CALL_PERSON, Person::class.java)
                            } else {
                                extras.getParcelable(Notification.EXTRA_CALL_PERSON) as? Person
                            }
                            person?.icon?.loadDrawable(this)?.toBitmap(96, 96)?.asImageBitmap()
                        } else {
                            null
                        }
                    }.getOrNull()
                    val avatarBmp = personAvatar ?: runCatching {
                        notif.getLargeIcon()?.loadDrawable(this)?.toBitmap(96, 96)?.asImageBitmap()
                    }.getOrNull()

                    val structuredCallActions = rawCallActionPairs
                        .map { (actTitle, actPi) ->
                            val (role, shortLabel, isActive) = LiveNotificationTelemetry.classifyCallAction(actTitle)
                            CallControlAction(
                                title = actTitle,
                                displayLabel = shortLabel,
                                role = role,
                                isActiveToggle = isActive,
                                actionIntent = actPi,
                            )
                        }
                        .sortedBy { act ->
                            when (act.role) {
                                CallActionRole.ANSWER -> 0
                                CallActionRole.MUTE_MIC -> 1
                                CallActionRole.SPEAKER_OR_AUDIO -> 2
                                CallActionRole.TOGGLE_VIDEO -> 3
                                CallActionRole.HOLD -> 4
                                CallActionRole.OTHER -> 5
                                CallActionRole.HANG_UP -> 6
                            }
                        }
                        .take(4)

                    val primaryCallIntent = notif.contentIntent
                        ?: notif.fullScreenIntent
                        ?: sbn.groupKey?.let { groupSummaryIntents[it] }

                    val callAppIcon = resolveCachedAppIcon(sbn.packageName)
                    bestActiveCall = ActiveCallOrMeetingState(
                        key = sbn.key,
                        packageName = sbn.packageName,
                        appName = parsedCall.defaultAppName,
                        brandTint = Color(parsedCall.brandTintArgb),
                        callerOrMeetingTitle = parsedCall.callerOrMeetingTitle,
                        statusSubtitle = parsedCall.statusSubtitle,
                        phase = parsedCall.phase,
                        isVideoCall = parsedCall.isVideoCall,
                        isMutedHint = parsedCall.isMutedHint,
                        chronometerBaseWallMs = resolvedChronometerWallMs,
                        inlineDurationBadge = parsedCall.inlineDurationBadge,
                        postTimeMs = sbn.postTime,
                        appIcon = callAppIcon,
                        callerAvatar = avatarBmp,
                        contentIntent = primaryCallIntent,
                        actions = structuredCallActions,
                    )

                    if (parsedCall.phase == CallPhase.INCOMING &&
                        !LiveNotificationTelemetry.isConferenceOnlyPackage(sbn.packageName)
                    ) {
                        val preParsed = LiveNotificationTelemetry.extractUnknownCallerFromNotification(
                            title = rawTitle,
                            callExtraTitle = callExtraTitle,
                            text = plainBody,
                            subText = subText,
                            fallbackTelUri = callPersonUri,
                            contactsPermissionGranted = contactsPermGranted,
                            isKnownSavedContact = false,
                        )
                        val resolvedSaved = preParsed?.let { resolveContactByPhoneCached(it.phone, contactsPermGranted, scanNowWallMs) }
                        if (preParsed != null &&
                            resolvedSaved == null &&
                            preParsed.phone.e164 !in blockedCallerSet
                        ) {
                            bestIncomingUnknownCandidate = RecentPostCallWidgetState(
                                sessionKey = "unknown:${preParsed.phone.e164}:${sbn.postTime}",
                                mode = PostCallWidgetMode.UNKNOWN_INCOMING_ENDED,
                                phone = preParsed.phone,
                                contactName = null,
                                callerHint = preParsed.callerHint,
                                missedCount = 1,
                                isSavedContact = false,
                                detectedAtWallMs = scanNowWallMs,
                                expiresAtWallMs = scanNowWallMs + LiveNotificationTelemetry.UNKNOWN_INCOMING_TTL_MS,
                                packageName = sbn.packageName,
                                appName = parsedCall.defaultAppName,
                                appIcon = callAppIcon,
                            )
                        } else {
                            bestIncomingUnknownCandidate = null
                        }
                    }
                }
                continue
            }

            // 0b. Fresh Missed-Call Notification (supports BOTH unknown missed numbers AND saved contacts!)
            if (LiveNotificationTelemetry.isMissedCallNotification(
                    packageName = sbn.packageName,
                    category = notif.category,
                    isOngoing = isOngoingLike,
                    title = effectiveCallTitle,
                    text = plainBody,
                    subText = subText,
                )
            ) {
                val ageMs = scanNowWallMs - sbn.postTime
                if (ageMs in -60_000L..LiveNotificationTelemetry.MISSED_CALL_TTL_MS &&
                    (bestMissedCallCandidate == null || sbn.postTime >= bestMissedCallCandidate.detectedAtWallMs)
                ) {
                    val quickPhoneProbe = listOf(callExtraTitle, rawTitle, plainBody, subText)
                        .firstNotNullOfOrNull { RuEnSearchMatcher.extractPhoneFromClipboard(it) }
                    val contactFromPhone = quickPhoneProbe?.let {
                        resolveContactByPhoneCached(it, contactsPermGranted, scanNowWallMs)
                    }
                    val parsedMissed = LiveNotificationTelemetry.parseMissedCallNotification(
                        title = rawTitle,
                        callExtraTitle = callExtraTitle,
                        text = plainBody,
                        subText = subText,
                        fallbackTelUri = callPersonUri,
                        resolvedContactNameForPhone = contactFromPhone?.displayName,
                    )
                    if (parsedMissed != null) {
                        val namedLookup = if (parsedMissed.phone == null && !parsedMissed.contactDisplayName.isNullOrBlank()) {
                            resolvePhoneByNameCached(parsedMissed.contactDisplayName, contactsPermGranted, scanNowWallMs)
                        } else {
                            null
                        }
                        val finalPhone = parsedMissed.phone ?: namedLookup?.first
                        val finalContact = contactFromPhone ?: namedLookup?.second
                        val isBlocked = finalPhone != null && finalPhone.e164 in blockedCallerSet
                        if (!isBlocked) {
                            var callBackPi: PendingIntent? = null
                            var msgPi: PendingIntent? = null
                            notif.actions?.forEach { act ->
                                val actTitle = act.title?.toString()?.trim().orEmpty()
                                when (LiveNotificationTelemetry.classifyMissedCallInlineAction(actTitle)) {
                                    MissedCallInlineActionRole.CALL_BACK -> if (callBackPi == null) callBackPi = act.actionIntent
                                    MissedCallInlineActionRole.MESSAGE -> if (msgPi == null) msgPi = act.actionIntent
                                    null -> Unit
                                }
                            }
                            val notifAvatar = finalContact?.avatar ?: runCatching {
                                notif.getLargeIcon()?.loadDrawable(this)?.toBitmap(96, 96)?.asImageBitmap()
                            }.getOrNull()
                            val effectiveDetectedMs = sbn.postTime.coerceAtMost(scanNowWallMs)
                            val idPart = finalPhone?.e164 ?: parsedMissed.contactDisplayName.orEmpty()
                            bestMissedCallCandidate = RecentPostCallWidgetState(
                                sessionKey = "missed:$idPart:$effectiveDetectedMs:${parsedMissed.missedCount}",
                                mode = PostCallWidgetMode.MISSED_CALL,
                                phone = finalPhone,
                                contactName = finalContact?.displayName ?: parsedMissed.contactDisplayName,
                                contactAvatar = notifAvatar,
                                contactLookupUri = finalContact?.lookupUri,
                                callerHint = parsedMissed.callerHint,
                                missedCount = parsedMissed.missedCount,
                                isSavedContact = parsedMissed.isSavedContact || finalContact != null,
                                detectedAtWallMs = effectiveDetectedMs,
                                expiresAtWallMs = effectiveDetectedMs + LiveNotificationTelemetry.MISSED_CALL_TTL_MS,
                                packageName = sbn.packageName,
                                appName = resolveCachedAppLabel(sbn.packageName),
                                appIcon = resolveCachedAppIcon(sbn.packageName),
                                sourceNotificationKey = sbn.key,
                                contentIntent = notif.contentIntent ?: sbn.groupKey?.let { groupSummaryIntents[it] },
                                callBackActionIntent = callBackPi,
                                messageActionIntent = msgPi,
                            )
                        }
                    }
                }
            }

            // 1. Live File / App / Store Downloads
            if (LiveNotificationTelemetry.isDownloadNotification(
                    packageName = sbn.packageName,
                    category = notif.category,
                    isOngoing = isOngoingLike,
                    title = rawTitle,
                    text = plainBody,
                    subText = subText,
                    progress = progressCur,
                    progressMax = progressMax,
                    progressIndeterminate = progressIndet,
                )
            ) {
                val appLabel = resolveCachedAppLabel(sbn.packageName)
                val parsedDl = LiveNotificationTelemetry.parseDownloadFields(
                    fallbackAppName = appLabel,
                    title = rawTitle,
                    text = plainBody,
                    subText = subText,
                    progress = progressCur,
                    progressMax = progressMax,
                    progressIndeterminate = progressIndet,
                )
                liveDownloads.add(
                    ActiveDownloadItem(
                        key = sbn.key,
                        packageName = sbn.packageName,
                        appName = appLabel,
                        title = parsedDl.title,
                        detailLine = parsedDl.detailLine,
                        progressPercent = parsedDl.progressPercent,
                        progressFraction = parsedDl.progressFraction,
                        isIndeterminate = parsedDl.isIndeterminate,
                        postTimeMs = sbn.postTime,
                        appIcon = resolveCachedAppIcon(sbn.packageName),
                        contentIntent = notif.contentIntent ?: sbn.groupKey?.let { groupSummaryIntents[it] },
                        autoCancel = isAutoCancel,
                        actions = quickActions,
                    ),
                )
                continue
            }

            // 2. Live Turn-by-Turn Navigation (with RemoteViews deep introspection for Yandex, 2GIS & Google Maps!)
            val potentialNav = isOngoingLike && LiveNotificationTelemetry.isPotentialNavigatorPackage(sbn.packageName, notif.category)
            val rvTelemetry = if (potentialNav) inspectNavigatorRemoteViews(notif) else RemoteViewsTelemetry()
            val extraNavStrings = buildList {
                extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
                rawText?.takeIf { it.isNotEmpty() }?.let(::add)
                textLinesArr.forEach(::add)
                if (summaryText.isNotEmpty()) add(summaryText)
                if (infoText.isNotEmpty()) add(infoText)
                if (Build.VERSION.SDK_INT >= 36) {
                    runCatching { notif.shortCriticalText?.trim() }.getOrNull()?.takeIf { it.isNotEmpty() }?.let(::add)
                }
                notif.tickerText?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
                addAll(rvTelemetry.texts)
            }

            if (LiveNotificationTelemetry.isNavigationNotification(
                    packageName = sbn.packageName,
                    category = notif.category,
                    isOngoing = isOngoingLike,
                    title = rawTitle,
                    text = plainBody,
                    subText = subText,
                    progress = progressCur,
                    progressMax = progressMax,
                    progressIndeterminate = progressIndet,
                    extraTexts = extraNavStrings,
                )
            ) {
                if (bestNavigation == null || sbn.postTime >= bestNavigation.postTimeMs) {
                    val appLabel = resolveCachedAppLabel(sbn.packageName)
                    val parsedNav = LiveNotificationTelemetry.parseNavigationFields(
                        packageName = sbn.packageName,
                        fallbackAppName = appLabel,
                        title = rawTitle,
                        text = plainBody,
                        subText = subText,
                        progress = progressCur,
                        progressMax = progressMax,
                        progressIndeterminate = progressIndet,
                        extraTexts = extraNavStrings,
                        actionTitles = quickActions.map { it.title },
                    )
                    val largeIconBmp = runCatching {
                        notif.getLargeIcon()?.loadDrawable(this)?.toBitmap(84, 84)?.asImageBitmap()
                    }.getOrNull() ?: rvTelemetry.maneuverArrow

                    bestNavigation = ActiveNavigationState(
                        key = sbn.key,
                        packageName = sbn.packageName,
                        appName = parsedNav.defaultAppName,
                        brandTint = Color(parsedNav.brandTintArgb),
                        distanceStep = parsedNav.distanceStep,
                        primaryInstruction = parsedNav.primaryInstruction,
                        secondaryDetail = parsedNav.secondaryDetail,
                        nextTurnOrLaneHint = parsedNav.nextTurnOrLaneHint,
                        roadAlertBadge = parsedNav.roadAlertBadge,
                        transitBadge = parsedNav.transitBadge,
                        remainingDuration = parsedNav.remainingDuration,
                        remainingDistance = parsedNav.remainingDistance,
                        arrivalTime = parsedNav.arrivalTime,
                        etaSummary = parsedNav.etaSummary,
                        maneuver = parsedNav.maneuver,
                        maneuverBitmap = largeIconBmp,
                        laneBitmap = rvTelemetry.laneGuidanceStrip,
                        appIcon = resolveCachedAppIcon(sbn.packageName),
                        routeProgress = parsedNav.routeProgress,
                        trafficSegments = extractTrafficSegmentsAndroid16(notif),
                        postTimeMs = sbn.postTime,
                        contentIntent = notif.contentIntent ?: sbn.groupKey?.let { groupSummaryIntents[it] },
                        autoCancel = isAutoCancel,
                        actions = quickActions,
                    )
                }
                continue
            }

            // 2b. Live Taxi, Carsharing & Courier Delivery Tracking (Yandex Go/Eda/Lavka, Samokat, Cooper, Uber, Ozon/WB couriers, Android 16 live orders)
            val shortCritical = if (Build.VERSION.SDK_INT >= 36) {
                runCatching { notif.shortCriticalText?.trim() }.getOrNull().orEmpty()
            } else {
                ""
            }
            val potentialOrderPkg = LiveNotificationTelemetry.isPotentialRideOrDeliveryPackage(sbn.packageName)
            val orderRvTexts = if (potentialOrderPkg && (isOngoingLike || rawTitle.isEmpty() || plainBody.isEmpty())) {
                inspectNavigatorRemoteViews(notif).texts
            } else {
                emptyList()
            }
            val extraOrderStrings = buildList {
                textLinesArr.forEach(::add)
                if (summaryText.isNotEmpty()) add(summaryText)
                if (infoText.isNotEmpty()) add(infoText)
                addAll(orderRvTexts)
            }
            val rankForOrder = Ranking()
            val hasRankForOrder = ranking != null && ranking.getRanking(sbn.key, rankForOrder)
            val orderChannelName = if (hasRankForOrder) rankForOrder.channel?.name?.toString()?.trim().orEmpty() else ""

            if (LiveNotificationTelemetry.isRideOrDeliveryNotification(
                    packageName = sbn.packageName,
                    category = notif.category,
                    channelName = orderChannelName,
                    isOngoing = isOngoingLike,
                    title = rawTitle,
                    text = plainBody,
                    subText = subText,
                    shortCriticalText = shortCritical,
                    progress = progressCur,
                    progressMax = progressMax,
                    progressIndeterminate = progressIndet,
                    extraTexts = extraOrderStrings,
                )
            ) {
                val appLabel = resolveCachedAppLabel(sbn.packageName)
                val parsedOrder = LiveNotificationTelemetry.parseRideOrDeliveryFields(
                    packageName = sbn.packageName,
                    fallbackAppName = appLabel,
                    title = rawTitle,
                    text = plainBody,
                    subText = subText,
                    shortCriticalText = shortCritical,
                    progress = progressCur,
                    progressMax = progressMax,
                    extraTexts = extraOrderStrings,
                    actionTitles = quickActions.map { it.title },
                )
                val orderLargeBmp = runCatching {
                    notif.getLargeIcon()?.loadDrawable(this)?.toBitmap(84, 84)?.asImageBitmap()
                }.getOrNull()
                liveDeliveries.add(
                    ActiveRideOrDeliveryState(
                        key = sbn.key,
                        packageName = sbn.packageName,
                        appName = parsedOrder.defaultAppName,
                        kind = parsedOrder.kind,
                        brandTint = Color(parsedOrder.brandTintArgb),
                        primaryStatus = parsedOrder.primaryStatus,
                        secondaryDetail = parsedOrder.secondaryDetail,
                        etaBadge = parsedOrder.etaBadge,
                        vehicleOrPlateBadge = parsedOrder.vehicleOrPlateBadge,
                        pickupCodeBadge = parsedOrder.pickupCodeBadge,
                        progressFraction = parsedOrder.progressFraction,
                        postTimeMs = sbn.postTime,
                        appIcon = resolveCachedAppIcon(sbn.packageName),
                        largeBitmap = orderLargeBmp,
                        contentIntent = notif.contentIntent ?: sbn.groupKey?.let { groupSummaryIntents[it] },
                        autoCancel = isAutoCancel,
                        actions = quickActions,
                    ),
                )
                continue
            }

            val actions = notif.actions?.mapNotNull { act ->
                val actTitle = act.title?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                InlineNotificationAction(
                    title = actTitle,
                    actionIntent = act.actionIntent,
                    remoteInputs = act.remoteInputs?.toList().orEmpty(),
                )
            }.orEmpty().take(4)

            // 3. Connected Computer Bridge (KDE Connect / Zorin Connect) — inspect BEFORE IMPORTANCE_MIN filter!
            var matchedBridgeForSbn = false
            if (LiveNotificationTelemetry.isKdeConnectBridgePackage(sbn.packageName)) {
                val parsedBridge = LiveNotificationTelemetry.parseConnectedDeviceBridge(
                    packageName = sbn.packageName,
                    title = rawTitle,
                    text = plainBody,
                    subText = subText,
                    actionTitles = actions.map { it.title },
                )
                if (parsedBridge != null) {
                    matchedBridgeForSbn = true
                    if (bestDeviceBridge == null ||
                        (parsedBridge.sendClipboardActionIndex >= 0 && bestDeviceBridge.sendClipboardIntent == null) ||
                        sbn.postTime >= bestDeviceBridge.postTimeMs
                    ) {
                        val appLabel = resolveCachedAppLabel(sbn.packageName)
                        val primaryPi = notif.contentIntent ?: sbn.groupKey?.let { groupSummaryIntents[it] }
                        bestDeviceBridge = ConnectedDeviceBridgeState(
                            key = sbn.key,
                            packageName = sbn.packageName,
                            appName = appLabel,
                            deviceName = parsedBridge.deviceName,
                            statusLine = parsedBridge.statusLine,
                            contentIntent = primaryPi,
                            sendClipboardIntent = actions.getOrNull(parsedBridge.sendClipboardActionIndex)?.actionIntent,
                            sendFilesIntent = actions.getOrNull(parsedBridge.sendFilesActionIndex)?.actionIntent,
                            postTimeMs = sbn.postTime,
                        )
                    }
                }
            }

            val rank = Ranking()
            val hasRank = ranking != null && ranking.getRanking(sbn.key, rank)
            if (!matchedBridgeForSbn) {
                if (hasRank && rank.importance <= NotificationManager.IMPORTANCE_MIN) continue
                if (sbn.isOngoing && notif.actions.isNullOrEmpty() && hasRank && rank.importance <= NotificationManager.IMPORTANCE_LOW) {
                    continue
                }
            }

            val (msgSender, msgBody) = extractLatestMessagingStylePair(extras)
            val convTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()

            val title = listOfNotNull(
                convTitle,
                msgSender,
                rawTitle.takeIf { it.isNotEmpty() },
                subText.takeIf { it.isNotEmpty() },
            ).firstOrNull { it.isNotEmpty() }.orEmpty()
            val body = listOfNotNull(msgBody, plainBody.takeIf { it.isNotEmpty() })
                .firstOrNull { it.isNotEmpty() }.orEmpty()

            if (title.isEmpty() && body.isEmpty()) continue
            if (sbn.isOngoing && body.isEmpty() && !matchedBridgeForSbn) continue
            if (!matchedBridgeForSbn) {
                val isForegroundService = (notif.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
                val isBackgroundServiceCat = notif.category == Notification.CATEGORY_SERVICE ||
                    notif.category == Notification.CATEGORY_PROGRESS
                if ((isForegroundService || isBackgroundServiceCat) && actions.isEmpty()) continue
                val lowerBody = body.lowercase()
                val isEphemeralMessengerSync = actions.isEmpty() && (
                    lowerBody == "поиск новых сообщений" ||
                        lowerBody == "проверка новых сообщений" ||
                        lowerBody == "обновление сообщений" ||
                        lowerBody == "checking for new messages" ||
                        lowerBody == "checking for messages…" ||
                        lowerBody == "syncing messages"
                    )
                if (isEphemeralMessengerSync) continue
            }

            val primaryContentIntent = notif.contentIntent
                ?: sbn.groupKey?.let { groupSummaryIntents[it] }
                ?: (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) notif.bubbleMetadata?.intent else null)
                ?: notif.fullScreenIntent
            val convShortcutId = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                notif.shortcutId?.takeIf { it.isNotBlank() }
            } else {
                null
            }

            // Stabilize sort timestamp across rapid in-place streaming edits (e.g., Telegram AI bots updating every 200ms)
            val prevTitle = lastSeenTitleByKey[sbn.key]
            val prevWall = lastUpdateWallTimeByKey[sbn.key] ?: 0L
            val nowWall = System.currentTimeMillis()
            val existingAnchor = anchoredOrderTimeByKey[sbn.key]
            val stablePostTime = if (existingAnchor != null && prevTitle == title && (nowWall - prevWall) < 35_000L) {
                existingAnchor
            } else {
                anchoredOrderTimeByKey[sbn.key] = sbn.postTime
                sbn.postTime
            }
            lastSeenTitleByKey[sbn.key] = title
            lastUpdateWallTimeByKey[sbn.key] = nowWall

            val resolvedChannelId = notif.channelId.orEmpty()
            val resolvedChannelName = if (hasRank) rank.channel?.name?.toString()?.trim().orEmpty() else ""
            val resolvedIsConversation = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && hasRank) rank.isConversation else false) ||
                !convShortcutId.isNullOrBlank() ||
                notif.category == Notification.CATEGORY_MESSAGE ||
                actions.any { it.supportsInlineReply }
            val resolvedImportance = if (hasRank) rank.importance else NotificationManager.IMPORTANCE_DEFAULT

            items.add(
                InlineNotificationItem(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    title = title,
                    text = body,
                    postTimeMs = stablePostTime,
                    contentIntent = primaryContentIntent,
                    autoCancel = isAutoCancel,
                    shortcutId = convShortcutId,
                    userHandle = sbn.user,
                    actions = actions,
                    channelId = resolvedChannelId,
                    channelName = resolvedChannelName,
                    category = notif.category.orEmpty(),
                    isConversation = resolvedIsConversation,
                    isOngoing = isOngoingLike,
                    importance = resolvedImportance,
                ),
            )
        }

        val activeKeySet = items.mapTo(HashSet(items.size)) { it.key }
        anchoredOrderTimeByKey.keys.retainAll(activeKeySet)
        lastSeenTitleByKey.keys.retainAll(activeKeySet)
        lastUpdateWallTimeByKey.keys.retainAll(activeKeySet)

        val grouped = items
            .sortedWith(compareByDescending<InlineNotificationItem> { it.postTimeMs }.thenBy { it.key })
            .groupBy { it.packageName }
        val sortedDownloads = liveDownloads.sortedByDescending { it.postTimeMs }
        val sortedDeliveries = liveDeliveries
            .sortedByDescending { it.postTimeMs }
            .distinctBy { it.packageName }
        LauncherNotificationHub.updateNotifications(
            grouped = grouped,
            navigation = bestNavigation,
            downloads = sortedDownloads,
            deliveries = sortedDeliveries,
            deviceBridge = bestDeviceBridge,
            activeCall = bestActiveCall,
            incomingUnknownCandidate = bestIncomingUnknownCandidate,
            missedCallCandidate = bestMissedCallCandidate,
            blockedNumbers = blockedCallerSet,
        )
        if (mediaIntentUpdated && trackedController != null) {
            refreshMediaState()
        }
    }

    private data class CachedContactLookup<T>(val timestampMs: Long, val value: T?)

    private val contactByPhoneCache = ConcurrentHashMap<String, CachedContactLookup<ResolvedContact>>()
    private val phoneByNameCache = ConcurrentHashMap<String, CachedContactLookup<Pair<NormalizedPhone, ResolvedContact>>>()

    private fun resolveContactByPhoneCached(
        phone: NormalizedPhone,
        contactsGranted: Boolean,
        nowWallMs: Long,
    ): ResolvedContact? {
        if (!contactsGranted) return null
        val cached = contactByPhoneCache[phone.e164]
        if (cached != null && (nowWallMs - cached.timestampMs) in 0L..45_000L) {
            return cached.value
        }
        val resolved = runCatching { ContactResolver.resolveByPhone(this, phone) }.getOrNull()
        if (contactByPhoneCache.size > 160) contactByPhoneCache.clear()
        contactByPhoneCache[phone.e164] = CachedContactLookup(nowWallMs, resolved)
        return resolved
    }

    private fun resolvePhoneByNameCached(
        displayName: String,
        contactsGranted: Boolean,
        nowWallMs: Long,
    ): Pair<NormalizedPhone, ResolvedContact>? {
        val key = displayName.trim()
        if (!contactsGranted || key.isEmpty()) return null
        val cached = phoneByNameCache[key]
        if (cached != null && (nowWallMs - cached.timestampMs) in 0L..45_000L) {
            return cached.value
        }
        val resolved = runCatching { ContactResolver.resolvePhoneByExactDisplayName(this, key) }.getOrNull()
        if (phoneByNameCache.size > 128) phoneByNameCache.clear()
        phoneByNameCache[key] = CachedContactLookup(nowWallMs, resolved)
        return resolved
    }

    private fun extractLatestMessagingStylePair(extras: Bundle): Pair<String?, String?> = runCatching {
        @Suppress("DEPRECATION")
        val parcels: Array<Parcelable>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES, Parcelable::class.java)
        } else {
            extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        }
        val lastBundle = parcels?.lastOrNull() as? Bundle ?: return null to null
        val sender = lastBundle.getCharSequence("sender")?.toString()?.trim()
        val text = lastBundle.getCharSequence("text")?.toString()?.trim()
        sender to text
    }.getOrDefault(null to null)

    private fun startMediaTracking() {
        val msm = getSystemService(MediaSessionManager::class.java) ?: return
        mediaSessionManager = msm
        val component = ComponentName(this, LauncherNotificationService::class.java)
        runCatching {
            msm.addOnActiveSessionsChangedListener(sessionsListener, component)
            bindActiveMediaController(msm.getActiveSessions(component))
        }
    }

    private fun refreshAvailableSessions() {
        val msm = mediaSessionManager ?: return
        val component = ComponentName(this, LauncherNotificationService::class.java)
        runCatching { bindActiveMediaController(msm.getActiveSessions(component)) }
    }

    private fun stopMediaTracking() {
        runCatching { trackedController?.unregisterCallback(controllerCallback) }
        trackedController = null
        runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        mediaSessionManager = null
    }

    private fun bindActiveMediaController(controllers: List<MediaController>?) {
        val chosen = controllers?.firstOrNull { ctrl ->
            val st = ctrl.playbackState?.state
            st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
        } ?: controllers?.firstOrNull { ctrl ->
            val st = ctrl.playbackState?.state
            st == PlaybackState.STATE_PAUSED && ctrl.metadata != null
        }

        if (trackedController?.sessionToken != chosen?.sessionToken) {
            runCatching { trackedController?.unregisterCallback(controllerCallback) }
            trackedController = chosen
            runCatching { chosen?.registerCallback(controllerCallback) }
        }
        refreshMediaState()
    }

    private fun refreshMediaState() {
        val controller = trackedController
        if (controller == null) {
            LauncherNotificationHub.updateMedia(null, null)
            return
        }
        val playback = controller.playbackState?.state ?: PlaybackState.STATE_NONE
        val isActive = playback == PlaybackState.STATE_PLAYING ||
            playback == PlaybackState.STATE_BUFFERING ||
            playback == PlaybackState.STATE_PAUSED
        val meta = controller.metadata
        if (!isActive || meta == null) {
            LauncherNotificationHub.updateMedia(null, null)
            return
        }

        val title = (meta.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE))
            ?.trim().orEmpty()
        val artist = (meta.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE))
            ?.trim().orEmpty()

        if (title.isEmpty() && artist.isEmpty()) {
            LauncherNotificationHub.updateMedia(null, null)
            return
        }

        val rawArt: Bitmap? = meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

        val scaledArt = rawArt?.let { bmp ->
            runCatching {
                if (bmp.width > 192 || bmp.height > 192) {
                    Bitmap.createScaledBitmap(bmp, 160, 160, true)
                } else {
                    bmp
                }
            }.getOrNull()
        }

        val tint = extractAdaptiveAccent(scaledArt)

        // Extract optional Like / Dislike controls exposed by the active music player:
        // 1) PlaybackState.CustomAction (Yandex Music, VK Music, YouTube Music, Spotify, Zvuk, MTS Music, Media3)
        // 2) Standard MediaSession Rating (RATING_HEART / RATING_THUMB_UP_DOWN)
        // 3) Media Notification.Action PendingIntent fallback
        val pbState = controller.playbackState
        val userRating: Rating? = runCatching {
            meta.getRating(MediaMetadata.METADATA_KEY_USER_RATING)
        }.getOrNull()
        val ratedHeartOn = userRating != null && userRating.ratingStyle == Rating.RATING_HEART &&
            userRating.isRated && userRating.hasHeart()
        val ratedThumbUp = userRating != null && userRating.ratingStyle == Rating.RATING_THUMB_UP_DOWN &&
            userRating.isRated && userRating.isThumbUp
        val ratedThumbDown = userRating != null && userRating.ratingStyle == Rating.RATING_THUMB_UP_DOWN &&
            userRating.isRated && !userRating.isThumbUp

        var resolvedLikeControl: MediaFeedbackControl? = null
        var resolvedLikeDispatch: MediaFeedbackDispatchTarget? = null
        var resolvedDislikeControl: MediaFeedbackControl? = null
        var resolvedDislikeDispatch: MediaFeedbackDispatchTarget? = null

        pbState?.customActions?.forEach { ca ->
            val caTitle = ca.name?.toString()?.trim().orEmpty()
            val iconName = resolveDrawableEntryName(controller.packageName, ca.icon)
            val classified = LiveNotificationTelemetry.classifyMediaFeedbackAction(
                actionId = ca.action.orEmpty(),
                title = caTitle,
                iconEntryName = iconName,
            )
            if (classified != null) {
                when (classified.kind) {
                    MediaFeedbackKind.LIKE -> if (resolvedLikeControl == null) {
                        val active = classified.isActive || ratedHeartOn || ratedThumbUp
                        resolvedLikeControl = MediaFeedbackControl(
                            label = caTitle.ifEmpty { "Нравится" },
                            isActive = active,
                        )
                        resolvedLikeDispatch = MediaFeedbackDispatchTarget.CustomActionTarget(ca.action, ca.extras)
                    }
                    MediaFeedbackKind.DISLIKE -> if (resolvedDislikeControl == null) {
                        val active = classified.isActive || ratedThumbDown
                        resolvedDislikeControl = MediaFeedbackControl(
                            label = caTitle.ifEmpty { "Не нравится" },
                            isActive = active,
                        )
                        resolvedDislikeDispatch = MediaFeedbackDispatchTarget.CustomActionTarget(ca.action, ca.extras)
                    }
                }
            }
        }

        val sessionRatingStyle = runCatching { controller.ratingType }.getOrDefault(Rating.RATING_NONE)
            .let { if (it != Rating.RATING_NONE) it else (userRating?.ratingStyle ?: Rating.RATING_NONE) }
        val supportsSetRating = ((pbState?.actions ?: 0L) and PlaybackState.ACTION_SET_RATING) != 0L ||
            sessionRatingStyle == Rating.RATING_HEART ||
            sessionRatingStyle == Rating.RATING_THUMB_UP_DOWN

        if (supportsSetRating) {
            when (sessionRatingStyle) {
                Rating.RATING_HEART -> if (resolvedLikeControl == null) {
                    resolvedLikeControl = MediaFeedbackControl(
                        label = "Нравится",
                        isActive = ratedHeartOn,
                    )
                    resolvedLikeDispatch = MediaFeedbackDispatchTarget.HeartRatingTarget(currentlyLiked = ratedHeartOn)
                }
                Rating.RATING_THUMB_UP_DOWN -> {
                    if (resolvedLikeControl == null) {
                        resolvedLikeControl = MediaFeedbackControl(
                            label = "Нравится",
                            isActive = ratedThumbUp,
                        )
                        resolvedLikeDispatch = MediaFeedbackDispatchTarget.ThumbRatingTarget(
                            isThumbUp = true,
                            currentlyActive = ratedThumbUp,
                        )
                    }
                    if (resolvedDislikeControl == null) {
                        resolvedDislikeControl = MediaFeedbackControl(
                            label = "Не нравится",
                            isActive = ratedThumbDown,
                        )
                        resolvedDislikeDispatch = MediaFeedbackDispatchTarget.ThumbRatingTarget(
                            isThumbUp = false,
                            currentlyActive = ratedThumbDown,
                        )
                    }
                }
            }
        }

        if (resolvedLikeControl == null) {
            mediaNotifLikeByPkg[controller.packageName]?.let { fb ->
                resolvedLikeControl = MediaFeedbackControl(
                    label = fb.label.ifEmpty { "Нравится" },
                    isActive = fb.isActive || ratedHeartOn || ratedThumbUp,
                )
                resolvedLikeDispatch = MediaFeedbackDispatchTarget.NotificationIntentTarget(fb.intent)
            }
        }
        if (resolvedDislikeControl == null) {
            mediaNotifDislikeByPkg[controller.packageName]?.let { fb ->
                resolvedDislikeControl = MediaFeedbackControl(
                    label = fb.label.ifEmpty { "Не нравится" },
                    isActive = fb.isActive || ratedThumbDown,
                )
                resolvedDislikeDispatch = MediaFeedbackDispatchTarget.NotificationIntentTarget(fb.intent)
            }
        }

        LauncherNotificationHub.updateMedia(
            state = NowPlayingState(
                packageName = controller.packageName,
                title = title.ifEmpty { controller.packageName },
                artist = artist,
                isPlaying = playback == PlaybackState.STATE_PLAYING || playback == PlaybackState.STATE_BUFFERING,
                albumArt = scaledArt?.asImageBitmap(),
                accentTint = tint,
                sessionActivity = controller.sessionActivity,
                notificationIntent = mediaNotificationIntents[controller.packageName],
                likeControl = resolvedLikeControl,
                dislikeControl = resolvedDislikeControl,
            ),
            controller = controller,
            likeDispatch = resolvedLikeDispatch,
            dislikeDispatch = resolvedDislikeDispatch,
        )
    }
}
