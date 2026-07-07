package com.easytecno0719.app.data.local.datasource

import com.easytecno0719.app.database.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SyncLogLocalDataSource(
    private val db: AppDatabase,
) {
    private val ioDispatcher = Dispatchers.IO

    suspend fun record(
        type: String,
        startedAt: Long,
        finishedAt: Long?,
        success: Boolean,
        itemsProcessed: Int,
        errorMessage: String?,
    ) {
        withContext(ioDispatcher) {
            db.syncLogQueries.insert(type, startedAt, finishedAt, if (success) 1 else 0, itemsProcessed.toLong(), errorMessage)
        }
    }
}
