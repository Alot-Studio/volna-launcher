package studio.alot.volna.launcher.core

import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.ClipData
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Build
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.core.app.NotificationManagerCompat
import java.io.File
import java.io.FileNotFoundException
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The way out of a broken launcher. A launcher that crashes on start leaves a phone without a home screen, so each
 * crash is written down (both timestamp counter for 3-in-5-min Safe Mode activation AND full ring-buffered stacktrace
 * log for `.txt` diagnostics export), and after [LIMIT] within [WINDOW_MS] the home screen opens safe mode instead.
 */
object CrashGuard {
    private const val LIMIT = 3
    private const val WINDOW_MS = 5 * 60_000L
    private const val CRASH_LOG_FILE = "volna-crash-log.txt"
    private const val MAX_CRASH_LOG_CHARS = 96_000
    private const val ENTRY_SEPARATOR = "\n========== VOLNA CRASH ENTRY ==========\n"
    private var installed = false

    private fun counterFile(context: Context) = File(context.filesDir, "crashes.txt")
    internal fun crashLogFile(context: Context) = File(context.filesDir, CRASH_LOG_FILE)

    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            val now = System.currentTimeMillis()
            val vCode = currentVersionCode(app)
            runCatching { counterFile(app).appendText("$now|$vCode\n") }
            runCatching { appendCrashStackTrace(app, now, thread, error) }
            previous?.uncaughtException(thread, error)
        }
    }

    internal fun appendCrashStackTrace(
        context: Context,
        timestampMs: Long,
        thread: Thread,
        error: Throwable,
    ) {
        val sw = StringWriter()
        val pw = PrintWriter(sw)
        error.printStackTrace(pw)
        pw.flush()

        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US)
        val pkgInfo = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        val vName = pkgInfo?.versionName ?: "?"
        val vCode = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode else @Suppress("DEPRECATION") pkgInfo.versionCode.toLong()
        } else {
            -1L
        }

        val entry = buildString {
            append("Time: ").append(fmt.format(Date(timestampMs))).append('\n')
            append("Version: ").append(vName).append(" (versionCode=").append(vCode).append(")\n")
            append("Android: ").append(Build.VERSION.RELEASE).append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n")
            append("Device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n')
            append("Thread: ").append(thread.name).append(" (id=").append(thread.hashCode()).append(")\n")
            append("Exception: ").append(error.javaClass.name).append(": ").append(error.message.orEmpty()).append("\n\n")
            append(sw.toString().trimEnd())
            append('\n')
        }

        val logFile = crashLogFile(context)
        val existing = if (logFile.exists()) runCatching { logFile.readText() }.getOrDefault("") else ""
        val blocks = existing.split(ENTRY_SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }
        val kept = (blocks + entry.trim()).takeLast(6)
        var joined = kept.joinToString(ENTRY_SEPARATOR, prefix = ENTRY_SEPARATOR.trimStart())
        if (joined.length > MAX_CRASH_LOG_CHARS) {
            joined = joined.takeLast(MAX_CRASH_LOG_CHARS)
        }
        logFile.writeText(joined)
    }

    internal fun currentVersionCode(context: Context): Long = runCatching {
        val pi = context.packageManager.getPackageInfo(context.packageName, 0)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pi.longVersionCode else @Suppress("DEPRECATION") pi.versionCode.toLong()
    }.getOrDefault(-1L)

    fun crashedTooOften(context: Context): Boolean {
        val since = System.currentTimeMillis() - WINDOW_MS
        val curVer = currentVersionCode(context)
        val recent = runCatching { counterFile(context).readLines() }.getOrDefault(emptyList())
            .count { rawLine ->
                val line = rawLine.trim()
                val ts = line.substringBefore('|').toLongOrNull() ?: return@count false
                val recordedVer = line.substringAfter('|', "").toLongOrNull()
                val sameVersion = if (curVer > 0L) recordedVer == curVer else true
                sameVersion && ts >= since
            }
        return recent >= LIMIT
    }

    /**
     * Resets ONLY the 3-in-5-minute lockout counter so the user can retry launching [HomeActivity],
     * while preserving [CRASH_LOG_FILE] on disk so `.txt` diagnostics remain exportable from Settings!
     */
    fun clear(context: Context) {
        counterFile(context).delete()
    }

    fun clearSavedCrashLogs(context: Context) {
        counterFile(context).delete()
        crashLogFile(context).delete()
    }

    /**
     * Extracts a concise 1–3 line human-readable preview of the latest recorded crash (or Android 11+ exit reason)
     * to display directly inside `SafeModeActivity` without opening external tools.
     */
    fun readLatestCrashPreview(context: Context): String? = runCatching {
        val logFile = crashLogFile(context)
        if (logFile.exists()) {
            val raw = logFile.readText()
            val lastBlock = raw.split(ENTRY_SEPARATOR).map { it.trim() }.lastOrNull { it.isNotEmpty() }
            if (!lastBlock.isNullOrEmpty()) {
                val lines = lastBlock.lines()
                val timeLine = lines.firstOrNull { it.startsWith("Time:") }.orEmpty()
                val verLine = lines.firstOrNull { it.startsWith("Version:") }.orEmpty()
                val excLine = lines.firstOrNull { it.startsWith("Exception:") }
                    ?: lines.firstOrNull { it.contains("Exception") || it.contains("Error") }.orEmpty()
                val firstAt = lines.firstOrNull { it.trimStart().startsWith("at studio.alot.volna") }
                    ?: lines.firstOrNull { it.trimStart().startsWith("at ") }.orEmpty()
                return@runCatching listOf(verLine, timeLine, excLine, firstAt.trim())
                    .filter { it.isNotBlank() }
                    .joinToString("\n")
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val am = context.getSystemService(ActivityManager::class.java)
            val exits = am?.getHistoricalProcessExitReasons(context.packageName, 0, 5).orEmpty()
            val interesting = exits.firstOrNull {
                it.reason == ApplicationExitInfo.REASON_CRASH ||
                    it.reason == ApplicationExitInfo.REASON_CRASH_NATIVE ||
                    it.reason == ApplicationExitInfo.REASON_ANR ||
                    it.reason == ApplicationExitInfo.REASON_INITIALIZATION_FAILURE
            }
            if (interesting != null) {
                val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                return@runCatching "OS Exit: ${exitReasonName(interesting.reason)} (${fmt.format(Date(interesting.timestamp))})\n" +
                    (interesting.description?.takeIf { it.isNotBlank() } ?: "process=${interesting.processName}, status=${interesting.status}")
            }
        }
        null
    }.getOrNull()

    internal fun exitReasonName(reason: Int): String = when (reason) {
        ApplicationExitInfo.REASON_CRASH -> "REASON_CRASH (JVM/Kotlin exception)"
        ApplicationExitInfo.REASON_CRASH_NATIVE -> "REASON_CRASH_NATIVE"
        ApplicationExitInfo.REASON_ANR -> "REASON_ANR"
        ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "REASON_INITIALIZATION_FAILURE"
        ApplicationExitInfo.REASON_LOW_MEMORY -> "REASON_LOW_MEMORY"
        ApplicationExitInfo.REASON_SIGNALED -> "REASON_SIGNALED"
        ApplicationExitInfo.REASON_USER_REQUESTED -> "REASON_USER_REQUESTED"
        ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "REASON_EXCESSIVE_RESOURCE_USAGE"
        ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "REASON_PERMISSION_CHANGE"
        else -> "REASON_$reason"
    }
}

