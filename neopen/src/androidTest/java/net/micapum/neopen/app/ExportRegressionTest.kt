package net.micapum.neopen.app

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.micapum.neopen.app.render.rasterizePng
import net.micapum.neopen.app.render.renderPagePdf
import java.io.File
import net.micapum.neopen.app.ui.createDocumentIntent
import net.micapum.neopen.app.ui.fileSendIntent
import net.micapum.neopen.app.ui.newExportTarget
import net.micapum.neopen.app.ui.textSendIntent
import net.micapum.neopen.core.data.DotDto
import net.micapum.neopen.core.data.PaperDto
import net.micapum.neopen.core.data.StrokeDto
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExportRegressionTest {
    @Test fun identicalNamesHaveIndependentReadableUrisAndOnlyReadPermissions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val first = newExportTarget(context, "Nota.pdf")
        val second = newExportTarget(context, "Nota.pdf")
        try {
            first.writeText("one")
            val intent = fileSendIntent(context, first, "application/pdf")
            second.writeText("two")
            assertEquals(Intent.ACTION_SEND, intent.action)
            assertEquals("application/pdf", intent.type)
            assertEquals(Intent.FLAG_GRANT_READ_URI_PERMISSION, intent.flags)
            @Suppress("DEPRECATION")
            val uri = requireNotNull(intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM))
            assertEquals("content", uri.scheme)
            assertEquals(uri, intent.clipData!!.getItemAt(0).uri)
            assertNotEquals(uri, fileSendIntent(context, second, "application/pdf").clipData!!.getItemAt(0).uri)
            assertEquals("one", context.contentResolver.openInputStream(uri)!!.bufferedReader().use { it.readText() })
        } finally {
            first.parentFile!!.deleteRecursively()
            second.parentFile!!.deleteRecursively()
        }
    }

    @Test fun olderAndroidSavesThroughTheSystemDocumentPicker() {
        val intent = createDocumentIntent("Página.svg", "image/svg+xml")
        assertEquals(Intent.ACTION_CREATE_DOCUMENT, intent.action)
        assertTrue(intent.hasCategory(Intent.CATEGORY_OPENABLE))
        assertEquals("image/svg+xml", intent.type)
        assertEquals("Página.svg", intent.getStringExtra(Intent.EXTRA_TITLE))
        assertFalse(intent.hasExtra(Intent.EXTRA_STREAM))
    }

    @Test fun sharingTheTranscriptionSendsOnlyText() {
        val intent = textSendIntent("Nota", "Texto de prueba")
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("text/plain", intent.type)
        assertEquals("Texto de prueba", intent.getStringExtra(Intent.EXTRA_TEXT))
        assertFalse(intent.hasExtra(Intent.EXTRA_STREAM))
        assertNull(intent.clipData)
    }

    @Test fun printedA4KeepsItsSizeAndInkAtTheBottom() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val stroke = StrokeDto(1, 2, listOf(DotDto(3f, 124f, .5f), DotDto(85f, 124f, .5f)), width = 8f)
        val file = File.createTempFile("print", ".pdf", context.cacheDir)
        try {
            file.writeBytes(renderPagePdf(listOf(stroke), PaperDto(0f, 0f, 88.57f, 125.26f, "a4")))
            PdfRenderer(ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)).use { doc ->
                doc.openPage(0).use { page ->
                    assertEquals(595, page.width)
                    assertEquals(842, page.height)
                    val bitmap = Bitmap.createBitmap(page.width, page.height, Bitmap.Config.ARGB_8888)
                    try {
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        assertTrue((page.height - 30 until page.height).any {
                            bitmap.getPixel(page.width / 2, it) != Color.WHITE
                        })
                    } finally { bitmap.recycle() }
                }
            }
        } finally { file.delete() }
    }

    @Test fun longPngKeepsInkAtTheBottom() {
        // Misma altura que un A4, estrecha para probar la rasterización con poca memoria.
        val stroke = StrokeDto(1, 2, listOf(DotDto(1f, 124f, .5f), DotDto(5f, 124f, .5f)), width = 4f)
        val png = rasterizePng(listOf(stroke), PaperDto(0f, 0f, 6f, 125.26f, "test"))
        val bitmap = BitmapFactory.decodeByteArray(png, 0, png.size)
        try {
            assertEquals(6000, bitmap.height)
            assertTrue((bitmap.height - 180 until bitmap.height).any {
                bitmap.getPixel(bitmap.width / 2, it) != Color.WHITE
            })
        } finally { bitmap.recycle() }
    }
}
