package com.solosoft.cluefiles.core.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.solosoft.cluefiles.core.theme.CasePalette as P

enum class CaseButtonStyle { Crimson, Ivory, Brass, Emerald, Ghost }

/** Tactile button: ink border, offset "paper" shadow that collapses on press, spring scale. */
@Composable
fun CaseButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: CaseButtonStyle = CaseButtonStyle.Crimson,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    compact: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium), label = "btnScale")
    val drop by animateDpAsState(if (pressed || !enabled) 0.dp else 3.dp, label = "btnDrop")
    val (bg, fg) = when (style) {
        CaseButtonStyle.Crimson -> P.WaxCrimson to P.DossierSurface
        CaseButtonStyle.Ivory -> P.DossierSurface to P.EspressoInk
        CaseButtonStyle.Brass -> P.BrassGold to P.EspressoInk
        CaseButtonStyle.Emerald -> P.DetectiveEmerald to P.DossierSurface
        CaseButtonStyle.Ghost -> Color.Transparent to P.EspressoInk
    }
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier
            .scale(scale)
            .heightIn(min = if (compact) 40.dp else 50.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, role = Role.Button, onClick = onClick),
    ) {
        if (style != CaseButtonStyle.Ghost) {
            Box(
                Modifier
                    .matchParentSize()
                    .offset(y = 3.dp)
                    .clip(shape)
                    .background(P.EspressoInk),
            )
        }
        Box(
            Modifier
                .matchParentSize()
                .offset(y = 3.dp - drop)
                .clip(shape)
                .background(bg)
                .then(if (style != CaseButtonStyle.Ghost) Modifier.border(1.5.dp, P.EspressoInk, shape) else Modifier),
        )
        Row(
            Modifier
                .align(Alignment.Center)
                .offset(y = 3.dp - drop)
                .padding(horizontal = if (compact) 12.dp else 18.dp, vertical = if (compact) 8.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(if (compact) 18.dp else 20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(text, style = CaseType.Button.copy(color = fg), textAlign = TextAlign.Center)
        }
    }
}

/** Rounded ivory dossier card with a warm ink border. */
@Composable
fun CaseCard(
    modifier: Modifier = Modifier,
    background: Color = P.DossierSurface,
    borderColor: Color = P.EspressoInk.copy(alpha = 0.85f),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.98f else 1f, label = "cardScale")
    Column(
        modifier
            .scale(scale)
            .shadow(2.dp, shape, ambientColor = P.EspressoInk, spotColor = P.EspressoInk)
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .then(
                if (onClick != null) Modifier.clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
                else Modifier,
            ),
        content = content,
    )
}

/** Custom top bar: back chip, serif title, trailing slot. */
@Composable
fun CaseTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    backLabel: String = "Back",
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            CaseIconButton(Icons.AutoMirrored.Rounded.ArrowBack, backLabel, onBack)
            Spacer(Modifier.width(10.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = CaseType.Title, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = CaseType.Label, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        trailing()
    }
}

