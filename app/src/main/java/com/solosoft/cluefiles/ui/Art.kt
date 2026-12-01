package com.solosoft.cluefiles.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.solosoft.cluefiles.core.theme.CasePalette as P
import com.solosoft.cluefiles.game.model.Emblem
import com.solosoft.cluefiles.game.model.PackMotif
import com.solosoft.cluefiles.game.model.Suspect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Round suspect portrait: colored medallion with a hand-drawn ivory emblem. */
@Composable
fun SuspectAvatar(suspect: Suspect, modifier: Modifier = Modifier, size: Dp = 36.dp, dimmed: Boolean = false) {
    val color = Color(suspect.colorArgb)
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2
        val alpha = if (dimmed) 0.4f else 1f
        drawCircle(P.EspressoInk.copy(alpha = alpha), radius = r)
        drawCircle(color.copy(alpha = alpha), radius = r * 0.88f)
        drawCircle(Color.White.copy(alpha = 0.18f * alpha), radius = r * 0.74f, style = Stroke(r * 0.05f))
        drawEmblem(suspect.emblem, Offset(r, r), r * 0.52f, P.DossierSurface.copy(alpha = alpha))
    }
}

fun DrawScope.drawEmblem(emblem: Emblem, c: Offset, s: Float, ink: Color) {
    val w = s * 0.16f
    val stroke = Stroke(width = w, cap = StrokeCap.Round)
    when (emblem) {
        Emblem.HAT -> {
            drawRoundRect(ink, Offset(c.x - s * 0.95f, c.y + s * 0.25f), Size(s * 1.9f, s * 0.22f), CornerRadius(s * 0.1f))
            drawRoundRect(ink, Offset(c.x - s * 0.55f, c.y - s * 0.7f), Size(s * 1.1f, s * 0.98f), CornerRadius(s * 0.18f))
        }
        Emblem.PIPE -> {
            val p = Path().apply {
                moveTo(c.x - s * 0.9f, c.y - s * 0.3f)
                quadraticTo(c.x - s * 0.1f, c.y - s * 0.1f, c.x + s * 0.2f, c.y + s * 0.1f)
            }
            drawPath(p, ink, style = stroke)
            drawRoundRect(ink, Offset(c.x + s * 0.1f, c.y - s * 0.35f), Size(s * 0.6f, s * 0.85f), CornerRadius(s * 0.2f))
        }
        Emblem.KEY -> {
            drawCircle(ink, radius = s * 0.38f, center = Offset(c.x - s * 0.45f, c.y), style = stroke)
            drawLine(ink, Offset(c.x - s * 0.08f, c.y), Offset(c.x + s * 0.9f, c.y), w, StrokeCap.Round)
            drawLine(ink, Offset(c.x + s * 0.6f, c.y), Offset(c.x + s * 0.6f, c.y + s * 0.35f), w, StrokeCap.Round)
            drawLine(ink, Offset(c.x + s * 0.85f, c.y), Offset(c.x + s * 0.85f, c.y + s * 0.3f), w, StrokeCap.Round)
        }
        Emblem.ROSE -> {
            for (i in 0 until 5) {
                val a = i * 2 * PI / 5 - PI / 2
                drawCircle(ink, radius = s * 0.32f, center = Offset(c.x + (s * 0.4f * cos(a)).toFloat(), c.y - s * 0.15f + (s * 0.4f * sin(a)).toFloat()))
            }
            drawLine(ink, Offset(c.x, c.y + s * 0.2f), Offset(c.x, c.y + s * 0.95f), w, StrokeCap.Round)
        }
        Emblem.MONOCLE -> {
            drawCircle(ink, radius = s * 0.55f, center = Offset(c.x - s * 0.1f, c.y - s * 0.1f), style = stroke)
            val p = Path().apply {
                moveTo(c.x + s * 0.3f, c.y + s * 0.3f)
                quadraticTo(c.x + s * 0.6f, c.y + s * 0.9f, c.x + s * 0.9f, c.y + s * 0.6f)
            }
            drawPath(p, ink, style = Stroke(w * 0.6f, cap = StrokeCap.Round))
        }
        Emblem.TEACUP -> {
            val p = Path().apply {
                moveTo(c.x - s * 0.7f, c.y - s * 0.35f)
                lineTo(c.x + s * 0.45f, c.y - s * 0.35f)
                quadraticTo(c.x + s * 0.4f, c.y + s * 0.55f, c.x - s * 0.12f, c.y + s * 0.55f)
                quadraticTo(c.x - s * 0.65f, c.y + s * 0.55f, c.x - s * 0.7f, c.y - s * 0.35f)
                close()
            }
            drawPath(p, ink)
            drawCircle(ink, radius = s * 0.22f, center = Offset(c.x + s * 0.5f, c.y - s * 0.05f), style = Stroke(w * 0.8f))
            drawLine(ink, Offset(c.x - s * 0.9f, c.y + s * 0.75f), Offset(c.x + s * 0.65f, c.y + s * 0.75f), w, StrokeCap.Round)
        }
        Emblem.CROWN -> {
            val p = Path().apply {
                moveTo(c.x - s * 0.85f, c.y + s * 0.5f)
                lineTo(c.x - s * 0.85f, c.y - s * 0.5f)
                lineTo(c.x - s * 0.42f, c.y)
                lineTo(c.x, c.y - s * 0.75f)
                lineTo(c.x + s * 0.42f, c.y)
                lineTo(c.x + s * 0.85f, c.y - s * 0.5f)
                lineTo(c.x + s * 0.85f, c.y + s * 0.5f)
                close()
            }
            drawPath(p, ink)
        }
        Emblem.ANCHOR -> {
            drawCircle(ink, radius = s * 0.18f, center = Offset(c.x, c.y - s * 0.72f), style = Stroke(w * 0.8f))
            drawLine(ink, Offset(c.x, c.y - s * 0.55f), Offset(c.x, c.y + s * 0.8f), w, StrokeCap.Round)
            drawLine(ink, Offset(c.x - s * 0.4f, c.y - s * 0.3f), Offset(c.x + s * 0.4f, c.y - s * 0.3f), w, StrokeCap.Round)
            drawArc(ink, 20f, 140f, false, Offset(c.x - s * 0.8f, c.y - s * 0.4f), Size(s * 1.6f, s * 1.2f), style = stroke)
        }
        Emblem.MASK -> {
            val p = Path().apply {
                moveTo(c.x - s * 0.95f, c.y - s * 0.35f)
                quadraticTo(c.x, c.y - s * 0.6f, c.x + s * 0.95f, c.y - s * 0.35f)
                quadraticTo(c.x + s * 0.9f, c.y + s * 0.55f, c.x + s * 0.2f, c.y + s * 0.35f)
                quadraticTo(c.x, c.y + s * 0.15f, c.x - s * 0.2f, c.y + s * 0.35f)
                quadraticTo(c.x - s * 0.9f, c.y + s * 0.55f, c.x - s * 0.95f, c.y - s * 0.35f)
                close()
            }
            drawPath(p, ink)
            val eye = Color.Black.copy(alpha = 0.55f)
            drawOval(eye, Offset(c.x - s * 0.62f, c.y - s * 0.18f), Size(s * 0.4f, s * 0.24f))
            drawOval(eye, Offset(c.x + s * 0.22f, c.y - s * 0.18f), Size(s * 0.4f, s * 0.24f))
        }
        Emblem.SNOWFLAKE -> {
            for (i in 0 until 3) {
                rotate(i * 60f, c) {
                    drawLine(ink, Offset(c.x, c.y - s * 0.9f), Offset(c.x, c.y + s * 0.9f), w, StrokeCap.Round)
                    drawLine(ink, Offset(c.x, c.y - s * 0.55f), Offset(c.x - s * 0.25f, c.y - s * 0.8f), w * 0.7f, StrokeCap.Round)
                    drawLine(ink, Offset(c.x, c.y - s * 0.55f), Offset(c.x + s * 0.25f, c.y - s * 0.8f), w * 0.7f, StrokeCap.Round)
                }
            }
        }
        Emblem.CANDLE -> {
            drawRoundRect(ink, Offset(c.x - s * 0.25f, c.y - s * 0.2f), Size(s * 0.5f, s * 1.05f), CornerRadius(s * 0.08f))
            val flame = Path().apply {
                moveTo(c.x, c.y - s * 0.95f)
                quadraticTo(c.x + s * 0.3f, c.y - s * 0.45f, c.x, c.y - s * 0.3f)
                quadraticTo(c.x - s * 0.3f, c.y - s * 0.45f, c.x, c.y - s * 0.95f)
                close()
            }
            drawPath(flame, P.BrassLight)
        }
        Emblem.BOOK -> {
            drawRoundRect(ink, Offset(c.x - s * 0.85f, c.y - s * 0.6f), Size(s * 0.8f, s * 1.2f), CornerRadius(s * 0.08f))
            drawRoundRect(ink, Offset(c.x + s * 0.05f, c.y - s * 0.6f), Size(s * 0.8f, s * 1.2f), CornerRadius(s * 0.08f))
            drawLine(Color.Black.copy(alpha = 0.3f), Offset(c.x - s * 0.65f, c.y - s * 0.25f), Offset(c.x - s * 0.25f, c.y - s * 0.25f), w * 0.5f)
            drawLine(Color.Black.copy(alpha = 0.3f), Offset(c.x + s * 0.25f, c.y - s * 0.25f), Offset(c.x + s * 0.65f, c.y - s * 0.25f), w * 0.5f)
        }
        Emblem.TICKET -> {
            drawRoundRect(ink, Offset(c.x - s * 0.9f, c.y - s * 0.5f), Size(s * 1.8f, s * 1.0f), CornerRadius(s * 0.15f))
            val hole = Color.Black.copy(alpha = 0.45f)
            drawCircle(hole, radius = s * 0.16f, center = Offset(c.x - s * 0.9f, c.y))
            drawCircle(hole, radius = s * 0.16f, center = Offset(c.x + s * 0.9f, c.y))
            drawLine(hole, Offset(c.x + s * 0.3f, c.y - s * 0.4f), Offset(c.x + s * 0.3f, c.y + s * 0.4f), w * 0.4f)
        }
        Emblem.LANTERN -> {
            drawLine(ink, Offset(c.x, c.y - s * 0.95f), Offset(c.x, c.y - s * 0.7f), w, StrokeCap.Round)
            drawRoundRect(ink, Offset(c.x - s * 0.45f, c.y - s * 0.7f), Size(s * 0.9f, s * 0.2f), CornerRadius(s * 0.08f))
            drawRoundRect(P.BrassLight, Offset(c.x - s * 0.35f, c.y - s * 0.5f), Size(s * 0.7f, s * 1.0f), CornerRadius(s * 0.15f))
            drawRoundRect(ink, Offset(c.x - s * 0.35f, c.y - s * 0.5f), Size(s * 0.7f, s * 1.0f), CornerRadius(s * 0.15f), style = Stroke(w * 0.7f))
            drawRoundRect(ink, Offset(c.x - s * 0.45f, c.y + s * 0.5f), Size(s * 0.9f, s * 0.2f), CornerRadius(s * 0.08f))
        }
        Emblem.FAN -> {
            drawArc(ink, 200f, 140f, true, Offset(c.x - s * 0.95f, c.y - s * 0.6f), Size(s * 1.9f, s * 1.9f))
            for (i in 0..4) {
                val a = (200 + 35 * i) * PI / 180
                drawLine(Color.Black.copy(alpha = 0.3f), Offset(c.x, c.y + s * 0.35f), Offset(c.x + (s * 0.9f * cos(a)).toFloat(), c.y + s * 0.35f + (s * 0.9f * sin(a)).toFloat()), w * 0.35f)
            }
            drawCircle(ink, radius = s * 0.14f, center = Offset(c.x, c.y + s * 0.35f))
        }
        Emblem.SKI -> {
            drawLine(ink, Offset(c.x - s * 0.8f, c.y + s * 0.8f), Offset(c.x + s * 0.6f, c.y - s * 0.8f), w, StrokeCap.Round)
            drawLine(ink, Offset(c.x + s * 0.8f, c.y + s * 0.8f), Offset(c.x - s * 0.6f, c.y - s * 0.8f), w, StrokeCap.Round)
            drawCircle(ink, radius = s * 0.14f, center = Offset(c.x + s * 0.68f, c.y - s * 0.9f))
            drawCircle(ink, radius = s * 0.14f, center = Offset(c.x - s * 0.68f, c.y - s * 0.9f))
        }
    }
}

