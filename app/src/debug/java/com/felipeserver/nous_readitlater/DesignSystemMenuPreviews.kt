package com.felipeserver.nous_readitlater

import com.felipeserver.nous_readitlater.*
import com.nous.designsystem.ui.glass.*
import com.nous.designsystem.ui.theme.clear
import com.nous.designsystem.ui.theme.Candy

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.tooling.preview.Preview

@Preview(name = "Menu aberto, vidro", widthDp = 320, heightDp = 200)
@Composable
private fun NousExpandedGlassMenuPreview() {
    ExpandedMenuPreview(darkTheme = false, reduceTransparency = false)
}

@Preview(
    name = "Menu aberto, opaco",
    widthDp = 320,
    heightDp = 200,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun NousExpandedOpaqueMenuPreview() {
    ExpandedMenuPreview(darkTheme = true, reduceTransparency = true)
}

@Composable
private fun ExpandedMenuPreview(darkTheme: Boolean, reduceTransparency: Boolean) {
    FolioTheme(
        darkTheme = darkTheme,
        reduceTransparency = reduceTransparency,
        reduceMotion = false,
        glass = GlassStyle(),
    ) {
        FolioScene(
            modifier = Modifier.fillMaxSize(),
            background = {
                Box(Modifier.fillMaxSize().background(FolioPalette.Canvas))
            },
            content = {
                Box(Modifier.fillMaxSize().padding(24.dp)) {
                    GlassMenu(Rect(20f, 20f, 140f, 70f), {}, listOf(GlassMenuItem("Mais recentes") {}, GlassMenuItem("Mais antigos") {}))
                }
            },
        )
    }
}
