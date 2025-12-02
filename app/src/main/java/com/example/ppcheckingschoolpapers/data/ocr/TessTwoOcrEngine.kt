package com.example.ppcheckingschoolpapers.data.ocr

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.ImageDecoder.decodeBitmap
import android.net.Uri
import android.util.Log
import com.example.ppcheckingschoolpapers.domain.ocr.OcrEngine
import com.googlecode.tesseract.android.TessBaseAPI
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlin.io.path.Path

class TessTwoOcrEngine @Inject constructor(
    @ApplicationContext private val context: Context
) : OcrEngine {

    override suspend fun recognize(uri: Uri): Result<String> = runCatching {
        copyTrainedDataIfNeeded()
        val tessBaseApi = TessBaseAPI()
        tessBaseApi.init(context.filesDir.absolutePath,"rus")
        tessBaseApi.setVariable("tessedit_char_whitelist", "АБВГД")
        tessBaseApi.setVariable("preserve_interword_spaces", "1")
        tessBaseApi.setPageSegMode(TessBaseAPI.PageSegMode.PSM_SINGLE_BLOCK)
        val bitmap = loadAndPreprocessBitmap(uri)
        tessBaseApi.setImage(bitmap)
        tessBaseApi.utF8Text
    }

    private suspend fun copyTrainedDataIfNeeded() = withContext(Dispatchers.IO) {
        val tessDataDir = File(context.filesDir, "tessdata")
        tessDataDir.mkdirs()

        val target = File(tessDataDir, "rus.traineddata")
        if (!target.exists()) {
            context.assets.open("rus.traineddata").use { input ->
                target.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            target.setReadable(true)
        }
    }

    private suspend fun loadAndPreprocessBitmap(uri: Uri): Bitmap = withContext(Dispatchers.IO) {
        val original = decodeBitmap(context.contentResolver, uri)
        var bitmap = scaleBitmap(original, MAX_DIMENSION)

        // 1. Конвертация в ARGB_8888, если нужно (гарантируем изменяемость)
        if (bitmap.config != Bitmap.Config.ARGB_8888) {
            bitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
        }

        // 2. Преобразуем в оттенки серого
        val gray = toGrayscale(bitmap)

        // 3. Повышение контраста (простое линейное выравнивание)
        val contrasted = enhanceContrast(gray)

        // 4. Бинаризация по Оцу (автоматический порог)
        val binary = otsuThreshold(contrasted)

        // 5. Медианная фильтрация (для удаления точечных шумов)
        val denoised = medianFilter(binary, radius = 2)

        // 6. Морфологическое "закрытие" (close) — соединить разорванные линии букв
        // Реализуем простое: эрозия → дилатация (или наоборот для close)
        // Здесь: close = dilate(erode())
        val cleaned = morphologicalClose(denoised, kernelSize = 3)

        // Освобождаем промежуточные битмапы
        original.recycle()
        bitmap.recycle()
        gray.recycle()
        contrasted.recycle()
        binary.recycle()
        denoised.recycle()

        cleaned
    }
    private fun decodeBitmap(contentResolver: ContentResolver, uri: Uri): Bitmap {
        val source = ImageDecoder.createSource(contentResolver, uri)
        return decodeBitmap(source) { decoder, _, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = true
        }
    }
    private fun scaleBitmap(original: Bitmap, maxDimension: Int): Bitmap {
        val width = original.width
        val height = original.height
        if (max(width, height) <= maxDimension) return original

        val scale = maxDimension.toFloat() / max(width, height).toFloat()
        val newWidth = (width * scale).roundToInt()
        val newHeight = (height * scale).roundToInt()

        return Bitmap.createScaledBitmap(original, newWidth, newHeight, true)
    }

    // 1. Градации серого
    private fun toGrayscale(bitmap: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

        for (i in pixels.indices) {
            val color = pixels[i]
            val r = Color.red(color)
            val g = Color.green(color)
            val b = Color.blue(color)
            val gray = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
            pixels[i] = Color.rgb(gray, gray, gray)
        }
        output.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return output
    }

    // 2. Простое повышение контраста (линейное растяжение)
    private fun enhanceContrast(bitmap: Bitmap): Bitmap {
        val output = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

        var minVal = 255
        var maxVal = 0
        for (pixel in pixels) {
            val gray = Color.red(pixel) // все каналы одинаковые
            minVal = minOf(minVal, gray)
            maxVal = maxOf(maxVal, gray)
        }

        val range = maxVal - minVal
        if (range == 0) return bitmap // избегаем деления на 0

        for (i in pixels.indices) {
            val gray = Color.red(pixels[i])
            val newGray = ((gray - minVal).toFloat() / range * 255).toInt().coerceIn(0, 255)
            pixels[i] = Color.rgb(newGray, newGray, newGray)
        }
        output.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return output
    }

    // 3. Бинаризация по методу Оцу (автоматический порог)
    private fun otsuThreshold(bitmap: Bitmap): Bitmap {
        val hist = IntArray(256)
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

        // Строим гистограмму
        for (pixel in pixels) {
            val gray = Color.red(pixel)
            hist[gray]++
        }

        val total = bitmap.width * bitmap.height
        var sum = 0
        for (i in 0..255) sum += i * hist[i]

        var sumB = 0
        var wB = 0
        var wF = 0
        var varMax = 0.0
        var threshold = 0

        for (i in 0..255) {
            wB += hist[i]
            if (wB == 0) continue
            wF = total - wB
            if (wF == 0) break

            sumB += i * hist[i]
            val mB = sumB.toDouble() / wB
            val mF = (sum - sumB).toDouble() / wF

            val varBetween = wB.toDouble() * wF * (mB - mF) * (mB - mF)
            if (varBetween > varMax) {
                varMax = varBetween
                threshold = i
            }
        }

        // Применяем порог
        for (i in pixels.indices) {
            val gray = Color.red(pixels[i])
            val bin = if (gray >= threshold) 255 else 0
            pixels[i] = Color.rgb(bin, bin, bin)
        }

        val output = Bitmap.createBitmap(bitmap.width, bitmap.height, Bitmap.Config.ARGB_8888)
        output.setPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        return output
    }

    // 4. Медианный фильтр (простой, O(n²), но для radius <= 2 приемлем)
    private fun medianFilter(bitmap: Bitmap, radius: Int = 2): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val input = IntArray(w * h)
        val output = IntArray(w * h)
        bitmap.getPixels(input, 0, w, 0, 0, w, h)

        val windowSize = 2 * radius + 1
        val half = radius

        for (y in 0 until h) {
            for (x in 0 until w) {
                val window = mutableListOf<Int>()
                for (dy in -half..half) {
                    for (dx in -half..half) {
                        val nx = (x + dx).coerceIn(0, w - 1)
                        val ny = (y + dy).coerceIn(0, h - 1)
                        val gray = Color.red(input[ny * w + nx])
                        window.add(gray)
                    }
                }
                window.sort()
                val median = window[window.size / 2]
                output[y * w + x] = Color.rgb(median, median, median)
            }
        }

        return Bitmap.createBitmap(output, w, h, Bitmap.Config.ARGB_8888)
    }

    // 5. Морфологическое "закрытие": erosion → dilation (для соединения разрывов)
    private fun morphologicalClose(bitmap: Bitmap, kernelSize: Int = 3): Bitmap {
        val eroded = erode(bitmap, kernelSize)
        val dilated = dilate(eroded, kernelSize)
        eroded.recycle()
        return dilated
    }

    private fun erode(bitmap: Bitmap, kernelSize: Int): Bitmap {
        return morph(bitmap, kernelSize) { window -> window.minOrNull() ?: 0 }
    }

    private fun dilate(bitmap: Bitmap, kernelSize: Int): Bitmap {
        return morph(bitmap, kernelSize) { window -> window.maxOrNull() ?: 0 }
    }

    private fun morph(bitmap: Bitmap, kernelSize: Int, op: (List<Int>) -> Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val input = IntArray(w * h)
        val output = IntArray(w * h)
        bitmap.getPixels(input, 0, w, 0, 0, w, h)

        val half = kernelSize / 2

        for (y in 0 until h) {
            for (x in 0 until w) {
                val window = mutableListOf<Int>()
                for (dy in -half..half) {
                    for (dx in -half..half) {
                        val nx = (x + dx).coerceIn(0, w - 1)
                        val ny = (y + dy).coerceIn(0, h - 1)
                        window.add(Color.red(input[ny * w + nx]))
                    }
                }
                val res = op(window)
                output[y * w + x] = Color.rgb(res, res, res)
            }
        }
        return Bitmap.createBitmap(output, w, h, Bitmap.Config.ARGB_8888)
    }

    companion object {
        private const val MAX_DIMENSION = 2048
    }
}

