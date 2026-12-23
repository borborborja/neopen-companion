package net.micapum.neopen.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import net.micapum.neopen.app.MainActivity
import net.micapum.neopen.app.R
import net.micapum.neopen.app.data.CaptureSummary
import net.micapum.neopen.app.graph

const val EXTRA_OPEN_PAGE = "open_page"
private val openTabKey = ActionParameters.Key<String>(EXTRA_OPEN_TAB)
private val openPageKey = ActionParameters.Key<String>(EXTRA_OPEN_PAGE)

private val RecentSmall = DpSize(180.dp, 110.dp)
private val RecentLarge = DpSize(290.dp, 180.dp)


class RecentEditsWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(RecentSmall, RecentLarge))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val flow = context.graph.repo.recentSummaries(8)
        provideContent {
            val recent by flow.collectAsState(emptyList())
            RecentWidgetUi(context, recent)
        }
    }

    companion object {
        suspend fun refresh(context: Context) = RecentEditsWidget().updateAll(context)
    }
}

class RecentEditsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = RecentEditsWidget()
}

@Composable
private fun RecentWidgetUi(context: Context, recent: List<CaptureSummary>) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Bg)
            .cornerRadius(20.dp)
            .padding(14.dp),
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth().clickable(
                actionStartActivity<MainActivity>(actionParametersOf(openTabKey to "inbox")),
            ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                context.getString(R.string.wgt_recent_title),
                style = TextStyle(color = Accent, fontSize = 15.sp, fontWeight = FontWeight.Medium),
            )
            Spacer(GlanceModifier.defaultWeight())
            Text("›", style = TextStyle(color = Accent, fontSize = 18.sp, fontWeight = FontWeight.Bold))
        }
        Spacer(GlanceModifier.height(8.dp))
        if (recent.isEmpty()) {
            Text(context.getString(R.string.wgt_recent_empty), style = TextStyle(color = Muted, fontSize = 13.sp))
        } else {
            LazyColumn {
                items(recent, itemId = { it.id.hashCode().toLong() }) { cap ->
                    RecentRow(cap)
                }
            }
        }
    }
}

@Composable
private fun RecentRow(cap: CaptureSummary) {
    Row(
        modifier = GlanceModifier.fillMaxWidth().padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(GlanceModifier.size(10.dp).cornerRadius(5.dp).background(Accent)) {}
        Spacer(GlanceModifier.width(8.dp))
        Column(
            GlanceModifier.defaultWeight().clickable(
                actionStartActivity<MainActivity>(actionParametersOf(openPageKey to cap.id)),
            ),
        ) {
            Text(cap.name, maxLines = 2, style = TextStyle(color = OnBg, fontSize = 13.sp, fontWeight = FontWeight.Medium))
            Text(cap.sobpLabel, style = TextStyle(color = Muted, fontSize = 11.sp))
        }
        Spacer(GlanceModifier.width(8.dp))
        WidgetShare(SHARE_KIND_CAPTURE, cap.id, cap.name)
    }
}
