package net.micapum.neopen.app.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.color.ColorProvider
import androidx.glance.layout.padding
import androidx.glance.layout.size
import net.micapum.neopen.app.DayColors
import net.micapum.neopen.app.NightColors
import net.micapum.neopen.app.R

// Glance elige según el tema del escritorio, incluso con la app cerrada.
internal val Bg = ColorProvider(DayColors.surface, NightColors.surface)
internal val OnBg = ColorProvider(DayColors.onSurface, NightColors.onSurface)
internal val Muted = ColorProvider(DayColors.onSurfaceVariant, NightColors.onSurfaceVariant)
internal val Accent = ColorProvider(DayColors.primary, NightColors.primary)

private val shareKindKey = ActionParameters.Key<String>(EXTRA_SHARE_KIND)
private val shareIdKey = ActionParameters.Key<String>(EXTRA_SHARE_ID)

@Composable
internal fun WidgetShare(kind: String, id: String, name: String) {
    Image(
        provider = ImageProvider(R.drawable.ic_share),
        contentDescription = LocalContext.current.getString(R.string.share_named, name),
        colorFilter = ColorFilter.tint(Accent),
        modifier = GlanceModifier.size(48.dp)
            .clickable(
                actionStartActivity<ShareExportActivity>(
                    actionParametersOf(shareKindKey to kind, shareIdKey to id),
                ),
            ).padding(12.dp),
    )
}
