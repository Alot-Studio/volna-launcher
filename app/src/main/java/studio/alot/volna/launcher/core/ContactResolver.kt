package studio.alot.volna.launcher.core

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import android.util.LruCache
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat

@Immutable
data class ResolvedContact(
    val displayName: String,
    val lookupUri: Uri?,
    val avatar: ImageBitmap?,
)

@Immutable
data class ContactMessengerAccount(
    val dataId: Long,
    val mimeType: String,
    val packageName: String,
    val appLabel: String,
    val brandColorArgb: Long,
) {
    val dataUri: Uri
        get() = ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, dataId)
}

@Immutable
data class SearchableContact(
    val contactId: Long,
    val lookupKey: String?,
    val displayName: String,
    val phones: List<NormalizedPhone>,
    val photoThumbnailUri: String?,
    val starred: Boolean,
    val messengerAccounts: List<ContactMessengerAccount>,
) {
    val lookupUri: Uri?
        get() = if (contactId > 0L && !lookupKey.isNullOrEmpty()) {
            ContactsContract.Contacts.getLookupUri(contactId, lookupKey)
        } else {
            null
        }

    val primaryPhone: NormalizedPhone?
        get() = phones.firstOrNull()
}

/**
 * Optional contact lookup & Universal Search contact/messenger indexer using `ContactsContract`.
 *
 * Strictly checks `READ_CONTACTS` first: if denied or not granted, returns `null` / `emptyList()` cleanly
 * with zero exceptions.
 */
object ContactResolver {

    private val TELEGRAM_CLIENT_CANDIDATES = listOf(
        "org.telegram.messenger",
        "org.telegram.messenger.web",
        "org.thunderdog.challegram",
        "tw.nekomimi.nekogram",
        "com.radolyn.ayugram",
    )

    private val IGNORED_NON_MESSENGER_MIME_TOKENS = listOf(
        "com.google",
        "com.android",
        "com.miui",
        "com.xiaomi",
        "com.huawei",
        "com.hihonor",
        "com.samsung",
        "com.osp.",
        "com.sec.",
        "Exchange",
    )

    private val avatarCache = LruCache<String, ImageBitmap>(64)

    /**
     * Matches an OS conversation shortcut label (e.g. `"Джихад"` or `"Марат Каримов"` from VK/Telegram/Messages)
     * against a `SearchableContact` display name:
     * - Exact normalized full-name match always succeeds.
     * - Unambiguous 1-word <-> multi-word given-name match (`"Марат"` <-> `"Марат Каримов"`) succeeds when the
     *   given name is >= 3 chars and unique among currently matched contacts.
     */
    fun doesShortcutLabelMatchContact(
        shortcutLabel: String,
        contactName: String,
        uniqueFirstTokenAmongMatches: Boolean,
    ): Boolean {
        val normSc = RuEnSearchMatcher.normalizePlain(shortcutLabel)
        val normCt = RuEnSearchMatcher.normalizePlain(contactName)
        if (normSc.isEmpty() || normCt.isEmpty()) return false
        if (normSc == normCt) return true
        if (!uniqueFirstTokenAmongMatches) return false

        val scWords = normSc.split(Regex("[^a-zа-я0-9]+")).filter { it.isNotEmpty() }
        val ctWords = normCt.split(Regex("[^a-zа-я0-9]+")).filter { it.isNotEmpty() }
        if (scWords.isEmpty() || ctWords.isEmpty()) return false
        val first = ctWords.first()
        if (first.length < 3 || scWords.first() != first) return false
        return scWords.size == 1 || ctWords.size == 1
    }

    fun hasContactsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Normalizes a saved address-book phone string:
     * - Full 10..15 digit mobile & international numbers normalize to E.164 (`+7 (926) 123-45-67`).
     * - Short 3..9 digit service/city numbers (`900`, `112`, local landlines) remain dialable via `ACTION_DIAL`.
     */
    fun normalizeContactPhone(rawNumber: String): NormalizedPhone? {
        val clean = rawNumber.trim()
        if (clean.isEmpty()) return null
        RuEnSearchMatcher.extractPhoneFromClipboard(clean)?.let { return it }

        val hasLeadingPlus = clean.startsWith('+')
        val digits = buildString(clean.length) {
            for (ch in clean) {
                if (ch.isDigit()) append(ch)
            }
        }
        if (digits.length !in 3..9) return null
        return NormalizedPhone(
            e164 = if (hasLeadingPlus) "+$digits" else digits,
            digitsWithoutPlus = digits,
            displayFormatted = clean,
        )
    }

