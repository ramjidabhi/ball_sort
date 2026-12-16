package com.colorflow.watersort

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colorflow.watersort.ads.AdManager
import com.colorflow.watersort.audio.AudioManager
import com.colorflow.watersort.core.GameConfig
import com.colorflow.watersort.levels.LevelManager
import com.colorflow.watersort.save.SaveManager
import com.colorflow.watersort.ui.components.BrandLogoEmblem
import com.colorflow.watersort.ui.screens.GameplayScreen
import com.colorflow.watersort.ui.screens.HomeScreen
import com.colorflow.watersort.ui.screens.LevelSelectScreen
import com.colorflow.watersort.ui.screens.SanctuaryScreen
import com.colorflow.watersort.ui.screens.SettingsScreen
import com.colorflow.watersort.ui.screens.ShopScreen
import com.colorflow.watersort.ui.theme.AppTokens
import kotlinx.coroutines.delay

enum class AppScreen {
    HOME, LEVEL_SELECT, GAMEPLAY, SHOP, SANCTUARY, SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        SaveManager.init(this)
        LevelManager.ensureLoaded(this)
        AudioManager.init(this)
        AdManager.init(this)

        setContent {
            ColorFlowApp()
        }
    }

    override fun onPause() {
        super.onPause()
        SaveManager.saveGame()
        AudioManager.onPause()
    }

    override fun onResume() {
        super.onResume()
        AudioManager.onResume()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) {
            AudioManager.release()
        }
    }
}

@Composable
private fun ColorFlowApp() {
    val backStack = remember { mutableStateListOf(AppScreen.HOME) }
    var selectedLevelId by remember { mutableIntStateOf(SaveManager.current.currentLevel) }
    var isDailyMode by remember { mutableStateOf(false) }
    var isBlitzMode by remember { mutableStateOf(false) }
    var toastMsg by remember { mutableStateOf<String?>(null) }
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(550L)
        showSplash = false
    }

    LaunchedEffect(toastMsg) {
        if (toastMsg != null) {
            delay(1900L)
            toastMsg = null
        }
    }

    fun navigateTo(screen: AppScreen) {
        if (backStack.lastOrNull() != screen) {
            backStack.add(screen)
        }
    }

    fun goBack() {
        if (backStack.size > 1) {
            backStack.removeAt(backStack.lastIndex)
        }
    }

    val currentScreen = backStack.lastOrNull() ?: AppScreen.HOME

    BackHandler(enabled = backStack.size > 1) {
        goBack()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = currentScreen,
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
            },
            label = "screenTransition"
        ) { screen ->
            when (screen) {
                AppScreen.HOME -> HomeScreen(
                    onPlayLevel = { lvl ->
                        selectedLevelId = lvl
                        isDailyMode = false
                        isBlitzMode = false
                        navigateTo(AppScreen.GAMEPLAY)
                    },
                    onPlayDailyChallenge = {
                        isDailyMode = true
                        isBlitzMode = false
                        navigateTo(AppScreen.GAMEPLAY)
                    },
                    onPlayBlitz = {
                        isDailyMode = false
                        isBlitzMode = true
                        navigateTo(AppScreen.GAMEPLAY)
                    },
                    onOpenLevels = { navigateTo(AppScreen.LEVEL_SELECT) },
                    onOpenShop = { navigateTo(AppScreen.SHOP) },
                    onOpenSanctuary = { navigateTo(AppScreen.SANCTUARY) },
                    onOpenSettings = { navigateTo(AppScreen.SETTINGS) },
                    onToast = { toastMsg = it }
                )

                AppScreen.LEVEL_SELECT -> LevelSelectScreen(
                    onBack = { goBack() },
                    onSelectLevel = { lvl ->
                        selectedLevelId = lvl
                        isDailyMode = false
                        isBlitzMode = false
                        navigateTo(AppScreen.GAMEPLAY)
                    }
                )

                AppScreen.GAMEPLAY -> GameplayScreen(
                    initialLevelId = selectedLevelId,
                    isDailyChallenge = isDailyMode,
                    isBlitzMode = isBlitzMode,
                    onLevelChanged = { newLvl -> selectedLevelId = newLvl },
                    onBackHome = {
                        backStack.clear()
                        backStack.add(AppScreen.HOME)
                    },
                    onOpenSettings = { navigateTo(AppScreen.SETTINGS) },
                    onToast = { toastMsg = it }
                )

                AppScreen.SHOP -> ShopScreen(
                    onBack = { goBack() },
                    onToast = { toastMsg = it }
                )

                AppScreen.SANCTUARY -> SanctuaryScreen(
                    onBack = { goBack() },
                    onToast = { toastMsg = it }
                )

                AppScreen.SETTINGS -> SettingsScreen(
                    onBack = { goBack() },
                    onToast = { toastMsg = it }
                )
            }
        }

        AnimatedVisibility(
            visible = toastMsg != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(bottom = 84.dp, start = 24.dp, end = 24.dp)
        ) {
            Surface(
                color = Color(0xF0131A2E),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, AppTokens.BorderStrong),
                shadowElevation = 8.dp
            ) {
                Text(
                    text = toastMsg ?: "",
                    color = AppTokens.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(320))
        ) {
            val theme = GameConfig.THEMES[SaveManager.current.selectedTheme] ?: GameConfig.THEMES.values.first()
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(theme.topColor, theme.bottomColor))),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    BrandLogoEmblem(size = 96.dp, accent = theme.accent)
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "COLOR FLOW",
                        fontSize = 28.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = AppTokens.TextPrimary,
                        letterSpacing = 2.5.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "BALL SORT PUZZLE",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.accent,
                        letterSpacing = 2.6.sp
                    )
                }
            }
        }
    }
}
