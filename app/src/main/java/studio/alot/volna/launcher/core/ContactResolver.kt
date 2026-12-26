package studio.alot.volna.launcher.core

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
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

/**
 * Optional contact lookup using `ContactsContract.PhoneLookup`.
 *
 * Strictly checks `READ_CONTACTS` first: if denied or not granted, returns `null` cleanly with
 * zero exceptions so phone dialing, SMS, MAX, Telegram, WhatsApp, and save-contact intents work 100%.
 */
object ContactResolver {

    fun hasContactsPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED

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
                val avatar = photoUriStr?.let { str ->
                    runCatching {
                        context.contentResolver.openInputStream(Uri.parse(str))?.use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    }.getOrNull()
                }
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
                val avatar = photoUriStr?.let { str ->
                    runCatching {
                        context.contentResolver.openInputStream(Uri.parse(str))?.use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    }.getOrNull()
                }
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
                    val parsedPhone = RuEnSearchMatcher.extractPhoneFromClipboard(rawNum) ?: continue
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
                    val avatar = photoUriStr?.let { str ->
                        runCatching {
                            context.contentResolver.openInputStream(Uri.parse(str))?.use { stream ->
                                BitmapFactory.decodeStream(stream)?.asImageBitmap()
                            }
                        }.getOrNull()
                    }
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
