package com.example.aicontactassistant.domain.services

import com.example.aicontactassistant.data.models.Command
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Parses raw natural-language input into a typed [Command].
 *
 * Supported patterns:
 *   - "Call <name>"
 *   - "Message/Send/Text <name> <message>"
 */
@Singleton
class CommandParser @Inject constructor() {

    fun parse(input: String): Command {
        val text = input.trim().lowercase()
        if (text.isEmpty()) return Command.Unknown

        // --- Call patterns ---
        val callPrefixes = listOf("call", "dial", "phone", "ring", "call up", "make a call to")
        for (prefix in callPrefixes) {
            if (text.startsWith(prefix)) {
                val target = text.substring(prefix.length).trim()
                if (target.isNotEmpty()) return Command.CallContact(target)
            }
        }

        // --- Message patterns ---
        val messagePrefixes = listOf("message", "send", "text", "msg", "sms", "whatsapp", "tell")
        for (prefix in messagePrefixes) {
            if (text.startsWith(prefix)) {
                var content = text.substring(prefix.length).trim()
                
                // Handle "tell <name> to <message>" or "send <name> that <message>"
                content = content.removePrefix("to ").removePrefix("that ").trim()
                
                // Split by first space to get target and message
                val parts = content.split(" ", limit = 2)
                if (parts.size >= 2) {
                    val target = parts[0].trim()
                    val message = parts[1].trim()
                    if (target.isNotEmpty() && message.isNotEmpty()) {
                        return Command.SendMessage(target, message)
                    }
                }
            }
        }

        // Fallback: If it starts with a common name but no prefix, or just "Rahul", 
        // we might want to ask what to do, but for now we keep it strict to avoid accidental calls.
        
        return Command.Unknown
    }
}
