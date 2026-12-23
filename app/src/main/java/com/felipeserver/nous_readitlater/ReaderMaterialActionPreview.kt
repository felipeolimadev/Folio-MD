package com.felipeserver.nous_readitlater

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Icon

@Composable
internal fun ReaderMaterialActionsPreviewContent(dark: Boolean, reduceTransparency: Boolean = false) {
    FolioTheme(darkTheme = dark, reduceTransparency = reduceTransparency) {
        FolioScene(
            modifier = Modifier.fillMaxWidth(),
            background = {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(
                        "Uma leitura sobre a história da exploração",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        "A cada descoberta, novas perguntas surgem sobre o universo e nossa história.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            },
            content = {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ReaderMaterialAction("Voltar", useRealGlass = true, onClick = {}) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = FolioPalette.Ink)
                    }
                    androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                    ReaderMaterialAction("Tipografia da leitura", useRealGlass = true, onClick = {}) {
                        Text("Aa", color = FolioPalette.Ink)
                    }
                    ReaderMaterialAction("Marcar como lido", active = true, useRealGlass = true, onClick = {}) {
                        Icon(Icons.Outlined.CheckCircle, null, tint = FolioPalette.Ink)
                    }
                    ReaderMaterialAction("Mais opções", useRealGlass = true, onClick = {}) {
                        Icon(Icons.Outlined.MoreHoriz, null, tint = FolioPalette.Ink)
                    }
                }
            },
        )
    }
}

@Preview(name = "Ações do leitor · claro", showBackground = true, widthDp = 393, heightDp = 140)
@Composable
private fun ReaderMaterialActionsLightPreview() = ReaderMaterialActionsPreviewContent(false)

@Preview(name = "Ações do leitor · escuro", showBackground = true, widthDp = 393, heightDp = 140)
@Composable
private fun ReaderMaterialActionsDarkPreview() = ReaderMaterialActionsPreviewContent(true)
