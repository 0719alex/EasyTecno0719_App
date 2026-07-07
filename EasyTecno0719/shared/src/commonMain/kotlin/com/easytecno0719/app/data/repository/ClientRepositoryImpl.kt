package com.easytecno0719.app.data.repository

import com.easytecno0719.app.data.local.datasource.ClientLocalDataSource
import com.easytecno0719.app.domain.model.Client
import com.easytecno0719.app.domain.repository.ClientRepository
import kotlinx.coroutines.flow.Flow

class ClientRepositoryImpl(
    private val local: ClientLocalDataSource,
) : ClientRepository {
    override fun observeAll(): Flow<List<Client>> = local.observeAll()
    override suspend fun search(query: String, limit: Int): List<Client> = local.search(query, limit)
    override suspend fun getById(idCliente: String): Client? = local.getById(idCliente)
    override suspend fun upsertLocal(client: Client) = local.upsert(client)
    override suspend fun replaceCatalog(clients: List<Client>) = local.replaceCatalog(clients)
}
