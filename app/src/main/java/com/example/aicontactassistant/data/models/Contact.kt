package com.example.aicontactassistant.data.models

/**
 * Represents a device contact enriched with nickname data.
 */
data class Contact(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val nicknames: List<String> = emptyList()
)
