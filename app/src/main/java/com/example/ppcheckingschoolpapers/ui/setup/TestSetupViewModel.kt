package com.example.ppcheckingschoolpapers.ui.setup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ppcheckingschoolpapers.domain.model.QuestionAnswer
import com.example.ppcheckingschoolpapers.domain.model.TestTemplate
import com.example.ppcheckingschoolpapers.domain.repository.TestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class TestSetupViewModel @Inject constructor(
    private val repository: TestRepository
) : ViewModel() {

    private val _state = MutableStateFlow(TestSetupUiState())
    val state = _state.asStateFlow()

    private var currentTemplateId: Long = 0

    init {
        viewModelScope.launch {
            repository.observeTemplate().collect { template ->
                currentTemplateId = template?.id ?: 0
                if (template == null) {
                    _state.update {
                        val fields = buildFields(it.questionCountInput.toIntOrNull() ?: DEFAULT_QUESTION_COUNT)
                        it.copy(answerFields = fields, lastSavedTemplate = null)
                    }
                } else {
                    _state.update {
                        it.copy(
                            title = template.title,
                            questionCountInput = template.totalQuestions.toString(),
                            answerFields = buildFields(
                                template.totalQuestions,
                                template.answerKeys.map { answer -> QuestionField(answer.number, answer.text) }
                            ),
                            lastSavedTemplate = template,
                            statusMessage = null,
                            errorMessage = null
                        )
                    }
                }
            }
        }
    }

    fun onTitleChange(value: String) {
        _state.update { it.copy(title = value, statusMessage = null, errorMessage = null) }
    }

    fun onQuestionCountChange(value: String) {
        _state.update { current ->
            val sanitized = value.filter { it.isDigit() }
            val count = sanitized.toIntOrNull() ?: DEFAULT_QUESTION_COUNT
            current.copy(
                questionCountInput = if (value.isEmpty()) "" else sanitized,
                answerFields = buildFields(count, current.answerFields),
                statusMessage = null,
                errorMessage = null
            )
        }
    }

    fun onAnswerChange(number: Int, value: String) {
        _state.update { current ->
            val updatedFields = current.answerFields.map {
                if (it.number == number) it.copy(value = value) else it
            }
            current.copy(answerFields = updatedFields, statusMessage = null, errorMessage = null)
        }
    }

    fun saveTemplate() {
        val title = state.value.title.ifBlank { "Без названия" }
        val questionCount = state.value.questionCountInput.toIntOrNull()
        if (questionCount == null || questionCount <= 0) {
            _state.update { it.copy(errorMessage = "Укажите количество вопросов больше нуля") }
            return
        }
        val answers = state.value.answerFields
            .filter { it.number <= questionCount }
            .map { it.copy(value = it.value.trim()) }
        if (answers.any { it.value.isBlank() }) {
            _state.update { it.copy(errorMessage = "Заполните ответы для всех вопросов") }
            return
        }
        val template = TestTemplate(
            id = currentTemplateId,
            title = title,
            totalQuestions = questionCount,
            answerKeys = answers.map { QuestionAnswer(it.number, it.value) }
        )

        viewModelScope.launch {
            _state.update { it.copy(isSaving = true, errorMessage = null, statusMessage = null) }
            repository.saveTemplate(template)
            _state.update {
                it.copy(
                    isSaving = false,
                    statusMessage = "Шаблон сохранён",
                    lastSavedTemplate = template
                )
            }
        }
    }

    private fun buildFields(
        desiredCount: Int,
        existing: List<QuestionField> = emptyList()
    ): List<QuestionField> {
        val count = desiredCount.coerceIn(1, MAX_QUESTION_COUNT)
        val map = existing.associateBy { it.number }
        return (1..count).map { number ->
            map[number] ?: QuestionField(number, "")
        }
    }

    companion object {
        private const val DEFAULT_QUESTION_COUNT = 5
        private const val MAX_QUESTION_COUNT = 50
    }
}

data class TestSetupUiState(
    val title: String = "",
    val questionCountInput: String = "5",
    val answerFields: List<QuestionField> = emptyList(),
    val isSaving: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val lastSavedTemplate: TestTemplate? = null
)

data class QuestionField(
    val number: Int,
    val value: String
)

