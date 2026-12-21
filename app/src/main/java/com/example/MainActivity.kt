package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.AppScreen
import com.example.game.GameMode
import com.example.ui.GameViewModel
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.ImagePuzzleScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.OnboardingDialog
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.platformer.PlatformerScreen
import com.example.ui.theme.BlockverseTheme
import com.example.ui.theme.LocalVibeTheme
import com.example.ui.theme.themeById

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: GameViewModel = viewModel()
            val progress by vm.progress.collectAsStateWithLifecycle()
            val vibeTheme = remember(progress.selectedThemeId) { themeById(progress.selectedThemeId) }

            BlockverseTheme(
                vibeTheme = vibeTheme,
                highContrast = progress.settings.highContrastMode
            ) {
                BlockverseRoot(vm = vm)
            }
        }
    }
}

@Composable
private fun BlockverseRoot(vm: GameViewModel) {
    val screen by vm.screen.collectAsStateWithLifecycle()
    val progress by vm.progress.collectAsStateWithLifecycle()
    val session by vm.session.collectAsStateWithLifecycle()
    val particles by vm.particles.collectAsStateWithLifecycle()
    val shockwaves by vm.shockwaves.collectAsStateWithLifecycle()
    val lineSweeps by vm.lineSweeps.collectAsStateWithLifecycle()
    val floatingTexts by vm.floatingTexts.collectAsStateWithLifecycle()
    val shakeIntensity by vm.shakeIntensity.collectAsStateWithLifecycle()
    val toastBanner by vm.toastBanner.collectAsStateWithLifecycle()
    val showOnboarding by vm.showOnboarding.collectAsStateWithLifecycle()
    val theme = LocalVibeTheme.current

    val showBottomBar = screen in setOf(
        AppScreen.HOME,
        AppScreen.LEADERBOARD,
        AppScreen.PROFILE,
        AppScreen.SHOP
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(theme.bgTop, theme.bgBottom))
            )
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        containerColor = theme.boardOuter.copy(alpha = 0.94f),
                        contentColor = theme.onSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        val navItems = listOf(
                            Triple(AppScreen.HOME, "Home", Icons.Rounded.Home),
                            Triple(AppScreen.LEADERBOARD, "Ranks", Icons.Rounded.EmojiEvents),
                            Triple(AppScreen.PROFILE, "Profile", Icons.Rounded.Person),
                            Triple(AppScreen.SHOP, "Shop", Icons.Rounded.Storefront)
                        )
                        navItems.forEach { (dest, label, icon) ->
                            val selected = screen == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.navigateTo(dest) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = Color(0xFF061024),
                                    selectedTextColor = theme.primary,
                                    indicatorColor = theme.primary,
                                    unselectedIconColor = theme.onSurfaceMuted,
                                    unselectedTextColor = theme.onSurfaceMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .then(if (showBottomBar) Modifier.statusBarsPadding() else Modifier)
            ) {
                Crossfade(targetState = screen, label = "screen_fade") { cur ->
                    when (cur) {
                        AppScreen.SPLASH -> SplashScreen(
                            onEnter = { vm.finishSplash() },
                            onInstantPlay = {
                                vm.updateSettings { it.copy(hasSeenOnboarding = true) }
                                vm.startMode(GameMode.CLASSIC)
                            }
                        )
                        AppScreen.HOME -> MainMenuScreen(
                            progress = progress,
                            onPlayMode = { mode, advLvl, dur, challenge ->
                                vm.startMode(mode, advLvl, dur, challenge)
                            },
                            onOpenImagePuzzle = { vm.navigateTo(AppScreen.IMAGE_PUZZLE) },
                            onOpenPlatformer = { vm.navigateTo(AppScreen.PLATFORMER) },
                            onOpenSettings = { vm.navigateTo(AppScreen.SETTINGS) },
                            onOpenTutorial = { vm.openOnboarding() },
                            onOpenProfile = { vm.navigateTo(AppScreen.PROFILE) }
                        )
                        AppScreen.GAME -> GameplayScreen(
                            session = session,
                            progress = progress,
                            particles = particles,
                            shockwaves = shockwaves,
                            lineSweeps = lineSweeps,
                            floatingTexts = floatingTexts,
                            shakeIntensity = shakeIntensity,
                            onSelectTrayPiece = vm::selectTrayPiece,
                            onPlacePiece = vm::tryPlacePiece,
                            onCellTap = vm::handleCellTap,
                            onPowerUpClick = vm::activatePowerUp,
                            onPause = vm::togglePause,
                            onRestart = vm::restartCurrentMode,
                            onNextLevel = vm::nextAdventureLevel,
                            onToggleMute = { vm.updateSettings { it.copy(isMuted = !it.isMuted) } },
                            onExitHome = vm::exitToHome
                        )
                        AppScreen.PLATFORMER -> PlatformerScreen(
                            bestScore = progress.scoreHistory.filter { it.mode.startsWith("Sky Run") }.maxOfOrNull { it.score } ?: 0,
                            sound = vm.sound,
                            onStageReward = vm::recordPlatformerRun,
                            onExitHome = vm::exitToHome
                        )
                        AppScreen.IMAGE_PUZZLE -> ImagePuzzleScreen(
                            onSolved = vm::recordImagePuzzleSolved,
                            onBack = { vm.navigateTo(AppScreen.HOME) }
                        )
                        AppScreen.LEADERBOARD -> LeaderboardScreen(
                            progress = progress,
                            entriesAll = vm.leaderboard(friendsOnly = false),
                            entriesFriends = vm.leaderboard(friendsOnly = true)
                        )
                        AppScreen.PROFILE -> ProfileScreen(
                            progress = progress,
                            onUpdateUsername = vm::updateUsername,
                            onUpdateAvatar = vm::updateAvatar,
                            onBuyOrEquipAccessory = vm::buyOrEquipAccessory
                        )
                        AppScreen.SHOP -> ShopScreen(
                            progress = progress,
                            onSelectOrBuyTheme = vm::selectOrBuyTheme,
                            onSelectOrBuySkin = vm::selectOrBuySkin,
                            onBuyPowerUp = vm::buyPowerUp
                        )
                        AppScreen.SETTINGS -> SettingsScreen(
                            settings = progress.settings,
                            onUpdateSettings = vm::updateSettings,
                            onReplayTutorial = vm::openOnboarding,
                            onResetProgress = vm::resetAllProgress,
                            onBack = { vm.navigateTo(AppScreen.HOME) }
                        )
                    }
                }
            }
        }

        // Non-blocking toast banner
        AnimatedVisibility(
            visible = toastBanner != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(top = 12.dp, start = 20.dp, end = 20.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(theme.surfaceElevated)
                    .border(1.5.dp, theme.accent, RoundedCornerShape(18.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Text(
                    text = toastBanner.orEmpty(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
        }

        if (showOnboarding) {
            OnboardingDialog(onFinish = vm::dismissOnboarding)
        }
    }
}
