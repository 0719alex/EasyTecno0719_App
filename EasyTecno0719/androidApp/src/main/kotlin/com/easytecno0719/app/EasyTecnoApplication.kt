package com.easytecno0719.app

import android.app.Application
import com.easytecno0719.app.data.local.database.DatabaseDriverFactory
import com.easytecno0719.app.di.initKoin
import org.koin.dsl.module

class EasyTecnoApplication : Application() {
    override fun onCreate() {
        super.onCreate()

        val platformModule = module {
            single { DatabaseDriverFactory(applicationContext) }
        }

        initKoin(platformModule)
    }
}
