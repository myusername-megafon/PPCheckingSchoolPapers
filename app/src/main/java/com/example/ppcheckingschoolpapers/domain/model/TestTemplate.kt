package com.example.ppcheckingschoolpapers.domain.model

data class TestTemplate(
    val id: Long,
    val title: String,
    val totalQuestions: Int,
    val answerKeys: List<QuestionAnswer>
)

