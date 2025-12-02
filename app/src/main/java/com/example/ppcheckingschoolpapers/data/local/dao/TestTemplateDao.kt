package com.example.ppcheckingschoolpapers.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.ppcheckingschoolpapers.data.local.entities.TestTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TestTemplateDao {

    @Query("SELECT * FROM test_templates ORDER BY updatedAt DESC LIMIT 1")
    fun observeLatest(): Flow<TestTemplateEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(template: TestTemplateEntity): Long
}

