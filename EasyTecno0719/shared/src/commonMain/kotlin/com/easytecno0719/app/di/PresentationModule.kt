package com.easytecno0719.app.di

import com.easytecno0719.app.presentation.clients.ClientsViewModel
import com.easytecno0719.app.presentation.dashboard.DashboardViewModel
import com.easytecno0719.app.presentation.invoices.InvoicesViewModel
import com.easytecno0719.app.presentation.license.LicenseViewModel
import com.easytecno0719.app.presentation.login.LoginViewModel
import com.easytecno0719.app.presentation.products.ProductDetailViewModel
import com.easytecno0719.app.presentation.products.ProductsViewModel
import com.easytecno0719.app.presentation.sales.SaleViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val presentationModule = module {
    viewModelOf(::LicenseViewModel)
    viewModelOf(::LoginViewModel)
    viewModelOf(::SaleViewModel)
    viewModelOf(::DashboardViewModel)
    viewModelOf(::ProductsViewModel)
    viewModelOf(::ClientsViewModel)
    viewModelOf(::InvoicesViewModel)

    // ProductDetailViewModel recibe el código de producto como parámetro de navegación.
    viewModel { (ccProducto: String) -> ProductDetailViewModel(ccProducto, get()) }
}
