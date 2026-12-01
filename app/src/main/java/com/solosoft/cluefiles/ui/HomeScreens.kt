package com.solosoft.cluefiles.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solosoft.cluefiles.BuildConfig
import com.solosoft.cluefiles.ClueFilesApp
import com.solosoft.cluefiles.R
import com.solosoft.cluefiles.core.billing.Products
import com.solosoft.cluefiles.core.theme.CaseButton
import com.solosoft.cluefiles.core.theme.CaseButtonStyle
import com.solosoft.cluefiles.core.theme.CaseCard
import com.solosoft.cluefiles.core.theme.CaseIconButton
import com.solosoft.cluefiles.core.theme.CaseModal
import com.solosoft.cluefiles.core.theme.CaseSectionLabel
import com.solosoft.cluefiles.core.theme.CaseTag
import com.solosoft.cluefiles.core.theme.CaseToggle
import com.solosoft.cluefiles.core.theme.CaseTopBar
import com.solosoft.cluefiles.core.theme.CaseType
import com.solosoft.cluefiles.core.theme.WaxSealStamp
import com.solosoft.cluefiles.game.data.CaseLibrary
import com.solosoft.cluefiles.game.model.CasePack
import com.solosoft.cluefiles.core.theme.CasePalette as P

fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

// ====================================================================== HOME

@Composable
fun HomeScreen(vm: AppViewModel) {
    val solved by vm.solved.collectAsStateWithLifecycle()
    val billing by vm.billingState.collectAsStateWithLifecycle()
    val daily by vm.daily.collectAsStateWithLifecycle()
    val today = vm.today()
    val dailyKey = "daily:$today"
    val dailySolved = dailyKey in solved
    val dailyDiff = CaseLibrary.dailyDifficulty(today)
    val streak = remember(daily, solved) { vm.visibleStreak() }
    var lockedPack by remember { mutableStateOf<CasePack?>(null) }

    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 18.dp),
        ) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                WaxSealStamp(Modifier.size(54.dp), rotation = -8f)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_subtitle).uppercase(), style = CaseType.Caps.copy(color = P.WaxCrimson))
                    Text(stringResource(R.string.home_title), style = CaseType.Hero)
                }
                CaseIconButton(Icons.Rounded.ShoppingBag, stringResource(R.string.shop), { vm.navigate(Screen.Shop) })
                Spacer(Modifier.width(8.dp))
                CaseIconButton(Icons.Rounded.Settings, stringResource(R.string.settings), { vm.navigate(Screen.Settings) })
            }
            Spacer(Modifier.height(18.dp))

            // Daily Mystery
            CaseCard(Modifier.fillMaxWidth(), background = P.MidnightSlate, borderColor = P.EspressoInk) {
                Column(Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.daily_title).uppercase(), style = CaseType.Caps.copy(color = P.BrassGold))
                            Text(
                                stringResource(R.string.daily_number, CaseLibrary.dailyNumber(today)),
                                style = CaseType.Title.copy(color = P.DossierSurface),
                            )
                            Text(
                                stringResource(difficultyLabel(dailyDiff)) + " · " + stringResource(R.string.grid_size, dailyDiff.size),
                                style = CaseType.Label.copy(color = P.PaperHairline),
                            )
                        }
                        if (dailySolved) WaxSealStamp(Modifier.size(64.dp), label = null, color = P.DetectiveEmerald)
                    }
                    Spacer(Modifier.height(12.dp))
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StreakPill(Icons.Rounded.LocalFireDepartment, stringResource(R.string.daily_streak, streak), P.BrassGold)
                        StreakPill(null, stringResource(R.string.daily_best, daily.best), P.PaperHairline)
                    }
                    Spacer(Modifier.height(14.dp))
                    if (dailySolved) {
                        Text(stringResource(R.string.daily_solved), style = CaseType.BodyMedium.copy(color = P.DossierSurface))
                    } else {
                        CaseButton(
                            text = stringResource(if (vm.hasProgress(dailyKey)) R.string.daily_continue else R.string.daily_play),
                            onClick = vm::openDaily,
                            style = CaseButtonStyle.Brass,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Spacer(Modifier.height(22.dp))
            CaseSectionLabel(stringResource(R.string.packs_title))
            Spacer(Modifier.height(12.dp))
            CaseLibrary.packs.forEach { pack ->
                val owned = billing.owns(pack.entitlement)
                val count = vm.solvedInPack(pack.id, solved)
                PackCard(
                    pack = pack,
                    owned = owned,
                    solvedCount = count,
                    price = pack.productId?.let { billing.price(it) },
                    onClick = { if (owned) vm.navigate(Screen.Pack(pack.id)) else lockedPack = pack },
                )
                Spacer(Modifier.height(14.dp))
            }
            CaseButton(
                text = stringResource(R.string.how_to_play),
                onClick = vm::openTutorial,
                style = CaseButtonStyle.Ivory,
                icon = Icons.Rounded.MenuBook,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(20.dp))
        }
        Spacer(Modifier.navigationBarsPadding())
    }

    lockedPack?.let { pack ->
        LockedPackModal(pack, billing.price(pack.productId!!), billing.price(Products.ALL_ACCESS),
            onShop = { lockedPack = null; vm.navigate(Screen.Shop) },
            onDismiss = { lockedPack = null },
            vm = vm,
        )
    }
}

