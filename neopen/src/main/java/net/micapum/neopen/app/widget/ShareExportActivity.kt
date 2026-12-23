package net.micapum.neopen.app.widget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.micapum.neopen.app.graph
import net.micapum.neopen.app.render.renderNotebookPdf
import net.micapum.neopen.app.render.renderPagePdf
import net.micapum.neopen.app.ui.ExportFile
import net.micapum.neopen.app.ui.ExportMode
import net.micapum.neopen.app.ui.deliverExport
import net.micapum.neopen.app.ui.exportSafely
import net.micapum.neopen.app.ui.fileBaseName

const val EXTRA_SHARE_KIND = "share_kind"
const val EXTRA_SHARE_ID = "share_id"
const val SHARE_KIND_NOTEBOOK = "notebook"
const val SHARE_KIND_CAPTURE = "capture"

class ShareExportActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val kind = intent.getStringExtra(EXTRA_SHARE_KIND)
        val id = intent.getStringExtra(EXTRA_SHARE_ID)
        if (kind.isNullOrBlank() || id.isNullOrBlank()) {
            finish()
            return
        }
        lifecycleScope.launch {
            exportSafely(this@ShareExportActivity) {
                val file = withContext(Dispatchers.IO) { checkNotNull(buildExportFile(kind, id)) }
                deliverExport(this@ShareExportActivity, file, ExportMode.Share)
            }
            finish()
        }
    }

    private suspend fun buildExportFile(kind: String, id: String): ExportFile? {
        val g = applicationContext.graph
        val s = g.settings.flow.first()
        return when (kind) {
            SHARE_KIND_NOTEBOOK -> {
                val nb = g.repo.notebook(id) ?: return null
                val pages = g.repo.capturesIn(id).first().ifEmpty { return null }
                ExportFile(
                    "${fileBaseName(nb.name)}.pdf",
                    "application/pdf",
                    renderNotebookPdf(pages, s.effectivePressureWidthEnabled, s.effectivePressureWidthContrast),
                )
            }
            SHARE_KIND_CAPTURE -> {
                val cap = g.repo.capture(id) ?: return null
                ExportFile(
                    "${fileBaseName(cap.name)}.pdf",
                    "application/pdf",
                    renderPagePdf(cap.strokes, cap.paper, s.effectivePressureWidthEnabled, s.effectivePressureWidthContrast),
                )
            }
            else -> null
        }
    }
}
