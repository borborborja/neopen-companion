package net.micapum.neopen.app.render

import android.graphics.Bitmap
import android.graphics.Paint
import kotlin.math.ceil
import kotlin.math.sqrt
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import net.micapum.neopen.core.data.PaperDto
import net.micapum.neopen.core.data.StrokeDto

/** Una polilínea ya en px con su estilo resuelto (color ARGB + grueso en px). */
data class StyledPolyline(
    val points: List<Offset>,
    val color: Int,
    val width: Float,
    val pointWidths: List<Float>? = null,
)

/** Modelo de render: polilíneas ya en px dentro de un bounding box. */
data class RenderModel(
    val width: Float,
    val height: Float,
    val strokeWidth: Float,            // grueso por defecto (fallback)
    val polylines: List<StyledPolyline>,
)

private data class Bounds(val minX: Float, val minY: Float, val maxX: Float, val maxY: Float)

/**
 * Puerto Kotlin de `buildModel()` de packages/shared (misma fórmula celdas→px,
 * mismos defaults scale=28, padding=24, strokeWidth=1.6 → paridad con la web).
 */
fun buildModel(
    strokes: List<StrokeDto>,
    paper: PaperDto?,
    scale: Float = 28f,
    padding: Float = 24f,
    strokeWidth: Float = 1.6f,
    pressureWidthEnabled: Boolean = false,
    pressureWidthContrast: Float = 2f,
): RenderModel {
    val b = if (paper != null) {
        Bounds(paper.x0, paper.y0, paper.x0 + paper.width, paper.y0 + paper.height)
    } else {
        computeBounds(strokes)
    }
    // Factor de escala del grueso: el `strokeWidth` recibido ya viene escalado (p. ej. ×dpi)
    // respecto al base 1.6, así que el grueso por trazo escala igual.
    val wScale = strokeWidth / 1.6f
    val polylines = strokes.map { st ->
        val pts = st.dots.map { d -> Offset((d.x - b.minX) * scale + padding, (d.y - b.minY) * scale + padding) }
        val baseWidth = (st.width ?: 1.6f) * wScale
        StyledPolyline(
            points = pts,
            color = st.color ?: INK,
            width = baseWidth,
            pointWidths = if (pressureWidthEnabled) st.dots.map { d -> pressureWidth(baseWidth, d.f, pressureWidthContrast) } else null,
        )
    }
    return RenderModel(
        width = maxOf(1f, (b.maxX - b.minX) * scale + padding * 2),
        height = maxOf(1f, (b.maxY - b.minY) * scale + padding * 2),
        strokeWidth = strokeWidth,
        polylines = polylines,
    )
}

private fun pressureWidth(base: Float, force: Float, contrast: Float): Float {
    val normalized = when {
        force.isNaN() || force <= 0f -> 0.5f
        force <= 1f -> force
        else -> force / 1023f
    }.coerceIn(0f, 1f)
    val factor = (1f + (normalized - 0.5f) * 0.9f * contrast.coerceIn(0.5f, 3f)).coerceIn(0.2f, 2.4f)
    return base * factor
}

private fun computeBounds(strokes: List<StrokeDto>): Bounds {
    var minX = Float.POSITIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    for (st in strokes) for (d in st.dots) {
        if (d.x < minX) minX = d.x
        if (d.y < minY) minY = d.y
        if (d.x > maxX) maxX = d.x
        if (d.y > maxY) maxY = d.y
    }
    if (!minX.isFinite()) {
        minX = 0f; minY = 0f; maxX = 1f; maxY = 1f
    }
    return Bounds(minX, minY, maxX, maxY)
}

internal const val INK = 0xFF111111.toInt()

/** Pinta las polilíneas del modelo en un Canvas de android.graphics (PNG/PDF). */
internal fun drawModelTo(canvas: android.graphics.Canvas, m: RenderModel) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    for (poly in m.polylines) {
        val pts = poly.points
        if (pts.isEmpty()) continue
        paint.color = poly.color
        if (pts.size == 1) {
            paint.strokeWidth = poly.pointWidths?.firstOrNull() ?: poly.width
            canvas.drawPoint(pts[0].x, pts[0].y, paint)
            continue
        }
        val widths = poly.pointWidths
        if (widths != null && widths.size == pts.size) {
            for (i in 0 until pts.lastIndex) {
                paint.strokeWidth = ((widths[i] + widths[i + 1]) / 2f).coerceAtLeast(0.5f)
                canvas.drawLine(pts[i].x, pts[i].y, pts[i + 1].x, pts[i + 1].y, paint)
            }
            continue
        }
        paint.strokeWidth = poly.width
        val path = android.graphics.Path()
        pts.forEachIndexed { i, p -> if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
        canvas.drawPath(path, paint)
    }
}

