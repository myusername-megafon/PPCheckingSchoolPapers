package com.example.ppcheckingschoolpapers.data.repository

import com.example.ppcheckingschoolpapers.data.local.dao.StudentResultDao
import com.example.ppcheckingschoolpapers.data.local.dao.TestTemplateDao
import com.example.ppcheckingschoolpapers.data.local.entities.StudentResultEntity
import com.example.ppcheckingschoolpapers.data.local.entities.TestTemplateEntity
import com.example.ppcheckingschoolpapers.domain.model.QuestionAnswer
import com.example.ppcheckingschoolpapers.domain.model.StudentResult
import com.example.ppcheckingschoolpapers.domain.model.TestTemplate
import com.example.ppcheckingschoolpapers.domain.repository.TestRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TestRepositoryImpl @Inject constructor(
    private val templateDao: TestTemplateDao,
    private val resultDao: StudentResultDao
) : TestRepository {

    override fun observeTemplate(): Flow<TestTemplate?> {
        return templateDao.observeLatest().map { entity ->
            entity?.toDomain()
        }
    }

    override suspend fun saveTemplate(template: TestTemplate) {
        val entity = template.toEntity()
        templateDao.upsert(entity)
    }

    override fun observeResults(templateId: Long): Flow<List<StudentResult>> {
        return resultDao.observeByTemplate(templateId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun saveStudentResult(result: StudentResult) {
        val entity = result.toEntity()
        resultDao.insert(entity)
    }

    override suspend fun clearAllResults() {
        resultDao.clearAll()
    }
}

private const val ANSWER_SEPARATOR = "||"
private const val ANSWER_PAIR_SEPARATOR = "::"

private fun TestTemplateEntity.toDomain(): TestTemplate {
    return TestTemplate(
        id = id,
        title = title,
        totalQuestions = questionCount,
        answerKeys = parseAnswers(answerKeysRaw)
    )
}

private fun TestTemplate.toEntity(): TestTemplateEntity {
    val normalizedKeys = answerKeys
        .sortedBy { it.number }
        .joinToString(ANSWER_SEPARATOR) { "${it.number}$ANSWER_PAIR_SEPARATOR${it.text}" }
    return TestTemplateEntity(
        id = id.takeIf { it != 0L } ?: 0,
        title = title,
        questionCount = totalQuestions,
        answerKeysRaw = normalizedKeys,
        updatedAt = System.currentTimeMillis()
    )
}

private fun StudentResultEntity.toDomain(): StudentResult {
    return StudentResult(
        id = id,
        templateId = templateId,
        studentName = studentName,
        recognizedAnswers = parseAnswers(recognizedAnswersRaw),
        matchedAnswers = matchedAnswers,
        totalQuestions = totalQuestions,
        createdAt = createdAt
    )
}

private fun StudentResult.toEntity(): StudentResultEntity {
    val rawAnswers = recognizedAnswers
        .sortedBy { it.number }
        .joinToString(ANSWER_SEPARATOR) { "${it.number}$ANSWER_PAIR_SEPARATOR${it.text}" }
    return StudentResultEntity(
        id = id.takeIf { it != 0L } ?: 0,
        templateId = templateId,
        studentName = studentName,
        recognizedAnswersRaw = rawAnswers,
        matchedAnswers = matchedAnswers,
        totalQuestions = totalQuestions,
        createdAt = createdAt.takeIf { it != 0L } ?: System.currentTimeMillis()
    )
}

private fun parseAnswers(raw: String): List<QuestionAnswer> {
    if (raw.isBlank()) return emptyList()
    return raw.split(ANSWER_SEPARATOR).mapNotNull { chunk ->
        val parts = chunk.split(ANSWER_PAIR_SEPARATOR, limit = 2)
        val number = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null
        val text = parts.getOrNull(1)?.trim().orEmpty()
        QuestionAnswer(number = number, text = text)
    }
}

