package com.moanes.drivingtheory.di

import com.drivingtheory.generated.generatedQuestions
import com.drivingtheory.generated.generatedThemes
import com.drivingtheory.repository.ExamAttemptRepository
import com.drivingtheory.repository.InMemoryExamAttemptRepository
import com.drivingtheory.platform.AndroidProgressStore
import com.drivingtheory.platform.AndroidSettingsStore
import com.drivingtheory.platform.AndroidStringResolver
import com.drivingtheory.platform.StringResolver
import com.drivingtheory.repository.InMemoryProgressRepository
import com.drivingtheory.repository.InMemoryQuestionsRepository
import com.drivingtheory.repository.ProgressRepository
import com.drivingtheory.repository.ProgressStore
import com.drivingtheory.repository.QuestionsRepository
import com.drivingtheory.repository.SettingsStore
import com.drivingtheory.usecase.ExamSessionUseCase
import com.drivingtheory.usecase.ProgressSummaryUseCase
import com.drivingtheory.usecase.QuizSessionUseCase
import com.moanes.drivingtheory.HomeViewModel
import com.moanes.drivingtheory.BrowseViewModel
import com.moanes.drivingtheory.ExamResultViewModel
import com.moanes.drivingtheory.ExamViewModel
import com.moanes.drivingtheory.IntroViewModel
import com.moanes.drivingtheory.QuestionsListViewModel
import com.moanes.drivingtheory.QuizViewModel
import com.moanes.drivingtheory.SettingsViewModel
import com.moanes.drivingtheory.StatsViewModel
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val appModule = module {
    single<SettingsStore> { AndroidSettingsStore(androidContext()) }
    single<ProgressStore> { AndroidProgressStore(androidContext()) }
    single<StringResolver> { AndroidStringResolver(androidContext()) }
    single<ProgressRepository> { InMemoryProgressRepository(get()) }
    single<QuestionsRepository> { InMemoryQuestionsRepository(generatedThemes, generatedQuestions) }
    single { ProgressSummaryUseCase(get(), get()) }
    single { QuizSessionUseCase(get(), get()) }
    single { ExamSessionUseCase() }
    single<ExamAttemptRepository> { InMemoryExamAttemptRepository() }

    viewModel { IntroViewModel(get()) }
    viewModel { HomeViewModel(get(), get(), get(), get(), get()) }
    viewModel { QuizViewModel(get(), get(), get(), get(), get()) }
    viewModel { QuestionsListViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { BrowseViewModel(get(), get(), get(), get(), get(), get()) }
    viewModel { SettingsViewModel(get()) }
    viewModel { ExamViewModel(get(), get(), get(), get(), get(), get(), get(), get()) }
    viewModel { ExamResultViewModel(get(), get(), get(), get(), get()) }
    viewModel { StatsViewModel(get(), get(), get(), get(), get()) }
}
