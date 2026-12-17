package com.liasse.mobile.database

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        BookDatabase::class.java,
    )

    @Test
    fun migrate1To2_keepsDataAndAddsStatsTables() {
        helper.createDatabase(DB_NAME, 1).use { db ->
            db.execSQL(
                "INSERT INTO book (id, title, author, status, updatedAt, dirty) " +
                    "VALUES ('b1', 'Dune', 'Frank Herbert', 'reading', 1, 1)"
            )
            db.execSQL(
                "INSERT INTO reading_session (id, bookId, startedAt, startPage, updatedAt, dirty) " +
                    "VALUES ('s1', 'b1', 100, 0, 100, 1)"
            )
        }

        helper.runMigrationsAndValidate(DB_NAME, 2, true).use { db ->
            db.query("SELECT COUNT(*) FROM reading_session").use {
                it.moveToFirst(); assertEquals(1, it.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM reading_goal").use {
                it.moveToFirst(); assertEquals(0, it.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM achievement").use {
                it.moveToFirst(); assertEquals(0, it.getInt(0))
            }
            db.query("SELECT name FROM sqlite_master WHERE type = 'index' AND tbl_name = 'reading_session'").use {
                val names = buildList { while (it.moveToNext()) add(it.getString(0)) }
                assertTrue(names.toString(), names.any { name -> name.contains("startedAt") })
            }
        }
    }

    private companion object {
        const val DB_NAME = "migration-test.db"
    }
}
