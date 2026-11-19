package com.beckarby.daio.core.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.beckarby.daio.core.platform.PlatformContextHolder

actual class DatabaseDriverFactory actual constructor() {
    actual fun createDriver(): SqlDriver = AndroidSqliteDriver(
        schema = DaioDatabase.Schema,
        context = PlatformContextHolder.requireContext(),
        name = "daio.db",
    )
}