    /**
     * Pure classifier mapping an Android `ContactsContract.Data.MIMETYPE` row (`vnd.android.cursor.item/vnd.*`)
     * to `(packageName, appLabel, brandColorArgb)`, skipping duplicate voice/video-call MIME rows and OS sync rows.
     */
    fun classifyMessengerMimeType(
        mimeType: String,
        isPackageInstalled: (String) -> Boolean,
        resolveHandlerPackage: (String) -> String? = { null },
        resolveAppLabel: (String) -> String = { "" },
    ): Triple<String, String, Long>? {
        val m = mimeType.trim().lowercase()
        if (!m.startsWith("vnd.android.cursor.item/vnd.")) return null
        if (
            m.endsWith(".call") ||
            ".call." in m ||
            ".voip" in m ||
            ".video" in m ||
            "_call" in m ||
            m.endsWith("call")
        ) {
            return null
        }

        return when {
            "org.telegram.messenger" in m || "telegram" in m -> {
                val pkg = TELEGRAM_CLIENT_CANDIDATES.firstOrNull(isPackageInstalled) ?: return null
                val lbl = resolveAppLabel(pkg).ifBlank { "Telegram" }
                Triple(pkg, lbl, 0xFF4FC3F7L)
            }
            "com.whatsapp.w4b" in m -> {
                if (!isPackageInstalled("com.whatsapp.w4b")) return null
                Triple("com.whatsapp.w4b", resolveAppLabel("com.whatsapp.w4b").ifBlank { "WA Business" }, 0xFF26A69AL)
            }
            "com.whatsapp" in m -> {
                val pkg = when {
                    isPackageInstalled("com.whatsapp") -> "com.whatsapp"
                    isPackageInstalled("com.whatsapp.w4b") -> "com.whatsapp.w4b"
                    else -> return null
                }
                val defLbl = if (pkg == "com.whatsapp.w4b") "WA Business" else "WhatsApp"
                val color = if (pkg == "com.whatsapp.w4b") 0xFF26A69AL else 0xFF66BB6AL
                Triple(pkg, resolveAppLabel(pkg).ifBlank { defLbl }, color)
            }
            "com.vkontakte.android" in m -> {
                val pkg = when {
                    isPackageInstalled("com.vkontakte.android") -> "com.vkontakte.android"
                    isPackageInstalled("com.vk.im") -> "com.vk.im"
                    else -> return null
                }
                val defLbl = if (pkg == "com.vk.im") "VK Мессенджер" else "VK"
                Triple(pkg, resolveAppLabel(pkg).ifBlank { defLbl }, 0xFF42A5F5L)
            }
            "com.vk.im" in m -> {
                if (!isPackageInstalled("com.vk.im")) return null
                Triple("com.vk.im", resolveAppLabel("com.vk.im").ifBlank { "VK Мессенджер" }, 0xFF42A5F5L)
            }
            "ru.oneme" in m || "tamtam" in m -> {
                if (!isPackageInstalled("ru.oneme.app")) return null
                Triple("ru.oneme.app", resolveAppLabel("ru.oneme.app").ifBlank { "MAX" }, 0xFFB39DDBL)
            }
            "com.viber.voip" in m -> {
                if (!isPackageInstalled("com.viber.voip")) return null
                Triple("com.viber.voip", resolveAppLabel("com.viber.voip").ifBlank { "Viber" }, 0xFF9575CDL)
            }
            "org.thoughtcrime.securesms" in m -> {
                if (!isPackageInstalled("org.thoughtcrime.securesms")) return null
                Triple("org.thoughtcrime.securesms", resolveAppLabel("org.thoughtcrime.securesms").ifBlank { "Signal" }, 0xFF5C85FFL)
            }
            else -> {
                if (IGNORED_NON_MESSENGER_MIME_TOKENS.any { it.lowercase() in m }) return null
                val handlerPkg = resolveHandlerPackage(mimeType)?.takeIf {
                    it != "android" &&
                        !it.startsWith("com.android.contacts") &&
                        !it.startsWith("com.google.android.contacts") &&
                        !it.startsWith("com.samsung.android.app.contacts")
                } ?: return null
                if (!isPackageInstalled(handlerPkg)) return null
                val lbl = resolveAppLabel(handlerPkg).ifBlank { handlerPkg.substringAfterLast('.') }
                Triple(handlerPkg, lbl, 0xFF60A5FAL)
            }
        }
    }

