package com.easytecno0719.app.data.local.database

import com.easytecno0719.app.database.AppDatabase

fun createAppDatabase(driverFactory: DatabaseDriverFactory): AppDatabase =
    AppDatabase(driverFactory.createDriver())
