package com.example.ppcheckingschoolpapers.domain.model

data class StudentResult(
    val id: Long,
    val templateId: Long,
    val studentName: String,
    val recognizedAnswers: List<QuestionAnswer>,
    val matchedAnswers: Int,
    val totalQuestions: Int,
    val createdAt: Long
) {
    val percent: Int
        get() = if (totalQuestions == 0) 0 else ((matchedAnswers.toFloat() / totalQuestions) * 100).toInt()
}