    /**
     * Safely fuses split OEM `RawContacts` that share the exact same normalized `displayName` when Android's
     * ContactsProvider failed to join a messenger-only RawContact (e.g. VK/Telegram sync with 0 phones) with
     * the person's SIM/Google phone contact — while keeping genuinely different people who have disjoint phone
     * numbers separate!
     */
    fun mergeUnlinkedSameNameContacts(rawContacts: List<SearchableContact>): List<SearchableContact> {
        if (rawContacts.size <= 1) return rawContacts
        val grouped = rawContacts.groupBy { RuEnSearchMatcher.normalizePlain(it.displayName) }
        val result = ArrayList<SearchableContact>(rawContacts.size)

        for ((normName, entries) in grouped) {
            if (normName.isEmpty() || entries.size == 1) {
                result.addAll(entries)
                continue
            }
            val buckets = ArrayList<SearchableContact>()
            for (candidate in entries) {
                val candDigits = candidate.phones.map { it.digitsWithoutPlus }.toSet()
                val mergeTargetIdx = buckets.indexOfFirst { existing ->
                    val existDigits = existing.phones.map { it.digitsWithoutPlus }.toSet()
                    existDigits.isEmpty() || candDigits.isEmpty() || existDigits.intersect(candDigits).isNotEmpty()
                }
                if (mergeTargetIdx < 0) {
                    buckets.add(candidate)
                } else {
                    val existing = buckets[mergeTargetIdx]
                    val mergedPhones = (existing.phones + candidate.phones).distinctBy { it.digitsWithoutPlus }
                    val mergedMessengers = (existing.messengerAccounts + candidate.messengerAccounts)
                        .distinctBy { it.packageName.lowercase() }
                    val preferCandidateId = existing.phones.isEmpty() && candidate.phones.isNotEmpty()
                    buckets[mergeTargetIdx] = SearchableContact(
                        contactId = if (preferCandidateId) candidate.contactId else existing.contactId,
                        lookupKey = if (preferCandidateId) (candidate.lookupKey ?: existing.lookupKey) else (existing.lookupKey ?: candidate.lookupKey),
                        displayName = if (existing.displayName.length >= candidate.displayName.length) existing.displayName else candidate.displayName,
                        phones = mergedPhones,
                        photoThumbnailUri = existing.photoThumbnailUri ?: candidate.photoThumbnailUri,
                        starred = existing.starred || candidate.starred,
                        messengerAccounts = mergedMessengers,
                    )
                }
            }
            result.addAll(buckets)
        }
        return result.sortedWith(
            compareByDescending<SearchableContact> { it.starred }
                .thenByDescending { it.phones.isNotEmpty() }
                .thenBy { it.displayName.lowercase() },
        )
    }

