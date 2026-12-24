package com.beckarby.daio.core.database

import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File

actual class DatabaseDriverFactory actual constructor() {
    actual fun createDriver(): SqlDriver {
        val dbDir = File(System.getProperty("user.home"), ".daio")
        dbDir.mkdirs()
        val dbFile = File(dbDir, "daio.db")
        val isNewFile = !dbFile.exists() || dbFile.length() == 0L

        var driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
        if (isNewFile) {
            DaioDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA user_version = ${DaioDatabase.Schema.version}", 0)
            return driver
        }

        val currentVersion = readUserVersion(driver)
        val targetVersion = DaioDatabase.Schema.version
        if (currentVersion == 0L ||
            !hasTable(driver, "subject") ||
            !hasTable(driver, "task") ||
            !hasTable(driver, "event") ||
            !hasTable(driver, "curriculum_course") ||
            !hasTable(driver, "document") ||
            !hasTable(driver, "user_profile") ||
            !hasTable(driver, "user_preferences") ||
            !hasTable(driver, "label") ||
            !hasTable(driver, "notification_item") ||
            !hasTable(driver, "google_integration")
        ) {
            // Recreate dev database if unversioned or missing newly added tables.
            driver.close()
            dbFile.delete()
            driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
            DaioDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA user_version = $targetVersion", 0)
        } else if (currentVersion < targetVersion) {
            DaioDatabase.Schema.migrate(driver, currentVersion, targetVersion)
            driver.execute(null, "PRAGMA user_version = $targetVersion", 0)
        }
        if (!hasTable(driver, "task_log")) {
            driver.execute(
                null,
                """
                CREATE TABLE IF NOT EXISTS task_log (
                    id          TEXT NOT NULL PRIMARY KEY,
                    user_id     TEXT NOT NULL,
                    task_id     TEXT NOT NULL,
                    log_date    TEXT NOT NULL,
                    done_at     TEXT,
                    updated_at  INTEGER NOT NULL,
                    deleted_at  INTEGER,
                    sync_state  INTEGER NOT NULL DEFAULT 1
                )
                """.trimIndent(),
                0,
            )
            driver.execute(
                null,
                "CREATE INDEX IF NOT EXISTS idx_task_log_task ON task_log(task_id, log_date DESC) WHERE deleted_at IS NULL",
                0,
            )
        }
        return driver
    }

    private fun hasTable(driver: SqlDriver, tableName: String): Boolean =
        driver.executeQuery(
            identifier = null,
            sql = "SELECT count(*) FROM sqlite_master WHERE type = 'table' AND name = ?",
            mapper = { cursor ->
                val exists = cursor.next().value && (cursor.getLong(0) ?: 0L) > 0L
                QueryResult.Value(exists)
            },
            parameters = 1,
            binders = { bindString(0, tableName) },
        ).value

    private fun readUserVersion(driver: SqlDriver): Long =
        driver.executeQuery(
            identifier = null,
            sql = "PRAGMA user_version",
            mapper = { cursor ->
                val value = if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L
                QueryResult.Value(value)
            },
            parameters = 0,
        ).value
}

fun createInMemoryDriver(): SqlDriver =
    JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { DaioDatabase.Schema.create(it) }