/** Victim marker: chalk outline silhouette on a dark disc. */
@Composable
fun VictimBadge(modifier: Modifier = Modifier, size: Dp = 32.dp) {
    Canvas(modifier.size(size)) {
        val r = this.size.minDimension / 2
        val c = Offset(r, r)
        drawCircle(P.EspressoInk, radius = r * 0.92f, center = c)
        drawCircle(P.WaxCrimson, radius = r * 0.92f, center = c, style = Stroke(r * 0.1f))
        val chalk = P.DossierSurface
        val sw = r * 0.1f
        // head
        drawCircle(chalk, radius = r * 0.17f, center = Offset(c.x, c.y - r * 0.42f), style = Stroke(sw))
        // body (chalk outline)
        val body = Path().apply {
            moveTo(c.x - r * 0.12f, c.y - r * 0.24f)
            lineTo(c.x - r * 0.48f, c.y - r * 0.05f)
            moveTo(c.x + r * 0.12f, c.y - r * 0.24f)
            lineTo(c.x + r * 0.5f, c.y - r * 0.35f)
            moveTo(c.x, c.y - r * 0.25f)
            lineTo(c.x, c.y + r * 0.2f)
            lineTo(c.x - r * 0.3f, c.y + r * 0.6f)
            moveTo(c.x, c.y + r * 0.2f)
            lineTo(c.x + r * 0.35f, c.y + r * 0.55f)
        }
        drawPath(body, chalk, style = Stroke(sw, cap = StrokeCap.Round))
    }
}

