package com.example.ppcheckingschoolpapers.domain.ocr

import android.net.Uri

interface OcrEngine {
    suspend fun recognize(uri: Uri): Result<String>
}

