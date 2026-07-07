package com.easytecno0719.app.domain.repository

import com.easytecno0719.app.domain.model.Client
import kotlinx.coroutines.flow.Flow

interface ClientRepository {
    fun observeAll(): Flow<List<Client>>
    suspend fun search(query: String, limit: Int = 30): List<Client>
    suspend fun getById(idCliente: String): Client?
    suspend fun upsertLocal(client: Client)
    suspend fun replaceCatalog(clients: List<Client>)
}