/**
 * Rasteriza una página a PNG (fondo blanco, tinta #111). `dpiScale=2` para
 * export/OCR nítidos (igual que la web, que exporta a 2×).
 */
fun rasterizePng(
    strokes: List<StrokeDto>,
    paper: PaperDto?,
    dpiScale: Float = 2f,
    pressureWidthEnabled: Boolean = false,
    pressureWidthContrast: Float = 2f,
): ByteArray {
    val m = buildModel(
        strokes,
        paper,
        scale = 28f * dpiScale,
        padding = 24f * dpiScale,
        strokeWidth = 1.6f * dpiScale,
        pressureWidthEnabled = pressureWidthEnabled,
        pressureWidthContrast = pressureWidthContrast,
    )
    // Limitar las dimensiones sin escalar también la tinta recortaba incluso un A4.
    // Reserva como máximo un tercio del heap para el bitmap ARGB, dejando espacio
    // para los trazos, la UI y el compresor.
    val maxPixels = minOf(16_000_000L, Runtime.getRuntime().maxMemory() / 12)
    val size = m.fitPage(6000, maxPixels)
    val bmp = Bitmap.createBitmap(size.width, size.height, Bitmap.Config.ARGB_8888)
    return try {
        val canvas = android.graphics.Canvas(bmp)
        canvas.drawColor(android.graphics.Color.WHITE)
        canvas.scale(size.scale, size.scale)
        drawModelTo(canvas, m)
        val out = java.io.ByteArrayOutputStream()
        check(bmp.compress(Bitmap.CompressFormat.PNG, 100, out))
        out.toByteArray()
    } finally {
        bmp.recycle()
    }
}

internal data class PageSize(val width: Int, val height: Int, val scale: Float)

/** Misma escala en los dos ejes para conservar proporción, márgenes y grosor. */
internal fun RenderModel.fitPage(maxSide: Int, maxPixels: Long = Long.MAX_VALUE): PageSize {
    require(width.isFinite() && height.isFinite() && width > 0 && height > 0)
    val scale = minOf(
        1f,
        maxSide / maxOf(width, height),
        sqrt(maxPixels / (width.toDouble() * height)).toFloat(),
    )
    return PageSize(
        ceil(width * scale).toInt().coerceIn(1, maxSide),
        ceil(height * scale).toInt().coerceIn(1, maxSide),
        scale,
    )
}

/** Ids del catálogo de fondos preestablecidos (espejo de BG_PRESETS de la web). */
object BgPresets {
    const val LINED = "lined"
    const val GRID = "grid"
    const val DOTS = "dots"
    const val MUSIC = "music"
    val ALL = listOf(LINED, GRID, DOTS, MUSIC)
}

/** Pinta un preset del catálogo (patrón tenue) dentro del recuadro de la hoja. */
private fun DrawScope.drawBgPreset(id: String, left: Float, top: Float, w: Float, h: Float) {
    val color = Color(0xFF64748B)
    val a = 0.45f
    val line = (h / 220f).coerceIn(0.8f, 2f)
    when (id) {
        BgPresets.LINED -> {
            val step = h / 26f
            var y = top + step
            while (y < top + h) { drawLine(color, Offset(left, y), Offset(left + w, y), line, alpha = a); y += step }
        }
        BgPresets.GRID -> {
            val step = h / 26f
            var y = top + step
            while (y < top + h) { drawLine(color, Offset(left, y), Offset(left + w, y), line, alpha = a); y += step }
            var x = left + step
            while (x < left + w) { drawLine(color, Offset(x, top), Offset(x, top + h), line, alpha = a); x += step }
        }
        BgPresets.DOTS -> {
            val step = h / 26f
            var y = top + step
            while (y < top + h) {
                var x = left + step
                while (x < left + w) { drawCircle(color, radius = line * 0.9f, center = Offset(x, y), alpha = a); x += step }
                y += step
            }
        }
        BgPresets.MUSIC -> {
            val gap = h / 70f
            val groupGap = gap * 4
            var y = top + gap * 2
            while (y + gap * 4 < top + h) {
                for (i in 0 until 5) drawLine(color, Offset(left, y + i * gap), Offset(left + w, y + i * gap), line, alpha = a)
                y += gap * 4 + groupGap
            }
        }
    }
}

/**
 * Preview del resolver de superposición: dibuja los trazos `< cut` en tinta y los
 * `>= cut` (los que se moverán a la hoja nueva) en naranja. `strokes` debe venir
 * ordenado por startTime, igual que el índice de corte.
 */
