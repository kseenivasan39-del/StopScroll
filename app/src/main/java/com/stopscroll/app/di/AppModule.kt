package com.stopscroll.app.di

import android.content.Context
import androidx.room.Room
import com.stopscroll.app.data.dao.*
import com.stopscroll.app.data.database.AppDatabase
import com.stopscroll.app.data.repository.UsageRepositoryImpl
import com.stopscroll.app.domain.repository.UsageRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindUsageRepository(impl: UsageRepositoryImpl): UsageRepository
}

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "stopscroll.db"
        ).fallbackToDestructiveMigration().build()
    }

    @Provides
    fun provideAppDao(database: AppDatabase): AppDao = database.appDao()

    @Provides
    fun provideUsageSessionDao(database: AppDatabase): UsageSessionDao = database.usageSessionDao()

    @Provides
    fun provideFocusDao(database: AppDatabase): FocusDao = database.focusDao()

    @Provides
    fun provideInterventionDao(database: AppDatabase): InterventionDao = database.interventionDao()

    @Provides
    fun provideDailySummaryDao(database: AppDatabase): DailySummaryDao = database.dailySummaryDao()

    @Provides
    fun provideAchievementDao(database: AppDatabase): AchievementDao = database.achievementDao()
}
