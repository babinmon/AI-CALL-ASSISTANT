package com.example.aicontactassistant.data.models

/**
 * Sealed class representing parsed user commands.
 */
sealed class Command {
    /** User wants to call someone identified by [query] */
    data class CallContact(val query: String) : Command()

    /** User wants to send [message] to someone identified by [query] */
    data class SendMessage(val query: String, val message: String) : Command()

    /** Could not parse a valid command */
    object Unknown : Command()
}
