package com.example.drunker.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.drunker.data.local.entity.ListEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SocialDao {

    @Query("SELECT * FROM lists ORDER BY date DESC, id DESC")
    fun observeLists(): Flow<List<ListEntity>>

    @Query("SELECT * FROM lists WHERE id = :id LIMIT 1")
    fun observeListById(id: Int): Flow<ListEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLists(lists: List<ListEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertList(list: ListEntity)

    @Query("DELETE FROM lists WHERE id = :id")
    suspend fun deleteListById(id: Int)

    @Query("DELETE FROM lists")
    suspend fun clearLists()
}