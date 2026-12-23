 package com.example.testaiconnect.DI

import com.example.netlib.di.HvostNetLib
import com.example.testaiconnect.Domain.BookingUseCase
import com.example.testaiconnect.data.ServiceClassifier
import com.example.testaiconnect.presentation.viewmodels.BookingViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.viewmodel.dsl.viewModel
import org.koin.dsl.module

val networkModule = module {
    single {
        HvostNetLib(
            context = androidContext(),
            baseUrl = "http://www.frens-project.tech:8090/api/"
        )
    }
    factory {
        val context = androidContext()
        BookingUseCase(get()) { ServiceClassifier(context) }
    }
    viewModel { BookingViewModel(get()) }
}
