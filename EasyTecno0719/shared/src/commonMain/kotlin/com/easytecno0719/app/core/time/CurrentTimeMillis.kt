package com.easytecno0719.app.core.time

/**
 * Marca de tiempo actual en milisegundos desde epoch.
 *
 * Se usa una función `expect`/`actual` propia (en vez de `kotlinx.datetime.Clock.System.now()`)
 * porque `kotlinx.datetime` 0.7.x removió `Clock`/`Instant` a favor de `kotlin.time`, cuya API
 * todavía requiere `@OptIn(ExperimentalTime::class)` y ha ido cambiando entre versiones de Kotlin.
 * Para algo tan simple como "dame el epoch actual" evitamos esa inestabilidad apoyándonos
 * directamente en `System.currentTimeMillis()`, estable desde siempre en JVM/Android.
 */
expect fun currentTimeMillis(): Long
