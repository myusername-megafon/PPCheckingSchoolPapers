package com.example.ppcheckingschoolpapers.di

import android.content.Context
import androidx.room.Room
import com.example.ppcheckingschoolpapers.data.local.AppDatabase
import com.example.ppcheckingschoolpapers.data.ocr.TessTwoOcrEngine
import com.example.ppcheckingschoolpapers.data.repository.TestRepositoryImpl
import com.example.ppcheckingschoolpapers.domain.repository.TestRepository
import com.example.ppcheckingschoolpapers.domain.ocr.OcrEngine
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModuleBindings {

    @Binds
    abstract fun bindTestRepository(
        impl: TestRepositoryImpl
    ): TestRepository

    @Binds
    abstract fun bindOcrEngine(
        impl: TessTwoOcrEngine
    ): OcrEngine
}

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "pp_checking.db"
        ).build()
    }

    @Provides
    fun provideTemplateDao(db: AppDatabase) = db.testTemplateDao()

    @Provides
    fun provideStudentResultDao(db: AppDatabase) = db.studentResultDao()
}

