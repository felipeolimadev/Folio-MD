package com.felipeserver.nous_readitlater

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview
import com.nous.designsystem.ui.glass.GlassPerformanceProfile
import com.nous.designsystem.ui.glass.GlassTick
import com.nous.designsystem.ui.glass.pressable

private val performanceOptions = listOf(
    Triple(GlassPerformanceProfile.Quality, "Qualidade", "Óptica completa em todos os momentos."),
    Triple(GlassPerformanceProfile.Adaptive, "Adaptativo", "Qualidade em repouso; efeitos mais leves durante movimentos e frames atrasados."),
    Triple(GlassPerformanceProfile.Performance, "Desempenho", "Refração e desfoque mais leves, preservando o vidro."),
)

@Composable
internal fun FolioPerformancePicker(selected: GlassPerformanceProfile, onSelect: (GlassPerformanceProfile) -> Unit, reduceTransparency: Boolean) {
    FolioSettingsCard {
        Text("Desempenho do vidro", style = MaterialTheme.typography.titleLarge, color = FolioPalette.Ink)
        Text("Escolha como o vidro usa o orçamento de renderização. As animações breves de salvamento têm qualidade independente.", style = MaterialTheme.typography.bodyMedium,
            color = FolioPalette.Secondary, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
        Column(Modifier.fillMaxWidth().selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            performanceOptions.forEach { (profile, title, description) ->
                val active = selected == profile
                Row(Modifier.fillMaxWidth().heightIn(min = 64.dp)
                    .pressable({ onSelect(profile) }, role = Role.RadioButton)
                    .semantics { this.selected = active }
                    .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlassTick(active, accent = FolioPalette.Olive)
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, color = if (active) FolioPalette.Olive else FolioPalette.Ink)
                        Text(description, style = MaterialTheme.typography.bodySmall, color = FolioPalette.Secondary)
                    }
                }
            }
        }
        if (reduceTransparency) Text("A redução de transparência tem prioridade sobre os efeitos.", color = FolioPalette.Tertiary,
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
    }
}

@Preview(name = "Glass performance — light", widthDp = 393, heightDp = 500, showBackground = true)
@Composable
private fun FolioPerformancePickerPreview() {
    FolioTheme(darkTheme = false, reduceTransparency = true, reduceMotion = true) {
        Box(Modifier.background(FolioPalette.Canvas).padding(16.dp)) {
            FolioPerformancePicker(GlassPerformanceProfile.Adaptive, {}, reduceTransparency = true)
        }
    }
}
