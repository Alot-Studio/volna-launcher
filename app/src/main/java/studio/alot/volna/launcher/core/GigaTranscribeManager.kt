package studio.alot.volna.launcher.core

import android.Manifest
import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.net.Uri
import android.os.Environment
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineNemoEncDecCtcModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import org.apache.commons.compress.compressors.bzip2.BZip2CompressorInputStream
import org.apache.commons.compress.compressors.gzip.GzipCompressorInputStream
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.URI
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.zip.ZipInputStream
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

@Immutable
sealed interface GigaModelState {
    data object NotInstalled : GigaModelState

    @Immutable
    data class Downloading(
        val progressPercent: Int,
        val downloadedMb: Int,
        val totalMb: Int,
        val currentFile: String = "",
    ) : GigaModelState

    @Immutable
    data class Ready(
        val variantLabel: String,
        val sizeMb: Int,
    ) : GigaModelState

    @Immutable
    data class Error(
        val message: String,
    ) : GigaModelState
}

enum class VoiceWordChangeKind {
    ADDED,
    REPLACED,
}

@Immutable
data class VoiceWordAnimEvent(
    val relStart: Int,
    val relEnd: Int,
    val kind: VoiceWordChangeKind,
    val triggerAtMs: Long,
)

@Immutable
data class SplicedVoiceEdit(
    val fullText: String,
    val insertedStart: Int,
    val insertedEnd: Int,
    val cursorOffset: Int,
)

@Immutable
sealed interface GigaVoiceState {
    data object Idle : GigaVoiceState

    @Immutable
    data class Recording(
        val elapsedMs: Long,
        val level: Float,
        val liveText: String = "",
        val isRefining: Boolean = false,
    ) : GigaVoiceState

    @Immutable
    data class Transcribing(
        val previewText: String = "",
    ) : GigaVoiceState
}

sealed interface GigaDownloadPlan {
    data class Archive(val url: String) : GigaDownloadPlan
    data class MultiFile(val files: List<Pair<String, String>>) : GigaDownloadPlan
}

private sealed interface InstalledGigaFiles {
    val totalBytes: Long
    val variantLabel: String

    data class Transducer(
        val encoder: File,
        val decoder: File,
        val joiner: File,
        val tokens: File,
        override val totalBytes: Long,
    ) : InstalledGigaFiles {
        override val variantLabel: String = "GigaAM RNN-T"
    }

    data class NemoCtc(
        val model: File,
        val tokens: File,
        override val totalBytes: Long,
    ) : InstalledGigaFiles {
        override val variantLabel: String = "GigaAM CTC"
    }
}

/**
 * On-device GigaAM-v3 / v4 punctuated speech transcription manager powered by `sherpa-onnx`:
 * - Uses official GitHub Releases (`github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/...`) by default
 *   so downloads work directly in Russia without VPN or `huggingface.co` / `us.aws.cdn.hf.co` DNS failures!
 * - 3-Layer Resilient Downloader:
 *   1. Direct HTTPS streaming + `.tar.bz2` / `.tar.gz` / `.zip` extraction.
 *   2. Raw-IP DNS fallback (`77.88.8.8` Yandex / `8.8.8.8` Google / `1.1.1.1` Cloudflare) with full TLS SNI
 *      if system DNS fails (`UnknownHostException`).
 *   3. Automatic fallback to Android's system `DownloadManager` (`com.android.providers.downloads`) if the
 *      launcher's own UID is restricted by a per-app firewall / VPN split-tunneling!
 * - Records 16 kHz mono PCM up to 40 seconds (`MAX_RECORDING_SECONDS = 40`), pre-warming the native
 *   recognizer while the user speaks, and splits >25s utterances at quiet pauses for 100% recall.
 */
object GigaTranscribeManager {

    const val LEGACY_HF_GIGA_URL = "https://huggingface.co/Alexxerm/gigaam-v3-e2e-rnnt-sherpa-onnx"

    /** Official punctuated GigaAM-v3 RNN-T INT8 archive on GitHub Releases (~162 MB, unblocked in RU). */
    const val PRESET_GITHUB_V3_RU_URL =
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-nemo-transducer-punct-giga-am-v3-russian-2025-12-16.tar.bz2"

    /** Official punctuated GigaAM-v4 RU+EN RNN-T INT8 archive on GitHub Releases (~159 MB). */
    const val PRESET_GITHUB_V4_RU_EN_URL =
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-nemo-transducer-punct-giga-am-v4-ru-en-2026-11-28.tar.bz2"

    /** Official punctuated GigaAM-v3 Fast CTC INT8 archive on GitHub Releases (~155 MB). */
    const val PRESET_GITHUB_V3_CTC_URL =
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/asr-models/sherpa-onnx-nemo-ctc-punct-giga-am-v3-russian-2025-12-16.tar.bz2"

    const val DEFAULT_GIGA_MODEL_URL = PRESET_GITHUB_V3_RU_URL

    const val SAMPLE_RATE = 16_000
    const val MAX_RECORDING_SECONDS = 40
    const val MAX_RECORDING_MS = MAX_RECORDING_SECONDS * 1_000L
    const val MAX_SAMPLES = SAMPLE_RATE * MAX_RECORDING_SECONDS

