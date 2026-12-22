package com.example.pw23.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.LruCache
import com.example.pw23.model.MediaKind
import com.example.pw23.model.SubstationMediaEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Сховище медіафайлів та документів енергетичних об'єктів підстанції.
 * Забезпечує копіювання у внутрішню пам'ять, оптимізацію зображень (inSampleSize),
 * кешування мініатюр у LruCache та попередній перегляд PDF/DOCX.
 */
class SubstationMediaVault(private val context: Context) {

    private val mediaDir = File(context.filesDir, "substation_media").apply { mkdirs() }

    // Кеш мініатюр у пам'яті (до 8 МБ) для швидкого прокручування галереї
    private val bitmapCache = object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun detectKind(uri: Uri, name: String): MediaKind? {
        val mime = context.contentResolver.getType(uri)?.lowercase().orEmpty()
        val lower = name.lowercase()
        return when {
            mime.startsWith("image/") || lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") -> MediaKind.PHOTO
            mime == "application/pdf" || lower.endsWith(".pdf") -> MediaKind.PDF
            mime.contains("wordprocessingml") || lower.endsWith(".docx") -> MediaKind.DOCX
            else -> null
        }
    }

    fun queryDisplayName(uri: Uri): String {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0) ?: "document"
        }
        return "file_${System.currentTimeMillis()}"
    }

    /**
     * Імпортує файл із системного провідника у внутрішнє сховище застосунку.
     * Для фотографій виконує оптимізацію розміру (downsampling + стиснення JPEG).
     */
    suspend fun importFromUri(uri: Uri, stationObject: String): Result<SubstationMediaEntry> =
        withContext(Dispatchers.IO) {
            runCatching {
                val originalName = queryDisplayName(uri)
                val kind = detectKind(uri, originalName)
                    ?: throw IllegalArgumentException("Непідтримуваний формат файлу (дозволено: фото, PDF, DOCX)")

                val targetName = "${System.currentTimeMillis()}_${originalName.replace(" ", "_")}"
                val targetFile = File(mediaDir, targetName)

                if (kind == MediaKind.PHOTO) {
                    val optimized = decodeSampledBitmapFromUri(uri, reqWidth = 720, reqHeight = 720)
                        ?: throw IllegalStateException("Не вдалося декодувати зображення")
                    FileOutputStream(targetFile).use { out ->
                        optimized.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    }
                    optimized.recycle()
                } else {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(targetFile).use { output -> input.copyTo(output) }
                    } ?: throw IllegalStateException("Не вдалося відкрити потік файлу")
                }

                SubstationMediaEntry(
                    id = targetName,
                    displayName = originalName,
                    fileName = targetName,
                    kind = kind,
                    stationObject = stationObject,
                    addedAtMs = System.currentTimeMillis(),
                    sizeKb = (targetFile.length() / 1024L).coerceAtLeast(1L)
                )
            }
        }

    /**
     * Базова оптимізація зображень: зменшення роздільності через inSampleSize до завантаження в пам'ять.
     */
    private fun decodeSampledBitmapFromUri(uri: Uri, reqWidth: Int, reqHeight: Int): Bitmap? {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }

        var inSampleSize = 1
        while (opts.outHeight / inSampleSize > reqHeight || opts.outWidth / inSampleSize > reqWidth) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        }
    }

    suspend fun loadPreviewBitmap(entry: SubstationMediaEntry): Bitmap? = withContext(Dispatchers.IO) {
        bitmapCache.get(entry.fileName)?.let { return@withContext it }
        val file = File(mediaDir, entry.fileName)
        if (!file.exists()) return@withContext null

        val bmp = when (entry.kind) {
            MediaKind.PHOTO -> BitmapFactory.decodeFile(file.absolutePath)
            MediaKind.PDF -> renderFirstPdfPage(file)
            MediaKind.DOCX -> null
        }
        bmp?.also { bitmapCache.put(entry.fileName, it) }
    }

    private fun renderFirstPdfPage(file: File): Bitmap? {
        return runCatching {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    renderer.openPage(0).use { page ->
                        val bmp = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                        Canvas(bmp).drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    }
                }
            }
        }.getOrNull()
    }

    /**
     * Витягує текстовий фрагмент із DOCX (word/document.xml) для попереднього перегляду.
     */
    suspend fun readDocxPreviewText(entry: SubstationMediaEntry): String = withContext(Dispatchers.IO) {
        val file = File(mediaDir, entry.fileName)
        if (!file.exists()) return@withContext "Файл не знайдено"
        runCatching {
            ZipInputStream(file.inputStream()).use { zis ->
                var zipEntry = zis.nextEntry
                while (zipEntry != null) {
                    if (zipEntry.name == "word/document.xml") {
                        val xml = zis.bufferedReader().readText()
                        val plain = xml.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ").trim()
                        return@withContext if (plain.isNotBlank()) plain.take(350) else "DOCX-документ без текстового вмісту"
                    }
                    zipEntry = zis.nextEntry
                }
            }
            "DOCX-архів: структура валідна"
        }.getOrElse { "Не вдалося прочитати DOCX: ${it.message}" }
    }

    /**
     * Створює тестові файли (фото, PDF, DOCX) у внутрішньому сховищі для швидкої перевірки на емуляторі.
     */
    suspend fun createEmulatorSamples(stationObject: String): List<SubstationMediaEntry> = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()

        // 1. Зразок оптимізованого фото
        val photoName = "${now}_photo.jpg"
        val photoFile = File(mediaDir, photoName)
        val bmp = Bitmap.createBitmap(480, 320, Bitmap.Config.ARGB_8888)
        Canvas(bmp).apply {
            drawColor(Color.rgb(225, 240, 245))
            val p = Paint().apply { color = Color.rgb(0, 105, 92); textSize = 26f; isFakeBoldText = true }
            drawRect(40f, 70f, 440f, 240f, Paint().apply { color = Color.rgb(178, 223, 219) })
            drawText("Фото: $stationObject", 60f, 150f, p)
            drawText("110/10 кВ • Оптимізовано", 60f, 195f, p)
        }
        FileOutputStream(photoFile).use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        bmp.recycle()

        // 2. Зразок PDF-документа
        val pdfName = "${now + 1}_passport.pdf"
        val pdfFile = File(mediaDir, pdfName)
        PdfDocument().apply {
            val page = startPage(PdfDocument.PageInfo.Builder(420, 595, 1).create())
            val p = Paint().apply { color = Color.BLACK; textSize = 18f }
            page.canvas.drawText("Паспорт об'єкта: $stationObject", 30f, 70f, p)
            page.canvas.drawText("Підстанція АУ-17 • Акт огляду", 30f, 110f, p)
            finishPage(page)
            FileOutputStream(pdfFile).use { writeTo(it) }
            close()
        }

        // 3. Зразок DOCX-документа
        val docxName = "${now + 2}_protocol.docx"
        val docxFile = File(mediaDir, docxName)
        ZipOutputStream(FileOutputStream(docxFile)).use { zos ->
            zos.putNextEntry(ZipEntry("word/document.xml"))
            val xml = "<w:document><w:body><w:p><w:r><w:t>Протокол випробувань $stationObject: ізоляція в нормі, опір 1200 МОм.</w:t></w:r></w:p></w:body></w:document>"
            zos.write(xml.toByteArray())
            zos.closeEntry()
        }

        listOf(
            SubstationMediaEntry(photoName, "Знімок $stationObject.jpg", photoName, MediaKind.PHOTO, stationObject, now, (photoFile.length() / 1024L).coerceAtLeast(1)),
            SubstationMediaEntry(pdfName, "Паспорт_$stationObject.pdf", pdfName, MediaKind.PDF, stationObject, now + 1, (pdfFile.length() / 1024L).coerceAtLeast(1)),
            SubstationMediaEntry(docxName, "Протокол_$stationObject.docx", docxName, MediaKind.DOCX, stationObject, now + 2, (docxFile.length() / 1024L).coerceAtLeast(1))
        )
    }
}