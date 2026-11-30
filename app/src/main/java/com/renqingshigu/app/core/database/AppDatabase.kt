package com.renqingshigu.app.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.renqingshigu.app.core.database.dao.BackupDao
import com.renqingshigu.app.core.database.dao.EntryDao
import com.renqingshigu.app.core.database.dao.EventDao
import com.renqingshigu.app.core.database.dao.PersonDao
import com.renqingshigu.app.core.database.dao.RelationTagDao
import com.renqingshigu.app.core.database.dao.ReminderDao
import com.renqingshigu.app.core.database.dao.SettingDao
import com.renqingshigu.app.core.database.dao.TrashDao
import com.renqingshigu.app.core.database.entity.EntryEntity
import com.renqingshigu.app.core.database.entity.EventEntity
import com.renqingshigu.app.core.database.entity.EventReminderEntity
import com.renqingshigu.app.core.database.entity.EventTypeEntity
import com.renqingshigu.app.core.database.entity.PersonAliasEntity
import com.renqingshigu.app.core.database.entity.PersonEntity
import com.renqingshigu.app.core.database.entity.PersonRelationEntity
import com.renqingshigu.app.core.database.entity.RelationTagEntity
import com.renqingshigu.app.core.database.entity.SettingEntity
import com.renqingshigu.app.core.security.LocalCrypto
import com.renqingshigu.app.core.security.SqlCipherNative
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory

@Database(
    entities = [
        RelationTagEntity::class,
        PersonEntity::class,
        PersonAliasEntity::class,
        PersonRelationEntity::class,
        EventTypeEntity::class,
        EventEntity::class,
        EntryEntity::class,
        EventReminderEntity::class,
        SettingEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun personDao(): PersonDao
    abstract fun eventDao(): EventDao
    abstract fun entryDao(): EntryDao
    abstract fun relationTagDao(): RelationTagDao
    abstract fun reminderDao(): ReminderDao
    abstract fun settingDao(): SettingDao
    abstract fun backupDao(): BackupDao
    abstract fun trashDao(): TrashDao

    companion object {
        private const val DB_NAME = "renqing.db"

        fun build(context: Context): AppDatabase {
            SqlCipherNative.ensureLoaded()
            val passphrase = LocalCrypto.databasePassphrase(context)

            return Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DB_NAME
            )
                // 整库加密：数据库、WAL、SHM 都由 SQLCipher 处理，落盘无明文。
                .openHelperFactory(SupportOpenHelperFactory(passphrase))
                .addCallback(seedCallback())
                .addMigrations(*MIGRATIONS)
                .build()
        }

        /** 测试用：内存数据库，同样带默认标签 / 类型。 */
        fun buildInMemory(context: Context): AppDatabase =
            Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                AppDatabase::class.java
            )
                .addCallback(seedCallback())
                .build()

        fun seedCallback(): RoomDatabase.Callback = SeedCallback()

        /** 预留迁移入口；版本 1 暂为空。 */
        val MIGRATIONS: Array<Migration> = emptyArray()
    }
}

private class SeedCallback : RoomDatabase.Callback() {

    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        val now = System.currentTimeMillis()

        val tags = listOf(
            "tag_relative" to "亲戚",
            "tag_friend" to "朋友",
            "tag_colleague" to "同事",
            "tag_neighbor" to "邻居",
            "tag_classmate" to "同学"
        )
        tags.forEachIndexed { index, (id, name) ->
            db.execSQL(
                "INSERT OR IGNORE INTO relation_tags (id, name, color, sort, builtin, created_at) VALUES (?, ?, 0, ?, 1, ?)",
                arrayOf<Any?>(id, name, index, now)
            )
        }

        val types = listOf(
            "type_marriage" to "婚嫁",
            "type_full_month" to "满月",
            "type_school" to "升学",
            "type_move" to "乔迁",
            "type_birthday" to "寿宴",
            "type_funeral" to "白事",
            "type_other" to "其他"
        )
        types.forEachIndexed { index, (id, name) ->
            db.execSQL(
                "INSERT OR IGNORE INTO event_types (id, name, builtin, hidden, sort) VALUES (?, ?, 1, 0, ?)",
                arrayOf<Any?>(id, name, index)
            )
        }
    }
}
