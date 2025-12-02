package com.example.ppcheckingschoolpapers.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "test_templates")
data class TestTemplateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val questionCount: Int,
    val answerKeysRaw: String,
    val updatedAt: Long = System.currentTimeMillis()
)

