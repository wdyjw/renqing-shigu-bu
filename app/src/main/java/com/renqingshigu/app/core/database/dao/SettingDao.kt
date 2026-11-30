package com.renqingshigu.app.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.renqingshigu.app.core.database.entity.SettingEntity

@Dao
interface SettingDao {

    @Query("SELECT value FROM settings WHERE key = :key")
    suspend fun get(key: String): String?

    @Query("SELECT * FROM settings ORDER BY key ASC")
    suspend fun all(): List<SettingEntity>

    @Upsert
    suspend fun put(setting: SettingEntity)
}
