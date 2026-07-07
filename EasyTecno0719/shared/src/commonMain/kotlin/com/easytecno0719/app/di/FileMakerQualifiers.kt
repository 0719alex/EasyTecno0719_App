package com.easytecno0719.app.di

import org.koin.core.qualifier.named

/** Calificadores de Koin para distinguir las dos bases FileMaker (ventas vs. licencias). */
object FileMakerQualifiers {
    val SALES = named("filemaker_sales")
    val LICENSING = named("filemaker_licensing")
}