/**
 * Privacy-safe plain-text (`.txt`) Diagnostics Builder & Zero-Permission File Exporter.
 * Works identically inside `:safe` ([SafeModeActivity], zero Compose!) and main Settings.
 * Never exports private notification texts, clipboard contents, contacts, or phone numbers.
 */
object VolnaDiagnosticsExporter {

    private const val DIAG_DIR = "diagnostics"

    fun suggestedFileName(nowMs: Long = System.currentTimeMillis()): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date(nowMs))
        return "volna-diagnostics-$stamp.txt"
    }

    fun buildReportTxt(context: Context, nowMs: Long = System.currentTimeMillis()): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US)
        val pkgInfo = runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
        val vName = pkgInfo?.versionName ?: "?"
        val vCode = if (pkgInfo != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) pkgInfo.longVersionCode else @Suppress("DEPRECATION") pkgInfo.versionCode.toLong()
        } else {
            -1L
        }
        val dm = context.resources.displayMetrics
        val rt = Runtime.getRuntime()
        val usedMb = (rt.totalMemory() - rt.freeMemory()) / (1024 * 1024)
        val maxMb = rt.maxMemory() / (1024 * 1024)

        val stateFile = File(context.filesDir, "wave-launcher-state.json")
        val configSummary = runCatching {
            val picked = PickedProfile.get(context)
            val listenerAllowed = context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
            val stateBytes = if (stateFile.exists()) stateFile.length() else 0L
            val crashesLines = runCatching { File(context.filesDir, "crashes.txt").readLines().size }.getOrDefault(0)
            buildString {
                append("Picked profile: ").append(picked.ifBlank { "(default)" }).append('\n')
                append("State file size: ").append(stateBytes).append(" bytes\n")
                append("NotificationListener allowed: ").append(listenerAllowed).append('\n')
                append("Recent crash counter entries: ").append(crashesLines).append('\n')
            }
        }.getOrElse { "State summary error: ${it.javaClass.simpleName}: ${it.message}\n" }

        val nonSensitiveStateDetail = runCatching {
            if (!stateFile.exists()) {
                "wave-launcher-state.json: not created yet\n"
            } else {
                val st = WaveStateRepository.ensureLoaded(context)
                buildString {
                    append("Favorites count: ").append(st.favorites.size).append('\n')
                    append("Inline folders count: ").append(st.inlineFolders.size).append('\n')
                    append("Top widget deck slots: ").append(st.topWidgetDeck.size).append('\n')
                    append("Show Home notifications panel: ").append(st.showHomeNotificationsPanel).append('\n')
                    append("Calm overload digest enabled: ").append(st.calmOverloadDigestEnabled).append('\n')
                    append("Spam Shield enabled: ").append(st.spamShieldEnabled).append('\n')
                    append("App spam mode overrides: ").append(st.appSpamFilterModes.size).append('\n')
                    append("Allowed type rules: ").append(st.allowedSpamTypeRules.size)
                        .append(", Forced type rules: ").append(st.forcedSpamTypeRules.size).append('\n')
                    append("Online learner channels: ").append(st.spamLearner.channelStats.size)
                        .append(", Sparse token buckets: ").append(st.spamLearner.tokenWeights.size).append('\n')
                }
            }
        }.getOrElse { "WaveLauncherState parse diagnostic: ${it.javaClass.name}: ${it.message}\n" }

        val osExitSection = buildString {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching {
                    val am = context.getSystemService(ActivityManager::class.java)
                    val exits = am?.getHistoricalProcessExitReasons(context.packageName, 0, 8).orEmpty()
                    if (exits.isEmpty()) {
                        append("(no historical exit records reported by ActivityManager)\n")
                    } else {
                        exits.forEachIndexed { idx, info ->
                            append("#").append(idx + 1).append(' ')
                                .append(fmt.format(Date(info.timestamp)))
                                .append(" | process=").append(info.processName)
                                .append(" | reason=").append(CrashGuard.exitReasonName(info.reason))
                                .append(" | status=").append(info.status)
                                .append(" | pss=").append(info.pss / 1024).append("MB\n")
                            if (!info.description.isNullOrBlank()) {
                                append("   description: ").append(info.description).append('\n')
                            }
                            runCatching {
                                info.traceInputStream?.bufferedReader()?.use { reader ->
                                    val snippet = reader.lineSequence().take(45).joinToString("\n   ")
                                    if (snippet.isNotBlank()) {
                                        append("   os_trace:\n   ").append(snippet).append('\n')
                                    }
                                }
                            }
                        }
                    }
                }.onFailure {
                    append("(failed to query ActivityManager exit reasons: ${it.message})\n")
                }
            } else {
                append("(ActivityManager historical exit reasons require Android 11 / API 30+)\n")
            }
        }

        val crashLogFile = CrashGuard.crashLogFile(context)
        val savedCrashText = if (crashLogFile.exists()) {
            runCatching { crashLogFile.readText().trim() }.getOrDefault("(error reading volna-crash-log.txt)")
        } else {
            "(no uncaught JVM/Kotlin stacktraces recorded in volna-crash-log.txt yet)"
        }

        return buildString(8192) {
            append("============================================================\n")
            append("VOLNA LAUNCHER — DIAGNOSTICS & CRASH REPORT (.TXT)\n")
            append("============================================================\n")
            append("Generated: ").append(fmt.format(Date(nowMs))).append('\n')
            append("Package: ").append(context.packageName).append('\n')
            append("Version: ").append(vName).append(" (versionCode=").append(vCode).append(")\n")
            append("Android: ").append(Build.VERSION.RELEASE).append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n")
            append("Device: ").append(Build.MANUFACTURER).append(" / ").append(Build.BRAND).append(" / ").append(Build.MODEL).append('\n')
            append("ABIs: ").append(Build.SUPPORTED_ABIS.joinToString(", ")).append('\n')
            append("Screen: ").append(dm.widthPixels).append('x').append(dm.heightPixels)
                .append(" px (density=").append(dm.density).append(", fontScale=").append(context.resources.configuration.fontScale).append(")\n")
            append("JVM Heap: ").append(usedMb).append(" MB used / ").append(maxMb).append(" MB max\n\n")

            append("---------------- LAUNCHER HEALTH & STATE -------------------\n")
            append(configSummary)
            append(nonSensitiveStateDetail)
            append('\n')

            append("----------- ANDROID OS HISTORICAL PROCESS EXITS ------------\n")
            append(osExitSection)
            append('\n')

            append("------------- RECORDED UNCAUGHT STACKTRACES ----------------\n")
            append(savedCrashText)
            append('\n')
        }
    }

    fun writeReportToUri(context: Context, targetUri: Uri): Boolean = runCatching {
        val txt = buildReportTxt(context)
        context.contentResolver.openOutputStream(targetUri)?.use { out ->
            out.write(txt.toByteArray(Charsets.UTF_8))
            out.flush()
        } != null
    }.getOrDefault(false)

    /**
     * Stages a timestamped `.txt` file under `filesDir/diagnostics/` and launches Android's system Share sheet
     * with a read-only `content://` attachment URI (falling back to plain-text share if needed).
     */
    fun shareDiagnosticsTxt(context: Context): Boolean = runCatching {
        val now = System.currentTimeMillis()
        val fileName = suggestedFileName(now)
        val txt = buildReportTxt(context, now)
        val dir = File(context.filesDir, DIAG_DIR).apply { mkdirs() }
        // Keep only the 3 most recent staged diagnostic files so filesDir stays spotless
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(2)?.forEach { runCatching { it.delete() } }

        val targetFile = File(dir, fileName)
        targetFile.writeText(txt, Charsets.UTF_8)

        val uri = Uri.Builder()
            .scheme("content")
            .authority("${context.packageName}.diagnostics")
            .appendPath(fileName)
            .build()

        val sendFileIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(sendFileIntent, fileName).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
        true
    }.recoverCatching {
        val fallback = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, buildReportTxt(context))
            },
            null,
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(fallback)
        true
    }.getOrDefault(false)
}

