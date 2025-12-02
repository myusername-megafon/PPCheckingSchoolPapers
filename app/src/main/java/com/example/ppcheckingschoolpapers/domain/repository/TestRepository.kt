package com.example.ppcheckingschoolpapers.domain.repository

import com.example.ppcheckingschoolpapers.domain.model.StudentResult
import com.example.ppcheckingschoolpapers.domain.model.TestTemplate
import kotlinx.coroutines.flow.Flow

interface TestRepository {
    fun observeTemplate(): Flow<TestTemplate?>
    suspend fun saveTemplate(template: TestTemplate)

    fun observeResults(templateId: Long): Flow<List<StudentResult>>
    suspend fun saveStudentResult(result: StudentResult)
    suspend fun clearAllResults()
}

