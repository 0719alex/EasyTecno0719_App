package com.easytecno0719.app.data.local.database

import app.cash.sqldelight.db.SqlDriver

/**
 * Cada plataforma provee su propio driver SQLite nativo (Android SDK / JDBC en escritorio).
 *
 * A propósito NO se declara un constructor aquí: cada `actual` define el suyo con lo que
 * necesite (Android requiere `android.content.Context`; Desktop/JVM no necesita nada).
 * Kotlin permite que los `actual` tengan constructores distintos entre sí cuando el
 * `expect` no fija uno explícito; la instanciación real ocurre en el módulo de Koin
 * específico de cada plataforma (ver `EasyTecnoApplication` en androidApp y `main()` en desktopApp).
 */
expect class DatabaseDriverFactory {
    fun createDriver(): SqlDriver
}
