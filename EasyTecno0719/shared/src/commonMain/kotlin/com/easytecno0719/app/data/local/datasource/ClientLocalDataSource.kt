package com.easytecno0719.app.data.local.datasource

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.easytecno0719.app.core.time.currentTimeMillis
import com.easytecno0719.app.data.local.mapper.toDomain
import com.easytecno0719.app.database.AppDatabase
import com.easytecno0719.app.domain.model.Client
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class ClientLocalDataSource(
    private val db: AppDatabase,
) {
    private val ioDispatcher = Dispatchers.IO

    fun observeAll(): Flow<List<Client>> =
        db.clientQueries.selectAll().asFlow().mapToList(ioDispatcher).map { rows -> rows.map { it.toDomain() } }

    suspend fun search(query: String, limit: Int): List<Client> = withContext(ioDispatcher) {
        db.clientQueries.searchByName(query, limit.toLong()).executeAsList().map { it.toDomain() }
    }

    suspend fun getById(idCliente: String): Client? = withContext(ioDispatcher) {
        db.clientQueries.selectById(idCliente).executeAsOneOrNull()?.toDomain()
    }

    suspend fun upsert(client: Client) {
        withContext(ioDispatcher) {
            upsertRow(client, currentTimeMillis())
        }
    }

    suspend fun replaceCatalog(clients: List<Client>) = withContext(ioDispatcher) {
        val now = currentTimeMillis()
        db.transaction {
            clients.forEach { upsertRow(it, now) }
        }
    }

    private fun upsertRow(client: Client, now: Long) {
        db.clientQueries.upsert(
            idCliente = client.idCliente,
            nombre = client.nombre,
            direccion1 = client.direccion1,
            direccion2 = client.direccion2,
            identidad = client.identidad,
            rtn = client.rtn,
            personaContacto = client.personaContacto,
            telefonoMovil = client.telefonoMovil,
            telefonoContacto = client.telefonoContacto,
            saldoPorCobrar = client.saldoPorCobrar,
            lastSyncedAt = now,
        )
    }
}
