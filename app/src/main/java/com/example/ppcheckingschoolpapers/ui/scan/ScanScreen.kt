package com.example.ppcheckingschoolpapers.ui.scan

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.ppcheckingschoolpapers.R

@Composable
fun ScanRoute(
    viewModel: ScanViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.processImage(uri)
        }
    }
    ScanScreen(
        state = state,
        onStudentNameChange = viewModel::onStudentNameChange,
        onRecognizedTextChange = viewModel::onRecognizedTextChange,
        onPickImage = {
            launcher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        onSaveResult = viewModel::saveResult
    )
}

@Composable
fun ScanScreen(
    state: ScanUiState,
    onStudentNameChange: (String) -> Unit,
    onRecognizedTextChange: (String) -> Unit,
    onPickImage: () -> Unit,
    onSaveResult: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Проверка работ",
            style = MaterialTheme.typography.headlineSmall
        )
        state.template?.let { template ->
            Text(
                text = "Тест: ${template.title} (${template.totalQuestions} вопросов)",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        } ?: Text(
            text = "Сохраните шаблон теста, чтобы начать распознавание",
            color = MaterialTheme.colorScheme.error
        )
        state.statusMessage?.let {
            Text(text = it, color = MaterialTheme.colorScheme.primary)
        }
        state.errorMessage?.let {
            Text(text = it, color = MaterialTheme.colorScheme.error)
        }
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = state.studentName,
            onValueChange = onStudentNameChange,
            label = { Text(stringResource(id = R.string.scan_student_name)) }
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onPickImage,
                enabled = state.template != null && !state.isRecognizing
            ) {
                Text(
                    text = if (state.isRecognizing) "Сканирование..." else stringResource(
                        id = R.string.scan_pick_photo
                    )
                )
            }
            TextButton(
                onClick = {
                    onRecognizedTextChange("")
                }
            ) {
                Text(text = "Очистить")
            }
        }
        OutlinedTextField(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
            value = state.recognizedText,
            onValueChange = onRecognizedTextChange,
            label = { Text(text = "Распознанный текст") },
            keyboardOptions = KeyboardOptions.Default.copy(keyboardType = KeyboardType.Text),
            maxLines = 8
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = "Распознанные ответы:", fontWeight = FontWeight.SemiBold)
            if (state.parsedAnswers.isEmpty()) {
                Text(text = "Ответы не найдены")
            } else {
                state.parsedAnswers
                    .sortedBy { it.number }
                    .forEach { answer ->
                        Text(text = "${answer.number}) ${answer.text}")
                    }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = onSaveResult,
            enabled = state.template != null && !state.isSaving
        ) {
            Text(
                text = if (state.isSaving) "Сохранение..." else stringResource(
                    id = R.string.scan_save_result
                )
            )
        }
    }
}

