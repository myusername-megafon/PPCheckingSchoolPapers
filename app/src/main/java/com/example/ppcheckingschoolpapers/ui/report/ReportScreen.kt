package com.example.ppcheckingschoolpapers.ui.report

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.ppcheckingschoolpapers.R
import com.example.ppcheckingschoolpapers.domain.model.StudentResult

@Composable
fun ReportRoute(
    viewModel: ReportViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
        onResult = { uri ->
            if (uri != null) {
                viewModel.exportToPdf(context.contentResolver, uri)
            }
        }
    )
    ReportScreen(
        state = state,
        onClearClick = viewModel::clearAllResults,
        onExportClick = {
            val defaultName = state.currentTemplate?.let { template ->
                "Отчёт-${template.title}-${System.currentTimeMillis()}.pdf"
            } ?: "Отчёт-${System.currentTimeMillis()}.pdf"
            exportLauncher.launch(defaultName)
        }
    )
}

@Composable
fun ReportScreen(
    state: ReportUiState,
    onClearClick: () -> Unit,
    onExportClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(id = R.string.report_title),
            style = MaterialTheme.typography.headlineSmall
        )
        state.currentTemplate?.let {
            Text(text = stringResource(id = R.string.report_template_prefix, it.title))
        }
        ActionButtons(
            state = state,
            onClearClick = onClearClick,
            onExportClick = onExportClick
        )
        state.statusMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        state.errorMessage?.let { message ->
            Text(
                text = message,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (state.results.isEmpty()) {
            Text(text = stringResource(id = R.string.report_empty))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.results, key = { it.id }) { result ->
                    ResultCard(result = result)
                }
            }
        }
    }
}

@Composable
private fun ActionButtons(
    state: ReportUiState,
    onClearClick: () -> Unit,
    onExportClick: () -> Unit
) {
    val hasResults = state.results.isNotEmpty()
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Button(
            onClick = onClearClick,
            enabled = hasResults && !state.isClearing
        ) {
            Text(
                text = if (state.isClearing) {
                    stringResource(id = R.string.report_clear_progress)
                } else {
                    stringResource(id = R.string.report_clear_all)
                }
            )
        }
        FilledTonalButton(
            onClick = onExportClick,
            enabled = hasResults && !state.isExporting
        ) {
            Text(
                text = if (state.isExporting) {
                    stringResource(id = R.string.report_export_progress)
                } else {
                    stringResource(id = R.string.report_export_pdf)
                }
            )
        }
    }
}

@Composable
private fun ResultCard(result: StudentResult) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = result.studentName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(
                    id = R.string.report_score,
                    result.matchedAnswers,
                    result.totalQuestions,
                    result.percent
                ),
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = result.recognizedAnswers
                    .sortedBy { it.number }
                    .joinToString("; ") { "${it.number}) ${it.text}" },
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

