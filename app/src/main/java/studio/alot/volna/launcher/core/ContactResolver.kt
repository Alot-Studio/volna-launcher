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
}
