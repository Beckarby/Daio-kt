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
        if (currentVersion == 0L) {
            // Recreate unversioned dev database created before schema versioning.
            driver.close()
            dbFile.delete()
            driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
            DaioDatabase.Schema.create(driver)
            driver.execute(null, "PRAGMA user_version = $targetVersion", 0)
        } else if (currentVersion < targetVersion) {
            DaioDatabase.Schema.migrate(driver, currentVersion, targetVersion)
            driver.execute(null, "PRAGMA user_version = $targetVersion", 0)
        }
        return driver
    }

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
