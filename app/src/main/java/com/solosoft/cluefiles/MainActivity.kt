package com.solosoft.cluefiles

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solosoft.cluefiles.core.theme.CasePalette
import com.solosoft.cluefiles.core.theme.CaseTheme
import com.solosoft.cluefiles.core.theme.CaseToast
import com.solosoft.cluefiles.ui.AppViewModel
import com.solosoft.cluefiles.ui.GameScreen
import com.solosoft.cluefiles.ui.HomeScreen
import com.solosoft.cluefiles.ui.HowToPlayModal
import com.solosoft.cluefiles.ui.PackScreen
import com.solosoft.cluefiles.ui.Screen
import com.solosoft.cluefiles.ui.SettingsScreen
import com.solosoft.cluefiles.ui.ShopScreen

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ClueFilesApp
        lifecycle.addObserver(LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) vm.persistGame()
            if (event == Lifecycle.Event.ON_RESUME) app.billing.refresh()
        })
        setContent {
            CaseTheme {
                val stack by vm.stack.collectAsStateWithLifecycle()
                val toast by vm.toast.collectAsStateWithLifecycle()
                val tutorial by vm.showTutorial.collectAsStateWithLifecycle()
                BackHandler(enabled = stack.size > 1) { vm.back() }
                Box(Modifier.fillMaxSize().background(CasePalette.ParchmentBg)) {
                    AnimatedContent(
                        targetState = stack.last(),
                        transitionSpec = {
                            val forward = stack.size >= 2 && stack.last() == targetState
                            (fadeIn() + slideInHorizontally { if (forward) it / 6 else -it / 6 }) togetherWith
                                (fadeOut() + slideOutHorizontally { if (forward) -it / 6 else it / 6 })
                        },
                        label = "nav",
                    ) { screen ->
                        when (screen) {
                            Screen.Home -> HomeScreen(vm)
                            is Screen.Pack -> PackScreen(vm, screen.packId)
                            is Screen.Game -> GameScreen(vm)
                            Screen.Shop -> ShopScreen(vm)
                            Screen.Settings -> SettingsScreen(vm)
                        }
                    }
                    CaseToast(toast, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
                    if (tutorial) HowToPlayModal(onDismiss = vm::dismissTutorial)
                }
                LaunchedEffect(Unit) { }
            }
        }
    }
}
