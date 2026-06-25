package com.example.aicontactassistant.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity that persists nickname-to-contact mappings.
 */
@Entity(tableName = "nicknames")
data class NicknameEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    /** Device contact ID from ContentResolver */
    val contactId: String,
    /** Display name of the contact, stored for reference */
    val contactName: String,
    /** The custom nickname string */
    val nickname: String
)
