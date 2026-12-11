package com.susobhandash.boringlauncher

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import com.susobhandash.boringlauncher.core.model.SurfaceStyle
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.ProvideFrostedSurfaceContrast
import com.susobhandash.utilities.capsule.CapsuleAppearance
import com.susobhandash.utilities.capsule.CapsuleRuntime

@Composable
fun CapsuleAppearanceBridge() {
    ProvideFrostedSurfaceContrast(BoringThemeTokens.frostedGlobalPlan) {
        val t=BoringThemeTokens.surfaces
        val typography=MaterialTheme.typography
        val appearance=CapsuleAppearance(t.cardContainer,t.contentOnOverlay,t.mutedOnOverlay,t.cardBorder,
            MaterialTheme.colorScheme.primary,typography.bodyLarge.fontFamily ?: androidx.compose.ui.text.font.FontFamily.Default,
            typography,BoringThemeTokens.frostedBackdrop,t.style==SurfaceStyle.FROSTED,typography.bodyLarge.fontSize.value/16f)
        SideEffect { CapsuleRuntime.appearance.value=appearance }
    }
}