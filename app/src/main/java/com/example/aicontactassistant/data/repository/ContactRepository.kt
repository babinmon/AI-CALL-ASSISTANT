package com.example.aicontactassistant.data.repository

import android.content.ContentResolver
import android.provider.ContactsContract
import com.example.aicontactassistant.data.models.Contact
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads contacts from the device ContentResolver.
 * Caches results in memory. Call [refresh] to reload from device.
 */
@Singleton
class ContactRepository @Inject constructor(
    private val contentResolver: ContentResolver
) {
    private var cachedContacts: List<Contact> = emptyList()

    /**
     * Returns the current in-memory contacts list.
     * Loads from device on first call.
     */
    suspend fun getContacts(): List<Contact> {
        if (cachedContacts.isEmpty()) {
            cachedContacts = loadContactsFromDevice()
        }
        return cachedContacts
    }

    /**
     * Forces a reload from the device ContentResolver.
     */
    suspend fun refresh(): List<Contact> {
        cachedContacts = loadContactsFromDevice()
        return cachedContacts
    }

    private suspend fun loadContactsFromDevice(): List<Contact> = withContext(Dispatchers.IO) {
        val contacts = mutableListOf<Contact>()

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.IS_PRIMARY
        )

        val cursor = contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        )

        val seenIds = mutableSetOf<String>()

        cursor?.use {
            val idIdx     = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIdx   = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIdx = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

            while (it.moveToNext()) {
                val id     = it.getString(idIdx) ?: continue
                val name   = it.getString(nameIdx) ?: continue
                val number = it.getString(numberIdx) ?: continue

                // Keep only one (first) entry per contact for simplicity
                if (seenIds.add(id)) {
                    contacts.add(
                        Contact(
                            id          = id,
                            name        = name,
                            phoneNumber = sanitizeNumber(number)
                        )
                    )
                }
            }
        }

        contacts
    }

    private fun sanitizeNumber(raw: String): String =
        raw.replace(Regex("[^\\d+]"), "")
}
