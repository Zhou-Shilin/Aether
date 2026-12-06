package com.zhousl.aether.data.chatdb

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

val Migration1To2 = object : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `chat_workspace_file_refs` (
                `sessionId` TEXT NOT NULL,
                `messageId` TEXT NOT NULL,
                `path` TEXT NOT NULL,
                PRIMARY KEY(`sessionId`, `messageId`, `path`),
                FOREIGN KEY(`sessionId`, `messageId`) REFERENCES `chat_messages`(`sessionId`, `id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_chat_workspace_file_refs_path` ON `chat_workspace_file_refs` (`path`)",
        )
        connection.execSQL(
            "ALTER TABLE `chat_state_meta` ADD COLUMN `workspaceFileRefsComplete` INTEGER NOT NULL DEFAULT 0",
        )
    }
}

val Migration2To3 = object : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `chat_messages` ADD COLUMN `hasUsageStatistics` INTEGER NOT NULL DEFAULT 0",
        )
        connection.execSQL(
            """
            UPDATE `chat_messages`
            SET `hasUsageStatistics` = 1
            WHERE `messageJson` LIKE '%"usageStatistics"%'
            """.trimIndent(),
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_chat_messages_hasUsageStatistics` ON `chat_messages` (`hasUsageStatistics`)",
        )
    }
}

val Migration3To4 = object : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `chat_sessions` ADD COLUMN `chromeEnabled` INTEGER NOT NULL DEFAULT 0",
        )
    }
}

val Migration4To5 = object : Migration(4, 5) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "ALTER TABLE `chat_messages` ADD COLUMN `isIncomplete` INTEGER NOT NULL DEFAULT 0",
        )
        connection.execSQL(
            """
            UPDATE `chat_messages`
            SET `isIncomplete` = 1
            WHERE json_valid(`messageJson`) = 1
                AND json_extract(`messageJson`, '$.isIncomplete') = 1
            """.trimIndent(),
        )
    }
}

val Migration5To6 = object : Migration(5, 6) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `chat_agent_sessions` (
                `chatSessionId` TEXT NOT NULL,
                `piSessionId` TEXT NOT NULL,
                `jsonlPath` TEXT NOT NULL,
                `runtime` TEXT NOT NULL,
                `migrationVersion` INTEGER NOT NULL,
                `updatedAtMillis` INTEGER NOT NULL,
                PRIMARY KEY(`chatSessionId`),
                FOREIGN KEY(`chatSessionId`) REFERENCES `chat_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        connection.execSQL(
            "CREATE UNIQUE INDEX IF NOT EXISTS `index_chat_agent_sessions_piSessionId` ON `chat_agent_sessions` (`piSessionId`)",
        )
        connection.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `chat_agent_message_refs` (
                `chatSessionId` TEXT NOT NULL,
                `aetherMessageId` TEXT NOT NULL,
                `piEntryId` TEXT NOT NULL,
                `ordinal` INTEGER NOT NULL,
                PRIMARY KEY(`chatSessionId`, `aetherMessageId`, `piEntryId`),
                FOREIGN KEY(`chatSessionId`, `aetherMessageId`) REFERENCES `chat_messages`(`sessionId`, `id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_chat_agent_message_refs_chatSessionId_piEntryId` ON `chat_agent_message_refs` (`chatSessionId`, `piEntryId`)",
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_chat_agent_message_refs_chatSessionId_aetherMessageId` ON `chat_agent_message_refs` (`chatSessionId`, `aetherMessageId`)",
        )
    }
}

/** Remove legacy per-chat Skill/MCP activation state. Pi's SessionManager is now authoritative. */
val Migration6To7 = object : Migration(6, 7) {
    override fun migrate(connection: SQLiteConnection) {
        // Room executes migrations in a transaction, so this PRAGMA is ignored. Back up
        // the foreign-key graph and drop dependants first to avoid cascading history loss.
        connection.execSQL("CREATE TABLE `_chat_sessions_backup` AS SELECT * FROM `chat_sessions`")
        connection.execSQL("CREATE TABLE `_chat_agent_sessions_backup` AS SELECT * FROM `chat_agent_sessions`")
        connection.execSQL("CREATE TABLE `_chat_agent_message_refs_backup` AS SELECT * FROM `chat_agent_message_refs`")
        connection.execSQL("CREATE TABLE `_chat_messages_backup` AS SELECT * FROM `chat_messages`")
        connection.execSQL("CREATE TABLE `_chat_workspace_file_refs_backup` AS SELECT * FROM `chat_workspace_file_refs`")
        connection.execSQL("CREATE TABLE `_chat_state_meta_backup` AS SELECT * FROM `chat_state_meta`")
        connection.execSQL("DROP TABLE `chat_workspace_file_refs`")
        connection.execSQL("DROP TABLE `chat_agent_message_refs`")
        connection.execSQL("DROP TABLE `chat_messages`")
        connection.execSQL("DROP TABLE `chat_agent_sessions`")
        connection.execSQL("DROP TABLE `chat_state_meta`")
        connection.execSQL("DROP TABLE `chat_sessions`")
        connection.execSQL(
            """
            CREATE TABLE `chat_sessions` (
                `id` TEXT NOT NULL,
                `title` TEXT NOT NULL,
                `preview` TEXT NOT NULL,
                `hasCustomTitle` INTEGER NOT NULL,
                `agentModeEnabled` INTEGER NOT NULL,
                `chromeEnabled` INTEGER NOT NULL,
                `selectedModelKey` TEXT NOT NULL,
                `sortOrder` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent(),
        )
        connection.execSQL(
            """
            INSERT INTO `chat_sessions` SELECT
                `id`, `title`, `preview`, `hasCustomTitle`, `agentModeEnabled`,
                `chromeEnabled`, `selectedModelKey`, `sortOrder`
            FROM `_chat_sessions_backup`
            """.trimIndent(),
        )
        connection.execSQL("CREATE TABLE `chat_agent_sessions` (`chatSessionId` TEXT NOT NULL, `piSessionId` TEXT NOT NULL, `jsonlPath` TEXT NOT NULL, `runtime` TEXT NOT NULL, `migrationVersion` INTEGER NOT NULL, `updatedAtMillis` INTEGER NOT NULL, PRIMARY KEY(`chatSessionId`), FOREIGN KEY(`chatSessionId`) REFERENCES `chat_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        connection.execSQL("INSERT INTO `chat_agent_sessions` SELECT * FROM `_chat_agent_sessions_backup`")
        connection.execSQL("CREATE UNIQUE INDEX `index_chat_agent_sessions_piSessionId` ON `chat_agent_sessions` (`piSessionId`)")
        connection.execSQL("CREATE TABLE `chat_messages` (`sessionId` TEXT NOT NULL, `id` TEXT NOT NULL, `position` INTEGER NOT NULL, `messageJson` TEXT NOT NULL, `author` TEXT NOT NULL, `text` TEXT NOT NULL, `createdAtMillis` INTEGER, `responseGroupId` TEXT, `displayKind` TEXT, `messageSchemaVersion` INTEGER NOT NULL, `hasUsageStatistics` INTEGER NOT NULL, `isIncomplete` INTEGER NOT NULL, PRIMARY KEY(`sessionId`, `id`), FOREIGN KEY(`sessionId`) REFERENCES `chat_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        connection.execSQL("INSERT INTO `chat_messages` SELECT * FROM `_chat_messages_backup`")
        connection.execSQL("CREATE UNIQUE INDEX `index_chat_messages_sessionId_position` ON `chat_messages` (`sessionId`, `position`)")
        connection.execSQL("CREATE INDEX `index_chat_messages_sessionId_responseGroupId` ON `chat_messages` (`sessionId`, `responseGroupId`)")
        connection.execSQL("CREATE INDEX `index_chat_messages_sessionId_author` ON `chat_messages` (`sessionId`, `author`)")
        connection.execSQL("CREATE INDEX `index_chat_messages_hasUsageStatistics` ON `chat_messages` (`hasUsageStatistics`)")
        connection.execSQL("CREATE TABLE `chat_agent_message_refs` (`chatSessionId` TEXT NOT NULL, `aetherMessageId` TEXT NOT NULL, `piEntryId` TEXT NOT NULL, `ordinal` INTEGER NOT NULL, PRIMARY KEY(`chatSessionId`, `aetherMessageId`, `piEntryId`), FOREIGN KEY(`chatSessionId`, `aetherMessageId`) REFERENCES `chat_messages`(`sessionId`, `id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        connection.execSQL("INSERT INTO `chat_agent_message_refs` SELECT * FROM `_chat_agent_message_refs_backup`")
        connection.execSQL("CREATE INDEX `index_chat_agent_message_refs_chatSessionId_piEntryId` ON `chat_agent_message_refs` (`chatSessionId`, `piEntryId`)")
        connection.execSQL("CREATE INDEX `index_chat_agent_message_refs_chatSessionId_aetherMessageId` ON `chat_agent_message_refs` (`chatSessionId`, `aetherMessageId`)")
        connection.execSQL("CREATE TABLE `chat_workspace_file_refs` (`sessionId` TEXT NOT NULL, `messageId` TEXT NOT NULL, `path` TEXT NOT NULL, PRIMARY KEY(`sessionId`, `messageId`, `path`), FOREIGN KEY(`sessionId`, `messageId`) REFERENCES `chat_messages`(`sessionId`, `id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
        connection.execSQL("INSERT INTO `chat_workspace_file_refs` SELECT * FROM `_chat_workspace_file_refs_backup`")
        connection.execSQL("CREATE INDEX `index_chat_workspace_file_refs_path` ON `chat_workspace_file_refs` (`path`)")
        connection.execSQL("CREATE TABLE `chat_state_meta` (`id` TEXT NOT NULL, `currentSessionId` TEXT, `roomMigrationComplete` INTEGER NOT NULL, `workspaceFileRefsComplete` INTEGER NOT NULL, PRIMARY KEY(`id`), FOREIGN KEY(`currentSessionId`) REFERENCES `chat_sessions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL)")
        connection.execSQL("INSERT INTO `chat_state_meta` SELECT * FROM `_chat_state_meta_backup`")
        connection.execSQL("CREATE INDEX `index_chat_state_meta_currentSessionId` ON `chat_state_meta` (`currentSessionId`)")
        connection.execSQL("DROP TABLE `_chat_sessions_backup`")
        connection.execSQL("DROP TABLE `_chat_agent_sessions_backup`")
        connection.execSQL("DROP TABLE `_chat_agent_message_refs_backup`")
        connection.execSQL("DROP TABLE `_chat_messages_backup`")
        connection.execSQL("DROP TABLE `_chat_workspace_file_refs_backup`")
        connection.execSQL("DROP TABLE `_chat_state_meta_backup`")
    }
}

/** Move Pi refs to session ownership so inactive-branch refs survive message-row deletion. */
val Migration7To8 = object : Migration(7, 8) {
    override fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            """
            CREATE TABLE `chat_agent_message_refs_new` (
                `chatSessionId` TEXT NOT NULL,
                `aetherMessageId` TEXT NOT NULL,
                `piEntryId` TEXT NOT NULL,
                `ordinal` INTEGER NOT NULL,
                PRIMARY KEY(`chatSessionId`, `aetherMessageId`, `piEntryId`),
                FOREIGN KEY(`chatSessionId`) REFERENCES `chat_sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
            )
            """.trimIndent(),
        )
        connection.execSQL(
            """
            INSERT INTO `chat_agent_message_refs_new` (
                `chatSessionId`, `aetherMessageId`, `piEntryId`, `ordinal`
            )
            SELECT `chatSessionId`, `aetherMessageId`, `piEntryId`, `ordinal`
            FROM `chat_agent_message_refs`
            """.trimIndent(),
        )
        connection.execSQL("DROP TABLE `chat_agent_message_refs`")
        connection.execSQL("ALTER TABLE `chat_agent_message_refs_new` RENAME TO `chat_agent_message_refs`")
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_chat_agent_message_refs_chatSessionId_piEntryId` ON `chat_agent_message_refs` (`chatSessionId`, `piEntryId`)",
        )
        connection.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_chat_agent_message_refs_chatSessionId_aetherMessageId` ON `chat_agent_message_refs` (`chatSessionId`, `aetherMessageId`)",
        )
    }
}

val ChatHistoryMigrations = arrayOf(
    Migration1To2,
    Migration2To3,
    Migration3To4,
    Migration4To5,
    Migration5To6,
    Migration6To7,
    Migration7To8,
)
