package com.susobhandash.boringlauncher.ui.widgets

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.utilities.usage.UsageInsightsContent

@Composable
fun UsageInsightsWidgetCard(isMoveSource:Boolean,enabled:Boolean,modifier:Modifier=Modifier) {
    ThemeWidgetSurface(transparentBackground=false,isMoveSource=isMoveSource,modifier=modifier) {
        UsageInsightsContent(enabled=enabled,ink=BoringThemeTokens.surfaces.contentOnOverlay)
    }
}