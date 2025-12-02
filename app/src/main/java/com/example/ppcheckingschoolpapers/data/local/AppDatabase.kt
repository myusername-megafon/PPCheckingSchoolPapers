package com.example.ppcheckingschoolpapers.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.example.ppcheckingschoolpapers.data.local.dao.StudentResultDao
import com.example.ppcheckingschoolpapers.data.local.dao.TestTemplateDao
import com.example.ppcheckingschoolpapers.data.local.entities.StudentResultEntity
import com.example.ppcheckingschoolpapers.data.local.entities.TestTemplateEntity

@Database(
    entities = [
        TestTemplateEntity::class,
        StudentResultEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun testTemplateDao(): TestTemplateDao
    abstract fun studentResultDao(): StudentResultDao
}