@Composable
fun CaseIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = P.EspressoInk,
    background: Color = P.DossierSurface,
    size: Dp = 44.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(dampingRatio = 0.45f), label = "iconScale")
    Box(
        modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .background(background)
            .border(1.2.dp, P.EspressoInk, CircleShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/** Animated pill switch: brass knob sliding over an ink track that turns emerald when on. */
@Composable
fun CaseToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val track by animateColorAsState(if (checked) P.DetectiveEmerald else P.DossierSurfaceAlt, label = "track")
    val knobX by animateDpAsState(if (checked) 24.dp else 2.dp, spring(dampingRatio = 0.6f), label = "knob")
    Box(
        modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(track)
            .border(1.5.dp, P.EspressoInk, RoundedCornerShape(15.dp))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
    ) {
        Box(
            Modifier
                .offset(x = knobX, y = 2.dp)
                .size(24.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(if (checked) P.BrassGold else P.DossierSurface)
                .border(1.2.dp, P.EspressoInk, CircleShape),
        )
    }
}

/** Small rounded tag. */
@Composable
fun CaseTag(text: String, color: Color, modifier: Modifier = Modifier, filled: Boolean = false) {
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (filled) color else color.copy(alpha = 0.12f))
            .border(1.dp, color, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(text, style = CaseType.Caps.copy(color = if (filled) P.DossierSurface else color), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Vintage dossier dialog: crimson header band with a wax dot, scrollable body, actions stacked. */
@Composable
fun CaseModal(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissible: Boolean = true,
    headerColor: Color = P.WaxCrimson,
    header: (@Composable BoxScope.() -> Unit)? = null,
    actions: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = dismissible, dismissOnClickOutside = dismissible),
    ) {
        val shape = RoundedCornerShape(18.dp)
        Column(
            modifier
                .padding(20.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .shadow(12.dp, shape)
                .clip(shape)
                .background(P.DossierSurface)
                .border(1.5.dp, P.EspressoInk, shape),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(headerColor)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                if (header != null) header() else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Canvas(Modifier.size(14.dp)) { drawCircle(P.DossierSurface.copy(alpha = 0.9f)); drawCircle(headerColor, radius = size.minDimension / 4) }
                        Spacer(Modifier.width(10.dp))
                        Text(title, style = CaseType.Heading.copy(color = P.DossierSurface))
                    }
                }
            }
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                content()
                Spacer(Modifier.size(16.dp))
                actions()
            }
        }
    }
}

/** Scalloped crimson wax seal drawn on a Canvas, with an optional spring pop-in. */
@Composable
fun WaxSealStamp(
    modifier: Modifier = Modifier,
    label: String? = null,
    animate: Boolean = false,
    color: Color = P.WaxCrimson,
    rotation: Float = -12f,
) {
    val scale = remember { Animatable(if (animate) 2.4f else 1f) }
    val alpha = remember { Animatable(if (animate) 0f else 1f) }
    LaunchedEffect(animate) {
        if (animate) {
            alpha.animateTo(1f, tween(120))
            scale.animateTo(1f, spring(dampingRatio = 0.42f, stiffness = 300f))
        }
    }
    Box(modifier.rotate(rotation).scale(scale.value).alpha(alpha.value), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val c = Offset(size.width / 2, size.height / 2)
            val outer = size.minDimension / 2
            val path = Path()
            val lobes = 18
            for (i in 0..lobes * 8) {
                val t = i / (lobes * 8f) * 2 * PI
                val r = outer * (0.92f + 0.08f * cos(lobes * t).toFloat())
                val x = c.x + r * cos(t).toFloat(); val y = c.y + r * sin(t).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, color.copy(alpha = 0.35f), style = Stroke(outer * 0.06f))
            drawPath(path, color)
            drawCircle(Color.White.copy(alpha = 0.22f), radius = outer * 0.74f, center = c, style = Stroke(outer * 0.035f))
            drawCircle(Color.Black.copy(alpha = 0.12f), radius = outer * 0.66f, center = c, style = Stroke(outer * 0.02f))
            // glossy highlight
            drawCircle(Color.White.copy(alpha = 0.14f), radius = outer * 0.25f, center = Offset(c.x - outer * 0.35f, c.y - outer * 0.4f))
        }
        if (label != null) {
            Text(
                label,
                style = CaseType.Heading.copy(color = P.DossierSurface, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 20.sp, letterSpacing = 1.sp),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(18.dp),
            )
        }
    }
}


/** Bottom toast banner in ink. */
@Composable
fun CaseToast(message: String?, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        Box(
            Modifier
                .padding(16.dp)
                .widthIn(max = 480.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(P.EspressoInk)
                .border(1.dp, P.BrassGold, RoundedCornerShape(12.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Text(message.orEmpty(), style = CaseType.BodyMedium.copy(color = P.DossierSurface))
        }
    }
}

/** Section label in spaced caps with a hairline. */
@Composable
fun CaseSectionLabel(text: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text.uppercase(), style = CaseType.Caps)
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f).heightIn(min = 1.dp, max = 1.dp).background(P.PaperHairline))
    }
}
