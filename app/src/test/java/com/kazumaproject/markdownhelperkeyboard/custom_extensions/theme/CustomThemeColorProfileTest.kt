package com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CustomThemeColorProfileTest {

    @Test
    fun threeUserColorsArePreservedAndOpaqueNormalized() {
        val profile = CustomThemeProfile(
            backgroundArgb = 0x00102030,
            keyArgb = 0x12FFFFFF,
            accentArgb = 0x80FF5500.toInt()
        )
        val derived = CustomThemePaletteBuilder.deriveKeyboardColors(profile)

        assertEquals(0xFF102030.toInt(), derived.backgroundArgb)
        assertEquals(0xFFFFFFFF.toInt(), derived.keyBgArgb)
        assertEquals(0xFFFF5500.toInt(), derived.accentBgArgb)
        assertEquals(0xFFFF5500.toInt(), derived.popupBgArgb)
    }

    @Test
    fun derivedTextColorsMaintainHighContrastOnLightAndDarkKeys() {
        val darkProfile = CustomThemeProfile(
            backgroundArgb = 0xFF0D1117.toInt(),
            keyArgb = 0xFF1C2128.toInt(),
            accentArgb = 0xFFFFD600.toInt()
        )
        val darkDerived = CustomThemePaletteBuilder.deriveKeyboardColors(darkProfile)
        assertTrue(
            CustomThemePaletteBuilder.contrastRatio(darkDerived.keyTextArgb, darkDerived.keyBgArgb) >= 7.0
        )
        assertTrue(
            CustomThemePaletteBuilder.contrastRatio(darkDerived.accentTextArgb, darkDerived.accentBgArgb) >= 7.0
        )

        val lightProfile = CustomThemeProfile(
            backgroundArgb = 0xFFF2F4F8.toInt(),
            keyArgb = 0xFFFFFFFF.toInt(),
            accentArgb = 0xFF1E3A8A.toInt()
        )
        val lightDerived = CustomThemePaletteBuilder.deriveKeyboardColors(lightProfile)
        assertTrue(
            CustomThemePaletteBuilder.contrastRatio(lightDerived.keyTextArgb, lightDerived.keyBgArgb) >= 7.0
        )
        assertTrue(
            CustomThemePaletteBuilder.contrastRatio(lightDerived.accentTextArgb, lightDerived.accentBgArgb) >= 7.0
        )
    }

    @Test
    fun slotUpdatesModifyOnlySelectedColorSlot() {
        val initial = CustomThemeProfile.DEFAULT
        val updatedBg = initial.withColor(CustomThemeColorSlot.BACKGROUND, 0xFF112233.toInt())
        val updatedKey = updatedBg.withColor(CustomThemeColorSlot.KEY, 0xFF445566.toInt())
        val updatedAccent = updatedKey.withColor(CustomThemeColorSlot.ACCENT, 0xFF778899.toInt())

        assertEquals(0xFF112233.toInt(), updatedAccent.colorFor(CustomThemeColorSlot.BACKGROUND))
        assertEquals(0xFF445566.toInt(), updatedAccent.colorFor(CustomThemeColorSlot.KEY))
        assertEquals(0xFF778899.toInt(), updatedAccent.colorFor(CustomThemeColorSlot.ACCENT))
    }

    @Test
    fun hexColorParsingAndFormattingHandleValidAndInvalidInputs() {
        assertEquals(0xFF5D3FD3.toInt(), CustomThemePaletteBuilder.parseHexColor("#5d3fd3"))
        assertEquals(0xFF5D3FD3.toInt(), CustomThemePaletteBuilder.parseHexColor("5D3FD3"))
        assertEquals("#5D3FD3", CustomThemePaletteBuilder.formatHexColor(0x005D3FD3))

        assertNull(CustomThemePaletteBuilder.parseHexColor("#12345"))
        assertNull(CustomThemePaletteBuilder.parseHexColor("#GGGGGG"))
        assertNull(CustomThemePaletteBuilder.parseHexColor(""))
    }
}
