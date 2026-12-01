package com.blackholelab.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ScatterPlot
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.blackholelab.app.data.GuidedLessonId
import com.blackholelab.app.model.AppDestination
import com.blackholelab.app.playground.PhotonPlaygroundScreen
import com.blackholelab.app.playground.PlaygroundViewModel
import com.blackholelab.app.ui.BlackHoleViewModel
import com.blackholelab.app.ui.ExploreScreen
import com.blackholelab.app.ui.LearnScreen
import com.blackholelab.app.ui.theme.BlackHoleLabTheme
import com.blackholelab.app.ui.theme.CyanAccent
import com.blackholelab.app.ui.theme.CyanContainer
import com.blackholelab.app.ui.theme.DeepSurface
import com.blackholelab.app.ui.theme.MutedSlate
import com.blackholelab.app.ui.theme.SoftWhite
import com.blackholelab.app.ui.theme.SpaceBlack

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            BlackHoleLabTheme {
                BlackHoleLabApp()
            }
        }
    }
}

@Composable
private fun BlackHoleLabApp(
    exploreViewModel: BlackHoleViewModel = viewModel(),
    playgroundViewModel: PlaygroundViewModel = viewModel()
) {
    val uiState by exploreViewModel.uiState.collectAsState()

    val showBottomBar = uiState.destination != AppDestination.EXPLORE ||
        (uiState.uiVisible && uiState.activeSlider == null && !uiState.compare.isActive)

    Scaffold(
        containerColor = SpaceBlack,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = DeepSurface,
                    contentColor = SoftWhite
                ) {
                    NavigationBarItem(
                        selected = uiState.destination == AppDestination.EXPLORE,
                        onClick = { exploreViewModel.selectDestination(AppDestination.EXPLORE) },
                        icon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_explore)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CyanAccent,
                            selectedTextColor = CyanAccent,
                            indicatorColor = CyanContainer,
                            unselectedIconColor = MutedSlate,
                            unselectedTextColor = MutedSlate
                        )
                    )
                    NavigationBarItem(
                        selected = uiState.destination == AppDestination.PLAYGROUND,
                        onClick = { exploreViewModel.selectDestination(AppDestination.PLAYGROUND) },
                        icon = { Icon(Icons.Default.ScatterPlot, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_playground)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CyanAccent,
                            selectedTextColor = CyanAccent,
                            indicatorColor = CyanContainer,
                            unselectedIconColor = MutedSlate,
                            unselectedTextColor = MutedSlate
                        )
                    )
                    NavigationBarItem(
                        selected = uiState.destination == AppDestination.LEARN,
                        onClick = { exploreViewModel.selectDestination(AppDestination.LEARN) },
                        icon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                        label = { Text(stringResource(R.string.nav_learn)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CyanAccent,
                            selectedTextColor = CyanAccent,
                            indicatorColor = CyanContainer,
                            unselectedIconColor = MutedSlate,
                            unselectedTextColor = MutedSlate
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        val contentModifier = if (uiState.destination == AppDestination.EXPLORE && !showBottomBar) {
            Modifier.fillMaxSize()
        } else {
            Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        }

        Box(modifier = contentModifier) {
            when (uiState.destination) {
                AppDestination.EXPLORE -> ExploreScreen(
                    uiState = uiState,
                    viewModel = exploreViewModel
                )
                AppDestination.PLAYGROUND -> PhotonPlaygroundScreen(
                    exploreSpin = uiState.scene.physics.spin,
                    isCatchOrEscapeLesson = uiState.activeLesson == GuidedLessonId.CATCH_OR_ESCAPE,
                    onResetLesson = { playgroundViewModel.loadCatchOrEscapeLesson() },
                    onReturnToExplore = { exploreViewModel.exitLessonReturnToExplore() },
                    playgroundViewModel = playgroundViewModel
                )
                AppDestination.LEARN -> LearnScreen(
                    activePresetId = uiState.activePresetId,
                    onApplyPreset = { preset -> exploreViewModel.applyPreset(preset) },
                    onStartLessonMoveInnerEdge = { exploreViewModel.startLessonMoveInnerEdge() },
                    onStartLessonCatchOrEscape = {
                        playgroundViewModel.loadCatchOrEscapeLesson()
                        exploreViewModel.startLessonCatchOrEscape()
                    }
                )
            }
        }
    }
}
