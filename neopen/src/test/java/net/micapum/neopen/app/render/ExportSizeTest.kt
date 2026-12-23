package net.micapum.neopen.app.render

import net.micapum.neopen.app.data.PAPER_PRESETS
import net.micapum.neopen.app.data.paperFromPreset
import org.junit.Assert.*
import org.junit.Test

class ExportSizeTest {
    @Test fun a4InkAndPaperFitAtTheSameScale() {
        val paper = paperFromPreset(PAPER_PRESETS.first { it.id == "a4" })
        val model = buildModel(emptyList(), paper, scale = 56f, padding = 48f)
        assertTrue(model.height > 6000)
        val size = model.fitPage(6000, 16_000_000L)
        assertTrue(size.width <= 6000 && size.height <= 6000)
        assertTrue((paper.height * 56 + 48) * size.scale < size.height)
        assertEquals(model.width / model.height, size.width.toFloat() / size.height, .001f)
        assertTrue(size.width * size.height <= 16_010_000)
    }

    @Test fun pdfUsesPhysicalPaperInPointsAndFitsInkInsideIt() {
        for ((key, w, h) in listOf(Triple("a4", 595, 842), Triple("a5", 420, 595))) {
            val paper = paperFromPreset(PAPER_PRESETS.first { it.id == key })
            for (p in listOf(paper, paper.copy(width = paper.height, height = paper.width))) {
                val model = buildModel(emptyList(), p)
                val size = model.pdfSize(p)
                assertEquals(if (p === paper) w else h, size.width)
                assertEquals(if (p === paper) h else w, size.height)
                assertTrue(model.width * size.scale <= size.width + .001f)
                assertTrue(model.height * size.scale <= size.height + .001f)
            }
        }
    }

    @Test fun landscapeBitmapFitsTheLongEdgeWithoutEnlargingSmallPages() {
        val large = RenderModel(10000f, 3000f, 1f, emptyList())
        assertEquals(PageSize(5000, 1500, .5f), large.fitPage(5000))
        assertEquals(PageSize(125, 62, 1f), large.copy(width = 124.3f, height = 62f).fitPage(5000))
    }
}
