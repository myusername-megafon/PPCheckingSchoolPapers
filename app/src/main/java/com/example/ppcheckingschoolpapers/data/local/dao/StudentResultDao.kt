package com.example.ppcheckingschoolpapers.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.ppcheckingschoolpapers.data.local.entities.StudentResultEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudentResultDao {

    @Query(
        """
            SELECT * FROM student_results
            WHERE templateId = :templateId
            ORDER BY createdAt DESC
        """
    )
    fun observeByTemplate(templateId: Long): Flow<List<StudentResultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(result: StudentResultEntity)

    @Query("DELETE FROM student_results")
    suspend fun clearAll()
}

