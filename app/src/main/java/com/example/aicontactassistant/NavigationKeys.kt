package com.example.aicontactassistant

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute : NavKey

@Serializable
data object ContactsRoute : NavKey

@Serializable
data class NicknameRoute(
    val contactId: String,
    val contactName: String,
    val phoneNumber: String
) : NavKey