@Composable
private fun StreakPill(icon: androidx.compose.ui.graphics.vector.ImageVector?, text: String, color: Color) {
    Row(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, color, RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = CaseType.Label.copy(color = color))
    }
}

@Composable
private fun PackCard(pack: CasePack, owned: Boolean, solvedCount: Int, price: String?, onClick: () -> Unit) {
    CaseCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Box(Modifier.fillMaxWidth().height(112.dp)) {
            PackBannerArt(pack.motif, Color(pack.accentArgb), Modifier.fillMaxSize(), locked = !owned)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x22141720), Color(0xE0141720)))),
            )
            Column(Modifier.align(Alignment.BottomStart).padding(14.dp)) {
                Text(stringResource(pack.nameRes), style = CaseType.Title.copy(color = P.DossierSurface), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (!owned) {
                Icon(Icons.Rounded.Lock, null, tint = P.DossierSurface, modifier = Modifier.align(Alignment.TopStart).padding(12.dp).size(22.dp))
            }
        }
        Column(Modifier.padding(14.dp)) {
            Text(stringResource(pack.taglineRes), style = CaseType.Body.copy(color = P.MutedInk))
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    ProgressBar(solvedCount / CaseLibrary.CASES_PER_PACK.toFloat())
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(R.string.pack_progress, solvedCount, CaseLibrary.CASES_PER_PACK), style = CaseType.Label)
                }
                Spacer(Modifier.width(12.dp))
                when {
                    pack.isFree -> CaseTag(stringResource(R.string.pack_free), P.DetectiveEmerald, filled = true)
                    owned -> CaseTag(stringResource(R.string.pack_owned), P.DetectiveEmerald)
                    else -> CaseTag(price ?: stringResource(R.string.pack_locked), P.WaxCrimson, filled = true)
                }
            }
        }
    }
}

@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier, color: Color = P.DetectiveEmerald) {
    Box(
        modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(P.DossierSurfaceAlt)
            .border(1.dp, P.PaperHairline, RoundedCornerShape(4.dp)),
    ) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f)).background(color))
    }
}

@Composable
private fun LockedPackModal(
    pack: CasePack,
    price: String,
    allAccessPrice: String,
    onShop: () -> Unit,
    onDismiss: () -> Unit,
    vm: AppViewModel,
) {
    val activity = LocalContext.current.findActivity()
    CaseModal(title = stringResource(pack.nameRes), onDismiss = onDismiss, actions = {
        CaseButton(stringResource(R.string.pack_unlock_price, price), onClick = { onDismiss(); vm.purchase(activity, pack.productId!!) }, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        CaseButton(stringResource(R.string.product_all_access) + " · " + allAccessPrice, onClick = { onDismiss(); vm.purchase(activity, Products.ALL_ACCESS) }, style = CaseButtonStyle.Brass, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        CaseButton(stringResource(R.string.open_shop), onClick = onShop, style = CaseButtonStyle.Ivory, modifier = Modifier.fillMaxWidth())
    }) {
        Box(Modifier.fillMaxWidth().height(96.dp).clip(RoundedCornerShape(10.dp))) {
            PackBannerArt(pack.motif, Color(pack.accentArgb), Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(12.dp))
        Text(stringResource(pack.taglineRes), style = CaseType.BodyMedium)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.pack_locked_body), style = CaseType.Body.copy(color = P.MutedInk))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            pack.suspects.forEach { SuspectAvatar(it, size = 34.dp) }
        }
    }
}

// ====================================================================== PACK

