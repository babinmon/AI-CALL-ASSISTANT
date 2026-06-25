package com.example.aicontactassistant.domain.usecase

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import com.example.aicontactassistant.data.models.Contact
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Use case that initiates a phone call to a contact.
 * Requires CALL_PHONE permission to be granted before calling [invoke].
 */
class CallUseCase @Inject constructor(
    @ApplicationContext private val context: Context
) {
    /**
     * Returns an Intent to place a call to [contact].
     * The caller (Activity) must start this intent.
     */
    operator fun invoke(contact: Contact): Result<Intent> {
        if (contact.phoneNumber.isBlank()) {
            return Result.failure(IllegalArgumentException("Contact has no phone number"))
        }

        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            return Result.failure(SecurityException("Permission CALL_PHONE not granted"))
        }

        // Use ACTION_CALL to place the call immediately.
        val intent = Intent(Intent.ACTION_CALL, Uri.parse("tel:${contact.phoneNumber}")).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        return Result.success(intent)
    }
}
