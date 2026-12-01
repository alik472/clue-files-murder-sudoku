package com.solosoft.cluefiles.ui

import android.content.Intent
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.play.core.review.ReviewManagerFactory
import com.solosoft.cluefiles.R
import com.solosoft.cluefiles.core.billing.Products
import com.solosoft.cluefiles.core.theme.CaseButton
import com.solosoft.cluefiles.core.theme.CaseButtonStyle
import com.solosoft.cluefiles.core.theme.CaseCard
import com.solosoft.cluefiles.core.theme.CaseIconButton
import com.solosoft.cluefiles.core.theme.CaseModal
import com.solosoft.cluefiles.core.theme.CaseSectionLabel
import com.solosoft.cluefiles.core.theme.CaseTopBar
import com.solosoft.cluefiles.core.theme.CaseType
import com.solosoft.cluefiles.core.theme.WaxSealStamp
import com.solosoft.cluefiles.game.data.CaseLibrary
import kotlinx.coroutines.delay
import com.solosoft.cluefiles.core.theme.CasePalette as P

@Composable
fun GameScreen(vm: AppViewModel) {
    val gameState by vm.game.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val hints by vm.hints.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = context.findActivity()
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showHint by remember { mutableStateOf(false) }
    var showRestart by remember { mutableStateOf(false) }

    val g = gameState
    if (g == null) {
        Column(Modifier.fillMaxSize()) {
            CaseTopBar(title = "", onBack = { vm.back() }, backLabel = stringResource(R.string.back))
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    WaxSealStamp(Modifier.size(72.dp), animate = true)
                    Spacer(Modifier.height(14.dp))
                    Text(stringResource(R.string.loading_case), style = CaseType.BodyMedium)
                }
            }
        }
        return
    }

    // Case clock (only while resumed and unsolved).
    LaunchedEffect(g.spec.ref.key, g.victory == null) {
        if (g.victory != null) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) { delay(1000); vm.tick() }
        }
    }

    val n = g.puzzle.size
    val title = if (g.spec.ref.isDaily) stringResource(R.string.daily_number, CaseLibrary.dailyNumber(java.time.LocalDate.parse(g.spec.ref.dailyDate)))
    else stringResource(R.string.case_number, g.spec.ref.index + 1)
    val subtitle = stringResource(g.pack.nameRes) + " · " + stringResource(difficultyLabel(g.spec.difficulty)) + " " + stringResource(R.string.grid_size, n)
    val victim = CaseLibrary.victimName(g.pack, g.spec)
    val victimRoomName = stringResource(g.pack.roomNameRes[g.puzzle.victimRoom])

    Column(Modifier.fillMaxSize()) {
        CaseTopBar(
            title = title,
            subtitle = subtitle,
            onBack = { vm.back() },
            backLabel = stringResource(R.string.back),
        ) {
            if (settings.showTimer) {
                Text(formatTime(g.board.elapsedSeconds), style = CaseType.Timer, modifier = Modifier.padding(horizontal = 8.dp))
            }
            HintButton(hints) { showHint = true }
        }
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp)
                .navigationBarsPadding(),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                VictimBadge(size = 30.dp)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.victim_found, victim, victimRoomName), style = CaseType.BodyMedium, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                val boardSize = minOf(maxWidth, 460.dp)
                CaseBoard(
                    g = g,
                    boardSize = boardSize,
                    onTap = { cell ->
                        vm.tapCell(cell)
                        if (settings.haptics) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    },
                    onLongPress = { cell ->
                        vm.longPressCell(cell)
                        if (settings.haptics) view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    },
                )
            }
            Spacer(Modifier.height(8.dp))
            RoomLegend(g)
            Spacer(Modifier.height(10.dp))
            ToolTray(g, vm, onRestart = { showRestart = true })
            Spacer(Modifier.height(16.dp))
            CaseSectionLabel(stringResource(R.string.clues_title))
            Spacer(Modifier.height(4.dp))
            Text(stringResource(R.string.clue_tap_help), style = CaseType.Label)
            Spacer(Modifier.height(8.dp))
            g.puzzle.clues.forEachIndexed { i, clue ->
                ClueRow(
                    index = i,
                    text = clueText(context, clue, g.pack),
                    checked = i in g.board.checkedClues,
                    failed = g.verdict?.failedClues?.contains(i) == true,
                    onClick = { vm.toggleClue(i) },
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(stringResource(R.string.find_killer), style = CaseType.Label.copy(fontWeight = FontWeight.Normal), modifier = Modifier.padding(vertical = 8.dp))
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showHint) {
        HintModal(
            hints = hints,
            buyPrice = vm.billingState.value.price(Products.HINTS_25),
            onUse = { showHint = false; vm.useHint() },
            onBuy = { showHint = false; vm.purchase(activity, Products.HINTS_25) },
            onDismiss = { showHint = false },
        )
    }
    if (showRestart) {
        CaseModal(title = stringResource(R.string.restart_title), onDismiss = { showRestart = false }, actions = {
            CaseButton(stringResource(R.string.restart), onClick = { showRestart = false; vm.restart() }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            CaseButton(stringResource(R.string.cancel), onClick = { showRestart = false }, style = CaseButtonStyle.Ivory, modifier = Modifier.fillMaxWidth())
        }) {
            Text(stringResource(R.string.restart_body), style = CaseType.Body)
        }
    }
    g.victory?.let { v ->
        LaunchedEffect(v) {
            if (activity != null && vm.shouldAskReview()) {
                vm.markReviewAsked()
                delay(1800)
                runCatching {
                    val manager = ReviewManagerFactory.create(activity)
                    manager.requestReviewFlow().addOnCompleteListener { task ->
                        if (task.isSuccessful) manager.launchReviewFlow(activity, task.result)
                    }
                }
            }
        }
        VictoryModal(
            g = g,
            victory = v,
            hasNext = vm.nextCaseKey() != null,
            onShare = {
                vm.shareText()?.let { text ->
                    val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, text) }
                    runCatching { context.startActivity(Intent.createChooser(send, context.getString(R.string.share_chooser))) }
                }
            },
            onNext = { vm.goNextCase() },
            onClose = { vm.closeVictory() },
        )
    }
}

