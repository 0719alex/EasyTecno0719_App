package com.easytecno0719.app.data.local.datasource

import com.easytecno0719.app.core.time.currentTimeMillis
import com.easytecno0719.app.data.local.mapper.toDomain
import com.easytecno0719.app.database.AppDatabase
import com.easytecno0719.app.domain.model.AppUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppUserLocalDataSource(
    private val db: AppDatabase,
) {
    private val ioDispatcher = Dispatchers.IO

    suspend fun findByUsername(usuario: String): Pair<AppUser, String>? = withContext(ioDispatcher) {
        db.appUserQueries.selectByUsername(usuario).executeAsOneOrNull()?.let { it.toDomain() to it.passwordHash }
    }

    suspend fun upsert(usuario: String, passwordHash: String, tipoUsuario: String) {
        withContext(ioDispatcher) {
            db.appUserQueries.upsert(usuario, passwordHash, tipoUsuario, 1, currentTimeMillis())
        }
    }

    suspend fun replaceCatalog(users: List<Triple<String, String, String>>) = withContext(ioDispatcher) {
        val now = currentTimeMillis()
        db.transaction {
            users.forEach { (usuario, passwordHash, tipo) ->
                db.appUserQueries.upsert(usuario, passwordHash, tipo, 1, now)
            }
        }
    }
}
