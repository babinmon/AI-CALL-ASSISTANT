package com.example.aicontactassistant.domain.usecase

import android.content.Intent
import android.net.Uri
import com.example.aicontactassistant.data.models.Contact
import javax.inject.Inject

/**
 * Builds an Intent that opens the device's default SMS app with
 * pre-filled recipient and message body.
 *
 * This approach:
 *  - Never requires SEND_SMS permission
 *  - Works on all Android versions
 *  - Respects user's default SMS app preference
 *  - Cannot be blocked by the OS privacy restrictions
 */
class MessageUseCase @Inject constructor() {

    operator fun invoke(contact: Contact, message: String): Result<Intent> {
        if (contact.phoneNumber.isBlank()) {
            return Result.failure(IllegalArgumentException("Contact has no phone number"))
        }
        if (message.isBlank()) {
            return Result.failure(IllegalArgumentException("Message cannot be empty"))
        }
        return try {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:${contact.phoneNumber}")
                putExtra("sms_body", message)
                // Ensure it opens the SMS app, not a generic chooser
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            Result.success(intent)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
