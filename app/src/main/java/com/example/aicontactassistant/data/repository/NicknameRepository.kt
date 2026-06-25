package com.example.aicontactassistant.data.repository

import com.example.aicontactassistant.data.local.NicknameDao
import com.example.aicontactassistant.data.local.NicknameEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository wrapping [NicknameDao] for all nickname operations.
 */
@Singleton
class NicknameRepository @Inject constructor(
    private val dao: NicknameDao
) {
    fun getAllNicknames(): Flow<List<NicknameEntity>> = dao.getAllNicknames()

    fun getNicknamesForContact(contactId: String): Flow<List<NicknameEntity>> =
        dao.getNicknamesForContact(contactId)

    suspend fun findByNickname(nickname: String): NicknameEntity? =
        dao.findByNickname(nickname)

    suspend fun searchByNickname(query: String): List<NicknameEntity> =
        dao.searchByNickname(query)

    suspend fun addNickname(contactId: String, contactName: String, nickname: String) {
        dao.insert(
            NicknameEntity(
                contactId   = contactId,
                contactName = contactName,
                nickname    = nickname.trim()
            )
        )
    }

    suspend fun updateNickname(entity: NicknameEntity) = dao.update(entity)

    suspend fun deleteNickname(entity: NicknameEntity) = dao.delete(entity)

    suspend fun deleteAllForContact(contactId: String) = dao.deleteAllForContact(contactId)
}
