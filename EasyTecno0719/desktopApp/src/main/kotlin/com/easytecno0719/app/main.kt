package com.easytecno0719.app

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.easytecno0719.app.data.local.database.DatabaseDriverFactory
import com.easytecno0719.app.di.initKoin
import org.koin.dsl.module

fun main() {
    val platformModule = module {
        single { DatabaseDriverFactory() }
    }
    initKoin(platformModule)

    application {
        Window(
            onCloseRequest = ::exitApplication,
            title = "EasyTecno0719",
        ) {
            App()
        }
    }
}