package com.renqingshigu.app.core.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.renqingshigu.app.core.database.entity.EntryEntity
import com.renqingshigu.app.core.database.entity.EventEntity
import com.renqingshigu.app.core.database.entity.EventReminderEntity
import com.renqingshigu.app.core.database.entity.EventTypeEntity
import com.renqingshigu.app.core.database.entity.PersonAliasEntity
import com.renqingshigu.app.core.database.entity.PersonEntity
import com.renqingshigu.app.core.database.entity.PersonRelationEntity
import com.renqingshigu.app.core.database.entity.RelationTagEntity
import com.renqingshigu.app.core.database.entity.SettingEntity

/**
 * 备份 / CSV 用的全量读取与导入写入。
 * 独立成一个 DAO，避免把批量导入接口混进日常业务查询。
 */
@Dao
interface BackupDao {

    @Query("SELECT * FROM relation_tags ORDER BY id")
    suspend fun relationTags(): List<RelationTagEntity>

    @Query("SELECT * FROM people ORDER BY id")
    suspend fun people(): List<PersonEntity>

    @Query("SELECT * FROM person_aliases ORDER BY id")
    suspend fun personAliases(): List<PersonAliasEntity>

    @Query("SELECT * FROM person_relations ORDER BY person_id, tag_id")
    suspend fun personRelations(): List<PersonRelationEntity>

    @Query("SELECT * FROM event_types ORDER BY id")
    suspend fun eventTypes(): List<EventTypeEntity>

    @Query("SELECT * FROM events ORDER BY id")
    suspend fun events(): List<EventEntity>

    @Query("SELECT * FROM entries ORDER BY id")
    suspend fun entries(): List<EntryEntity>

    @Query("SELECT * FROM event_reminders ORDER BY id")
    suspend fun reminders(): List<EventReminderEntity>

    @Query("SELECT * FROM settings ORDER BY key")
    suspend fun settings(): List<SettingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRelationTags(items: List<RelationTagEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeople(items: List<PersonEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersonAliases(items: List<PersonAliasEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersonRelations(items: List<PersonRelationEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEventTypes(items: List<EventTypeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(items: List<EventEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntries(items: List<EntryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminders(items: List<EventReminderEntity>)

    @Query("DELETE FROM entries")
    suspend fun clearEntries()

    @Query("DELETE FROM event_reminders")
    suspend fun clearReminders()

    @Query("DELETE FROM person_aliases WHERE person_id = :personId")
    suspend fun deleteAliasesForPerson(personId: String)

    @Query("DELETE FROM person_relations WHERE person_id = :personId")
    suspend fun deleteRelationsForPerson(personId: String)

    @Query("DELETE FROM person_relations")
    suspend fun clearPersonRelations()

    @Query("DELETE FROM person_aliases")
    suspend fun clearPersonAliases()

    @Query("DELETE FROM people")
    suspend fun clearPeople()

    @Query("DELETE FROM events")
    suspend fun clearEvents()

    @Query("DELETE FROM event_types")
    suspend fun clearEventTypes()

    @Query("DELETE FROM relation_tags")
    suspend fun clearRelationTags()
}
