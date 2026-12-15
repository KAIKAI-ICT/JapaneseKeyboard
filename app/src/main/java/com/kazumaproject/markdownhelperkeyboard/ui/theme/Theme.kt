package com.kazumaproject.markdownhelperkeyboard.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kazumaproject.markdownhelperkeyboard.R
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemePaletteBuilder
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.theme.CustomThemeProfile
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireThemePreset

val SumireDisplayFont = FontFamily(Font(R.font.plus_jakarta_sans, FontWeight.Normal))
val SumireMonoFont = FontFamily(Font(R.font.jetbrains_mono, FontWeight.Normal))

private val SumireViolet = Color(0xFF5D3FD3)
private val SumireLavender = Color(0xFFBBA8FF)
private val SumireDeepIndigo = Color(0xFF17122B)
private val SumireCardDark = Color(0xFF211B3A)
private val SumireSoftTint = Color(0xFFF5F3FF)

private val LightColors = lightColorScheme(
    primary = SumireViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7DEFF),
    onPrimaryContainer = Color(0xFF1F005D),
    secondary = Color(0xFF6B578F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE2FF),
    onSecondaryContainer = Color(0xFF251447),
    tertiary = Color(0xFF8C4A78),
    background = Color(0xFFFBF9FF),
    onBackground = Color(0xFF191722),
    surface = Color(0xFFFBF9FF),
    onSurface = Color(0xFF191722),
    surfaceVariant = Color(0xFFECE7F6),
    onSurfaceVariant = Color(0xFF494558),
    surfaceContainerLow = SumireSoftTint,
    surfaceContainer = Color(0xFFF0ECFA),
    outline = Color(0xFF7B758A)
)

private val DarkColors = darkColorScheme(
    primary = SumireLavender,
    onPrimary = Color(0xFF2F0F84),
    primaryContainer = Color(0xFF4527A0),
    onPrimaryContainer = Color(0xFFE9DDFF),
    secondary = Color(0xFFD0C1EC),
    onSecondary = Color(0xFF362A4E),
    secondaryContainer = Color(0xFF4D4067),
    onSecondaryContainer = Color(0xFFEDE2FF),
    tertiary = Color(0xFFF2B3D7),
    background = Color(0xFF110E1E),
    onBackground = Color(0xFFE9E4F5),
    surface = SumireDeepIndigo,
    onSurface = Color(0xFFE9E4F5),
    surfaceVariant = Color(0xFF2C2547),
    onSurfaceVariant = Color(0xFFC9C2DA),
    surfaceContainerLow = Color(0xFF1A1530),
    surfaceContainer = SumireCardDark,
    outline = Color(0xFF8D85A4)
)

val SumireTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = SumireDisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = SumireDisplayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 21.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontFamily = SumireDisplayFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = SumireDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = SumireDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = SumireMonoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 16.sp
    )
)

val SumireShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun SumireAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SumireTypography,
        shapes = SumireShapes,
        content = content
    )
}

data class KeyboardSkinPalette(
    val background: Color,
    val candidateBarBg: Color,
    val keyBg: Color,
    val keyPressedBg: Color,
    val specialKeyBg: Color,
    val accentBg: Color,
    val keyText: Color,
    val subText: Color,
    val accentText: Color,
    val popupBg: Color,
    val popupText: Color,
    val border: Color
)

