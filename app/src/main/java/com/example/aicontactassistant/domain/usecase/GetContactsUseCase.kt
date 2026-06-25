package com.example.aicontactassistant.domain.usecase

import com.example.aicontactassistant.data.models.Contact
import com.example.aicontactassistant.data.repository.ContactRepository
import com.example.aicontactassistant.data.repository.NicknameRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Use case that loads and returns contacts enriched with their nicknames.
 */
class GetContactsUseCase @Inject constructor(
    private val contactRepository: ContactRepository,
    private val nicknameRepository: NicknameRepository
) {
    suspend operator fun invoke(forceRefresh: Boolean = false): List<Contact> {
        val contacts = if (forceRefresh) {
            contactRepository.refresh()
        } else {
            contactRepository.getContacts()
        }

        val allNicknames = nicknameRepository.getAllNicknames().first()
        val nicknamesByContactId = allNicknames.groupBy { it.contactId }

        return contacts.map { contact ->
            val nicknames = nicknamesByContactId[contact.id]?.map { it.nickname } ?: emptyList()
            contact.copy(nicknames = nicknames)
        }
    }
}