@Composable
fun OverlapPreview(
    strokes: List<StrokeDto>,
    paper: PaperDto?,
    cut: Int,
    modifier: Modifier = Modifier,
    keptColor: Color = Color(0xFF111111),
    movedColor: Color = Color(0xFFEA580C),
) {
    val model = remember(strokes, paper) { buildModel(strokes, paper) }
    Canvas(modifier) {
        if (model.width <= 0f || model.height <= 0f || size.minDimension <= 0f) return@Canvas
        val s = minOf(size.width / model.width, size.height / model.height)
        val dx = (size.width - model.width * s) / 2f
        val dy = (size.height - model.height * s) / 2f
        model.polylines.forEachIndexed { i, poly ->
            val pts = poly.points
            if (pts.isEmpty()) return@forEachIndexed
            // El color lo decide el corte (mantener/mover); el grueso, el del trazo.
            val color = if (i >= cut) movedColor else keptColor
            if (pts.size == 1) {
                val p = pts[0]
                drawCircle(color, radius = scaledPointWidth(poly, 0, s) / 2f, center = Offset(p.x * s + dx, p.y * s + dy))
                return@forEachIndexed
            }
            val widths = poly.pointWidths
            if (widths != null && widths.size == pts.size) {
                drawVariablePolyline(pts, widths, color, s, dx, dy)
                return@forEachIndexed
            }
            val style = Stroke(
                width = (poly.width * s).coerceAtLeast(1f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )
            val path = Path()
            pts.forEachIndexed { j, p ->
                val x = p.x * s + dx
                val y = p.y * s + dy
                if (j == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color, style = style)
        }
    }
}

/**
 * Dibuja los trazos sobre una hoja, conservando proporción. Si se pasa un fondo
 * (`bgImage` rasterizado o `bgPreset` del catálogo) se pinta TENUE debajo.
 */
@Composable
fun InkCanvas(
    strokes: List<StrokeDto>,
    paper: PaperDto?,
    modifier: Modifier = Modifier,
    bgImage: ImageBitmap? = null,
    bgPreset: String? = null,
    pressureWidthEnabled: Boolean = false,
    pressureWidthContrast: Float = 2f,
) {
    val model = remember(strokes, paper, pressureWidthEnabled, pressureWidthContrast) {
        buildModel(strokes, paper, pressureWidthEnabled = pressureWidthEnabled, pressureWidthContrast = pressureWidthContrast)
    }
    Canvas(modifier) {
        if (model.width <= 0f || model.height <= 0f || size.minDimension <= 0f) return@Canvas
        val s = minOf(size.width / model.width, size.height / model.height)
        val dx = (size.width - model.width * s) / 2f
        val dy = (size.height - model.height * s) / 2f
        val boxW = model.width * s
        val boxH = model.height * s
        // Fondo (imagen o preset) DEBAJO de los trazos, encajado en el recuadro.
        if (bgImage != null) {
            drawImage(
                image = bgImage,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(bgImage.width, bgImage.height),
                dstOffset = IntOffset(dx.toInt(), dy.toInt()),
                dstSize = IntSize(boxW.toInt().coerceAtLeast(1), boxH.toInt().coerceAtLeast(1)),
                alpha = 0.6f,
            )
        } else if (bgPreset != null) {
            drawBgPreset(bgPreset, dx, dy, boxW, boxH)
        }
        for (poly in model.polylines) {
            val pts = poly.points
            if (pts.isEmpty()) continue
            val color = Color(poly.color)
            if (pts.size == 1) {
                val p = pts[0]
                drawCircle(color, radius = scaledPointWidth(poly, 0, s) / 2f, center = Offset(p.x * s + dx, p.y * s + dy))
                continue
            }
            val widths = poly.pointWidths
            if (widths != null && widths.size == pts.size) {
                drawVariablePolyline(pts, widths, color, s, dx, dy)
                continue
            }
            val style = Stroke(
                width = (poly.width * s).coerceAtLeast(1f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            )
            val path = Path()
            pts.forEachIndexed { i, p ->
                val x = p.x * s + dx
                val y = p.y * s + dy
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, color, style = style)
        }
    }
}

private fun scaledPointWidth(poly: StyledPolyline, index: Int, scale: Float): Float =
    ((poly.pointWidths?.getOrNull(index) ?: poly.width) * scale).coerceAtLeast(1f)

private fun DrawScope.drawVariablePolyline(
    pts: List<Offset>,
    widths: List<Float>,
    color: Color,
    scale: Float,
    dx: Float,
    dy: Float,
) {
    for (i in 0 until pts.lastIndex) {
        val w = (((widths[i] + widths[i + 1]) / 2f) * scale).coerceAtLeast(1f)
        drawLine(
            color = color,
            start = Offset(pts[i].x * scale + dx, pts[i].y * scale + dy),
            end = Offset(pts[i + 1].x * scale + dx, pts[i + 1].y * scale + dy),
            strokeWidth = w,
            cap = StrokeCap.Round,
        )
    }
}
