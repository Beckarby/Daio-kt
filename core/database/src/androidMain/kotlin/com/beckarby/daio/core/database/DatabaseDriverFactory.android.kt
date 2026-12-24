package com.beckarby.daio.core.database

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.beckarby.daio.core.platform.PlatformContextHolder

actual class DatabaseDriverFactory actual constructor() {
    actual fun createDriver(): SqlDriver {
        val context: Context = PlatformContextHolder.requireContext()
        return AndroidSqliteDriver(
            schema = DaioDatabase.Schema,
            context = context,
            name = "daio.db",
            callback = object : AndroidSqliteDriver.Callback(DaioDatabase.Schema) {
                override fun onConfigure(db: SupportSQLiteDatabase) {
                    super.onConfigure(db)
                    // WAL + NORMAL sync makes each commit far cheaper than the default
                    // rollback-journal + FULL sync (avoids an fsync stall on every tap).
                    db.enableWriteAheadLogging()
                    db.execSQL("PRAGMA synchronous = NORMAL")
                }

                override fun onOpen(db: SupportSQLiteDatabase) {
                    super.onOpen(db)
                    db.execSQL(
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
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS idx_task_log_task ON task_log(task_id, log_date DESC) WHERE deleted_at IS NULL",
                    )
                }
            },
        )
    }
}