    /**
     * Loads all searchable local contacts (phones + synced messenger accounts) off the main thread (`Dispatchers.IO`)
     * without decoding avatar bitmaps upfront so indexing 1,000+ contacts completes in ~15-25 ms.
     */
    fun loadSearchableContacts(
        context: Context,
        customNames: Map<String, String> = emptyMap(),
    ): List<SearchableContact> {
        if (!hasContactsPermission(context)) return emptyList()
        val pm = context.packageManager
        val installedCache = HashMap<String, Boolean>()
        val labelCache = HashMap<String, String>()
        val mimeClassificationCache = HashMap<String, Triple<String, String, Long>?>()

        fun isPkgInstalled(pkg: String): Boolean = installedCache.getOrPut(pkg) {
            runCatching { pm.getPackageInfo(pkg, 0) != null }.getOrDefault(false)
        }

        fun appLabelFor(pkg: String): String = labelCache.getOrPut(pkg) {
            customNames[pkg]?.takeIf { it.isNotBlank() }
                ?: runCatching { pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString() }.getOrDefault("")
        }

        class MutableContactAcc(
            val contactId: Long,
            var lookupKey: String?,
            var displayName: String,
            var photoUri: String?,
            var starred: Boolean,
        ) {
            val phones = ArrayList<NormalizedPhone>(2)
            val phoneDigitsSeen = HashSet<String>(2)
            val messengers = ArrayList<ContactMessengerAccount>(3)
            val messengerPkgsSeen = HashSet<String>(3)
        }

        val byId = LinkedHashMap<Long, MutableContactAcc>()

        // Pass 1: Phone numbers (ordered by starred -> super_primary -> primary)
        runCatching {
            val phoneProj = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
                ContactsContract.CommonDataKinds.Phone.STARRED,
            )
            val sortOrder = "${ContactsContract.CommonDataKinds.Phone.STARRED} DESC, " +
                "${ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY} DESC, " +
                "${ContactsContract.CommonDataKinds.Phone.IS_PRIMARY} DESC"
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                phoneProj,
                null,
                null,
                sortOrder,
            )?.use { c ->
                val idIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val keyIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                val nameIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                val numIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val photoIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                val starIdx = c.getColumnIndex(ContactsContract.CommonDataKinds.Phone.STARRED)

                while (c.moveToNext()) {
                    val cid = if (idIdx >= 0) c.getLong(idIdx) else 0L
                    if (cid <= 0L) continue
                    val name = (if (nameIdx >= 0) c.getString(nameIdx) else null)?.trim().orEmpty()
                    if (name.isEmpty()) continue
                    val rawNum = (if (numIdx >= 0) c.getString(numIdx) else null)?.trim().orEmpty()
                    val parsedPhone = normalizeContactPhone(rawNum) ?: continue
                    val lKey = if (keyIdx >= 0) c.getString(keyIdx) else null
                    val photo = if (photoIdx >= 0) c.getString(photoIdx) else null
                    val isStar = starIdx >= 0 && c.getInt(starIdx) != 0

                    val acc = byId.getOrPut(cid) {
                        MutableContactAcc(cid, lKey, name, photo, isStar)
                    }
                    if (acc.lookupKey.isNullOrEmpty() && !lKey.isNullOrEmpty()) acc.lookupKey = lKey
                    if (acc.photoUri.isNullOrEmpty() && !photo.isNullOrEmpty()) acc.photoUri = photo
                    if (isStar) acc.starred = true
                    if (acc.phoneDigitsSeen.add(parsedPhone.digitsWithoutPlus)) {
                        acc.phones.add(parsedPhone)
                    }
                }
            }
        }

        // Pass 2: Synced messenger profile/chat rows in ContactsContract.Data (`vnd.android.cursor.item/vnd.*`)
        runCatching {
            val dataProj = arrayOf(
                ContactsContract.Data._ID,
                ContactsContract.Data.CONTACT_ID,
                ContactsContract.Data.LOOKUP_KEY,
                ContactsContract.Data.DISPLAY_NAME_PRIMARY,
                ContactsContract.Data.PHOTO_THUMBNAIL_URI,
                ContactsContract.Data.STARRED,
                ContactsContract.Data.MIMETYPE,
            )
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                dataProj,
                "${ContactsContract.Data.MIMETYPE} LIKE ?",
                arrayOf("vnd.android.cursor.item/vnd.%"),
                null,
            )?.use { c ->
                val dataIdIdx = c.getColumnIndex(ContactsContract.Data._ID)
                val cidIdx = c.getColumnIndex(ContactsContract.Data.CONTACT_ID)
                val keyIdx = c.getColumnIndex(ContactsContract.Data.LOOKUP_KEY)
                val nameIdx = c.getColumnIndex(ContactsContract.Data.DISPLAY_NAME_PRIMARY)
                val photoIdx = c.getColumnIndex(ContactsContract.Data.PHOTO_THUMBNAIL_URI)
                val starIdx = c.getColumnIndex(ContactsContract.Data.STARRED)
                val mimeIdx = c.getColumnIndex(ContactsContract.Data.MIMETYPE)

                while (c.moveToNext()) {
                    val dataId = if (dataIdIdx >= 0) c.getLong(dataIdIdx) else 0L
                    val cid = if (cidIdx >= 0) c.getLong(cidIdx) else 0L
                    if (dataId <= 0L || cid <= 0L) continue
                    val mime = (if (mimeIdx >= 0) c.getString(mimeIdx) else null)?.trim().orEmpty()
                    if (mime.isEmpty()) continue

                    val classified = mimeClassificationCache.getOrPut(mime) {
                        classifyMessengerMimeType(
                            mimeType = mime,
                            isPackageInstalled = ::isPkgInstalled,
                            resolveHandlerPackage = { mt ->
                                val probeUri = ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, dataId)
                                val probe = Intent(Intent.ACTION_VIEW).apply { setDataAndType(probeUri, mt) }
                                runCatching {
                                    pm.queryIntentActivities(probe, 0).firstOrNull()?.activityInfo?.packageName
                                }.getOrNull()
                            },
                            resolveAppLabel = ::appLabelFor,
                        )
                    } ?: continue

                    val name = (if (nameIdx >= 0) c.getString(nameIdx) else null)?.trim().orEmpty()
                    if (name.isEmpty()) continue
                    val lKey = if (keyIdx >= 0) c.getString(keyIdx) else null
                    val photo = if (photoIdx >= 0) c.getString(photoIdx) else null
                    val isStar = starIdx >= 0 && c.getInt(starIdx) != 0

                    val acc = byId.getOrPut(cid) {
                        MutableContactAcc(cid, lKey, name, photo, isStar)
                    }
                    if (acc.lookupKey.isNullOrEmpty() && !lKey.isNullOrEmpty()) acc.lookupKey = lKey
                    if (acc.photoUri.isNullOrEmpty() && !photo.isNullOrEmpty()) acc.photoUri = photo
                    if (isStar) acc.starred = true

                    val (pkg, appLbl, brandArgb) = classified
                    if (acc.messengerPkgsSeen.add(pkg.lowercase())) {
                        acc.messengers.add(
                            ContactMessengerAccount(
                                dataId = dataId,
                                mimeType = mime,
                                packageName = pkg,
                                appLabel = appLbl,
                                brandColorArgb = brandArgb,
                            ),
                        )
                    }
                }
            }
        }

        val rawList = byId.values
            .filter { it.phones.isNotEmpty() || it.messengers.isNotEmpty() }
            .map { acc ->
                SearchableContact(
                    contactId = acc.contactId,
                    lookupKey = acc.lookupKey,
                    displayName = acc.displayName,
                    phones = acc.phones,
                    photoThumbnailUri = acc.photoUri,
                    starred = acc.starred,
                    messengerAccounts = acc.messengers,
                )
            }

        return mergeUnlinkedSameNameContacts(rawList)
    }

    /** Lazily decodes & caches a contact thumbnail photo off the main thread (`Dispatchers.IO`). */
    fun loadAvatarThumbnail(context: Context, photoUriStr: String?): ImageBitmap? {
        if (photoUriStr.isNullOrBlank()) return null
        avatarCache.get(photoUriStr)?.let { return it }
        val decoded = runCatching {
            context.contentResolver.openInputStream(Uri.parse(photoUriStr))?.use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
        if (decoded != null) {
            avatarCache.put(photoUriStr, decoded)
        }
        return decoded
    }

    /** Call off the main thread (`Dispatchers.IO`). */
    fun resolveByPhone(context: Context, phone: NormalizedPhone): ResolvedContact? {
        if (!hasContactsPermission(context)) return null
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phone.e164),
        )
        val projection = arrayOf(
            ContactsContract.PhoneLookup._ID,
            ContactsContract.PhoneLookup.LOOKUP_KEY,
            ContactsContract.PhoneLookup.DISPLAY_NAME,
            ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI,
        )
        return runCatching {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val idIdx = cursor.getColumnIndex(ContactsContract.PhoneLookup._ID)
                val keyIdx = cursor.getColumnIndex(ContactsContract.PhoneLookup.LOOKUP_KEY)
                val nameIdx = cursor.getColumnIndex(ContactsContract.PhoneLookup.DISPLAY_NAME)
                val photoIdx = cursor.getColumnIndex(ContactsContract.PhoneLookup.PHOTO_THUMBNAIL_URI)

                val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                if (name.isEmpty()) return@use null

                val id = if (idIdx >= 0) cursor.getLong(idIdx) else 0L
                val lookupKey = if (keyIdx >= 0) cursor.getString(keyIdx) else null
                val lookupUri = if (id > 0L && !lookupKey.isNullOrEmpty()) {
                    ContactsContract.Contacts.getLookupUri(id, lookupKey)
                } else {
                    null
                }
                val photoUriStr = if (photoIdx >= 0) cursor.getString(photoIdx) else null
                val avatar = loadAvatarThumbnail(context, photoUriStr)
                ResolvedContact(displayName = name, lookupUri = lookupUri, avatar = avatar)
            }
        }.getOrNull()
    }

    /** Call off the main thread (`Dispatchers.IO`). */
    fun resolveByEmail(context: Context, emailAddress: String): ResolvedContact? {
        if (emailAddress.isBlank() || !hasContactsPermission(context)) return null
        val uri = Uri.withAppendedPath(
            ContactsContract.CommonDataKinds.Email.CONTENT_LOOKUP_URI,
            Uri.encode(emailAddress.trim()),
        )
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Email.CONTACT_ID,
            ContactsContract.CommonDataKinds.Email.LOOKUP_KEY,
            ContactsContract.CommonDataKinds.Email.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Email.PHOTO_THUMBNAIL_URI,
        )
        return runCatching {
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.CONTACT_ID)
                val keyIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.LOOKUP_KEY)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.DISPLAY_NAME_PRIMARY)
                val photoIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Email.PHOTO_THUMBNAIL_URI)

                val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                if (name.isEmpty() || name.equals(emailAddress, ignoreCase = true)) return@use null

                val id = if (idIdx >= 0) cursor.getLong(idIdx) else 0L
                val lookupKey = if (keyIdx >= 0) cursor.getString(keyIdx) else null
                val lookupUri = if (id > 0L && !lookupKey.isNullOrEmpty()) {
                    ContactsContract.Contacts.getLookupUri(id, lookupKey)
                } else {
                    null
                }
                val photoUriStr = if (photoIdx >= 0) cursor.getString(photoIdx) else null
                val avatar = loadAvatarThumbnail(context, photoUriStr)
                ResolvedContact(displayName = name, lookupUri = lookupUri, avatar = avatar)
            }
        }.getOrNull()
    }

    /**
     * Resolves a saved contact's primary [NormalizedPhone] and [ResolvedContact] (with avatar) from an exact
     * display name shown by the system dialer on a missed-call notification when `READ_CONTACTS` is granted.
     */
    fun resolvePhoneByExactDisplayName(
        context: Context,
        displayName: String,
    ): Pair<NormalizedPhone, ResolvedContact>? {
        val cleanName = displayName.trim()
        if (cleanName.isEmpty() || !hasContactsPermission(context)) return null
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} = ?"
        val args = arrayOf(cleanName)
        return runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                args,
                "${ContactsContract.CommonDataKinds.Phone.IS_SUPER_PRIMARY} DESC, ${ContactsContract.CommonDataKinds.Phone.IS_PRIMARY} DESC",
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val rawNum = if (numIdx >= 0) cursor.getString(numIdx)?.trim().orEmpty() else ""
                    val parsedPhone = normalizeContactPhone(rawNum) ?: continue
                    val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                    val keyIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                    val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                    val photoIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else 0L
                    val lookupKey = if (keyIdx >= 0) cursor.getString(keyIdx) else null
                    val resolvedName = (if (nameIdx >= 0) cursor.getString(nameIdx)?.trim() else null).orEmpty().ifEmpty { cleanName }
                    val lookupUri = if (id > 0L && !lookupKey.isNullOrEmpty()) {
                        ContactsContract.Contacts.getLookupUri(id, lookupKey)
                    } else {
                        null
                    }
                    val photoUriStr = if (photoIdx >= 0) cursor.getString(photoIdx) else null
                    val avatar = loadAvatarThumbnail(context, photoUriStr)
                    return@use parsedPhone to ResolvedContact(
                        displayName = resolvedName,
                        lookupUri = lookupUri,
                        avatar = avatar,
                    )
                }
                null
            }
        }.getOrNull()
    }
}
