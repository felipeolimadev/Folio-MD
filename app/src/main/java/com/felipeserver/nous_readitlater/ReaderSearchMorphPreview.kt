package com.felipeserver.nous_readitlater

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.felipeserver.nous_readitlater.ui.components.LocalReaderSearchPreviewFrame
import com.felipeserver.nous_readitlater.ui.components.ReaderFloatingNavigationBar
import com.felipeserver.nous_readitlater.ui.components.ReaderNavigationSearchLabels

@Composable
internal fun ReaderSearchMorphPreviewContent(dark: Boolean, frame: Float) {
    FolioTheme(darkTheme = dark) {
        FolioScene(
            modifier = Modifier.fillMaxSize(),
            background = {
                Column(
                    Modifier.fillMaxSize().padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text("Folio", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
                    repeat(4) {
                        Text(
                            "Uma leitura sobre a história da exploração",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            "Artigos salvos para ler com calma.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            content = {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                    CompositionLocalProvider(LocalReaderSearchPreviewFrame provides frame) {
                        ReaderFloatingNavigationBar(
                            items = readerNavigationItems,
                            selectedId = ReaderScreen.Library.name,
                            compact = false,
                            query = "",
                            searchExpanded = false,
                            searchLabels = ReaderNavigationSearchLabels("Buscar artigos", "Título, autor ou site", "Fechar busca", "Limpar busca", "Voltar"),
                            onSelect = {},
                            onQueryChange = {},
                            onSearchOpen = {},
                            onSearchClose = {},
                            onSearchCollapseToTabs = {},
                        )
                    }
                }
            },
        )
    }
}

@Preview(name = "Busca recolhida claro", widthDp = 393, heightDp = 560)
@Composable
private fun SearchCollapsedLightPreview() = ReaderSearchMorphPreviewContent(false, 0f)

@Preview(name = "Busca expandindo claro", widthDp = 393, heightDp = 560)
@Composable
private fun SearchMiddleLightPreview() = ReaderSearchMorphPreviewContent(false, .5f)

@Preview(name = "Busca expandida claro", widthDp = 393, heightDp = 560)
@Composable
private fun SearchExpandedLightPreview() = ReaderSearchMorphPreviewContent(false, 1f)

@Preview(name = "Busca recolhida escuro", widthDp = 393, heightDp = 560)
@Composable
private fun SearchCollapsedDarkPreview() = ReaderSearchMorphPreviewContent(true, 0f)

@Preview(name = "Busca expandindo escuro", widthDp = 393, heightDp = 560)
@Composable
private fun SearchMiddleDarkPreview() = ReaderSearchMorphPreviewContent(true, .5f)

@Preview(name = "Busca expandida escuro", widthDp = 393, heightDp = 560)
@Composable
private fun SearchExpandedDarkPreview() = ReaderSearchMorphPreviewContent(true, 1f)
