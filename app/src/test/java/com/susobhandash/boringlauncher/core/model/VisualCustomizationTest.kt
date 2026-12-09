package com.susobhandash.boringlauncher.core.model

import com.susobhandash.boringlauncher.data.apps.IconRenderConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class VisualCustomizationTest {

    @Test
    fun iconRenderConfig_cacheKeyDiffersAcrossPackThemedAndOverrides() {
        val base = IconRenderConfig()
        val withPack = IconRenderConfig(iconPackPackage = "com.pack.one")
        val withThemed = IconRenderConfig(themedIconsEnabled = true, themedBgColor = 100, themedFgColor = 200)
        val withOverride = IconRenderConfig(customIconPack = "com.pack.one", customIconDrawable = "ic_alt")

        val keys = setOf(
            base.cacheKeyFor("0:a/b"),
            withPack.cacheKeyFor("0:a/b"),
            withThemed.cacheKeyFor("0:a/b"),
            withOverride.cacheKeyFor("0:a/b")
        )
        assertEquals(4, keys.size)
        assertNotEquals(withThemed.cacheKeyFor("0:a/b"), withThemed.copy(themedBgColor = 101).cacheKeyFor("0:a/b"))
    }

    @Test
    fun iconRenderConfig_cacheKeySeparatesDefaultVsCustomShape() {
        val defaultShape = IconRenderConfig(iconShapePreset = IconShapePreset.DEFAULT)
        val squircle = IconRenderConfig(iconShapePreset = IconShapePreset.SQUIRCLE)
        val circle = IconRenderConfig(iconShapePreset = IconShapePreset.CIRCLE)

        assertNotEquals(defaultShape.cacheKeyFor("0:a/b"), squircle.cacheKeyFor("0:a/b"))
        assertEquals(squircle.cacheKeyFor("0:a/b"), circle.cacheKeyFor("0:a/b"))
    }
}