fun paletteForPreset(
    preset: SumireThemePreset,
    isSystemDark: Boolean,
    customProfile: CustomThemeProfile = CustomThemeProfile.DEFAULT
): KeyboardSkinPalette = when (preset) {
    SumireThemePreset.SUMIRE_VIOLET -> if (isSystemDark) {
        KeyboardSkinPalette(
            background = Color(0xFF17132A),
            candidateBarBg = Color(0xFF211B3A),
            keyBg = Color(0xFF2A2348),
            keyPressedBg = Color(0xFF5D3FD3),
            specialKeyBg = Color(0xFF221B3D),
            accentBg = Color(0xFF6E4EE8),
            keyText = Color(0xFFF3EEFF),
            subText = Color(0xFFA89DC9),
            accentText = Color.White,
            popupBg = Color(0xFF7B5CFF),
            popupText = Color.White,
            border = Color(0xFF3A3163)
        )
    } else {
        KeyboardSkinPalette(
            background = Color(0xFFECE8F8),
            candidateBarBg = Color(0xFFF6F4FD),
            keyBg = Color.White,
            keyPressedBg = Color(0xFFDCD3FF),
            specialKeyBg = Color(0xFFDCD6EE),
            accentBg = Color(0xFF5D3FD3),
            keyText = Color(0xFF1B1530),
            subText = Color(0xFF6B6288),
            accentText = Color.White,
            popupBg = Color(0xFF5D3FD3),
            popupText = Color.White,
            border = Color(0xFFD5CEE8)
        )
    }
    SumireThemePreset.MIDNIGHT_OBSIDIAN -> KeyboardSkinPalette(
        background = Color(0xFF0E0F14),
        candidateBarBg = Color(0xFF161820),
        keyBg = Color(0xFF222530),
        keyPressedBg = Color(0xFF3E4458),
        specialKeyBg = Color(0xFF191B24),
        accentBg = Color(0xFF7C63FF),
        keyText = Color(0xFFF1F3F9),
        subText = Color(0xFF8C93A8),
        accentText = Color.White,
        popupBg = Color(0xFF7C63FF),
        popupText = Color.White,
        border = Color(0xFF2D3140)
    )
    SumireThemePreset.CLASSIC_LIGHT -> KeyboardSkinPalette(
        background = Color(0xFFE3E5EA),
        candidateBarBg = Color(0xFFF3F4F7),
        keyBg = Color(0xFFFFFFFF),
        keyPressedBg = Color(0xFFD2D7E2),
        specialKeyBg = Color(0xFFCFD4DF),
        accentBg = Color(0xFF3559C7),
        keyText = Color(0xFF1A1D24),
        subText = Color(0xFF606778),
        accentText = Color.White,
        popupBg = Color(0xFF3559C7),
        popupText = Color.White,
        border = Color(0xFFC5CAD6)
    )
    SumireThemePreset.SAKURA_BLOSSOM -> KeyboardSkinPalette(
        background = Color(0xFFF9ECF2),
        candidateBarBg = Color(0xFFFFF6FA),
        keyBg = Color(0xFFFFFFFF),
        keyPressedBg = Color(0xFFF8CBE0),
        specialKeyBg = Color(0xFFF2D6E3),
        accentBg = Color(0xFFC94B82),
        keyText = Color(0xFF3B1A29),
        subText = Color(0xFF8B5D72),
        accentText = Color.White,
        popupBg = Color(0xFFC94B82),
        popupText = Color.White,
        border = Color(0xFFE7C7D6)
    )
    SumireThemePreset.HIGH_CONTRAST -> KeyboardSkinPalette(
        background = Color.Black,
        candidateBarBg = Color(0xFF0A0A0A),
        keyBg = Color(0xFF1A1A1A),
        keyPressedBg = Color(0xFFFFD600),
        specialKeyBg = Color(0xFF101010),
        accentBg = Color(0xFFFFD600),
        keyText = Color.White,
        subText = Color(0xFFFFEA75),
        accentText = Color.Black,
        popupBg = Color(0xFFFFD600),
        popupText = Color.Black,
        border = Color(0xFF666666)
    )
    SumireThemePreset.CUSTOM -> {
        val derived = CustomThemePaletteBuilder.deriveKeyboardColors(customProfile)
        KeyboardSkinPalette(
            background = Color(derived.backgroundArgb),
            candidateBarBg = Color(derived.candidateBarBgArgb),
            keyBg = Color(derived.keyBgArgb),
            keyPressedBg = Color(derived.keyPressedBgArgb),
            specialKeyBg = Color(derived.specialKeyBgArgb),
            accentBg = Color(derived.accentBgArgb),
            keyText = Color(derived.keyTextArgb),
            subText = Color(derived.subTextArgb),
            accentText = Color(derived.accentTextArgb),
            popupBg = Color(derived.popupBgArgb),
            popupText = Color(derived.popupTextArgb),
            border = Color(derived.borderArgb)
        )
    }
}
