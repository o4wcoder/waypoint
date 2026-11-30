package com.fourthwardai.waypoint.data.local

import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WaypointMigrationsTest {
    @get:Rule
    val migrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        WaypointDatabase::class.java,
    )

    @Test
    fun `migrations form an unbroken chain from version 1 to the current version`() {
        val migrationSteps = WaypointMigrations.ALL.map { it.startVersion to it.endVersion }
        val expectedSteps = (1 until WaypointDatabase.VERSION).map { it to it + 1 }

        assertThat(migrationSteps).isEqualTo(expectedSteps)
    }

    @Test
    fun `every exported schema version migrates to the current schema`() {
        for (startVersion in 1 until WaypointDatabase.VERSION) {
            migrationTestHelper.createDatabase(TEST_DATABASE_NAME, startVersion).close()
            migrationTestHelper.runMigrationsAndValidate(
                TEST_DATABASE_NAME,
                WaypointDatabase.VERSION,
                true,
                *WaypointMigrations.ALL,
            ).close()
            ApplicationProvider.getApplicationContext<android.content.Context>()
                .deleteDatabase(TEST_DATABASE_NAME)
        }
    }

    @Test
    fun `tasks written at version 1 are readable by the current database`() = runTest {
        migrationTestHelper.createDatabase(TEST_DATABASE_NAME, 1).use { database ->
            database.execSQL(
                """
                INSERT INTO tasks (id, title, notes, is_completed, due_date, created_at_millis, updated_at_millis)
                VALUES (1, 'Renew passport', NULL, 0, 20811, 100, 100)
                """,
            )
        }

        val currentDatabase = Room.databaseBuilder(
            ApplicationProvider.getApplicationContext(),
            WaypointDatabase::class.java,
            TEST_DATABASE_NAME,
        ).addMigrations(*WaypointMigrations.ALL).allowMainThreadQueries().build()
        migrationTestHelper.closeWhenFinished(currentDatabase)

        val tasks = currentDatabase.taskDao().observeTasks().first()
        assertThat(tasks.map { it.title }).containsExactly("Renew passport")
        assertThat(tasks.single().dueDate?.toEpochDay()).isEqualTo(20811L)
    }

    @Test
    fun `tasks from version 1 land in the inbox after migrating to version 2`() = runTest {
        migrationTestHelper.createDatabase(TEST_DATABASE_NAME, 1).use { database ->
            database.execSQL(
                """
                INSERT INTO tasks (id, title, notes, is_completed, due_date, created_at_millis, updated_at_millis)
                VALUES (1, 'Renew passport', NULL, 0, NULL, 100, 100)
                """,
            )
        }

        migrationTestHelper.runMigrationsAndValidate(
            TEST_DATABASE_NAME,
            2,
            true,
            WaypointMigrations.MIGRATION_1_2,
        ).use { database ->
            database.query("SELECT list_id FROM tasks WHERE id = 1").use { cursor ->
                assertThat(cursor.moveToFirst()).isTrue()
                assertThat(cursor.isNull(0)).isTrue()
            }
            database.query("SELECT COUNT(*) FROM task_lists").use { cursor ->
                cursor.moveToFirst()
                assertThat(cursor.getInt(0)).isEqualTo(0)
            }
        }
    }

    private companion object {
        const val TEST_DATABASE_NAME = "migration-test.db"
    }
}
