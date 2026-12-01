package com.solosoft.cluefiles.core.theme

import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.solosoft.cluefiles.R

object CasePalette {
    val ParchmentBg = Color(0xFFF3EBDD)
    val DossierSurface = Color(0xFFFBF7EE)
    val DossierSurfaceAlt = Color(0xFFEDE2CE)
    val EspressoInk = Color(0xFF1E1B18)
    val MutedInk = Color(0xFF665D52)
    val PaperHairline = Color(0xFFD8CCB6)
    val WaxCrimson = Color(0xFFB4282E)
    val WaxCrimsonDark = Color(0xFF8A1C22)
    val DetectiveEmerald = Color(0xFF215B48)
    val BrassGold = Color(0xFFC28725)
    val BrassLight = Color(0xFFF1D9A4)
    val MidnightSlate = Color(0xFF1A1E29)

    val RoomTints = listOf(
        Color(0xFFE2ECE4), // Sage
        Color(0xFFF2E1E1), // Dusty Rose
        Color(0xFFF3E8D0), // Warm Sand
        Color(0xFFDFEAEE), // Slate Mist
        Color(0xFFEAE3F0), // Lavender Paper
        Color(0xFFEFE4D2), // Ochre Tint
    )
}

@OptIn(ExperimentalTextApi::class)
private fun playfair(weight: Int) = Font(
    R.font.playfair_display,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

@OptIn(ExperimentalTextApi::class)
private fun jakarta(weight: Int) = Font(
    R.font.jakarta_sans,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

object CaseFonts {
    val Display = FontFamily(playfair(600), playfair(700))
    val Ui = FontFamily(jakarta(400), jakarta(500), jakarta(600), jakarta(700))
}

object CaseType {
    val Hero = TextStyle(fontFamily = CaseFonts.Display, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 40.sp, color = CasePalette.EspressoInk)
    val Title = TextStyle(fontFamily = CaseFonts.Display, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, color = CasePalette.EspressoInk)
    val Heading = TextStyle(fontFamily = CaseFonts.Display, fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp, color = CasePalette.EspressoInk)
    val Body = TextStyle(fontFamily = CaseFonts.Ui, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp, color = CasePalette.EspressoInk)
    val BodyMedium = Body.copy(fontWeight = FontWeight.Medium)
    val Label = TextStyle(fontFamily = CaseFonts.Ui, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 17.sp, color = CasePalette.MutedInk)
    val Button = TextStyle(fontFamily = CaseFonts.Ui, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 19.sp)
    val Caps = TextStyle(fontFamily = CaseFonts.Ui, fontWeight = FontWeight.Bold, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 1.4.sp, color = CasePalette.MutedInk)
    val Timer = TextStyle(fontFamily = CaseFonts.Ui, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, fontFeatureSettings = "tnum", color = CasePalette.EspressoInk)
}

@Composable
fun CaseTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalTextSelectionColors provides TextSelectionColors(CasePalette.BrassGold, CasePalette.BrassLight),
        content = content,
    )
}
