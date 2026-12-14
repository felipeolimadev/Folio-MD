package com.felipeserver.nous_readitlater

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.nous.designsystem.ui.glass.GlassCard
import com.nous.designsystem.ui.glass.GlassContour
import com.nous.designsystem.ui.glass.glass

private val contourOptions = listOf(
    Triple(GlassContour.Directional, "Direcional", "Reflexo de luz nas bordas"),
    Triple(GlassContour.Ambient, "Ambiente", "Luz ambiental suave"),
    Triple(GlassContour.Plain, "Uniforme", "Contorno contínuo"),
    Triple(GlassContour.None, "Sem contorno", "Somente vidro e refração"),
)

@Composable
internal fun FolioContourPicker(selected: GlassContour, onSelect: (GlassContour) -> Unit, reduceTransparency: Boolean) {
    FolioSettingsCard {
        Text("Contornos do vidro", style = MaterialTheme.typography.titleLarge.copy(fontFamily = FontFamily.Serif), color = FolioPalette.Ink)
        Text("Escolha o acabamento das bordas.", style = MaterialTheme.typography.bodyMedium, color = FolioPalette.Secondary,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            contourOptions.forEach { (mode, title, description) ->
                val active = selected == mode
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp)
                        .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(mode) })
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(Modifier.size(width = 76.dp, height = 48.dp)
                        .glass(FolioFilterShape, wash = FolioPalette.Surface.copy(alpha = 0.8f),
                            styleOverride = FolioGlassStyle.copy(contour = mode, highlight = 0.25f)),
                        contentAlignment = Alignment.Center) {
                        if (active) Text("✓", color = FolioPalette.Olive, style = MaterialTheme.typography.titleLarge)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(title, color = if (active) FolioPalette.Olive else FolioPalette.Ink, style = MaterialTheme.typography.titleMedium)
                        Text(description, color = FolioPalette.Secondary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        if (reduceTransparency) Text("Os reflexos ficam ocultos enquanto a redução de transparência estiver ativa.", color = FolioPalette.Tertiary,
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
    }
}
