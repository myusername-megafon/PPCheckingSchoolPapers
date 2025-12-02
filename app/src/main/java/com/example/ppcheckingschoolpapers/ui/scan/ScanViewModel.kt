package com.example.ppcheckingschoolpapers.ui.scan

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ppcheckingschoolpapers.domain.model.QuestionAnswer
import com.example.ppcheckingschoolpapers.domain.model.StudentResult
import com.example.ppcheckingschoolpapers.domain.model.TestTemplate
import com.example.ppcheckingschoolpapers.domain.ocr.OcrEngine
import com.example.ppcheckingschoolpapers.domain.repository.TestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ScanViewModel @Inject constructor(
    private val repository: TestRepository,
    private val ocrEngine: OcrEngine
) : ViewModel() {

    private val _state = MutableStateFlow(ScanUiState())
    val state = _state.asStateFlow()

    private var currentTemplate: TestTemplate? = null

    init {
        viewModelScope.launch {
            repository.observeTemplate().collect { template ->
                currentTemplate = template
                _state.update {
                    it.copy(
                        template = template,
                        statusMessage = null,
                        errorMessage = null
                    )
                }
            }
        }
    }

    fun onStudentNameChange(value: String) {
        _state.update { it.copy(studentName = value, statusMessage = null, errorMessage = null) }
    }

    fun onRecognizedTextChange(value: String) {
        val template = currentTemplate
        val parsed = parseAnswers(value, template?.totalQuestions ?: 0)
        _state.update {
            it.copy(
                recognizedText = value,
                parsedAnswers = parsed,
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun processImage(uri: Uri) {
        val template = currentTemplate
        if (template == null) {
            _state.update { it.copy(errorMessage = "Сначала сохраните шаблон теста") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isRecognizing = true, errorMessage = null, statusMessage = null) }
            val result = ocrEngine.recognize(uri)
            result
                .onSuccess { text ->
                    val parsed = parseAnswers(text, template.totalQuestions)
                    _state.update {
                        it.copy(
                            recognizedText = text,
                            parsedAnswers = parsed,
                            isRecognizing = false
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isRecognizing = false,
                            errorMessage = "Не удалось распознать текст: ${error.localizedMessage}"
                        )
                    }
                }
        }
    }

    fun saveResult() {
        val template = currentTemplate
        if (template == null) {
            _state.update { it.copy(errorMessage = "Нет сохранённого шаблона") }
            return
        }
        val studentName = state.value.studentName.trim()
        if (studentName.isEmpty()) {
            _state.update { it.copy(errorMessage = "Введите фамилию и имя ученика") }
            return
        }
        val parsed = state.value.parsedAnswers
        if (parsed.isEmpty()) {
            _state.update { it.copy(errorMessage = "Нет распознанных ответов") }
            return
        }
        val matches = calculateMatches(template, parsed)
        val result = StudentResult(
            id = 0,
            templateId = template.id,
            studentName = studentName,
            recognizedAnswers = parsed,
            matchedAnswers = matches,
            totalQuestions = template.totalQuestions,
            createdAt = System.currentTimeMillis()
        )

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }
            repository.saveStudentResult(result)
            _state.update {
                it.copy(
                    isSaving = false,
                    statusMessage = "Результат сохранён",
                    studentName = "",
                    recognizedText = "",
                    parsedAnswers = emptyList()
                )
            }
        }
    }

    private fun parseAnswers(raw: String, totalQuestions: Int): List<QuestionAnswer> {
        if (raw.isBlank()) return emptyList()

        // Разбиваем по строкам, убираем пустые, обрезаем пробелы
        val lines = raw.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        // Берём не более `totalQuestions` строк
        return lines
            .take(totalQuestions)
            .mapIndexedNotNull { index, line ->
                // Позиция = номер вопроса (1-based)
                val questionNumber = index + 1

                // Извлекаем первую букву (латинскую или кириллическую), игнорируя всё остальное
                val answerChar = line.firstOrNull { it.isLetter() }
                if (answerChar != null) {
                    QuestionAnswer(questionNumber, answerChar.toString())
                } else {
                    // Логируем или пропускаем некорректные строки при необходимости
                    null
                }
            }
    }

    private fun calculateMatches(
        template: TestTemplate,
        recognized: List<QuestionAnswer>
    ): Int {
        val expected = template.answerKeys.associateBy({ it.number }) { normalizeAnswer(it.text) }
        return recognized.count { answer ->
            val expectedValue = expected[answer.number] ?: return@count false
            expectedValue == normalizeAnswer(answer.text)
        }
    }

    private fun normalizeAnswer(value: String): String {
        return value.lowercase()
            .replace(" ", "")
            .replace(",", "")
            .replace(".", "")
    }
}

data class ScanUiState(
    val template: TestTemplate? = null,
    val studentName: String = "",
    val recognizedText: String = "",
    val parsedAnswers: List<QuestionAnswer> = emptyList(),
    val isRecognizing: Boolean = false,
    val isSaving: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

