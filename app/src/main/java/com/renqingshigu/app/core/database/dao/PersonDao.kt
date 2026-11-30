package com.renqingshigu.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.renqingshigu.app.core.database.entity.PersonAliasEntity
import com.renqingshigu.app.core.database.entity.PersonEntity
import com.renqingshigu.app.core.database.entity.PersonRelationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonDao {

    @Query("SELECT * FROM people WHERE deleted_at IS NULL ORDER BY updated_at DESC")
    fun observeAll(): Flow<List<PersonEntity>>

    @Query(
        """
        SELECT * FROM people
        WHERE deleted_at IS NULL
          AND (name LIKE '%' || :query || '%' OR search_key LIKE '%' || :query || '%')
        ORDER BY updated_at DESC
        """
    )
    suspend fun search(query: String): List<PersonEntity>

    @Query("SELECT * FROM people WHERE id = :id AND deleted_at IS NULL")
    suspend fun getById(id: String): PersonEntity?

    @Query("SELECT * FROM people WHERE id = :id")
    suspend fun getByIdIncludingDeleted(id: String): PersonEntity?

    @Upsert
    suspend fun upsert(person: PersonEntity)

    @Query("UPDATE people SET deleted_at = :deletedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun softDelete(id: String, deletedAt: Long, updatedAt: Long)

    @Query("SELECT * FROM person_aliases WHERE person_id IN (:personIds)")
    suspend fun aliasesFor(personIds: List<String>): List<PersonAliasEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAliases(aliases: List<PersonAliasEntity>)

    @Query("DELETE FROM person_aliases WHERE person_id = :personId")
    suspend fun deleteAliases(personId: String)

    @Query("SELECT * FROM person_relations WHERE person_id IN (:personIds)")
    suspend fun relationsFor(personIds: List<String>): List<PersonRelationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelations(relations: List<PersonRelationEntity>)

    @Query("DELETE FROM person_relations WHERE person_id = :personId")
    suspend fun deleteRelations(personId: String)
}
