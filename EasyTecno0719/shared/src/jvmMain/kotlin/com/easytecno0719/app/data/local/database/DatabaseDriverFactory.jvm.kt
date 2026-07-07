package com.easytecno0719.app.data.local.database

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.easytecno0719.app.database.AppDatabase
import java.io.File

actual class DatabaseDriverFactory {
    actual fun createDriver(): SqlDriver {
        val appDir = File(System.getProperty("user.home"), ".easytecno0719").apply { mkdirs() }
        val dbFile = File(appDir, "easytecno_sales.db")
        val isNewDatabase = !dbFile.exists()
        val driver: SqlDriver = JdbcSqliteDriver(url = "jdbc:sqlite:${dbFile.absolutePath}")
        if (isNewDatabase) {
            AppDatabase.Schema.create(driver)
        }
        return driver
    }
}
