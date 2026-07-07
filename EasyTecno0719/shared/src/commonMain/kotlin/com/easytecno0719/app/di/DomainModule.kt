package com.easytecno0719.app.di

import com.easytecno0719.app.domain.service.SaleCalculator
import com.easytecno0719.app.domain.usecase.CreateSaleUseCase
import com.easytecno0719.app.domain.usecase.FindProductByBarcodeUseCase
import com.easytecno0719.app.domain.usecase.GetProductPricingInfoUseCase
import com.easytecno0719.app.domain.usecase.LoginUseCase
import com.easytecno0719.app.domain.usecase.LogoutUseCase
import com.easytecno0719.app.domain.usecase.ObservePendingSalesCountUseCase
import com.easytecno0719.app.domain.usecase.RestoreSessionUseCase
import com.easytecno0719.app.domain.usecase.SearchProductsUseCase
import com.easytecno0719.app.domain.usecase.SyncCatalogUseCase
import com.easytecno0719.app.domain.usecase.SyncPendingSalesUseCase
import com.easytecno0719.app.domain.usecase.ValidateLicenseUseCase
import com.easytecno0719.app.domain.usecase.ValidateStockUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Casos de uso: puertas de entrada de la capa de presentación hacia el dominio. */
val domainModule = module {
    singleOf(::SaleCalculator)

    factoryOf(::ValidateLicenseUseCase)
    factoryOf(::LoginUseCase)
    factoryOf(::LogoutUseCase)
    factoryOf(::RestoreSessionUseCase)
    factoryOf(::SearchProductsUseCase)
    factoryOf(::FindProductByBarcodeUseCase)
    factoryOf(::GetProductPricingInfoUseCase)
    factoryOf(::CreateSaleUseCase)
    factoryOf(::SyncCatalogUseCase)
    factoryOf(::SyncPendingSalesUseCase)
    factoryOf(::ObservePendingSalesCountUseCase)
    factoryOf(::ValidateStockUseCase)
}