/**
 * Minimal zero-dependency, read-only `ContentProvider` serving staged `.txt` diagnostic reports
 * from `filesDir/diagnostics/` so 1-tap `Поделиться .txt` attaches a real `.txt` file into Telegram / Mail / Files.
 */
class VolnaDiagnosticsFileProvider : ContentProvider() {

    private val safeNameRegex = Regex("""^[a-zA-Z0-9._-]+\.txt$""")

    override fun onCreate(): Boolean = true

    private fun resolveSafeFile(uri: Uri): File {
        val ctx = context ?: throw FileNotFoundException("No context")
        val name = uri.lastPathSegment?.trim().orEmpty()
        if (!safeNameRegex.matches(name)) {
            throw FileNotFoundException("Invalid diagnostic filename")
        }
        val dir = File(ctx.filesDir, "diagnostics")
        val file = File(dir, name)
        if (!file.exists() || !file.isFile) {
            throw FileNotFoundException("Diagnostic file not found: $name")
        }
        return file
    }

    override fun getType(uri: Uri): String = "text/plain"

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val file = resolveSafeFile(uri)
        val cols = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val cursor = MatrixCursor(cols, 1)
        val row = Array<Any?>(cols.size) { i ->
            when (cols[i]) {
                OpenableColumns.DISPLAY_NAME -> file.name
                OpenableColumns.SIZE -> file.length()
                else -> null
            }
        }
        cursor.addRow(row)
        return cursor
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val file = resolveSafeFile(uri)
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