@Composable
fun PackScreen(vm: AppViewModel, packId: String) {
    val pack = CaseLibrary.pack(packId)
    val solved by vm.solved.collectAsStateWithLifecycle()
    val billing by vm.billingState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        CaseTopBar(
            title = stringResource(pack.nameRes),
            subtitle = stringResource(R.string.pack_progress, vm.solvedInPack(packId, solved), CaseLibrary.CASES_PER_PACK),
            onBack = { vm.back() },
            backLabel = stringResource(R.string.back),
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(100.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, P.EspressoInk, RoundedCornerShape(14.dp))) {
                PackBannerArt(pack.motif, Color(pack.accentArgb), Modifier.fillMaxSize())
                Row(Modifier.align(Alignment.BottomStart).padding(10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    pack.suspects.forEach { SuspectAvatar(it, size = 28.dp) }
                }
            }
            Spacer(Modifier.height(16.dp))
            val groups = listOf(
                0 until CaseLibrary.ROOKIE_COUNT,
                CaseLibrary.ROOKIE_COUNT until CaseLibrary.ROOKIE_COUNT + CaseLibrary.DETECTIVE_COUNT,
                CaseLibrary.ROOKIE_COUNT + CaseLibrary.DETECTIVE_COUNT until CaseLibrary.CASES_PER_PACK,
            )
            groups.forEach { range ->
                val diff = CaseLibrary.difficultyFor(range.first)
                CaseSectionLabel(stringResource(difficultyLabel(diff)) + " · " + stringResource(R.string.grid_size, diff.size))
                Spacer(Modifier.height(10.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 4,
                ) {
                    range.forEach { index ->
                        val key = "$packId:$index"
                        val unlocked = vm.caseUnlocked(packId, index, solved)
                        CaseTile(
                            number = index + 1,
                            solved = key in solved,
                            inProgress = vm.hasProgress(key),
                            unlocked = unlocked,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                if (unlocked) vm.openCase(key) else vm.showToast(context.getString(R.string.case_locked_toast))
                            },
                        )
                    }
                    // pad last row so tiles keep equal widths
                    val rem = range.count() % 4
                    if (rem != 0) repeat(4 - rem) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(18.dp))
            }
        }
        Spacer(Modifier.navigationBarsPadding())
    }
}

@Composable
private fun CaseTile(number: Int, solved: Boolean, inProgress: Boolean, unlocked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    CaseCard(
        modifier.heightIn(min = 76.dp),
        background = when {
            solved -> P.DossierSurface
            unlocked -> P.DossierSurface
            else -> P.DossierSurfaceAlt
        },
        borderColor = if (inProgress) P.BrassGold else P.EspressoInk.copy(alpha = 0.7f),
        onClick = onClick,
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(6.dp), contentAlignment = Alignment.Center) {
            Text(
                "%02d".format(number),
                style = CaseType.Title.copy(color = if (unlocked) P.EspressoInk else P.MutedInk.copy(alpha = 0.6f)),
                textAlign = TextAlign.Center,
            )
            when {
                solved -> WaxSealStamp(Modifier.align(Alignment.BottomEnd).size(26.dp), color = P.DetectiveEmerald)
                !unlocked -> Icon(Icons.Rounded.Lock, null, tint = P.MutedInk, modifier = Modifier.align(Alignment.BottomEnd).size(16.dp))
                inProgress -> Box(Modifier.align(Alignment.BottomEnd).size(10.dp).clip(RoundedCornerShape(5.dp)).background(P.BrassGold))
            }
            if (solved) Icon(Icons.Rounded.Check, null, tint = P.DossierSurface, modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp).size(16.dp))
        }
    }
}

// ====================================================================== SHOP

@Composable
fun ShopScreen(vm: AppViewModel) {
    val billing by vm.billingState.collectAsStateWithLifecycle()
    val hints by vm.hints.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()
    Column(Modifier.fillMaxSize()) {
        CaseTopBar(
            title = stringResource(R.string.shop_title),
            subtitle = stringResource(R.string.shop_subtitle),
            onBack = { vm.back() },
            backLabel = stringResource(R.string.back),
        )
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
        ) {
            ProductRow(
                title = stringResource(R.string.product_all_access),
                desc = stringResource(R.string.product_all_access_desc),
                price = billing.price(Products.ALL_ACCESS),
                owned = billing.allAccess,
                highlight = true,
                onBuy = { vm.purchase(activity, Products.ALL_ACCESS) },
            ) { WaxSealStamp(Modifier.size(46.dp), color = P.BrassGold) }
            ProductRow(
                title = stringResource(R.string.product_hints),
                desc = stringResource(R.string.hints_count, hints) + " · " + stringResource(R.string.product_hints_desc),
                price = billing.price(Products.HINTS_25),
                owned = false,
                onBuy = { vm.purchase(activity, Products.HINTS_25) },
            ) { HintBulb(Modifier.size(46.dp)) }
            CaseLibrary.packs.filter { !it.isFree }.forEach { pack ->
                ProductRow(
                    title = stringResource(pack.nameRes),
                    desc = stringResource(R.string.product_pack_desc),
                    price = billing.price(pack.productId!!),
                    owned = billing.owns(pack.entitlement),
                    onBuy = { vm.purchase(activity, pack.productId) },
                ) {
                    Box(Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)).border(1.dp, P.EspressoInk, RoundedCornerShape(10.dp))) {
                        PackBannerArt(pack.motif, Color(pack.accentArgb), Modifier.fillMaxSize())
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            CaseButton(stringResource(R.string.restore_purchases), onClick = vm::restorePurchases, style = CaseButtonStyle.Ivory, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ProductRow(
    title: String,
    desc: String,
    price: String,
    owned: Boolean,
    onBuy: () -> Unit,
    highlight: Boolean = false,
    art: @Composable () -> Unit,
) {
    CaseCard(
        Modifier.fillMaxWidth().padding(bottom = 12.dp),
        borderColor = if (highlight) P.BrassGold else P.EspressoInk.copy(alpha = 0.85f),
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                art()
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = CaseType.Heading)
                    Text(desc, style = CaseType.Body.copy(color = P.MutedInk))
                }
            }
            Spacer(Modifier.height(10.dp))
            if (owned) {
                CaseTag(stringResource(R.string.owned), P.DetectiveEmerald, filled = true, modifier = Modifier.align(Alignment.End))
            } else {
                CaseButton(
                    text = stringResource(R.string.buy) + " · " + price,
                    onClick = onBuy,
                    style = if (highlight) CaseButtonStyle.Brass else CaseButtonStyle.Crimson,
                    compact = true,
                    modifier = Modifier.align(Alignment.End).widthIn(min = 140.dp),
                )
            }
        }
    }
}

