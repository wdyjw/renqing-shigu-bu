package com.renqingshigu.app.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.renqingshigu.app.core.database.entity.RelationTagEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RelationTagDao {

    @Query("SELECT * FROM relation_tags ORDER BY sort ASC, name ASC")
    fun observeAll(): Flow<List<RelationTagEntity>>

    @Query("SELECT * FROM relation_tags ORDER BY sort ASC, name ASC")
    suspend fun getAll(): List<RelationTagEntity>

    @Upsert
    suspend fun upsert(tag: RelationTagEntity)

    @Query("DELETE FROM relation_tags WHERE id = :id AND builtin = 0")
    suspend fun deleteCustom(id: String)
}
