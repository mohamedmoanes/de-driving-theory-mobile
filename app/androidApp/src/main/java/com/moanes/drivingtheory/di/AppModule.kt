package com.moanes.drivingtheory.di

import com.drivingtheory.platform.AndroidSettingsStore
import com.drivingtheory.repository.SettingsStore
import com.moanes.drivingtheory.IntroViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<SettingsStore> { AndroidSettingsStore(androidContext()) }
    viewModel { IntroViewModel(get()) }
}
