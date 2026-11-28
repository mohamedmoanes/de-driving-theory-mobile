package com.moanes.drivingtheory.di

import com.drivingtheory.generated.generatedQuestions
import com.drivingtheory.generated.generatedThemes
import com.drivingtheory.platform.AndroidProgressStore
import com.drivingtheory.platform.AndroidSettingsStore
import com.drivingtheory.repository.InMemoryProgressRepository
import com.drivingtheory.repository.InMemoryQuestionsRepository
import com.drivingtheory.repository.ProgressRepository
import com.drivingtheory.repository.ProgressStore
import com.drivingtheory.repository.QuestionsRepository
import com.drivingtheory.repository.SettingsStore
import com.drivingtheory.usecase.ProgressSummaryUseCase
import com.moanes.drivingtheory.HomeViewModel
import com.moanes.drivingtheory.IntroViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<SettingsStore> { AndroidSettingsStore(androidContext()) }
    single<ProgressStore> { AndroidProgressStore(androidContext()) }
    single<ProgressRepository> { InMemoryProgressRepository(get()) }
    single<QuestionsRepository> { InMemoryQuestionsRepository(generatedThemes, generatedQuestions) }
    single { ProgressSummaryUseCase(get(), get()) }

    viewModel { IntroViewModel(get()) }
    viewModel { params -> HomeViewModel(get(), params.get<String>()) }
}