@Composable
private fun HintButton(hints: Int, onClick: () -> Unit) {
    Box {
        CaseIconButton(Icons.Rounded.Lightbulb, stringResource(R.string.hint), onClick, tint = P.EspressoInk, background = P.BrassGold)
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(x = 4.dp, y = (-4).dp)
                .heightIn(min = 20.dp)
                .widthIn(min = 20.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(P.WaxCrimson)
                .border(1.dp, P.DossierSurface, RoundedCornerShape(10.dp))
                .padding(horizontal = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("$hints", style = CaseType.Caps.copy(color = P.DossierSurface, letterSpacing = 0.sp))
        }
    }
}

// ---------------------------------------------------------------------- board

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CaseBoard(g: GameUi, boardSize: Dp, onTap: (Int) -> Unit, onLongPress: (Int) -> Unit) {
    val n = g.puzzle.size
    val labelW = 18.dp
    val cellSize = (boardSize - labelW - 4.dp) / n
    val shake = remember { Animatable(0f) }
    LaunchedEffect(g.shakeTick) {
        if (g.shakeTick > 0) {
            shake.animateTo(0f, keyframes {
                durationMillis = 420
                -10f at 60; 9f at 130; -7f at 200; 5f at 270; -2f at 340; 0f at 420
            })
        }
    }
    val pulse = rememberInfiniteTransition(label = "hintPulse")
    val pulseAlpha by pulse.animateFloat(0.25f, 1f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "pa")
    val conflicts = g.verdict?.conflictCells.orEmpty()
    val killerCell = g.victory?.let { g.puzzle.solution[it.killer] }

    Column {
        // column letters
        Row(Modifier.padding(start = labelW + 2.dp)) {
            for (c in 0 until n) {
                Text(columnLabel(c), style = CaseType.Caps, textAlign = TextAlign.Center, modifier = Modifier.width(cellSize), maxLines = 1)
            }
        }
        Row {
            Column(Modifier.width(labelW).padding(top = 2.dp)) {
                for (r in 0 until n) {
                    Box(Modifier.width(labelW).height(cellSize), contentAlignment = Alignment.Center) {
                        Text("${r + 1}", style = CaseType.Caps, maxLines = 1)
                    }
                }
            }
            Box(
                Modifier
                    .size(cellSize * n + 4.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(P.EspressoInk)
                    .padding(2.dp),
            ) {
                Column {
                    for (r in 0 until n) Row {
                        for (c in 0 until n) {
                            val cell = r * n + c
                            val room = g.puzzle.rooms[cell]
                            val isConflict = cell in conflicts
                            val bg by animateColorAsState(
                                when {
                                    isConflict -> Color(0xFFF3C9C4)
                                    else -> P.RoomTints[room % P.RoomTints.size]
                                },
                                label = "cellBg",
                            )
                            Box(
                                Modifier
                                    .size(cellSize)
                                    .offset(x = if (isConflict) shake.value.dp else 0.dp)
                                    .background(bg)
                                    .combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onLongClick = { onLongPress(cell) },
                                        onClick = { onTap(cell) },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                CellContent(g, cell, cellSize)
                                if (g.hintCell == cell) {
                                    Box(Modifier.matchParentSize().padding(2.dp).alpha(pulseAlpha).border(3.dp, P.BrassGold, RoundedCornerShape(6.dp)))
                                }
                                if (killerCell == cell) {
                                    Box(Modifier.matchParentSize().padding(2.dp).border(3.dp, P.WaxCrimson, RoundedCornerShape(6.dp)))
                                }
                            }
                        }
                    }
                }
                // grid hairlines + thick room walls
                Canvas(Modifier.matchParentSize()) {
                    val cs = size.width / n
                    val hair = P.PaperHairline
                    val wall = P.EspressoInk
                    for (i in 1 until n) {
                        drawLine(hair, Offset(i * cs, 0f), Offset(i * cs, size.height), 1.dp.toPx())
                        drawLine(hair, Offset(0f, i * cs), Offset(size.width, i * cs), 1.dp.toPx())
                    }
                    val wallW = 3.dp.toPx()
                    for (r in 0 until n) for (c in 0 until n) {
                        val room = g.puzzle.rooms[r * n + c]
                        if (c < n - 1 && g.puzzle.rooms[r * n + c + 1] != room) {
                            drawLine(wall, Offset((c + 1) * cs, r * cs), Offset((c + 1) * cs, (r + 1) * cs), wallW, StrokeCap.Square)
                        }
                        if (r < n - 1 && g.puzzle.rooms[(r + 1) * n + c] != room) {
                            drawLine(wall, Offset(c * cs, (r + 1) * cs), Offset((c + 1) * cs, (r + 1) * cs), wallW, StrokeCap.Square)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CellContent(g: GameUi, cell: Int, cellSize: Dp) {
    val n = g.puzzle.size
    when {
        cell == g.puzzle.victimCell -> VictimBadge(size = cellSize * 0.7f)
        g.board.placements[cell] >= 0 -> {
            val s = g.board.placements[cell]
            key(cell, s) {
                val scale = remember { Animatable(if (g.popCell == cell) 0.3f else 1f) }
                LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 500f)) }
                SuspectAvatar(g.pack.suspects[s], Modifier.scale(scale.value), size = cellSize * 0.76f)
            }
        }
        g.board.eliminations[cell] -> {
            Canvas(Modifier.size(cellSize * 0.34f)) {
                val w = 2.2.dp.toPx()
                drawLine(P.MutedInk, Offset(0f, 0f), Offset(size.width, size.height), w, StrokeCap.Round)
                drawLine(P.MutedInk, Offset(size.width, 0f), Offset(0f, size.height), w, StrokeCap.Round)
            }
        }
        g.board.notes[cell] != 0 -> {
            val mask = g.board.notes[cell]
            val per = 3
            Column(Modifier.fillMaxSize().padding(3.dp), verticalArrangement = Arrangement.SpaceEvenly) {
                for (row in 0 until (n + per - 1) / per) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (k in 0 until per) {
                        val s = row * per + k
                        if (s >= n) { Spacer(Modifier.width(cellSize / 4)); continue }
                        val on = mask and (1 shl s) != 0
                        Text(
                            if (on) g.pack.suspects[s].initial.toString() else " ",
                            style = CaseType.Caps.copy(
                                color = Color(g.pack.suspects[s].colorArgb),
                                fontSize = (cellSize.value * 0.2f).coerceIn(8f, 12f).sp,
                                lineHeight = (cellSize.value * 0.22f).coerceIn(9f, 13f).sp,
                                letterSpacing = 0.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomLegend(g: GameUi) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (room in 0 until g.puzzle.size) {
            val isVictimRoom = room == g.puzzle.victimRoom
            Row(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(P.RoomTints[room % P.RoomTints.size])
                    .border(if (isVictimRoom) 1.5.dp else 1.dp, if (isVictimRoom) P.WaxCrimson else P.PaperHairline, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isVictimRoom) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(P.WaxCrimson))
                    Spacer(Modifier.width(5.dp))
                }
                Text(stringResource(g.pack.roomNameRes[room]), style = CaseType.Label.copy(color = P.EspressoInk), maxLines = 1)
            }
        }
    }
}

// ---------------------------------------------------------------------- tray

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToolTray(g: GameUi, vm: AppViewModel, onRestart: () -> Unit) {
    CaseCard(Modifier.fillMaxWidth(), background = P.DossierSurfaceAlt) {
        Column(Modifier.padding(10.dp)) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                g.pack.suspects.take(g.puzzle.size).forEach { s ->
                    val selected = g.tool == Tool.SuspectTool(s.id)
                    val placed = g.board.cellOf(s.id) >= 0
                    SuspectChip(
                        name = s.shortName,
                        selected = selected,
                        placed = placed,
                        onClick = { vm.selectTool(Tool.SuspectTool(s.id)) },
                    ) { SuspectAvatar(s, size = 26.dp, dimmed = placed && !selected) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TrayButton(Icons.Rounded.Close, stringResource(R.string.tool_eliminate), g.tool == Tool.Eliminate, Modifier.weight(1f)) { vm.selectTool(Tool.Eliminate) }
                TrayButton(Icons.Rounded.Edit, stringResource(R.string.tool_notes), g.notesMode, Modifier.weight(1f)) { vm.toggleNotes() }
                TrayButton(Icons.AutoMirrored.Rounded.Undo, stringResource(R.string.undo), false, Modifier.weight(1f), enabled = g.undo.isNotEmpty()) { vm.undo() }
                TrayButton(Icons.Rounded.Refresh, stringResource(R.string.restart), false, Modifier.weight(1f)) { onRestart() }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.placed_count, g.board.placedCount, g.puzzle.size),
                style = CaseType.Label,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SuspectChip(name: String, selected: Boolean, placed: Boolean, onClick: () -> Unit, avatar: @Composable () -> Unit) {
    val border by animateColorAsState(if (selected) P.BrassGold else P.EspressoInk.copy(alpha = 0.5f), label = "chipBorder")
    val scale by androidx.compose.animation.core.animateFloatAsState(if (selected) 1.05f else 1f, spring(dampingRatio = 0.5f), label = "chipScale")
    Row(
        Modifier
            .scale(scale)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) P.BrassLight else P.DossierSurface)
            .border(if (selected) 2.5.dp else 1.dp, border, RoundedCornerShape(20.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 4.dp, end = 10.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        avatar()
        Spacer(Modifier.width(6.dp))
        Text(name, style = CaseType.Label.copy(color = if (placed && !selected) P.MutedInk else P.EspressoInk), maxLines = 1)
        if (placed) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.Check, null, tint = P.DetectiveEmerald, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun TrayButton(icon: ImageVector, label: String, active: Boolean, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val bg by animateColorAsState(if (active) P.EspressoInk else P.DossierSurface, label = "trayBg")
    val fg = if (active) P.BrassLight else P.EspressoInk
    Column(
        modifier
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, P.EspressoInk, RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, style = CaseType.Label.copy(color = fg, fontSize = 12.sp), maxLines = 2, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
    }
}

// ---------------------------------------------------------------------- clues

@Composable
private fun ClueRow(index: Int, text: String, checked: Boolean, failed: Boolean, onClick: () -> Unit) {
    val alpha by androidx.compose.animation.core.animateFloatAsState(if (checked) 0.45f else 1f, label = "clueAlpha")
    val border = when { failed -> P.WaxCrimson; else -> P.PaperHairline }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (failed) Color(0xFFF7E3E0) else P.DossierSurface)
            .border(if (failed) 1.5.dp else 1.dp, border, RoundedCornerShape(12.dp))
            .clickable(role = Role.Checkbox, onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text("#${index + 1}", style = CaseType.Caps.copy(color = if (failed) P.WaxCrimson else P.BrassGold), modifier = Modifier.width(30.dp).padding(top = 3.dp))
        Text(
            text,
            style = CaseType.Body.copy(textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None),
            modifier = Modifier.weight(1f).alpha(alpha),
        )
    }
}

// ---------------------------------------------------------------------- modals

@Composable
private fun HintModal(
    hints: Int,
    buyPrice: String,
    onUse: () -> Unit,
    onBuy: () -> Unit,
    onDismiss: () -> Unit,
) {
    CaseModal(title = stringResource(R.string.hint_title), onDismiss = onDismiss, headerColor = P.BrassGold, header = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            HintBulb(Modifier.size(30.dp))
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.hint_title), style = CaseType.Heading)
        }
    }, actions = {
        if (hints > 0) {
            CaseButton(stringResource(R.string.hint_use, hints), onClick = onUse, style = CaseButtonStyle.Brass, modifier = Modifier.fillMaxWidth())
        } else {
            CaseButton(stringResource(R.string.hint_buy, buyPrice), onClick = onBuy, style = CaseButtonStyle.Brass, modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(10.dp))
        CaseButton(stringResource(R.string.close), onClick = onDismiss, style = CaseButtonStyle.Ivory, modifier = Modifier.fillMaxWidth())
    }) {
        Text(stringResource(R.string.hint_body), style = CaseType.Body)
        if (hints == 0) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.hint_none), style = CaseType.BodyMedium.copy(color = P.WaxCrimson))
        }
    }
}

@Composable
private fun VictoryModal(
    g: GameUi,
    victory: Victory,
    hasNext: Boolean,
    onShare: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val killer = g.pack.suspects[victory.killer]
    CaseModal(
        title = stringResource(R.string.case_closed),
        onDismiss = onClose,
        dismissible = false,
        headerColor = P.DossierSurfaceAlt,
        header = {
            Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                WaxSealStamp(Modifier.size(140.dp), label = stringResource(R.string.case_closed), animate = true)
            }
        },
        actions = {
            CaseButton(stringResource(R.string.share), onClick = onShare, style = CaseButtonStyle.Ivory, icon = Icons.Rounded.Share, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            if (hasNext) {
                CaseButton(stringResource(R.string.next_case), onClick = onNext, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
            }
            CaseButton(
                stringResource(R.string.back_to_files),
                onClick = onClose,
                style = if (hasNext) CaseButtonStyle.Ghost else CaseButtonStyle.Crimson,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SuspectAvatar(killer, size = 52.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.label_killer).uppercase(), style = CaseType.Caps.copy(color = P.WaxCrimson))
                Text(
                    stringResource(R.string.victory_killer, killer.name, stringResource(g.pack.roomNameRes[victory.killerRoom])),
                    style = CaseType.Heading,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat(stringResource(R.string.victory_time), formatTime(victory.seconds), Modifier.weight(1f))
            Stat(stringResource(R.string.victory_hints), "${victory.hints}", Modifier.weight(1f))
            victory.streak?.let { Stat(stringResource(R.string.victory_streak), "$it", Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .background(P.DossierSurfaceAlt)
            .border(1.dp, P.PaperHairline, RoundedCornerShape(10.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label.uppercase(), style = CaseType.Caps, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(value, style = CaseType.Title.copy(fontFeatureSettings = "tnum"), maxLines = 1)
    }
}
