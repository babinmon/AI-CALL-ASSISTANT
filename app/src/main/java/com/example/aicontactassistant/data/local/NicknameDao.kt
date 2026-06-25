package com.example.aicontactassistant.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * DAO for nickname CRUD operations.
 */
@Dao
interface NicknameDao {

    @Query("SELECT * FROM nicknames ORDER BY contactName ASC")
    fun getAllNicknames(): Flow<List<NicknameEntity>>

    @Query("SELECT * FROM nicknames WHERE contactId = :contactId ORDER BY nickname ASC")
    fun getNicknamesForContact(contactId: String): Flow<List<NicknameEntity>>

    @Query("SELECT * FROM nicknames WHERE LOWER(nickname) = LOWER(:nickname) LIMIT 1")
    suspend fun findByNickname(nickname: String): NicknameEntity?

    @Query("SELECT * FROM nicknames WHERE LOWER(nickname) LIKE '%' || LOWER(:query) || '%'")
    suspend fun searchByNickname(query: String): List<NicknameEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: NicknameEntity)

    @Update
    suspend fun update(entity: NicknameEntity)

    @Delete
    suspend fun delete(entity: NicknameEntity)

    @Query("DELETE FROM nicknames WHERE contactId = :contactId")
    suspend fun deleteAllForContact(contactId: String)
}
