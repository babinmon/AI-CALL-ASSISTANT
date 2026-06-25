package com.example.aicontactassistant.domain.services

import com.example.aicontactassistant.data.models.Contact
import com.example.aicontactassistant.data.repository.NicknameRepository
import com.example.aicontactassistant.utils.LevenshteinUtil
import com.example.aicontactassistant.utils.normalize
import javax.inject.Inject
import javax.inject.Singleton

/** Result of a contact lookup attempt */
sealed class MatchResult {
    data class SingleMatch(val contact: Contact) : MatchResult()
    data class MultipleMatches(val contacts: List<Contact>) : MatchResult()
    object NoMatch : MatchResult()
}

/**
 * Resolves a raw query string to one or more [Contact] entries using a
 * 4-level priority system:
 *
 *  1. Nickname exact match     (Room DB)
 *  2. Contact name exact match (case-insensitive)
 *  3. Partial / contains match
 *  4. Fuzzy match via Levenshtein (≥75% similarity)
 */
@Singleton
class ContactMatcher @Inject constructor(
    private val nicknameRepository: NicknameRepository
) {
    companion object {
        private const val FUZZY_THRESHOLD = 0.75
    }

    suspend fun match(query: String, contacts: List<Contact>): MatchResult {
        val q = query.normalize()

        // Level 1 — Nickname exact match
        val nicknameEntity = nicknameRepository.findByNickname(q)
        if (nicknameEntity != null) {
            val contact = contacts.find { it.id == nicknameEntity.contactId }
            if (contact != null) return MatchResult.SingleMatch(contact)
        }

        // Level 2 — Exact contact name match
        val exactMatches = contacts.filter { it.name.normalize() == q }
        if (exactMatches.size == 1) return MatchResult.SingleMatch(exactMatches[0])
        if (exactMatches.size > 1)  return MatchResult.MultipleMatches(exactMatches)

        // Level 3 — Partial / contains match
        val partialMatches = contacts.filter { it.name.normalize().contains(q) }
        if (partialMatches.size == 1) return MatchResult.SingleMatch(partialMatches[0])
        if (partialMatches.size > 1)  return MatchResult.MultipleMatches(partialMatches)

        // Also check if nickname database has partial matches
        val nicknameCandidates = nicknameRepository.searchByNickname(q)
        if (nicknameCandidates.isNotEmpty()) {
            val matchedContacts = nicknameCandidates.mapNotNull { entity ->
                contacts.find { it.id == entity.contactId }
            }.distinct()
            if (matchedContacts.size == 1) return MatchResult.SingleMatch(matchedContacts[0])
            if (matchedContacts.size > 1)  return MatchResult.MultipleMatches(matchedContacts)
        }

        // Level 4 — Fuzzy match (Levenshtein ≥ 75%)
        val fuzzyMatches = contacts
            .map { contact ->
                val nameSimilarity = LevenshteinUtil.similarity(q, contact.name.normalize())
                val nickSimilarity = contact.nicknames
                    .maxOfOrNull { LevenshteinUtil.similarity(q, it.normalize()) } ?: 0.0
                val bestScore = maxOf(nameSimilarity, nickSimilarity)
                contact to bestScore
            }
            .filter { (_, score) -> score >= FUZZY_THRESHOLD }
            .sortedByDescending { (_, score) -> score }
            .map { (contact, _) -> contact }

        return when {
            fuzzyMatches.size == 1 -> MatchResult.SingleMatch(fuzzyMatches[0])
            fuzzyMatches.size > 1  -> MatchResult.MultipleMatches(fuzzyMatches)
            else                   -> MatchResult.NoMatch
        }
    }
}