// ====================================================================== SETTINGS

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    Column(Modifier.fillMaxSize()) {
        CaseTopBar(title = stringResource(R.string.settings_title), onBack = { vm.back() }, backLabel = stringResource(R.string.back))
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .navigationBarsPadding(),
        ) {
            CaseCard(Modifier.fillMaxWidth()) {
                SettingRow(stringResource(R.string.setting_auto_eliminate), stringResource(R.string.setting_auto_eliminate_desc), settings.autoEliminate) {
                    vm.updateSettings(settings.copy(autoEliminate = it))
                }
                Divider()
                SettingRow(stringResource(R.string.setting_haptics), stringResource(R.string.setting_haptics_desc), settings.haptics) {
                    vm.updateSettings(settings.copy(haptics = it))
                }
                Divider()
                SettingRow(stringResource(R.string.setting_timer), stringResource(R.string.setting_timer_desc), settings.showTimer) {
                    vm.updateSettings(settings.copy(showTimer = it))
                }
            }
            Spacer(Modifier.height(16.dp))
            CaseButton(stringResource(R.string.how_to_play), onClick = vm::openTutorial, style = CaseButtonStyle.Ivory, icon = Icons.Rounded.MenuBook, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            CaseButton(stringResource(R.string.restore_purchases), onClick = vm::restorePurchases, style = CaseButtonStyle.Ivory, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            CaseButton(
                stringResource(R.string.privacy_policy),
                onClick = { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ClueFilesApp.PRIVACY_URL))) } },
                style = CaseButtonStyle.Ghost,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.version_label, BuildConfig.VERSION_NAME), style = CaseType.Label, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text(stringResource(R.string.contact), style = CaseType.Label, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(P.PaperHairline))
}

@Composable
private fun SettingRow(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = CaseType.BodyMedium)
            Text(desc, style = CaseType.Label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal))
        }
        Spacer(Modifier.width(12.dp))
        CaseToggle(checked, onChange)
    }
}

// ====================================================================== HOW TO PLAY

@Composable
fun HowToPlayModal(onDismiss: () -> Unit) {
    CaseModal(title = stringResource(R.string.how_to_play), onDismiss = onDismiss, actions = {
        CaseButton(stringResource(R.string.htp_got_it), onClick = onDismiss, modifier = Modifier.fillMaxWidth())
    }) {
        listOf(R.string.htp_1, R.string.htp_2, R.string.htp_3, R.string.htp_4, R.string.htp_5).forEachIndexed { i, res ->
            Row(Modifier.padding(bottom = 12.dp)) {
                Box(
                    Modifier.size(26.dp).clip(RoundedCornerShape(13.dp)).background(if (i == 4) P.WaxCrimson else P.EspressoInk),
                    contentAlignment = Alignment.Center,
                ) { Text("${i + 1}", style = CaseType.Label.copy(color = P.DossierSurface)) }
                Spacer(Modifier.width(12.dp))
                Text(stringResource(res), style = CaseType.Body, modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Small brass bulb icon used for hints. */
@Composable
fun HintBulb(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier.aspectRatio(1f)) {
        val r = size.minDimension / 2
        drawCircle(P.EspressoInk, r)
        drawCircle(P.BrassGold, r * 0.86f)
        drawCircle(P.BrassLight, r * 0.42f, center = center.copy(y = center.y - r * 0.12f))
        drawRect(P.EspressoInk, topLeft = androidx.compose.ui.geometry.Offset(center.x - r * 0.2f, center.y + r * 0.3f), size = androidx.compose.ui.geometry.Size(r * 0.4f, r * 0.22f))
    }
}
