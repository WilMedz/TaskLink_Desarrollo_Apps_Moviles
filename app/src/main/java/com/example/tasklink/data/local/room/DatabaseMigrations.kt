package com.example.tasklink.data.local.room

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object DatabaseMigrations {

    val MIGRATION_1_2 = object : Migration(1, 2) {

        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `courses` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `sections` (
                    `id` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `grade` TEXT NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `schedule_blocks` (
                    `id` TEXT NOT NULL,
                    `courseId` TEXT NOT NULL,
                    `sectionId` TEXT NOT NULL,
                    `dayOfWeek` INTEGER NOT NULL,
                    `startTime` TEXT NOT NULL,
                    `endTime` TEXT NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`courseId`)
                        REFERENCES `courses`(`id`)
                        ON UPDATE NO ACTION ON DELETE RESTRICT,
                    FOREIGN KEY(`sectionId`)
                        REFERENCES `sections`(`id`)
                        ON UPDATE NO ACTION ON DELETE RESTRICT
                )
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                `index_schedule_blocks_courseId`
                ON `schedule_blocks` (`courseId`)
                """.trimIndent()
            )

            db.execSQL(
                """
                CREATE INDEX IF NOT EXISTS
                `index_schedule_blocks_sectionId`
                ON `schedule_blocks` (`sectionId`)
                """.trimIndent()
            )
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {

        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
            ALTER TABLE `tasks`
            ADD COLUMN `courseId` TEXT
            REFERENCES `courses`(`id`)
            ON UPDATE NO ACTION ON DELETE RESTRICT
            """.trimIndent()
            )

            db.execSQL(
                """
            ALTER TABLE `tasks`
            ADD COLUMN `sectionId` TEXT
            REFERENCES `sections`(`id`)
            ON UPDATE NO ACTION ON DELETE RESTRICT
            """.trimIndent()
            )

            db.execSQL(
                """
            CREATE INDEX IF NOT EXISTS `index_tasks_courseId`
            ON `tasks` (`courseId`)
            """.trimIndent()
            )

            db.execSQL(
                """
            CREATE INDEX IF NOT EXISTS `index_tasks_sectionId`
            ON `tasks` (`sectionId`)
            """.trimIndent()
            )
        }
    }
}