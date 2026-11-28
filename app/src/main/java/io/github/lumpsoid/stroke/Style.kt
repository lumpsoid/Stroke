package io.github.lumpsoid.stroke

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp

/** One typeface, white on the wallpaper, with a soft shadow so it reads on light wallpapers too. */
object Type {
    private val shadow = Shadow(color = Color.Black.copy(alpha = 0.35f), offset = Offset(0f, 2f), blurRadius = 8f)

    val clock = TextStyle(color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Thin, shadow = shadow)
    val date = TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Light, letterSpacing = 1.sp, shadow = shadow)
    val label = TextStyle(color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Light, textAlign = TextAlign.Center, shadow = shadow)
    val letter = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, shadow = shadow)
    val letterSelected = letter.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold)
    val search = TextStyle(color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Light)
    val result = TextStyle(color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Light)
}

val Scrim = Color.Black.copy(alpha = 0.45f)
