package com.easytecno0719.app.di

import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration

/**
 * Punto de entrada único para inicializar Koin desde cada aplicación (Android/Desktop).
 * [platformModule] provee únicamente lo que difiere por plataforma
 * (p. ej. [com.easytecno0719.app.data.local.database.DatabaseDriverFactory], que en
 * Android necesita el `Context` de la aplicación y en Desktop no necesita nada).
 */
fun initKoin(platformModule: Module, appDeclaration: KoinAppDeclaration = {}) {
    startKoin {
        appDeclaration()
        modules(platformModule, dataModule, domainModule, presentationModule)
    }
}