    private const val MODEL_DIR_NAME = "gigaam_model"
    private const val IDLE_UNLOAD_DELAY_MS = 3 * 60_000L
    private const val APPROX_EXPECTED_TOTAL_BYTES = 170_197_019L
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) WaveLauncher/0.3.1"

    private val TRANSDUCER_REQUIRED_FILES = listOf(
        "encoder.int8.onnx",
        "decoder.onnx",
        "joiner.onnx",
        "tokens.txt",
    )

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val recognizerMutex = Mutex()

    private val _modelState = MutableStateFlow<GigaModelState>(GigaModelState.NotInstalled)
    val modelState: StateFlow<GigaModelState> = _modelState

    private val _voiceState = MutableStateFlow<GigaVoiceState>(GigaVoiceState.Idle)
    val voiceState: StateFlow<GigaVoiceState> = _voiceState

    @Volatile
    private var cachedRecognizer: OfflineRecognizer? = null

    @Volatile
    private var cachedSignature: String? = null

    private var downloadJob: Job? = null
    private var idleUnloadJob: Job? = null
    private var recordJob: Job? = null

    @Volatile
    private var activeSystemDownloadId: Long = -1L

    private val stopRecordingSignal = AtomicBoolean(false)
    private val cancelRecordingSignal = AtomicBoolean(false)

    @Volatile
    private var recordedBuffer: ShortArray? = null

    @Volatile
    private var recordedCount: Int = 0

    @Volatile
    private var onAutoCompleteCallback: ((String?) -> Unit)? = null

    @Volatile
    private var onLivePartialCallback: ((String) -> Unit)? = null

    @Volatile
    private var liveRecognizedText: String = ""

    @Volatile
    private var liveCommittedPrefixText: String = ""

    @Volatile
    private var liveCommittedSampleOffset: Int = 0

    fun hasMicPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    fun modelDir(context: Context): File = File(context.filesDir, MODEL_DIR_NAME)

    /** Auto-migrates v5's unreachable HuggingFace URL to the working GitHub Releases URL. */
    fun migrateUrlIfLegacyHf(storedUrl: String): String {
        val clean = storedUrl.trim()
        return if (clean.isEmpty() || clean.equals(LEGACY_HF_GIGA_URL, ignoreCase = true)) {
            DEFAULT_GIGA_MODEL_URL
        } else {
            clean
        }
    }

    fun refreshModelState(context: Context): GigaModelState {
        if (_modelState.value is GigaModelState.Downloading) return _modelState.value
        val installed = inspectInstalledFiles(modelDir(context))
        val next = if (installed != null) {
            GigaModelState.Ready(
                variantLabel = installed.variantLabel,
                sizeMb = (installed.totalBytes / (1024L * 1024L)).toInt().coerceAtLeast(1),
            )
        } else {
            GigaModelState.NotInstalled
        }
        _modelState.value = next
        return next
    }

    fun isModelReady(context: Context): Boolean = inspectInstalledFiles(modelDir(context)) != null

    /**
     * Pure URL planner (unit-tested):
     * - `.tar.bz2`, `.tbz2`, `.tar.gz`, `.tgz`, `.zip` URLs -> [GigaDownloadPlan.Archive]
     * - HuggingFace repo URLs (`huggingface.co/<owner>/<repo>[/tree|resolve/<branch>[/file]]`) ->
     *   4 direct `/resolve/<branch>/<file>?download=true` URLs
     * - Custom HTTP(S) directory URLs -> 4 direct `<base>/<file>` URLs
     */
    fun resolveDownloadPlan(rawUrl: String): GigaDownloadPlan {
        val trimmed = rawUrl.trim().ifEmpty { DEFAULT_GIGA_MODEL_URL }
        val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }

        val parsed = runCatching { URI(normalized) }.getOrNull()
        val pathLower = (parsed?.path ?: normalized.substringBefore('?')).trimEnd('/').lowercase()
        if (pathLower.endsWith(".tar.bz2") ||
            pathLower.endsWith(".tbz2") ||
            pathLower.endsWith(".tar.gz") ||
            pathLower.endsWith(".tgz") ||
            pathLower.endsWith(".zip")
        ) {
            return GigaDownloadPlan.Archive(normalized)
        }

        val host = parsed?.host?.lowercase().orEmpty()
        if (host == "huggingface.co" || host.endsWith(".huggingface.co") || host == "hf.co") {
            val segments = (parsed?.path ?: "").trim('/').split('/').filter { it.isNotEmpty() }
            if (segments.size >= 2) {
                val owner = segments[0]
                val repo = segments[1]
                val branch = if (segments.size >= 4 && (segments[2] == "tree" || segments[2] == "resolve" || segments[2] == "blob")) {
                    segments[3]
                } else {
                    "main"
                }
                val baseResolve = "https://huggingface.co/$owner/$repo/resolve/$branch"
                return GigaDownloadPlan.MultiFile(
                    TRANSDUCER_REQUIRED_FILES.map { fileName ->
                        fileName to "$baseResolve/$fileName?download=true"
                    },
                )
            }
        }

        var baseUrl = normalized.substringBefore('?').trimEnd('/')
        val lowerTail = baseUrl.substringAfterLast('/').lowercase()
        if (lowerTail.endsWith(".onnx") || lowerTail == "tokens.txt") {
            baseUrl = baseUrl.substringBeforeLast('/')
        }
        return GigaDownloadPlan.MultiFile(
            TRANSDUCER_REQUIRED_FILES.map { fileName ->
                fileName to "$baseUrl/$fileName"
            },
        )
    }

    /** Formats elapsed recording duration as `0:00`..`0:40`. */
    fun formatElapsedMmSs(elapsedMs: Long): String {
        val totalSec = (elapsedMs / 1000L).toInt().coerceIn(0, MAX_RECORDING_SECONDS)
        val m = totalSec / 60
        val s = totalSec % 60
        return "%d:%02d".format(m, s)
    }

    /**
     * Polishes live and final GigaAM transcripts for modern search & dictation UX:
     * - Collapses redundant whitespace and removes stray spaces before punctuation (`, . ! ? : ;`).
     * - Ensures clean spaces after commas/semicolons when followed by letters (without touching URLs, emails, or times).
     * - Capitalizes sentence beginnings cleanly while preserving `@handles`, emails, and domains.
     * - Strips a lone trailing period on single-sentence utterances (`"Телеграм."` -> `"Телеграм"`) so spoken app
     *   names and search queries look crisp, while preserving `?`, `!`, commas, and multi-sentence periods.
     */
    fun polishVoiceTranscript(raw: String, isFinal: Boolean = true): String {
        var s = raw.replace(Regex("\\s+"), " ").trim()
        if (s.isEmpty()) return ""

        // Remove accidental spaces right before punctuation marks
        s = s.replace(Regex("\\s+([,.!?;:])"), "$1")
        // Ensure a space after comma or semicolon when followed immediately by a letter
        s = s.replace(Regex("([,;])(?=[A-Za-zА-Яа-яЁё])"), "$1 ")

        val firstToken = s.substringBefore(' ')
        val isTechnicalToken = firstToken.startsWith('@') ||
            '@' in firstToken ||
            firstToken.startsWith("http://", ignoreCase = true) ||
            firstToken.startsWith("https://", ignoreCase = true) ||
            (firstToken.contains('.') && firstToken.none { it.isUpperCase() } && !firstToken.endsWith('.'))

        if (!isTechnicalToken) {
            val chars = s.toCharArray()
            var capNextLetter = true
            for (i in chars.indices) {
                val c = chars[i]
                if (capNextLetter && c.isLetter()) {
                    chars[i] = c.titlecaseChar()
                    capNextLetter = false
                } else if (c == '.' || c == '!' || c == '?') {
                    // Only treat '.' as sentence boundary if followed by whitespace
                    if (c != '.' || (i + 1 < chars.size && chars[i + 1].isWhitespace())) {
                        capNextLetter = true
                    }
                } else if (!c.isWhitespace() && c != '"' && c != '«' && c != '(') {
                    capNextLetter = false
                }
            }
            s = String(chars)
        }

        // Strip lone trailing period on single-sentence utterances ("Телеграм." -> "Телеграм")
        if (s.endsWith('.') && !s.endsWith("..")) {
            val withoutLast = s.dropLast(1).trimEnd()
            val hasEarlierSentenceBreak = Regex("[.!?]\\s+").containsMatchIn(withoutLast)
            if (!hasEarlierSentenceBreak && withoutLast.isNotEmpty()) {
                s = withoutLast
            }
        }
        return if (isFinal) s.trim() else s
    }

    /**
     * Splices live or final dictated speech right at the user's cursor / selection (`before` | cursor | `after`):
     * - Works seamlessly at index 0 (beginning), mid-sentence, or at the end of existing text.
     * - Automatically adjusts mid-sentence capitalization (preserving acronyms like `ИИ`/`ВК`, Latin brands like
     *   `Telegram`, `@handles`, and sentence starts after `. ! ? \n`).
     * - Inserts clean boundary spaces without doubling whitespace or detaching punctuation, and keeps the cursor
     *   right at the end of the newly dictated span (`cursorOffset = insertedEnd`).
     */
    fun spliceVoiceAtCursor(
        before: String,
        spoken: String,
        after: String,
    ): SplicedVoiceEdit {
        val clean = spoken.trim()
        if (clean.isEmpty()) {
            return SplicedVoiceEdit(
                fullText = before + after,
                insertedStart = before.length,
                insertedEnd = before.length,
                cursorOffset = before.length,
            )
        }

        val beforeTrimmed = before.trimEnd()
        val isSentenceStart = beforeTrimmed.isEmpty() || beforeTrimmed.last() in ".!?\n"

        val firstToken = clean.substringBefore(' ')
        val tokenCore = firstToken.trim(',', '.', '!', '?', ';', ':', '"', '«', '»', '(', ')')
        val preserveLeadingUpper = isSentenceStart ||
            firstToken.startsWith('@') ||
            '@' in firstToken ||
            '.' in tokenCore ||
            tokenCore == "I" ||
            (tokenCore.firstOrNull() in 'A'..'Z') ||
            (tokenCore.length >= 2 && tokenCore.drop(1).any { it.isUpperCase() })

        val adjustedSpoken = if (!preserveLeadingUpper && clean.first().isUpperCase()) {
            clean.first().lowercaseChar() + clean.substring(1)
        } else {
            clean
        }

        val attachesDirectlyBefore = adjustedSpoken.first() in ",.!?;:»)]"
        val effectiveBefore = when {
            attachesDirectlyBefore -> before.trimEnd(' ', '\t')
            before.isNotEmpty() && !before.last().isWhitespace() && before.last() !in "«([\"" -> "$before "
            else -> before
        }

        val needSpaceAfter = after.isNotEmpty() &&
            !after.first().isWhitespace() &&
            after.first() !in ",.!?;:»)]\""
        val effectiveAfter = if (needSpaceAfter) " $after" else after

        val insStart = effectiveBefore.length
        val insEnd = insStart + adjustedSpoken.length
        return SplicedVoiceEdit(
            fullText = effectiveBefore + adjustedSpoken + effectiveAfter,
            insertedStart = insStart,
            insertedEnd = insEnd,
            cursorOffset = insEnd,
        )
    }

    private data class WordSpanToken(
        val word: String,
        val relStart: Int,
        val relEnd: Int,
    )

    private val NON_SPACE_WORD_REGEX = Regex("\\S+")

    /**
     * Computes per-word addition (`ADDED`) and auto-correction/replacement (`REPLACED`) animation events
     * between consecutive streaming GigaAM hypotheses so new words cascade in smoothly and refined words shimmer.
     */
    fun diffLiveSpokenWords(
        previousSpoken: String,
        currentSpoken: String,
        nowMs: Long,
        existingEvents: List<VoiceWordAnimEvent> = emptyList(),
        activeWindowMs: Long = 580L,
    ): List<VoiceWordAnimEvent> {
        val currTrim = currentSpoken.trim()
        if (currTrim.isEmpty()) return emptyList()
        val prevTrim = previousSpoken.trim()
        if (currTrim == prevTrim) {
            return existingEvents.filter { nowMs - it.triggerAtMs <= activeWindowMs }
        }

        val prevTokens = NON_SPACE_WORD_REGEX.findAll(prevTrim)
            .map { WordSpanToken(it.value, it.range.first, it.range.last + 1) }
            .toList()
        val currTokens = NON_SPACE_WORD_REGEX.findAll(currTrim)
            .map { WordSpanToken(it.value, it.range.first, it.range.last + 1) }
            .toList()

        if (currTokens.isEmpty()) return emptyList()

        var lcp = 0
        val maxPrefix = min(prevTokens.size, currTokens.size)
        while (lcp < maxPrefix && prevTokens[lcp].word == currTokens[lcp].word) {
            lcp++
        }

        var lcs = 0
        val maxSuffix = min(prevTokens.size - lcp, currTokens.size - lcp)
        while (
            lcs < maxSuffix &&
            prevTokens[prevTokens.size - 1 - lcs].word == currTokens[currTokens.size - 1 - lcs].word
        ) {
            lcs++
        }

        val liveExisting = existingEvents.filter { nowMs - it.triggerAtMs <= activeWindowMs }
        val result = ArrayList<VoiceWordAnimEvent>(currTokens.size)

        // 1. Keep any still-animating unchanged prefix word events
        for (i in 0 until lcp) {
            val tok = currTokens[i]
            val prevTok = prevTokens[i]
            val match = liveExisting.firstOrNull { it.relStart == prevTok.relStart && it.relEnd == prevTok.relEnd }
            if (match != null) {
                result.add(match.copy(relStart = tok.relStart, relEnd = tok.relEnd))
            }
        }

        // 2. Classify changed / newly added middle or trailing words
        val oldChangedCount = (prevTokens.size - lcp - lcs).coerceAtLeast(0)
        val newChangedCount = (currTokens.size - lcp - lcs).coerceAtLeast(0)
        for (k in 0 until newChangedCount) {
            val currTok = currTokens[lcp + k]
            val kind = if (k < oldChangedCount) {
                val oldWord = prevTokens[lcp + k].word
                // Trailing word simply growing letters ("при" -> "привет") animates as ADDED;
                // casing/spelling/punctuation refinement ("теле" -> "Телеграм", "привет" -> "Привет,") animates as REPLACED!
                val isSimplePrefixGrowth = (lcs == 0) &&
                    (k == newChangedCount - 1) &&
                    currTok.word.startsWith(oldWord) &&
                    currTok.word != oldWord
                if (isSimplePrefixGrowth) VoiceWordChangeKind.ADDED else VoiceWordChangeKind.REPLACED
            } else {
                VoiceWordChangeKind.ADDED
            }
            val staggerMs = if (kind == VoiceWordChangeKind.ADDED) (k * 42L).coerceAtMost(210L) else (k * 28L).coerceAtMost(140L)
            result.add(
                VoiceWordAnimEvent(
                    relStart = currTok.relStart,
                    relEnd = currTok.relEnd,
                    kind = kind,
                    triggerAtMs = nowMs + staggerMs,
                ),
            )
        }

        // 3. Shift & preserve any still-animating unchanged suffix word events
        for (s in 0 until lcs) {
            val currTok = currTokens[currTokens.size - lcs + s]
            val prevTok = prevTokens[prevTokens.size - lcs + s]
            val match = liveExisting.firstOrNull { it.relStart == prevTok.relStart && it.relEnd == prevTok.relEnd }
            if (match != null) {
                result.add(match.copy(relStart = currTok.relStart, relEnd = currTok.relEnd))
            }
        }

        return result
    }

    /**
     * Pure silence-aware audio segmenter (unit-tested):
     * GigaAM-v3/v4 was trained on <=30s chunks. For recordings >25s (up to 40s), finds the
     * quietest 160ms pause between 14s and 25s so speech is split cleanly between words.
     */
    fun splitSamplesForGigaAm(
        samples: FloatArray,
        sampleRate: Int = SAMPLE_RATE,
        maxChunkSec: Int = 25,
        minSplitSec: Int = 14,
    ): List<FloatArray> {
        if (samples.isEmpty()) return emptyList()
        val trimmed = trimLeadingAndTrailingSilence(samples, sampleRate)
        if (trimmed.size < sampleRate / 10) return emptyList()

        val maxChunkSamples = maxChunkSec * sampleRate
        if (trimmed.size <= maxChunkSamples + sampleRate) {
            return listOf(trimmed)
        }

        val chunks = ArrayList<FloatArray>(2)
        var start = 0
        val windowSize = (sampleRate * 0.16f).roundToInt().coerceAtLeast(256)
        val stride = (sampleRate * 0.04f).roundToInt().coerceAtLeast(64)
        val minSplitSamples = minSplitSec * sampleRate

        while (start < trimmed.size) {
            val remaining = trimmed.size - start
            if (remaining <= maxChunkSamples + sampleRate) {
                chunks.add(trimmed.copyOfRange(start, trimmed.size))
                break
            }

            val searchFrom = (start + minSplitSamples).coerceAtMost(trimmed.size - windowSize)
            val searchTo = (start + maxChunkSamples).coerceAtMost(trimmed.size - windowSize)

            var bestCenter = start + maxChunkSamples
            var lowestEnergy = Float.MAX_VALUE

            var pos = searchFrom
            while (pos <= searchTo) {
                var sumSq = 0f
                val endWin = min(pos + windowSize, trimmed.size)
                var i = pos
                while (i < endWin) {
                    val v = trimmed[i]
                    sumSq += v * v
                    i++
                }
                if (sumSq < lowestEnergy) {
                    lowestEnergy = sumSq
                    bestCenter = pos + (endWin - pos) / 2
                }
                pos += stride
            }

            val splitAt = bestCenter.coerceIn(start + sampleRate, trimmed.size)
            chunks.add(trimmed.copyOfRange(start, splitAt))
            start = splitAt
        }
        return chunks.filter { it.size >= sampleRate / 10 }
    }

    private fun trimLeadingAndTrailingSilence(samples: FloatArray, sampleRate: Int): FloatArray {
        val frame = (sampleRate * 0.02f).roundToInt().coerceAtLeast(160)
        val pad = (sampleRate * 0.20f).roundToInt()
        val thresholdSq = 0.0035f * 0.0035f * frame

        var firstVoice = -1
        var i = 0
        while (i + frame <= samples.size) {
            var sumSq = 0f
            for (j in i until i + frame) {
                val v = samples[j]
                sumSq += v * v
            }
            if (sumSq >= thresholdSq) {
                firstVoice = i
                break
            }
            i += frame
        }
        if (firstVoice < 0) return FloatArray(0)

        var lastVoice = firstVoice + frame
        var k = samples.size - frame
        while (k >= firstVoice) {
            var sumSq = 0f
            for (j in k until k + frame) {
                val v = samples[j]
                sumSq += v * v
            }
            if (sumSq >= thresholdSq) {
                lastVoice = k + frame
                break
            }
            k -= frame
        }

        val from = (firstVoice - pad).coerceAtLeast(0)
        val to = (lastVoice + pad).coerceAtMost(samples.size)
        return if (from == 0 && to == samples.size) samples else samples.copyOfRange(from, to)
    }

    fun startDownload(context: Context, customUrl: String, forceSystemDownloader: Boolean = false) {
        if (downloadJob?.isActive == true) return
        val appCtx = context.applicationContext
        val urlToUse = customUrl.trim().ifEmpty { DEFAULT_GIGA_MODEL_URL }
        val primaryPlan = resolveDownloadPlan(urlToUse)

        downloadJob = scope.launch {
            val destDir = modelDir(appCtx).apply { mkdirs() }
            try {
                _modelState.value = GigaModelState.Downloading(
                    progressPercent = 0,
                    downloadedMb = 0,
                    totalMb = 162,
                    currentFile = "",
                )

                if (forceSystemDownloader) {
                    val archiveUrl = (primaryPlan as? GigaDownloadPlan.Archive)?.url ?: DEFAULT_GIGA_MODEL_URL
                    downloadViaSystemDownloadManager(appCtx, archiveUrl, destDir)
                } else {
                    try {
                        executePlanDirect(primaryPlan, destDir)
                    } catch (firstErr: Throwable) {
                        if (firstErr is CancellationException) throw firstErr
                        cleanPartFiles(destDir)

                        // Failover 1: If user tried HuggingFace and got UnknownHostException / timeout, switch to GitHub Releases!
                        val fallbackGitHubUrl = DEFAULT_GIGA_MODEL_URL
                        val triedHfOrOther = (primaryPlan as? GigaDownloadPlan.Archive)?.url != fallbackGitHubUrl
                        var recovered = false

                        if (triedHfOrOther && isNetworkOrDnsError(firstErr)) {
                            recovered = runCatching {
                                executePlanDirect(GigaDownloadPlan.Archive(fallbackGitHubUrl), destDir)
                            }.isSuccess
                            if (!recovered) cleanPartFiles(destDir)
                        }

                        // Failover 2: If launcher UID sockets/DNS are blocked by per-app firewall or VPN split-tunneling,
                        // delegate automatically to Android's system DownloadManager (`com.android.providers.downloads`)!
                        if (!recovered && isNetworkOrDnsError(firstErr)) {
                            val sysUrl = (primaryPlan as? GigaDownloadPlan.Archive)?.url ?: fallbackGitHubUrl
                            downloadViaSystemDownloadManager(appCtx, sysUrl, destDir)
                        } else if (!recovered) {
                            throw firstErr
                        }
                    }
                }

                unloadRecognizer()
                val verified = inspectInstalledFiles(destDir)
                if (verified != null) {
                    _modelState.value = GigaModelState.Ready(
                        variantLabel = verified.variantLabel,
                        sizeMb = (verified.totalBytes / (1024L * 1024L)).toInt().coerceAtLeast(1),
                    )
                } else {
                    _modelState.value = GigaModelState.Error("Файлы модели не найдены после распаковки")
                }
            } catch (_: CancellationException) {
                removeActiveSystemDownload(appCtx)
                cleanPartFiles(destDir)
                refreshModelState(appCtx)
            } catch (e: Throwable) {
                removeActiveSystemDownload(appCtx)
                cleanPartFiles(destDir)
                _modelState.value = GigaModelState.Error(e.localizedMessage ?: e.javaClass.simpleName)
            }
        }
    }

    private suspend fun executePlanDirect(plan: GigaDownloadPlan, destDir: File) {
        when (plan) {
            is GigaDownloadPlan.Archive -> downloadAndExtractArchive(plan.url, destDir)
            is GigaDownloadPlan.MultiFile -> downloadMultiFiles(plan.files, destDir)
        }
    }

    private fun isNetworkOrDnsError(t: Throwable): Boolean =
        t is UnknownHostException ||
            t is java.net.SocketException ||
            t is java.net.SocketTimeoutException ||
            t.cause is UnknownHostException

    fun cancelDownload(context: Context) {
        removeActiveSystemDownload(context.applicationContext)
        downloadJob?.cancel()
        downloadJob = null
        cleanPartFiles(modelDir(context))
        val installed = inspectInstalledFiles(modelDir(context))
        _modelState.value = if (installed != null) {
            GigaModelState.Ready(
                variantLabel = installed.variantLabel,
                sizeMb = (installed.totalBytes / (1024L * 1024L)).toInt().coerceAtLeast(1),
            )
        } else {
            GigaModelState.NotInstalled
        }
    }

    private fun removeActiveSystemDownload(context: Context) {
        val id = activeSystemDownloadId
        if (id != -1L) {
            activeSystemDownloadId = -1L
            runCatching {
                context.getSystemService(DownloadManager::class.java)?.remove(id)
            }
        }
    }

    /** Universal offline archive importer supporting `.tar.bz2`, `.tar.gz`, and `.zip` via magic bytes! */
    fun importArchiveFromUri(context: Context, uri: Uri, onDone: (Boolean) -> Unit = {}) {
        if (downloadJob?.isActive == true) return
        val appCtx = context.applicationContext
        downloadJob = scope.launch {
            val destDir = modelDir(appCtx).apply { mkdirs() }
            try {
                _modelState.value = GigaModelState.Downloading(
                    progressPercent = 15,
                    downloadedMb = 0,
                    totalMb = 162,
                    currentFile = "Распаковка…",
                )
                val extractedFiles = appCtx.contentResolver.openInputStream(uri)?.use { rawIn ->
                    extractArchiveAutoDetect(BufferedInputStream(rawIn, 128 * 1024), destDir)
                } ?: error("Не удалось открыть выбранный файл архива")

                if (extractedFiles.isNotEmpty()) {
                    purgeStaleModelFiles(destDir, keepNames = extractedFiles)
                }

                unloadRecognizer()
                val verified = inspectInstalledFiles(destDir)
                if (verified != null) {
                    _modelState.value = GigaModelState.Ready(
                        variantLabel = verified.variantLabel,
                        sizeMb = (verified.totalBytes / (1024L * 1024L)).toInt().coerceAtLeast(1),
                    )
                    withContext(Dispatchers.Main) { onDone(true) }
                } else {
                    _modelState.value = GigaModelState.Error("В архиве не найдены .onnx и tokens.txt")
                    withContext(Dispatchers.Main) { onDone(false) }
                }
            } catch (e: Throwable) {
                cleanPartFiles(destDir)
                _modelState.value = GigaModelState.Error(e.localizedMessage ?: "Ошибка распаковки архива")
                withContext(Dispatchers.Main) { onDone(false) }
            }
        }
    }

    fun deleteModel(context: Context) {
        removeActiveSystemDownload(context.applicationContext)
        downloadJob?.cancel()
        downloadJob = null
        scope.launch {
            unloadRecognizer()
            runCatching { modelDir(context).deleteRecursively() }
            _modelState.value = GigaModelState.NotInstalled
        }
    }

    @SuppressLint("MissingPermission")
    fun startVoiceRecording(
        context: Context,
        onPartialTranscribed: ((String) -> Unit)? = null,
        onTranscribed: (String?) -> Unit,
    ): Boolean {
        if (!hasMicPermission(context)) return false
        if (!isModelReady(context)) return false
        if (_voiceState.value !is GigaVoiceState.Idle) return false

        val appCtx = context.applicationContext
        stopRecordingSignal.set(false)
        cancelRecordingSignal.set(false)
        onAutoCompleteCallback = onTranscribed
        onLivePartialCallback = onPartialTranscribed
        liveRecognizedText = ""
        liveCommittedPrefixText = ""
        liveCommittedSampleOffset = 0

        idleUnloadJob?.cancel()
        scope.launch { runCatching { ensureRecognizerLoaded(appCtx) } }

        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(SAMPLE_RATE / 5 * 2)

        val recorder = runCatching {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2,
            )
        }.getOrNull()?.takeIf { it.state == AudioRecord.STATE_INITIALIZED }
            ?: runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2,
                )
            }.getOrNull()?.takeIf { it.state == AudioRecord.STATE_INITIALIZED }
            ?: return false

        val pcmAccumulator = ShortArray(MAX_SAMPLES)
        recordedBuffer = pcmAccumulator
        recordedCount = 0
        _voiceState.value = GigaVoiceState.Recording(elapsedMs = 0L, level = 0f, liveText = "", isRefining = false)

        recordJob = scope.launch {
            val readChunk = ShortArray(1024)
            val startNano = System.nanoTime()
            var autoHitLimit = false
            val liveRefiningFlag = AtomicBoolean(false)

            // Background sliding-window GigaAM decoder: produces live punctuated & self-correcting text
            // every ~360ms while AudioRecord captures continuously with zero dropped samples!
            val livePreviewJob = launch(Dispatchers.Default) {
                var lastDecodedCount = 0
                var settledAfterPause = false
                val minStepSamples = (SAMPLE_RATE * 0.20f).roundToInt()
                val freezeThresholdSamples = 19 * SAMPLE_RATE

                while (isActive && !stopRecordingSignal.get() && !cancelRecordingSignal.get()) {
                    delay(260L)
                    if (stopRecordingSignal.get() || cancelRecordingSignal.get()) break
                    val snapCount = recordedCount
                    if (snapCount < SAMPLE_RATE / 3) continue
                    val deltaSamples = snapCount - lastDecodedCount
                    if (deltaSamples < minStepSamples) continue

                    // Check if the newly arrived slice has voice energy (or run 1 settling pass right after a pause)
                    var deltaSq = 0.0
                    var idx = lastDecodedCount
                    while (idx < snapCount) {
                        val v = pcmAccumulator[idx] / 32768.0
                        deltaSq += v * v
                        idx++
                    }
                    val deltaRms = sqrt(deltaSq / deltaSamples.coerceAtLeast(1)).toFloat()
                    if (deltaRms >= 0.0042f) {
                        settledAfterPause = false
                    } else if (!settledAfterPause && lastDecodedCount > liveCommittedSampleOffset) {
                        settledAfterPause = true
                    } else if (lastDecodedCount > 0) {
                        lastDecodedCount = snapCount
                        continue
                    }

                    liveRefiningFlag.set(true)
                    runCatching {
                        var activeOffset = liveCommittedSampleOffset
                        val activeLen = snapCount - activeOffset

                        // Freeze completed older clause around 10..15s pause when utterance exceeds 19s
                        if (activeLen > freezeThresholdSamples) {
                            val windowFloats = FloatArray(activeLen)
                            for (k in 0 until activeLen) {
                                windowFloats[k] = pcmAccumulator[activeOffset + k] / 32768.0f
                            }
                            val splitOffset = findQuietestPauseOffset(
                                samples = windowFloats,
                                sampleRate = SAMPLE_RATE,
                                fromSec = 9,
                                toSec = 14,
                            )
                            if (splitOffset > SAMPLE_RATE * 4) {
                                val firstChunk = trimLeadingAndTrailingSilence(
                                    windowFloats.copyOfRange(0, splitOffset),
                                    SAMPLE_RATE,
                                )
                                if (firstChunk.size >= SAMPLE_RATE / 8) {
                                    val frozenPart = recognizerMutex.withLock {
                                        if (stopRecordingSignal.get() || cancelRecordingSignal.get()) return@withLock ""
                                        val rec = ensureRecognizerLoadedLocked(appCtx)
                                        var txt = ""
                                        rec.createStream().use { stream ->
                                            stream.acceptWaveform(firstChunk, SAMPLE_RATE)
                                            rec.decode(stream)
                                            txt = rec.getResult(stream).text.trim()
                                        }
                                        txt
                                    }
                                    if (frozenPart.isNotEmpty()) {
                                        liveCommittedPrefixText = listOf(liveCommittedPrefixText, frozenPart)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" ")
                                    }
                                }
                                activeOffset += splitOffset
                                liveCommittedSampleOffset = activeOffset
                            }
                        }

                        val tailLen = snapCount - activeOffset
                        if (tailLen >= SAMPLE_RATE / 6) {
                            val tailFloats = FloatArray(tailLen)
                            for (k in 0 until tailLen) {
                                tailFloats[k] = pcmAccumulator[activeOffset + k] / 32768.0f
                            }
                            val trimmedTail = trimLeadingAndTrailingSilence(tailFloats, SAMPLE_RATE)
                            val tailDecoded = if (trimmedTail.size >= SAMPLE_RATE / 10) {
                                recognizerMutex.withLock {
                                    if (stopRecordingSignal.get() || cancelRecordingSignal.get()) return@withLock null
                                    val rec = ensureRecognizerLoadedLocked(appCtx)
                                    var txt = ""
                                    rec.createStream().use { stream ->
                                        stream.acceptWaveform(trimmedTail, SAMPLE_RATE)
                                        rec.decode(stream)
                                        txt = rec.getResult(stream).text.trim()
                                    }
                                    txt
                                }
                            } else {
                                ""
                            }

                            if (tailDecoded != null && !stopRecordingSignal.get() && !cancelRecordingSignal.get()) {
                                val combinedRaw = listOf(liveCommittedPrefixText, tailDecoded)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" ")
                                val polished = polishVoiceTranscript(combinedRaw, isFinal = false)
                                if (polished.isNotEmpty() && polished != liveRecognizedText) {
                                    liveRecognizedText = polished
                                    val cur = _voiceState.value
                                    if (cur is GigaVoiceState.Recording) {
                                        _voiceState.value = cur.copy(liveText = polished, isRefining = false)
                                    }
                                    val partialCb = onLivePartialCallback
                                    if (partialCb != null) {
                                        withContext(Dispatchers.Main) {
                                            if (!cancelRecordingSignal.get()) {
                                                partialCb(polished)
                                            }
                                        }
                                    }
                                }
                                lastDecodedCount = snapCount
                            }
                        }
                    }
                    liveRefiningFlag.set(false)
                }
            }

            try {
                recorder.startRecording()
                while (isActive && !stopRecordingSignal.get() && !cancelRecordingSignal.get()) {
                    val remaining = MAX_SAMPLES - recordedCount
                    if (remaining <= 0) {
                        autoHitLimit = true
                        break
                    }
                    val toRead = min(readChunk.size, remaining)
                    val read = recorder.read(readChunk, 0, toRead)
                    if (read > 0) {
                        System.arraycopy(readChunk, 0, pcmAccumulator, recordedCount, read)
                        recordedCount += read

                        var sumSq = 0.0
                        for (i in 0 until read) {
                            val norm = readChunk[i] / 32768.0
                            sumSq += norm * norm
                        }
                        val rms = sqrt(sumSq / read).toFloat()
                        val visualLevel = (rms * 5.5f).coerceIn(0.04f, 1.0f)
                        val elapsedMs = ((System.nanoTime() - startNano) / 1_000_000L).coerceAtMost(MAX_RECORDING_MS)
                        _voiceState.value = GigaVoiceState.Recording(
                            elapsedMs = elapsedMs,
                            level = visualLevel,
                            liveText = liveRecognizedText,
                            isRefining = liveRefiningFlag.get(),
                        )

                        if (recordedCount >= MAX_SAMPLES || elapsedMs >= MAX_RECORDING_MS) {
                            autoHitLimit = true
                            break
                        }
                    } else {
                        delay(15)
                    }
                }
            } finally {
                livePreviewJob.cancel()
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
            }

            if (cancelRecordingSignal.get()) {
                recordedBuffer = null
                recordedCount = 0
                onLivePartialCallback = null
                liveRecognizedText = ""
                liveCommittedPrefixText = ""
                liveCommittedSampleOffset = 0
                _voiceState.value = GigaVoiceState.Idle
                scheduleIdleUnload()
                return@launch
            }

            if (autoHitLimit) {
                HapticsEngine.stage1Snap(appCtx)
            }
            transcribeCapturedBuffer(appCtx)
        }
        return true
    }

    fun stopVoiceRecordingAndTranscribe(context: Context) {
        if (_voiceState.value !is GigaVoiceState.Recording) return
        HapticsEngine.stage1Snap(context)
        stopRecordingSignal.set(true)
    }

    fun cancelVoiceRecording(context: Context) {
        if (_voiceState.value !is GigaVoiceState.Recording) return
        HapticsEngine.stage1Snap(context)
        cancelRecordingSignal.set(true)
    }

    private fun findQuietestPauseOffset(
        samples: FloatArray,
        sampleRate: Int,
        fromSec: Int,
        toSec: Int,
    ): Int {
        val windowSize = (sampleRate * 0.16f).roundToInt().coerceAtLeast(256)
        val stride = (sampleRate * 0.04f).roundToInt().coerceAtLeast(64)
        val fromIdx = (fromSec * sampleRate).coerceAtMost(samples.size - windowSize).coerceAtLeast(0)
        val toIdx = (toSec * sampleRate).coerceAtMost(samples.size - windowSize).coerceAtLeast(fromIdx)
        var bestCenter = toIdx
        var lowestEnergy = Float.MAX_VALUE
        var pos = fromIdx
        while (pos <= toIdx) {
            var sumSq = 0f
            val endWin = min(pos + windowSize, samples.size)
            var i = pos
            while (i < endWin) {
                val v = samples[i]
                sumSq += v * v
                i++
            }
            if (sumSq < lowestEnergy) {
                lowestEnergy = sumSq
                bestCenter = pos + (endWin - pos) / 2
            }
            pos += stride
        }
        return bestCenter
    }

    private suspend fun transcribeCapturedBuffer(appCtx: Context) {
        val shorts = recordedBuffer
        val count = recordedCount
        val callback = onAutoCompleteCallback
        val frozenOffset = liveCommittedSampleOffset
        val frozenPrefix = liveCommittedPrefixText
        val lastLive = liveRecognizedText
        recordedBuffer = null
        recordedCount = 0
        onAutoCompleteCallback = null
        onLivePartialCallback = null
        liveRecognizedText = ""
        liveCommittedPrefixText = ""
        liveCommittedSampleOffset = 0

        if (shorts == null || count < SAMPLE_RATE / 8) {
            _voiceState.value = GigaVoiceState.Idle
            scheduleIdleUnload()
            if (callback != null) withContext(Dispatchers.Main) { callback(lastLive.ifBlank { null }) }
            return
        }

        _voiceState.value = GigaVoiceState.Transcribing(previewText = lastLive)
        val recognizedText: String? = runCatching {
            // Fast path: if we already froze an earlier >19s prefix, only decode the active tail!
            val startIdx = if (frozenOffset in 1 until count && frozenPrefix.isNotBlank()) frozenOffset else 0
            val len = count - startIdx
            val floats = FloatArray(len)
            for (i in 0 until len) {
                floats[i] = shorts[startIdx + i] / 32768.0f
            }
            val segments = splitSamplesForGigaAm(floats, SAMPLE_RATE)
            val tailJoined = if (segments.isEmpty()) {
                ""
            } else {
                recognizerMutex.withLock {
                    val recognizer = ensureRecognizerLoadedLocked(appCtx)
                    val parts = ArrayList<String>(segments.size)
                    for (seg in segments) {
                        var segText = ""
                        recognizer.createStream().use { stream ->
                            stream.acceptWaveform(seg, SAMPLE_RATE)
                            recognizer.decode(stream)
                            segText = recognizer.getResult(stream).text.trim()
                        }
                        if (segText.isNotEmpty()) {
                            parts.add(segText)
                        }
                    }
                    parts.joinToString(" ").trim()
                }
            }
            val combined = if (startIdx > 0) {
                listOf(frozenPrefix, tailJoined).filter { it.isNotBlank() }.joinToString(" ")
            } else {
                tailJoined
            }
            polishVoiceTranscript(combined, isFinal = true).ifEmpty { lastLive.ifBlank { null } }
        }.getOrNull() ?: lastLive.ifBlank { null }

        _voiceState.value = GigaVoiceState.Idle
        scheduleIdleUnload()
        if (callback != null) {
            withContext(Dispatchers.Main) {
                callback(recognizedText)
            }
        }
    }

    private suspend fun ensureRecognizerLoaded(context: Context): OfflineRecognizer =
        recognizerMutex.withLock { ensureRecognizerLoadedLocked(context) }

    private fun ensureRecognizerLoadedLocked(context: Context): OfflineRecognizer {
        val dir = modelDir(context)
        val installed = inspectInstalledFiles(dir) ?: error("Модель GigaAM не установлена")
        val signature = when (installed) {
            is InstalledGigaFiles.Transducer ->
                "rnnt:${installed.encoder.length()}:${installed.decoder.length()}:${installed.joiner.length()}"
            is InstalledGigaFiles.NemoCtc ->
                "ctc:${installed.model.length()}"
        }
        val existing = cachedRecognizer
        if (existing != null && cachedSignature == signature) {
            return existing
        }
        existing?.release()
        cachedRecognizer = null

        val featConfig = FeatureConfig(
            sampleRate = SAMPLE_RATE,
            featureDim = 64,
        )
        val modelConfig = when (installed) {
            is InstalledGigaFiles.Transducer -> OfflineModelConfig(
                transducer = OfflineTransducerModelConfig(
                    encoder = installed.encoder.absolutePath,
                    decoder = installed.decoder.absolutePath,
                    joiner = installed.joiner.absolutePath,
                ),
                tokens = installed.tokens.absolutePath,
                modelType = "nemo_transducer",
                numThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4),
                provider = "cpu",
                debug = false,
            )
            is InstalledGigaFiles.NemoCtc -> OfflineModelConfig(
                nemo = OfflineNemoEncDecCtcModelConfig(
                    model = installed.model.absolutePath,
                ),
                tokens = installed.tokens.absolutePath,
                numThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4),
                provider = "cpu",
                debug = false,
            )
        }
        val recConfig = OfflineRecognizerConfig(
            featConfig = featConfig,
            modelConfig = modelConfig,
            decodingMethod = "greedy_search",
        )
        val created = OfflineRecognizer(assetManager = null, config = recConfig)
        cachedRecognizer = created
        cachedSignature = signature
        return created
    }

    private fun scheduleIdleUnload() {
        idleUnloadJob?.cancel()
        idleUnloadJob = scope.launch {
            delay(IDLE_UNLOAD_DELAY_MS)
            unloadRecognizer()
        }
    }

    private suspend fun unloadRecognizer() {
        recognizerMutex.withLock {
            runCatching { cachedRecognizer?.release() }
            cachedRecognizer = null
            cachedSignature = null
        }
    }

    private fun inspectInstalledFiles(dir: File): InstalledGigaFiles? {
        if (!dir.isDirectory) return null
        val tokens = File(dir, "tokens.txt")
            .takeIf { it.isFile && it.length() > 100L }
            ?: dir.listFiles()?.firstOrNull { it.isFile && it.name.endsWith("vocab.txt", true) && it.length() > 100L }
            ?: return null

        val encoder = listOf("encoder.int8.onnx", "encoder.onnx", "v3_e2e_rnnt_encoder.int8.onnx")
            .map { File(dir, it) }
            .firstOrNull { it.isFile && it.length() > 1_000_000L }
        val decoder = listOf("decoder.onnx", "decoder.int8.onnx", "v3_e2e_rnnt_decoder.onnx", "v3_e2e_rnnt_decoder.int8.onnx")
            .map { File(dir, it) }
            .firstOrNull { it.isFile && it.length() > 50_000L }
        val joiner = listOf("joiner.onnx", "joiner.int8.onnx", "joint.onnx", "v3_e2e_rnnt_joint.onnx", "v3_e2e_rnnt_joint.int8.onnx")
            .map { File(dir, it) }
            .firstOrNull { it.isFile && it.length() > 50_000L }

        if (encoder != null && decoder != null && joiner != null) {
            return InstalledGigaFiles.Transducer(
                encoder = encoder,
                decoder = decoder,
                joiner = joiner,
                tokens = tokens,
                totalBytes = encoder.length() + decoder.length() + joiner.length() + tokens.length(),
            )
        }

        val ctc = listOf("model.int8.onnx", "model.onnx", "v3_e2e_ctc.int8.onnx", "v3_ctc.int8.onnx")
            .map { File(dir, it) }
            .firstOrNull { it.isFile && it.length() > 1_000_000L }
        if (ctc != null) {
            return InstalledGigaFiles.NemoCtc(
                model = ctc,
                tokens = tokens,
                totalBytes = ctc.length() + tokens.length(),
            )
        }
        return null
    }

    private suspend fun downloadMultiFiles(files: List<Pair<String, String>>, destDir: File) {
        var completedBytes = 0L
        var knownTotalBytes = 226_431_823L
        val discoveredLengths = LongArray(files.size) { -1L }
        val writtenNames = HashSet<String>()

        files.forEachIndexed { index, (fileName, fileUrl) ->
            val targetFile = File(destDir, fileName)
            val partFile = File(destDir, "$fileName.part")
            val conn = RawIpDnsAndHttp.openFollowingRedirects(fileUrl, USER_AGENT)
            try {
                val contentLen = conn.contentLengthLong
                if (contentLen > 0L) {
                    discoveredLengths[index] = contentLen
                    if (index == 0) {
                        knownTotalBytes = contentLen + 1_860_500L
                    } else if (discoveredLengths.all { it > 0L }) {
                        knownTotalBytes = discoveredLengths.sum()
                    }
                }

                val totalMb = (knownTotalBytes / (1024L * 1024L)).toInt().coerceAtLeast(1)
                var fileReceived = 0L
                var lastUiUpdateMs = 0L

                BufferedInputStream(conn.inputStream, 128 * 1024).use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            if (downloadJob?.isCancelled == true) throw CancellationException()
                            val n = input.read(buf)
                            if (n < 0) break
                            if (n == 0) continue
                            output.write(buf, 0, n)
                            fileReceived += n

                            val now = System.currentTimeMillis()
                            if (now - lastUiUpdateMs >= 140L) {
                                lastUiUpdateMs = now
                                val globalBytes = completedBytes + fileReceived
                                val pct = ((globalBytes * 100L) / knownTotalBytes).toInt().coerceIn(0, 99)
                                val dlMb = (globalBytes / (1024L * 1024L)).toInt()
                                _modelState.value = GigaModelState.Downloading(
                                    progressPercent = pct,
                                    downloadedMb = dlMb,
                                    totalMb = totalMb,
                                    currentFile = fileName,
                                )
                            }
                        }
                        output.flush()
                    }
                }

                val minValidBytes = if (fileName.endsWith(".onnx")) 50_000L else 100L
                check(partFile.length() >= minValidBytes) { "Повреждённый файл $fileName (${partFile.length()} Б)" }
                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }
                writtenNames.add(fileName)
                completedBytes += targetFile.length()
            } finally {
                conn.disconnect()
            }
        }
        if (writtenNames.isNotEmpty()) {
            purgeStaleModelFiles(destDir, writtenNames)
        }
    }

    private suspend fun downloadAndExtractArchive(archiveUrl: String, destDir: File) {
        val tempArchive = File(destDir, "giga_bundle.archive.part")
        val conn = RawIpDnsAndHttp.openFollowingRedirects(archiveUrl, USER_AGENT)
        try {
            val totalBytes = conn.contentLengthLong.takeIf { it > 0L } ?: APPROX_EXPECTED_TOTAL_BYTES
            val totalMb = (totalBytes / (1024L * 1024L)).toInt().coerceAtLeast(1)
            var received = 0L
            var lastUiMs = 0L

            BufferedInputStream(conn.inputStream, 128 * 1024).use { input ->
                FileOutputStream(tempArchive).use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        if (downloadJob?.isCancelled == true) throw CancellationException()
                        val n = input.read(buf)
                        if (n < 0) break
                        if (n == 0) continue
                        output.write(buf, 0, n)
                        received += n
                        val now = System.currentTimeMillis()
                        if (now - lastUiMs >= 140L) {
                            lastUiMs = now
                            val pct = ((received * 90L) / totalBytes).toInt().coerceIn(0, 90)
                            _modelState.value = GigaModelState.Downloading(
                                progressPercent = pct,
                                downloadedMb = (received / (1024L * 1024L)).toInt(),
                                totalMb = totalMb,
                                currentFile = "Архив",
                            )
                        }
                    }
                    output.flush()
                }
            }

            _modelState.value = GigaModelState.Downloading(94, totalMb, totalMb, "Распаковка…")
            val extractedNames = tempArchive.inputStream().buffered(128 * 1024).use { archIn ->
                extractArchiveAutoDetect(archIn, destDir)
            }
            if (extractedNames.isNotEmpty()) {
                purgeStaleModelFiles(destDir, extractedNames)
            }
        } finally {
            conn.disconnect()
            tempArchive.delete()
        }
    }

    /**
     * Fallback via Android's privileged system `DownloadManager` (`com.android.providers.downloads`)
     * for devices where per-app firewall / VPN split-tunneling blocks sockets inside the launcher UID.
     */
    private suspend fun downloadViaSystemDownloadManager(
        appCtx: Context,
        archiveUrl: String,
        destDir: File,
    ) {
        val dm = appCtx.getSystemService(DownloadManager::class.java)
            ?: error("Системный DownloadManager недоступен")
        val extDir = appCtx.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: error("Папка загрузок приложения недоступна")
        val tmpName = "gigaam_model_download.part"
        val destArchiveFile = File(extDir, tmpName)
        if (destArchiveFile.exists()) destArchiveFile.delete()

        val req = DownloadManager.Request(Uri.parse(archiveUrl)).apply {
            setTitle("GigaAM-v3 (Волна)")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE)
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
            addRequestHeader("User-Agent", USER_AGENT)
            setDestinationInExternalFilesDir(appCtx, Environment.DIRECTORY_DOWNLOADS, tmpName)
        }

        val dlId = dm.enqueue(req)
        activeSystemDownloadId = dlId
        try {
            while (true) {
                if (downloadJob?.isCancelled == true) throw CancellationException()
                val query = DownloadManager.Query().setFilterById(dlId)
                var finished = false
                dm.query(query)?.use { cursor ->
                    if (!cursor.moveToFirst()) {
                        error("Системная загрузка была отменена")
                    }
                    val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    val reasonIdx = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)
                    val soFarIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                    val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)

                    val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else DownloadManager.STATUS_RUNNING
                    val soFar = if (soFarIdx >= 0) cursor.getLong(soFarIdx).coerceAtLeast(0L) else 0L
                    val totalRaw = if (totalIdx >= 0) cursor.getLong(totalIdx) else -1L
                    val total = if (totalRaw > 0L) totalRaw else APPROX_EXPECTED_TOTAL_BYTES
                    val totalMb = (total / (1024L * 1024L)).toInt().coerceAtLeast(1)
                    val dlMb = (soFar / (1024L * 1024L)).toInt()
                    val pct = ((soFar * 90L) / total).toInt().coerceIn(0, 90)

                    when (status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            finished = true
                        }
                        DownloadManager.STATUS_FAILED -> {
                            val reason = if (reasonIdx >= 0) cursor.getInt(reasonIdx) else -1
                            error("Ошибка системной загрузки (код $reason). Проверьте интернет или импортируйте файл.")
                        }
                        else -> {
                            _modelState.value = GigaModelState.Downloading(
                                progressPercent = pct,
                                downloadedMb = dlMb,
                                totalMb = totalMb,
                                currentFile = "System",
                            )
                        }
                    }
                }
                if (finished) break
                delay(300)
            }

            check(destArchiveFile.exists() && destArchiveFile.length() > 1_000_000L) {
                "Скачанный архив пуст или повреждён"
            }
            val finalMb = (destArchiveFile.length() / (1024L * 1024L)).toInt().coerceAtLeast(1)
            _modelState.value = GigaModelState.Downloading(94, finalMb, finalMb, "Распаковка…")
            val extractedNames = destArchiveFile.inputStream().buffered(128 * 1024).use { archIn ->
                extractArchiveAutoDetect(archIn, destDir)
            }
            if (extractedNames.isNotEmpty()) {
                purgeStaleModelFiles(destDir, extractedNames)
            }
        } finally {
            activeSystemDownloadId = -1L
            runCatching { destArchiveFile.delete() }
        }
    }

    /**
     * Auto-detects `.tar.bz2` (`BZh`), `.tar.gz` (`1F 8B`), and `.zip` (`PK\x03\x04`) by magic bytes
     * and extracts `.onnx` and `tokens.txt` / `*vocab.txt` files cleanly into [destDir].
     * Exposed `internal` for unit testing!
     */
    internal fun extractArchiveAutoDetect(bufferedStream: BufferedInputStream, destDir: File): Set<String> {
        bufferedStream.mark(8)
        val header = ByteArray(4)
        var readTotal = 0
        while (readTotal < 4) {
            val r = bufferedStream.read(header, readTotal, 4 - readTotal)
            if (r <= 0) break
            readTotal += r
        }
        bufferedStream.reset()
        check(readTotal >= 3) { "Архив слишком мал" }

        val b0 = header[0].toInt() and 0xFF
        val b1 = header[1].toInt() and 0xFF
        val b2 = header[2].toInt() and 0xFF

        return when {
            // BZip2 ("BZh") -> .tar.bz2
            b0 == 0x42 && b1 == 0x5A && b2 == 0x68 -> {
                TarArchiveInputStream(BZip2CompressorInputStream(bufferedStream, true)).use { tar ->
                    extractFromTar(tar, destDir)
                }
            }
            // GZip (1F 8B) -> .tar.gz
            b0 == 0x1F && b1 == 0x8B -> {
                TarArchiveInputStream(GzipCompressorInputStream(bufferedStream, true)).use { tar ->
                    extractFromTar(tar, destDir)
                }
            }
            // ZIP ("PK") -> .zip
            b0 == 0x50 && b1 == 0x4B -> {
                extractFromZip(bufferedStream, destDir)
            }
            else -> error("Неподдерживаемый формат архива (ожидался .tar.bz2, .tar.gz или .zip)")
        }
    }

    private fun extractFromTar(tar: TarArchiveInputStream, destDir: File): Set<String> {
        val extracted = HashSet<String>()
        val buf = ByteArray(64 * 1024)
        while (true) {
            val entry = tar.nextEntry ?: break
            if (!entry.isDirectory) {
                val saved = maybeSaveModelEntry(entry.name, tar, buf, destDir)
                if (saved != null) extracted.add(saved)
            }
        }
        return extracted
    }

    private fun extractFromZip(rawStream: InputStream, destDir: File): Set<String> {
        val extracted = HashSet<String>()
        val buf = ByteArray(64 * 1024)
        ZipInputStream(rawStream).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                if (!entry.isDirectory) {
                    val saved = maybeSaveModelEntry(entry.name, zis, buf, destDir)
                    if (saved != null) extracted.add(saved)
                }
                zis.closeEntry()
            }
        }
        return extracted
    }

    private fun maybeSaveModelEntry(
        entryPath: String,
        entryStream: InputStream,
        buf: ByteArray,
        destDir: File,
    ): String? {
        val baseName = File(entryPath).name
        if (baseName.startsWith("._")) return null
        val keep = baseName.endsWith(".onnx", ignoreCase = true) ||
            baseName.equals("tokens.txt", ignoreCase = true) ||
            baseName.endsWith("vocab.txt", ignoreCase = true)
        if (!keep) return null

        val outName = if (baseName.endsWith("vocab.txt", ignoreCase = true)) "tokens.txt" else baseName
        val part = File(destDir, "$outName.part")
        val dest = File(destDir, outName)
        FileOutputStream(part).use { fos ->
            while (true) {
                val n = entryStream.read(buf)
                if (n <= 0) break
                fos.write(buf, 0, n)
            }
            fos.flush()
        }
        if (dest.exists()) dest.delete()
        if (!part.renameTo(dest)) {
            part.copyTo(dest, overwrite = true)
            part.delete()
        }
        return outName
    }

    private fun purgeStaleModelFiles(destDir: File, keepNames: Set<String>) {
        destDir.listFiles()?.forEach { f ->
            if (f.isFile && f.name !in keepNames) {
                runCatching { f.delete() }
            }
        }
    }

    private fun cleanPartFiles(dir: File) {
        dir.listFiles()?.forEach { f ->
            if (f.name.endsWith(".part")) runCatching { f.delete() }
        }
    }
}
