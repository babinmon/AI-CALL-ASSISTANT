package com.example.aicontactassistant.utils

/** Normalizes a string for comparison: lowercase, trim, remove extra spaces */
fun String.normalize(): String = this.trim().lowercase().replace(Regex("\\s+"), " ")

/** Returns true if this string contains [other] ignoring case */
fun String.containsIgnoreCase(other: String): Boolean =
    this.normalize().contains(other.normalize())

/** Formats a phone number for display */
fun String.formatPhone(): String {
    val digits = this.replace(Regex("[^\\d+]"), "")
    return if (digits.startsWith("+")) digits
    else digits.chunked(4).joinToString(" - ")
}

/** Returns initials from a display name (up to 2 chars) */
fun String.initials(): String {
    val parts = this.trim().split(" ")
    return when {
        parts.size >= 2 -> "${parts.first().first()}${parts.last().first()}".uppercase()
        parts.size == 1 && parts[0].isNotEmpty() -> parts[0].take(2).uppercase()
        else -> "?"
    }
}
