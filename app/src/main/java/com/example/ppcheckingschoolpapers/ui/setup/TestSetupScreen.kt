package com.example.ppcheckingschoolpapers.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.ppcheckingschoolpapers.R

@Composable
fun TestSetupRoute(
    viewModel: TestSetupViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    TestSetupScreen(
        state = state,
        onTitleChange = viewModel::onTitleChange,
        onQuestionCountChange = viewModel::onQuestionCountChange,
        onAnswerChange = viewModel::onAnswerChange,
        onSave = viewModel::saveTemplate
    )
}

@Composable
fun TestSetupScreen(
    state: TestSetupUiState,
    onTitleChange: (String) -> Unit,
    onQuestionCountChange: (String) -> Unit,
    onAnswerChange: (Int, String) -> Unit,
    onSave: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Настройка теста",
            style = MaterialTheme.typography.headlineSmall
        )
        state.statusMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.primary
            )
        }
        state.errorMessage?.let {
            Text(
                text = it,
                color = MaterialTheme.colorScheme.error
            )
        }
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = state.title,
            onValueChange = onTitleChange,
            label = { Text(stringResource(id = R.string.setup_title_label)) }
        )
        OutlinedTextField(
            modifier = Modifier.fillMaxWidth(),
            value = state.questionCountInput,
            onValueChange = onQuestionCountChange,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number
            ),
            label = { Text(stringResource(id = R.string.setup_question_count_label)) }
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.answerFields.forEach { field ->
                OutlinedTextField(
                    modifier = Modifier.fillMaxWidth(),
                    value = field.value,
                    onValueChange = { onAnswerChange(field.number, it) },
                    label = { Text(text = "Ответ ${field.number}") }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = onSave,
            enabled = !state.isSaving
        ) {
            Text(text = stringResource(id = R.string.setup_save))
        }
    }
}

