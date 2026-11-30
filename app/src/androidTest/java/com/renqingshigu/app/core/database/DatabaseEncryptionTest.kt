package com.renqingshigu.app.core.database

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseEncryptionTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val dbName = "renqing.db"

    @Before
    fun setUp() {
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun databaseIsEncryptedAtRestAndCanBeReopened() {
        val database = AppDatabase.build(context)
        database.openHelper.writableDatabase.execSQL(
            "INSERT INTO relation_tags (id, name, color, sort, builtin, created_at) " +
                "VALUES ('enc_test', '加密测试', 0, 99, 0, 1)"
        )
        database.close()

        val file = context.getDatabasePath(dbName)
        assertThat(file.isFile).isTrue()

        val head = file.readBytes().take(4096).toByteArray()
        val header = String(head, Charsets.ISO_8859_1)
        assertThat(header).doesNotContain("SQLite format 3")
        assertThat(header).doesNotContain("relation_tags")
        assertThat(header).doesNotContain("加密测试")

        val reopened = AppDatabase.build(context)
        reopened.openHelper.readableDatabase
            .query("SELECT COUNT(*) FROM relation_tags WHERE id = 'enc_test'")
            .use { cursor ->
                assertThat(cursor.moveToFirst()).isTrue()
                assertThat(cursor.getInt(0)).isEqualTo(1)
            }
        reopened.close()
    }
}
