package com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

enum class CustomThemeColorSlot(val label: String, val description: String) {
    BACKGROUND("背景色", "キーボード全体のベース背景"),
    KEY("キー色", "文字キーのパネル色"),
    ACCENT("アクセント色", "確定・強調・選択状態の色")
}

/**
 * Pure Kotlin 3-color user theme profile stored in preferences and expanded into
 * a full contrast-safe keyboard palette.
 */
data class CustomThemeProfile(
    val backgroundArgb: Int = DEFAULT_BACKGROUND_ARGB,
    val keyArgb: Int = DEFAULT_KEY_ARGB,
    val accentArgb: Int = DEFAULT_ACCENT_ARGB
) {
    fun normalized(): CustomThemeProfile = CustomThemeProfile(
        backgroundArgb = CustomThemePaletteBuilder.opaqueArgb(backgroundArgb),
        keyArgb = CustomThemePaletteBuilder.opaqueArgb(keyArgb),
        accentArgb = CustomThemePaletteBuilder.opaqueArgb(accentArgb)
    )

    fun colorFor(slot: CustomThemeColorSlot): Int = when (slot) {
        CustomThemeColorSlot.BACKGROUND -> CustomThemePaletteBuilder.opaqueArgb(backgroundArgb)
        CustomThemeColorSlot.KEY -> CustomThemePaletteBuilder.opaqueArgb(keyArgb)
        CustomThemeColorSlot.ACCENT -> CustomThemePaletteBuilder.opaqueArgb(accentArgb)
    }

    fun withColor(slot: CustomThemeColorSlot, argb: Int): CustomThemeProfile {
        val opaque = CustomThemePaletteBuilder.opaqueArgb(argb)
        return when (slot) {
            CustomThemeColorSlot.BACKGROUND -> copy(backgroundArgb = opaque)
            CustomThemeColorSlot.KEY -> copy(keyArgb = opaque)
            CustomThemeColorSlot.ACCENT -> copy(accentArgb = opaque)
        }
    }

    companion object {
        const val DEFAULT_BACKGROUND_ARGB: Int = 0xFF1F2430.toInt()
        const val DEFAULT_KEY_ARGB: Int = 0xFF2E3444.toInt()
        const val DEFAULT_ACCENT_ARGB: Int = 0xFF4F8CFF.toInt()

        val DEFAULT = CustomThemeProfile(
            backgroundArgb = DEFAULT_BACKGROUND_ARGB,
            keyArgb = DEFAULT_KEY_ARGB,
            accentArgb = DEFAULT_ACCENT_ARGB
        )
    }
}

data class DerivedKeyboardColors(
    val backgroundArgb: Int,
    val candidateBarBgArgb: Int,
    val keyBgArgb: Int,
    val keyPressedBgArgb: Int,
    val specialKeyBgArgb: Int,
    val accentBgArgb: Int,
    val keyTextArgb: Int,
    val subTextArgb: Int,
    val accentTextArgb: Int,
    val popupBgArgb: Int,
    val popupTextArgb: Int,
    val borderArgb: Int
)

object CustomThemePaletteBuilder {

    private const val DARK_INK_ARGB: Int = 0xFF161522.toInt()
    private const val LIGHT_INK_ARGB: Int = 0xFFF8F9FC.toInt()

    val CURATED_SWATCHES: List<Int> = listOf(
        0xFF12141C.toInt(),
        0xFF1F2430.toInt(),
        0xFF2E3444.toInt(),
        0xFFECE8F8.toInt(),
        0xFFFFFFFF.toInt(),
        0xFF5D3FD3.toInt(),
        0xFF4F8CFF.toInt(),
        0xFF10B981.toInt(),
        0xFFF59E0B.toInt(),
        0xFFEC4899.toInt(),
        0xFFEF4444.toInt(),
        0xFF0EA5E9.toInt()
    )

    fun opaqueArgb(argb: Int): Int = argb or 0xFF000000.toInt()

    fun red(argb: Int): Int = (argb ushr 16) and 0xFF
    fun green(argb: Int): Int = (argb ushr 8) and 0xFF
    fun blue(argb: Int): Int = argb and 0xFF

    fun fromRgb(r: Int, g: Int, b: Int): Int {
        val rr = r.coerceIn(0, 255)
        val gg = g.coerceIn(0, 255)
        val bb = b.coerceIn(0, 255)
        return (0xFF shl 24) or (rr shl 16) or (gg shl 8) or bb
    }

    fun formatHexColor(argb: Int): String {
        val rgb = opaqueArgb(argb) and 0x00FFFFFF
        return "#%06X".format(rgb)
    }

    fun parseHexColor(raw: String): Int? {
        val cleaned = raw.trim().removePrefix("#")
        if (cleaned.length != 6) return null
        val parsed = cleaned.toIntOrNull(16) ?: return null
        return opaqueArgb(parsed)
    }

    fun relativeLuminance(argb: Int): Double {
        fun linear(channel: Int): Double {
            val s = channel / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        val r = linear(red(argb))
        val g = linear(green(argb))
        val b = linear(blue(argb))
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun contrastRatio(fgArgb: Int, bgArgb: Int): Double {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun bestInkOn(bgArgb: Int): Int {
        val darkContrast = contrastRatio(DARK_INK_ARGB, bgArgb)
        val lightContrast = contrastRatio(LIGHT_INK_ARGB, bgArgb)
        return if (darkContrast >= lightContrast) DARK_INK_ARGB else LIGHT_INK_ARGB
    }

    fun lerpArgb(startArgb: Int, endArgb: Int, fraction: Float): Int {
        val t = fraction.coerceIn(0f, 1f)
        val r = (red(startArgb) + (red(endArgb) - red(startArgb)) * t + 0.5f).toInt()
        val g = (green(startArgb) + (green(endArgb) - green(startArgb)) * t + 0.5f).toInt()
        val b = (blue(startArgb) + (blue(endArgb) - blue(startArgb)) * t + 0.5f).toInt()
        return fromRgb(r, g, b)
    }

    fun deriveKeyboardColors(profile: CustomThemeProfile): DerivedKeyboardColors {
        val norm = profile.normalized()
        val bg = norm.backgroundArgb
        val key = norm.keyArgb
        val accent = norm.accentArgb

        val keyText = bestInkOn(key)
        val accentText = bestInkOn(accent)
        val subText = lerpArgb(keyText, key, 0.36f)

        val candidateBarBg = lerpArgb(bg, key, 0.32f)
        val specialKeyBg = lerpArgb(bg, key, 0.45f)
        val keyPressedBg = lerpArgb(key, accent, 0.30f)
        val border = lerpArgb(bg, keyText, 0.20f)

        return DerivedKeyboardColors(
            backgroundArgb = bg,
            candidateBarBgArgb = candidateBarBg,
            keyBgArgb = key,
            keyPressedBgArgb = keyPressedBg,
            specialKeyBgArgb = specialKeyBg,
            accentBgArgb = accent,
            keyTextArgb = keyText,
            subTextArgb = subText,
            accentTextArgb = accentText,
            popupBgArgb = accent,
            popupTextArgb = accentText,
            borderArgb = border
        )
    }
}