/** Decorative pack banner drawn per motif in the pack accent color. */
@Composable
fun PackBannerArt(motif: PackMotif, accent: Color, modifier: Modifier = Modifier, locked: Boolean = false) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width; val h = size.height
            drawRect(Brush.verticalGradient(listOf(accent, Color(0xFF1A1E29))))
            // paper grain stripes
            for (i in 0 until 12) drawLine(Color.White.copy(alpha = 0.035f), Offset(0f, h * i / 12f), Offset(w, h * i / 12f + h * 0.2f), h * 0.02f)
            val ink = P.DossierSurface.copy(alpha = 0.9f)
            val dim = P.DossierSurface.copy(alpha = 0.25f)
            // moon
            drawCircle(P.BrassLight.copy(alpha = 0.85f), radius = h * 0.14f, center = Offset(w * 0.84f, h * 0.26f))
            when (motif) {
                PackMotif.MANOR -> {
                    val base = h * 0.92f
                    drawRect(ink, Offset(w * 0.28f, h * 0.42f), Size(w * 0.44f, base - h * 0.42f))
                    val roof = Path().apply { moveTo(w * 0.24f, h * 0.44f); lineTo(w * 0.5f, h * 0.18f); lineTo(w * 0.76f, h * 0.44f); close() }
                    drawPath(roof, ink)
                    drawRect(ink, Offset(w * 0.6f, h * 0.2f), Size(w * 0.04f, h * 0.14f))
                    for (i in 0 until 3) for (j in 0 until 2) drawRect(P.BrassGold, Offset(w * (0.33f + i * 0.13f), h * (0.5f + j * 0.18f)), Size(w * 0.06f, h * 0.1f))
                    drawRect(P.EspressoInk, Offset(w * 0.47f, h * 0.74f), Size(w * 0.06f, base - h * 0.74f))
                }
                PackMotif.TRAIN -> {
                    val y = h * 0.62f
                    drawLine(dim, Offset(0f, h * 0.9f), Offset(w, h * 0.9f), h * 0.03f)
                    drawRoundRect(ink, Offset(w * 0.1f, y - h * 0.2f), Size(w * 0.32f, h * 0.28f), CornerRadius(h * 0.04f))
                    drawRoundRect(ink, Offset(w * 0.45f, y - h * 0.2f), Size(w * 0.3f, h * 0.28f), CornerRadius(h * 0.04f))
                    drawRect(ink, Offset(w * 0.75f, y - h * 0.05f), Size(w * 0.1f, h * 0.13f))
                    drawRect(ink, Offset(w * 0.78f, y - h * 0.2f), Size(w * 0.04f, h * 0.15f))
                    for (x in listOf(0.16f, 0.36f, 0.5f, 0.7f, 0.82f)) drawCircle(P.EspressoInk, radius = h * 0.05f, center = Offset(w * x, h * 0.85f))
                    for (i in 0 until 4) drawRect(P.BrassGold, Offset(w * (0.13f + i * 0.075f), y - h * 0.14f), Size(w * 0.05f, h * 0.08f))
                    for (i in 0 until 3) drawRect(P.BrassGold, Offset(w * (0.48f + i * 0.085f), y - h * 0.14f), Size(w * 0.05f, h * 0.08f))
                    drawCircle(dim, radius = h * 0.08f, center = Offset(w * 0.82f, y - h * 0.32f))
                }
                PackMotif.HARBOR -> {
                    drawRect(ink, Offset(w * 0.2f, h * 0.3f), Size(w * 0.06f, h * 0.55f))
                    drawRect(P.BrassGold, Offset(w * 0.195f, h * 0.22f), Size(w * 0.07f, h * 0.09f))
                    val beam = Path().apply { moveTo(w * 0.26f, h * 0.26f); lineTo(w * 0.7f, h * 0.1f); lineTo(w * 0.7f, h * 0.42f); close() }
                    drawPath(beam, P.BrassLight.copy(alpha = 0.25f))
                    val hull = Path().apply { moveTo(w * 0.45f, h * 0.7f); lineTo(w * 0.85f, h * 0.7f); lineTo(w * 0.78f, h * 0.82f); lineTo(w * 0.5f, h * 0.82f); close() }
                    drawPath(hull, ink)
                    drawLine(ink, Offset(w * 0.65f, h * 0.7f), Offset(w * 0.65f, h * 0.4f), h * 0.02f)
                    for (i in 0 until 4) drawLine(dim, Offset(0f, h * (0.86f + i * 0.04f)), Offset(w, h * (0.86f + i * 0.04f)), h * 0.012f)
                }
                PackMotif.MASQUERADE -> {
                    val c = Offset(w * 0.45f, h * 0.55f); val s = h * 0.32f
                    drawEmblem(Emblem.MASK, c, s, ink)
                    drawLine(P.BrassGold, Offset(c.x + s * 0.9f, c.y), Offset(c.x + s * 1.6f, c.y + s * 1.1f), h * 0.025f, StrokeCap.Round)
                    for (i in 0 until 14) {
                        val x = (i * 37 % 100) / 100f; val y = (i * 53 % 100) / 100f
                        drawCircle(P.BrassLight.copy(alpha = 0.5f), radius = h * 0.012f, center = Offset(w * x, h * y * 0.9f))
                    }
                }
                PackMotif.LODGE -> {
                    val mtn = Path().apply { moveTo(0f, h * 0.8f); lineTo(w * 0.3f, h * 0.3f); lineTo(w * 0.5f, h * 0.6f); lineTo(w * 0.7f, h * 0.35f); lineTo(w, h * 0.8f); close() }
                    drawPath(mtn, dim)
                    drawRect(ink, Offset(w * 0.38f, h * 0.62f), Size(w * 0.26f, h * 0.28f))
                    val roof = Path().apply { moveTo(w * 0.34f, h * 0.64f); lineTo(w * 0.51f, h * 0.46f); lineTo(w * 0.68f, h * 0.64f); close() }
                    drawPath(roof, ink)
                    drawRect(P.BrassGold, Offset(w * 0.46f, h * 0.7f), Size(w * 0.08f, h * 0.1f))
                    for (i in 0 until 18) {
                        val x = (i * 41 % 100) / 100f; val y = (i * 29 % 100) / 100f
                        drawCircle(Color.White.copy(alpha = 0.7f), radius = h * 0.01f, center = Offset(w * x, h * y))
                    }
                }
            }
            if (locked) drawRect(Color.Black.copy(alpha = 0.35f))
        }
    }
}
