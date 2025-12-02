package com.example.ppcheckingschoolpapers.ui.report

import android.content.ContentResolver
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ppcheckingschoolpapers.domain.model.StudentResult
import com.example.ppcheckingschoolpapers.domain.model.TestTemplate
import com.example.ppcheckingschoolpapers.domain.repository.TestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class ReportViewModel @Inject constructor(
    private val repository: TestRepository
) : ViewModel() {

    private val _state = MutableStateFlow(ReportUiState())
    val state = _state.asStateFlow()

    private var template: TestTemplate? = null
    private var resultsJob: Job? = null

    init {
        viewModelScope.launch {
            repository.observeTemplate().collect { template ->
                this@ReportViewModel.template = template
                _state.update {
                    it.copy(
                        currentTemplate = template,
                        results = emptyList()
                    )
                }
                resultsJob?.cancel()
                val templateId = template?.id ?: return@collect
                resultsJob = observeResults(templateId)
            }
        }
    }

    fun clearAllResults() {
        if (state.value.results.isEmpty()) {
            _state.update { it.copy(errorMessage = "Нет отчётов для удаления") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isClearing = true, statusMessage = null, errorMessage = null) }
            runCatching { repository.clearAllResults() }
                .onSuccess {
                    _state.update {
                        it.copy(
                            isClearing = false,
                            statusMessage = "Все отчёты удалены"
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isClearing = false,
                            errorMessage = "Не удалось очистить отчёты: ${error.localizedMessage}"
                        )
                    }
                }
        }
    }

    fun exportToPdf(contentResolver: ContentResolver, destination: Uri) {
        val template = template
        if (template == null) {
            _state.update { it.copy(errorMessage = "Сначала сохраните шаблон теста") }
            return
        }
        val results = state.value.results
        if (results.isEmpty()) {
            _state.update { it.copy(errorMessage = "Нет отчётов для экспорта") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isExporting = true, statusMessage = null, errorMessage = null) }
            runCatching {
                withContext(Dispatchers.IO) {
                    writeReportPdf(contentResolver, destination, template, results)
                }
            }
                .onSuccess {
                    _state.update {
                        it.copy(
                            isExporting = false,
                            statusMessage = "PDF отчёт сохранён"
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isExporting = false,
                            errorMessage = "Не удалось экспортировать PDF: ${error.localizedMessage}"
                        )
                    }
                }
        }
    }

    private suspend fun writeReportPdf(
        contentResolver: ContentResolver,
        destination: Uri,
        template: TestTemplate,
        results: List<StudentResult>
    ) {
        val outputStream = contentResolver.openOutputStream(destination)
            ?: throw IOException("Не удалось открыть файл назначения")

        val pdfDocument = PdfDocument()
        val titlePaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 18f
        }
        val subtitlePaint = Paint().apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 14f
        }
        val bodyPaint = Paint().apply {
            textSize = 12f
        }

        val dateFormat = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        val pageInfoBuilder = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1)
        var pageNumber = 1

        fun newPageInfo(number: Int): PdfDocument.PageInfo =
            PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, number).create()

        var page = pdfDocument.startPage(pageInfoBuilder.create())
        var canvas = page.canvas
        var currentY = TOP_MARGIN

        fun finishAndStartNewPage() {
            pdfDocument.finishPage(page)
            pageNumber += 1
            page = pdfDocument.startPage(newPageInfo(pageNumber))
            canvas = page.canvas
            currentY = TOP_MARGIN
        }

        fun ensureSpace(lines: Int = 1, lineHeight: Float = bodyPaint.textSize + LINE_SPACING) {
            val requiredSpace = lines * lineHeight
            if (currentY + requiredSpace > PAGE_HEIGHT - BOTTOM_MARGIN) {
                finishAndStartNewPage()
            }
        }

        fun drawText(text: String, paint: Paint) {
            ensureSpace()
            canvas.drawText(text, LEFT_MARGIN, currentY, paint)
            currentY += paint.textSize + LINE_SPACING
        }

        drawText("Отчёт по тесту \"${template.title}\"", titlePaint)
        drawText("Всего вопросов: ${template.totalQuestions}", bodyPaint)
        drawText("Количество работ: ${results.size}", bodyPaint)
        currentY += bodyPaint.textSize

        results.forEachIndexed { index, result ->
            drawText("${index + 1}. ${result.studentName}", subtitlePaint)
            drawText(
                "Результат: ${result.matchedAnswers} из ${result.totalQuestions} (${result.percent}%)",
                bodyPaint
            )
            val formattedDate = dateFormat.format(result.createdAt)
            drawText("Дата проверки: $formattedDate", bodyPaint)

            val answersLine = result.recognizedAnswers
                .sortedBy { it.number }
                .joinToString("; ") { "${it.number}) ${it.text}" }
            answersLine.chunked(MAX_LINE_CHAR_COUNT).forEach { chunk ->
                drawText(chunk, bodyPaint)
            }
            currentY += bodyPaint.textSize
        }

        pdfDocument.finishPage(page)
        pdfDocument.writeTo(outputStream)
        outputStream.flush()
        outputStream.close()
        pdfDocument.close()
    }

    private fun observeResults(templateId: Long): Job {
        return viewModelScope.launch {
            repository.observeResults(templateId).collect { results ->
                _state.update {
                    it.copy(results = results)
                }
            }
        }
    }

    companion object {
        private const val PAGE_WIDTH = 595 // A4 in points (~8.27in * 72)
        private const val PAGE_HEIGHT = 842 // A4 in points (~11.69in * 72)
        private const val LEFT_MARGIN = 40f
        private const val TOP_MARGIN = 60f
        private const val BOTTOM_MARGIN = 60f
        private const val LINE_SPACING = 6f
        private const val MAX_LINE_CHAR_COUNT = 90
    }
}

data class ReportUiState(
    val currentTemplate: TestTemplate? = null,
    val results: List<StudentResult> = emptyList(),
    val isClearing: Boolean = false,
    val isExporting: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

