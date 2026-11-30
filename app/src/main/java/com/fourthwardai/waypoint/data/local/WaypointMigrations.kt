package com.fourthwardai.waypoint.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object WaypointMigrations {
    /** Adds lists. Existing tasks get no list, so they show in the Inbox. */
    val MIGRATION_1_2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `task_lists` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `icon_key` TEXT NOT NULL,
                    `created_at_millis` INTEGER NOT NULL,
                    `updated_at_millis` INTEGER NOT NULL
                )
                """,
            )
            db.execSQL(
                "ALTER TABLE `tasks` ADD COLUMN `list_id` INTEGER DEFAULT NULL " +
                    "REFERENCES `task_lists`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_list_id` ON `tasks` (`list_id`)")
        }
    }

    val ALL: Array<Migration> = arrayOf(MIGRATION_1_2)
}
