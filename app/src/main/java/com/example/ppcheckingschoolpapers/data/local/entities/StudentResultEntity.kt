package com.example.ppcheckingschoolpapers.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "student_results")
data class StudentResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val templateId: Long,
    val studentName: String,
    val recognizedAnswersRaw: String,
    val matchedAnswers: Int,
    val totalQuestions: Int,
    val createdAt: Long = System.currentTimeMillis()
)

