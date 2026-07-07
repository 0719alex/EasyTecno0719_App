package com.easytecno0719.app.di

import com.easytecno0719.app.data.local.database.createAppDatabase
import com.easytecno0719.app.data.local.datasource.AppUserLocalDataSource
import com.easytecno0719.app.data.local.datasource.ClientLocalDataSource
import com.easytecno0719.app.data.local.datasource.LicenseLocalDataSource
import com.easytecno0719.app.data.local.datasource.ProductLocalDataSource
import com.easytecno0719.app.data.local.datasource.SaleLocalDataSource
import com.easytecno0719.app.data.local.datasource.SessionSettingsDataSource
import com.easytecno0719.app.data.local.datasource.SyncLogLocalDataSource
import com.easytecno0719.app.data.remote.HttpClientFactory
import com.easytecno0719.app.data.remote.filemaker.FileMakerDataApiClient
import com.easytecno0719.app.data.remote.filemaker.FileMakerEnvironment
import com.easytecno0719.app.data.remote.filemaker.FileMakerSessionManager
import com.easytecno0719.app.data.remote.filemaker.ProductRemoteDataSource
import com.easytecno0719.app.data.repository.AuthRepositoryImpl
import com.easytecno0719.app.data.repository.ClientRepositoryImpl
import com.easytecno0719.app.data.repository.LicenseRepositoryImpl
import com.easytecno0719.app.data.repository.ProductRepositoryImpl
import com.easytecno0719.app.data.repository.SaleRepositoryImpl
import com.easytecno0719.app.data.sync.CatalogSyncEngineImpl
import com.easytecno0719.app.data.sync.SalesSyncEngineImpl
import com.easytecno0719.app.data.sync.SyncManagerImpl
import com.easytecno0719.app.domain.repository.AuthRepository
import com.easytecno0719.app.domain.repository.ClientRepository
import com.easytecno0719.app.domain.repository.LicenseRepository
import com.easytecno0719.app.domain.repository.ProductRepository
import com.easytecno0719.app.domain.repository.SaleRepository
import com.easytecno0719.app.domain.sync.CatalogSyncEngine
import com.easytecno0719.app.domain.sync.SalesSyncEngine
import com.easytecno0719.app.domain.sync.SyncManager
import com.russhwolf.settings.Settings
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Infraestructura: base de datos local, Ktor/FileMaker y repositorios (capa de datos). */
val dataModule = module {

    // --- Persistencia local ---
    // `DatabaseDriverFactory` NO se registra aquí: cada plataforma (androidApp/desktopApp)
    // lo provee en su propio módulo de Koin porque cada una tiene un constructor distinto
    // (Android necesita `Context`, Desktop no necesita nada).
    single { createAppDatabase(get()) }
    single { Settings() }

    singleOf(::ProductLocalDataSource)
    singleOf(::ClientLocalDataSource)
    singleOf(::SaleLocalDataSource)
    singleOf(::AppUserLocalDataSource)
    singleOf(::LicenseLocalDataSource)
    singleOf(::SyncLogLocalDataSource)
    singleOf(::SessionSettingsDataSource)

    // --- Red / FileMaker Data API ---
    // `allowInsecureSsl = true` mientras FileMaker Server/Claris use un certificado
    // autofirmado/de prueba (ver FileMakerEnvironment.ALLOW_INSECURE_SSL).
    single { HttpClientFactory.create(allowInsecureSsl = FileMakerEnvironment.ALLOW_INSECURE_SSL) }

    single(FileMakerQualifiers.SALES) {
        FileMakerSessionManager(get(), FileMakerEnvironment.sales, get())
    }
    single(FileMakerQualifiers.SALES) {
        FileMakerDataApiClient(get(), FileMakerEnvironment.sales, get(FileMakerQualifiers.SALES))
    }

    single(FileMakerQualifiers.LICENSING) {
        FileMakerSessionManager(get(), FileMakerEnvironment.licensing, get())
    }
    single(FileMakerQualifiers.LICENSING) {
        FileMakerDataApiClient(get(), FileMakerEnvironment.licensing, get(FileMakerQualifiers.LICENSING))
    }

    single { ProductRemoteDataSource(get(FileMakerQualifiers.SALES)) }

    // --- Repositorios (implementan las interfaces del dominio) ---
    single<ProductRepository> { ProductRepositoryImpl(get(), get()) }
    single<ClientRepository> { ClientRepositoryImpl(get()) }
    single<SaleRepository> { SaleRepositoryImpl(get()) }
    single<AuthRepository> { AuthRepositoryImpl(get(), get(), get(FileMakerQualifiers.SALES)) }
    single<LicenseRepository> {
        LicenseRepositoryImpl(get(), get(FileMakerQualifiers.LICENSING), FileMakerEnvironment.licensing)
    }

    // --- Motor de sincronización ---
    single<CatalogSyncEngine> { CatalogSyncEngineImpl(get(FileMakerQualifiers.SALES), get(), get(), get(), get()) }
    single<SalesSyncEngine> { SalesSyncEngineImpl(get(), get(FileMakerQualifiers.SALES), get()) }
    single<SyncManager> { SyncManagerImpl(get(), get()) }
}
