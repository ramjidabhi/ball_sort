package com.colorflow.watersort.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.colorflow.watersort.ads.AdManager
import com.colorflow.watersort.ads.AdMobBannerBar
import com.colorflow.watersort.audio.AudioManager
import com.colorflow.watersort.core.GameConfig
import com.colorflow.watersort.economy.EconomyManager
import com.colorflow.watersort.generator.PuzzleGenerator
import com.colorflow.watersort.levels.LevelData
import com.colorflow.watersort.levels.LevelManager
import com.colorflow.watersort.puzzle.BottleData
import com.colorflow.watersort.puzzle.HintEngine
import com.colorflow.watersort.puzzle.MoveExecutor
import com.colorflow.watersort.puzzle.MovePair
import com.colorflow.watersort.puzzle.MoveValidator
import com.colorflow.watersort.puzzle.PuzzleState
import com.colorflow.watersort.puzzle.UndoManager
import com.colorflow.watersort.save.SaveManager
import com.colorflow.watersort.ui.components.BottleCanvas
import com.colorflow.watersort.ui.components.GlassCard
import com.colorflow.watersort.ui.components.PremiumAlertDialog
import com.colorflow.watersort.ui.components.PrimaryPillButton
import com.colorflow.watersort.ui.components.ThemedAmbientBackground
import com.colorflow.watersort.ui.theme.AppTokens
import com.google.android.play.core.review.ReviewManagerFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.random.Random

private data class ConfettiPiece(
    val xFrac: Float,
    val startYFrac: Float,
    val speed: Float,
    val drift: Float,
    val size: Float,
    val color: Color
)

@Composable
fun GameplayScreen(
    initialLevelId: Int,
    isDailyChallenge: Boolean,
    isBlitzMode: Boolean = false,
    onLevelChanged: (Int) -> Unit = {},
    onBackHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val save by SaveManager.state.collectAsState()
    val theme = GameConfig.THEMES[save.selectedTheme] ?: GameConfig.THEMES.values.first()
    val skinShape = GameConfig.BOTTLE_SKINS[save.selectedSkin]?.shape ?: "vial"

    var currentLevelId by remember { mutableIntStateOf(initialLevelId) }
    var levelData by remember { mutableStateOf<LevelData?>(null) }
    var puzzleState by remember { mutableStateOf<PuzzleState?>(null) }
    val undoManager = remember { UndoManager() }
    var renderTick by remember { mutableIntStateOf(0) }
    var freeUndosRemaining by remember { mutableIntStateOf(5) }

    var selectedIdx by remember { mutableIntStateOf(-1) }
    var isMovingBall by remember { mutableStateOf(false) }
    var movingFromIdx by remember { mutableIntStateOf(-1) }
    var movingToIdx by remember { mutableIntStateOf(-1) }
    var movingAmount by remember { mutableIntStateOf(0) }
    var movingColorId by remember { mutableIntStateOf(0) }
    val ballFlightAnim = remember { Animatable(0f) }
    val bottleTopCenters = remember { mutableStateMapOf<Int, Offset>() }

    var isCompleted by remember { mutableStateOf(false) }
    var winStars by remember { mutableIntStateOf(3) }
    var winReward by remember { mutableIntStateOf(0) }
    var winGems by remember { mutableIntStateOf(0) }

    var blitzTimeLeft by remember { mutableIntStateOf(GameConfig.BLITZ_START_SECONDS) }
    var blitzBoardsCleared by remember { mutableIntStateOf(0) }
    var blitzCoinsEarned by remember { mutableIntStateOf(0) }
    var isBlitzOver by remember { mutableStateOf(false) }
    var isAutoCompleting by remember { mutableStateOf(false) }

    val hiddenCounts = remember { mutableStateListOf<Int>() }
    var guidedMoves by remember { mutableStateOf<List<MovePair>>(emptyList()) }
    var guidedStep by remember { mutableIntStateOf(0) }
    var isSolvingHint by remember { mutableStateOf(false) }
    var showRateDialog by remember { mutableStateOf(false) }
    var showRestartConfirm by remember { mutableStateOf(false) }

    val confettiAnim = remember { Animatable(0f) }
    val confettiPieces = remember {
        val rng = Random(42)
        val palette = GameConfig.LIQUID_COLORS.take(8).map { it.color }
        List(52) {
            ConfettiPiece(
                xFrac = rng.nextFloat(),
                startYFrac = -rng.nextFloat() * 0.35f,
                speed = 0.65f + rng.nextFloat() * 0.7f,
                drift = (rng.nextFloat() - 0.5f) * 0.16f,
                size = 7f + rng.nextFloat() * 9f,
                color = palette[it % palette.size]
            )
        }
    }

    fun isMysteryLevel(lvlId: Int): Boolean =
        !isDailyChallenge && !isBlitzMode && lvlId >= GameConfig.MYSTERY_START_LEVEL && (lvlId % GameConfig.MYSTERY_INTERVAL_LEVELS == 0)

    fun initMysteryLayers(state: PuzzleState, lvlId: Int) {
        hiddenCounts.clear()
        val mystery = isMysteryLevel(lvlId)
        for (b in state.bottles) {
            if (mystery && !b.isEmpty() && !b.isCompleted() && b.layers.size > 1) {
                hiddenCounts.add(minOf(b.layers.size - 1, 2))
            } else {
                hiddenCounts.add(0)
            }
        }
    }

    fun syncMysteryLayers(state: PuzzleState) {
        while (hiddenCounts.size < state.bottles.size) hiddenCounts.add(0)
        for (i in state.bottles.indices) {
            hiddenCounts[i] = minOf(hiddenCounts[i], (state.bottles[i].layers.size - 1).coerceAtLeast(0))
        }
    }

    fun clearGuidedHint() {
        guidedMoves = emptyList()
        guidedStep = 0
    }

    fun activateGuidedHint(consumeFreeHint: Boolean) {
        val cur = puzzleState ?: return
        if (isSolvingHint) return
        isSolvingHint = true
        scope.launch {
            val guided = withContext(Dispatchers.Default) { HintEngine.getGuidedHint(cur) }
            isSolvingHint = false
            if (!guided.found || guided.moves.isEmpty()) {
                AudioManager.playSfx("invalid")
                onToast("No hint available from this state. Try Undo or +Tube.")
                return@launch
            }
            if (consumeFreeHint) {
                SaveManager.update {
                    it.copy(
                        hints = (it.hints - 1).coerceAtLeast(0),
                        totalHintsUsed = it.totalHintsUsed + 1
                    )
                }
            }
            AudioManager.playSfx("reward")
            guidedMoves = guided.moves
            guidedStep = 0
        }
    }

    fun loadLevel(lvlId: Int) {
        currentLevelId = lvlId
        if (!isDailyChallenge) onLevelChanged(lvlId)
        isCompleted = false
        isMovingBall = false
        movingFromIdx = -1
        movingToIdx = -1
        movingAmount = 0
        selectedIdx = -1
        freeUndosRemaining = 5
        isAutoCompleting = false
        clearGuidedHint()

        if (isBlitzMode) {
            puzzleState = null
            val seed = System.currentTimeMillis() + blitzBoardsCleared * 997L
            scope.launch {
                val gen = withContext(Dispatchers.Default) {
                    PuzzleGenerator.generateLevel(0, 5, 2, GameConfig.DEFAULT_BOTTLE_CAPACITY, "blitz", seed, 24)
                        ?: LevelManager.getLevel(((seed % 80).toInt().coerceAtLeast(0) + 11))
                }
                levelData = gen
                if (gen != null) {
                    val st = PuzzleState.fromConfig(gen.config, gen.capacity)
                    undoManager.clear()
                    puzzleState = st
                    initMysteryLayers(st, 0)
                    renderTick++
                }
            }
        } else if (isDailyChallenge) {
            puzzleState = null
            val today = SaveManager.getTodayDateKey()
            val seed = today.replace("-", "").toLongOrNull() ?: 20260101L
            scope.launch {
                val gen = withContext(Dispatchers.Default) {
                    PuzzleGenerator.generateLevel(0, 7, 2, GameConfig.DEFAULT_BOTTLE_CAPACITY, "daily", seed, 36)
                        ?: LevelManager.getLevel(((seed % 400).toInt() + 101))
                }
                levelData = gen
                if (gen != null) {
                    val st = PuzzleState.fromConfig(gen.config, gen.capacity)
                    undoManager.clear()
                    puzzleState = st
                    initMysteryLayers(st, 0)
                    renderTick++
                }
            }
        } else {
            val data = LevelManager.getLevel(lvlId)
            levelData = data
            if (data != null) {
                val active = SaveManager.current.activePuzzle
                val st = if (active != null && active.levelId == lvlId) {
                    val bottles = active.bottles.map { BottleData(active.capacity, it) }.toMutableList()
                    undoManager.restore(active.undoHistory)
                    PuzzleState(bottles, active.capacity, active.moveCount, active.extraBottlesAdded)
                } else {
                    undoManager.clear()
                    PuzzleState.fromConfig(data.config, data.capacity)
                }
                puzzleState = st
                initMysteryLayers(st, lvlId)
            }
        }
        renderTick++
    }

    fun triggerRestart(bypassConfirm: Boolean = false) {
        if (isMovingBall) return
        val cur = puzzleState
        if (!bypassConfirm && cur != null && cur.moveCount >= 6 && !isCompleted && !MoveValidator.isDeadlocked(cur)) {
            showRestartConfirm = true
            return
        }
        AudioManager.playSfx("click")
        if (!isDailyChallenge && !isBlitzMode) SaveManager.clearActivePuzzle()
        loadLevel(currentLevelId)
    }

    fun triggerUndo() {
        val cur = puzzleState ?: return
        if (isMovingBall || !undoManager.canUndo()) return
        if (freeUndosRemaining <= 0) {
            AdManager.showRewardedAd(
                activity = activity,
                onRewardEarned = {
                    freeUndosRemaining = 5
                    onToast("+5 Undos!")
                },
                onUnavailable = { onToast("Ad loading... please try again in a moment.") }
            )
            return
        }
        val res = undoManager.undo(cur)
        if (res.success) {
            freeUndosRemaining--
            AudioManager.playSfx("click")
            SaveManager.update { it.copy(totalUndosUsed = it.totalUndosUsed + 1) }
            if (!isDailyChallenge && !isBlitzMode) SaveManager.saveActivePuzzle(currentLevelId, cur, undoManager.serialize())
            clearGuidedHint()
            syncMysteryLayers(cur)
            renderTick++
        }
    }

    fun triggerAddTube() {
        val cur = puzzleState ?: return
        if (isMovingBall) return
        if (cur.extraBottlesAdded >= 2) {
            AudioManager.playSfx("invalid")
            onToast("Maximum 2 extra tubes per level.")
            return
        }
        val addTubeNow = {
            AudioManager.playSfx("reward")
            cur.addEmptyBottle()
            hiddenCounts.add(0)
            SaveManager.update { it.copy(totalExtraBottlesUsed = it.totalExtraBottlesUsed + 1) }
            if (!isDailyChallenge && !isBlitzMode) SaveManager.saveActivePuzzle(currentLevelId, cur, undoManager.serialize())
            renderTick++
        }
        if (SaveManager.current.extraBottles > 0) {
            SaveManager.update { it.copy(extraBottles = it.extraBottles - 1) }
            addTubeNow()
        } else {
            AdManager.showRewardedAd(
                activity = activity,
                onRewardEarned = { addTubeNow() },
                onUnavailable = {
                    if (EconomyManager.spendCoins(GameConfig.EXTRA_BOTTLE_COST)) {
                        addTubeNow()
                    } else {
                        onToast("Ad loading... please try again in a moment.")
                    }
                }
            )
        }
    }

    LaunchedEffect(initialLevelId, isDailyChallenge, isBlitzMode) {
        if (isBlitzMode) {
            blitzTimeLeft = GameConfig.BLITZ_START_SECONDS
            blitzBoardsCleared = 0
            blitzCoinsEarned = 0
            isBlitzOver = false
        }
        loadLevel(initialLevelId)
    }

    LaunchedEffect(isBlitzMode, isBlitzOver, puzzleState) {
        if (!isBlitzMode || isBlitzOver || puzzleState == null) return@LaunchedEffect
        while (blitzTimeLeft > 0 && !isBlitzOver) {
            delay(1000L)
            if (blitzTimeLeft > 0) {
                blitzTimeLeft--
                if (blitzTimeLeft == 0) {
                    isBlitzOver = true
                    AudioManager.playSfx(if (blitzBoardsCleared > 0) "victory" else "invalid")
                    SaveManager.recordBlitzRun(blitzBoardsCleared)
                }
            }
        }
    }

    fun handleWin(st: PuzzleState, data: LevelData) {
        if (isBlitzMode) {
            blitzBoardsCleared++
            blitzTimeLeft += GameConfig.BLITZ_BOARD_BONUS_SECONDS
            blitzCoinsEarned += GameConfig.BLITZ_BOARD_REWARD_COINS
            EconomyManager.addCoins(GameConfig.BLITZ_BOARD_REWARD_COINS)
            AudioManager.playSfx("victory")
            AudioManager.triggerHaptic(40L)
            onToast("Board Cleared! +${GameConfig.BLITZ_BOARD_BONUS_SECONDS}s  •  +${GameConfig.BLITZ_BOARD_REWARD_COINS} Coins")
            loadLevel(0)
            return
        }

        isCompleted = true
        clearGuidedHint()
        AudioManager.playSfx("victory")
        AudioManager.triggerHaptic(45L)

        if (!save.settings.lowEndGraphics) {
            scope.launch {
                confettiAnim.snapTo(0f)
                confettiAnim.animateTo(1f, tween(2400, easing = LinearEasing))
            }
        }

        val stars = when {
            st.moveCount <= data.moveTarget -> 3
            st.moveCount <= data.moveTarget + 6 -> 2
            else -> 1
        }
        winStars = stars

        if (isDailyChallenge) {
            val alreadyDone = SaveManager.isDailyChallengeCompletedToday()
            val reward = if (alreadyDone) 25 else GameConfig.DAILY_CHALLENGE_REWARD
            val gemsEarned = if (alreadyDone) 0 else 2
            winReward = reward
            winGems = gemsEarned
            SaveManager.recordDailyChallengeCompletion()
            EconomyManager.addCoins(reward)
            if (gemsEarned > 0) SaveManager.addGems(gemsEarned)
        } else {
            SaveManager.recordLevelCompletion(currentLevelId, st.moveCount, stars)
            val reward = EconomyManager.calculateLevelReward(stars)
            val gemsEarned = if (stars == 3) 1 else 0
            winReward = reward
            winGems = gemsEarned
            EconomyManager.addCoins(reward)
            if (gemsEarned > 0) SaveManager.addGems(gemsEarned)

            AdManager.maybeShowInterstitialOnLevelComplete(activity, currentLevelId)
            if (currentLevelId == GameConfig.IN_APP_REVIEW_TRIGGER_LEVEL && !SaveManager.current.inAppReviewPrompted) {
                SaveManager.update { it.copy(inAppReviewPrompted = true) }
                showRateDialog = true
            }
        }
    }

    fun triggerAutoFinish() {
        val st = puzzleState ?: return
        val data = levelData ?: return
        if (isCompleted || isBlitzOver || isMovingBall || isAutoCompleting) return
        if (!HintEngine.canAutoComplete(st)) return
        isAutoCompleting = true
        selectedIdx = -1
        clearGuidedHint()
        scope.launch {
            val res = withContext(Dispatchers.Default) { HintEngine.getGuidedHint(st) }
            if (!res.found || res.moves.isEmpty()) {
                isAutoCompleting = false
                return@launch
            }
            for (mv in res.moves) {
                if (isBlitzOver) break
                val exec = MoveExecutor.executeMove(st, mv.fromIdx, mv.toIdx)
                if (!exec.success) break
                AudioManager.playSfx("pour", 1.15f)
                syncMysteryLayers(st)
                renderTick++
                delay(95L)
            }
            isAutoCompleting = false
            if (st.isWon() && !isBlitzOver) {
                handleWin(st, data)
            }
        }
    }

    fun onTubeTapped(idx: Int) {
        val st = puzzleState ?: return
        val data = levelData ?: return
        if (isCompleted || isBlitzOver || isMovingBall || isAutoCompleting) return

        if (selectedIdx == -1) {
            if (st.bottles[idx].isEmpty() || st.bottles[idx].isCompleted()) {
                AudioManager.playSfx("invalid")
                return
            }
            selectedIdx = idx
            AudioManager.playSfx("select")
            return
        }

        if (selectedIdx == idx) {
            selectedIdx = -1
            AudioManager.playSfx("click")
            return
        }

        val fromIdx = selectedIdx
        val toIdx = idx
        selectedIdx = -1

        val check = MoveValidator.canPour(st, fromIdx, toIdx)
        if (!check.valid) {
            AudioManager.playSfx("invalid")
            AudioManager.triggerHaptic(30L)
            return
        }

        val topColorId = st.bottles[fromIdx].topColor()
        val wasDstCompleted = st.bottles[toIdx].isCompleted()

        isMovingBall = true
        movingFromIdx = fromIdx
        movingToIdx = toIdx
        movingColorId = topColorId
        AudioManager.playSfx("pour", 1.05f)
        AudioManager.triggerHaptic(18L)

        scope.launch {
            val res = MoveExecutor.executeMove(st, fromIdx, toIdx)
            if (res.success) {
                movingAmount = res.amount
                undoManager.recordMove(res.fromIdx, res.toIdx, res.colorId, res.amount)
                SaveManager.update { it.copy(totalMoves = it.totalMoves + 1) }
                if (!isDailyChallenge && !isBlitzMode) {
                    SaveManager.saveActivePuzzle(currentLevelId, st, undoManager.serialize())
                }
                syncMysteryLayers(st)
                renderTick++

                if (!save.settings.reducedAnimation) {
                    ballFlightAnim.snapTo(0f)
                    ballFlightAnim.animateTo(1f, tween(210, easing = LinearEasing))
                } else {
                    ballFlightAnim.snapTo(1f)
                }
            }

            movingFromIdx = -1
            movingToIdx = -1
            movingAmount = 0
            isMovingBall = false

            if (!wasDstCompleted && st.bottles[toIdx].isCompleted()) {
                AudioManager.playSfx("reward", 1.25f)
                AudioManager.triggerHaptic(32L)
                if (isBlitzMode && !isBlitzOver) {
                    blitzTimeLeft += GameConfig.BLITZ_TUBE_BONUS_SECONDS
                    onToast("+${GameConfig.BLITZ_TUBE_BONUS_SECONDS}s Tube Bonus!")
                }
            }

            if (st.isWon()) {
                handleWin(st, data)
            } else if (MoveValidator.isDeadlocked(st)) {
                clearGuidedHint()
                onToast("No moves left! Try Undo, Restart, or +Tube.")
            } else if (guidedMoves.isNotEmpty() && guidedStep < guidedMoves.size) {
                val expected = guidedMoves[guidedStep]
                if (expected.fromIdx == fromIdx && expected.toIdx == toIdx) {
                    guidedStep++
                    if (guidedStep >= guidedMoves.size) {
                        clearGuidedHint()
                    }
                } else {
                    activateGuidedHint(consumeFreeHint = false)
                }
            }
        }
    }

    val st = puzzleState
    val data = levelData
    val activeHintPair = if (guidedMoves.isNotEmpty() && guidedStep < guidedMoves.size) guidedMoves[guidedStep] else null

    ThemedAmbientBackground(theme = theme, lowEndGraphics = save.settings.lowEndGraphics) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Unified Glassmorphic Top HUD
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HudIconButton(
                        bg = AppTokens.cardSurface(theme),
                        borderColor = AppTokens.BorderSubtle,
                        onClick = {
                            AudioManager.playSfx("click")
                            onBackHome()
                        }
                    ) {
                        Icon(Icons.Rounded.Home, contentDescription = "Home", tint = AppTokens.TextPrimary, modifier = Modifier.size(20.dp))
                    }
                    HudIconButton(
                        bg = AppTokens.cardSurface(theme),
                        borderColor = AppTokens.BorderSubtle,
                        onClick = { triggerRestart() }
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Restart", tint = AppTokens.TextPrimary, modifier = Modifier.size(20.dp))
                    }
                }

                // Center Level & Moves Pill (or Blitz Timer)
                val blitzUrgent = isBlitzMode && blitzTimeLeft <= 10
                Surface(
                    color = if (blitzUrgent) AppTokens.Danger.copy(alpha = 0.25f) else AppTokens.cardSurface(theme),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (blitzUrgent) AppTokens.Danger else AppTokens.BorderSubtle)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                    ) {
                        if (isBlitzMode) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = if (blitzUrgent) AppTokens.Danger else AppTokens.Warning,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${blitzTimeLeft}s",
                                    color = if (blitzUrgent) Color(0xFFFFB8C8) else AppTokens.TextPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = "BLITZ • Cleared $blitzBoardsCleared",
                                color = AppTokens.TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Text(
                                text = if (isDailyChallenge) "DAILY CHALLENGE" else "LEVEL $currentLevelId",
                                color = AppTokens.TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            )
                            val moveTxt = if (data != null && !isDailyChallenge) {
                                "Moves ${st?.moveCount ?: 0}/${data.moveTarget}"
                            } else {
                                "Moves ${st?.moveCount ?: 0}"
                            }
                            Text(
                                text = moveTxt,
                                color = AppTokens.TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val canUndoNow = undoManager.canUndo()
                    HudIconButton(
                        bg = if (canUndoNow && freeUndosRemaining > 0) theme.accent.copy(alpha = 0.22f) else AppTokens.cardSurface(theme),
                        borderColor = if (canUndoNow && freeUndosRemaining > 0) theme.accent.copy(alpha = 0.5f) else AppTokens.BorderSubtle,
                        onClick = { triggerUndo() }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo",
                                tint = if (canUndoNow) AppTokens.TextPrimary else AppTokens.TextMuted,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(2.dp))
                            if (freeUndosRemaining > 0) {
                                Text(
                                    "$freeUndosRemaining",
                                    color = if (canUndoNow) AppTokens.TextPrimary else AppTokens.TextMuted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(Icons.Rounded.PlayCircle, contentDescription = "Watch Ad for Undos", tint = AppTokens.Gold, modifier = Modifier.size(14.dp))
                            }
                        }
                    }

                    HudIconButton(
                        bg = AppTokens.Info.copy(alpha = 0.22f),
                        borderColor = AppTokens.Info.copy(alpha = 0.5f),
                        onClick = { triggerAddTube() }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = AppTokens.TextPrimary, modifier = Modifier.size(14.dp))
                            Icon(Icons.Rounded.Science, contentDescription = "Add Tube", tint = AppTokens.TextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Tube Completion Progress Bar
            if (st != null) {
                val totalBalls = st.bottles.sumOf { it.layers.size }
                val totalColors = (totalBalls / st.capacity.coerceAtLeast(1)).coerceAtLeast(1)
                val solvedTubes = st.bottles.count { it.isCompleted() }
                val progressTarget = (solvedTubes.toFloat() / totalColors.toFloat()).coerceIn(0f, 1f)
                val animatedProgress by animateFloatAsState(
                    targetValue = progressTarget,
                    animationSpec = tween(260),
                    label = "tubeProgress"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .background(Color(0x1FFFFFFF), RoundedCornerShape(3.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(animatedProgress)
                                .height(6.dp)
                                .background(
                                    Brush.horizontalGradient(listOf(theme.accent, Color(0xFF7CF5D0))),
                                    RoundedCornerShape(3.dp)
                                )
                        )
                    }
                    Text(
                        text = "$solvedTubes/$totalColors Sorted",
                        color = AppTokens.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Guided Hint / Deadlock / Mystery Banner
            val isDeadlockedNow = st != null && MoveValidator.isDeadlocked(st)
            val bannerMsg = when {
                isSolvingHint -> "Calculating full level guide..."
                activeHintPair != null ->
                    "Guide (${guidedStep + 1}/${guidedMoves.size}): Tube ${activeHintPair.fromIdx + 1} → Tube ${activeHintPair.toIdx + 1}"
                isDeadlockedNow -> "No moves left!"
                !data?.tutorialHint.isNullOrEmpty() -> data?.tutorialHint ?: ""
                isMysteryLevel(currentLevelId) -> "Mystery Level: Sort top balls to reveal ? balls!"
                else -> ""
            }
            AnimatedVisibility(visible = bannerMsg.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    color = if (isDeadlockedNow) AppTokens.Danger.copy(alpha = 0.2f) else AppTokens.cardSurface(theme),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (isDeadlockedNow) AppTokens.Danger.copy(alpha = 0.55f) else theme.accent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp)
                ) {
                    if (isDeadlockedNow) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = bannerMsg,
                                color = Color(0xFFFFB8C8),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (undoManager.canUndo()) {
                                    DeadlockActionChip("Undo", AppTokens.Info) { triggerUndo() }
                                }
                                DeadlockActionChip("Restart", AppTokens.Warning) { triggerRestart() }
                                if ((st?.extraBottlesAdded ?: 0) < 2) {
                                    DeadlockActionChip("+Tube", AppTokens.Success) { triggerAddTube() }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = bannerMsg,
                            color = Color(0xFF9DE8FF),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Tube Board (adapts to portrait, landscape, tablets & foldables)
            @Suppress("UNUSED_EXPRESSION")
            renderTick
            if (st == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = theme.accent)
                        Spacer(Modifier.height(12.dp))
                        Text("Preparing Daily Puzzle...", color = AppTokens.TextSecondary, fontSize = 13.sp)
                    }
                }
            } else {
                val count = st.bottles.size
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val isWideLandscape = maxWidth > maxHeight * 1.35f
                    val rows = when {
                        isWideLandscape && count <= 8 -> 1
                        isWideLandscape -> 2
                        count <= 5 -> 1
                        count <= 10 -> 2
                        else -> 3
                    }
                    val perRow = ceil(count.toFloat() / rows).toInt()
                    val maxRowH = ((maxHeight - (rows * 12).dp) / rows).coerceIn(88.dp, 184.dp)
                    val maxColW = ((maxWidth - ((perRow - 1) * 8).dp) / perRow).coerceIn(42.dp, 76.dp)
                    val tubeH = minOf(maxRowH, maxColW * 2.55f)
                    val tubeW = (tubeH / 2.55f).coerceAtMost(maxColW)

                    Column(
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        var idx = 0
                        for (r in 0 until rows) {
                            val remaining = count - idx
                            val cols = minOf(perRow, remaining)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 5.dp)
                            ) {
                                for (c in 0 until cols) {
                                    val bIdx = idx++
                                    val hidden = hiddenCounts.getOrElse(bIdx) { 0 }
                                    val isSrc = activeHintPair?.fromIdx == bIdx
                                    val isDst = activeHintPair?.toIdx == bIdx
                                    val isValidDst = selectedIdx != -1 && selectedIdx != bIdx &&
                                        MoveValidator.canPour(st, selectedIdx, bIdx).valid
                                    BottleCanvas(
                                        bottle = st.bottles[bIdx],
                                        bottleIndex = bIdx,
                                        skinShape = skinShape,
                                        isSelected = selectedIdx == bIdx,
                                        isHintSource = isSrc,
                                        isHintTarget = isDst,
                                        isValidTarget = isValidDst,
                                        animatedTopCount = if (movingToIdx == bIdx) movingAmount else 0,
                                        animatedTopRatio = if (movingToIdx == bIdx) ballFlightAnim.value else 1f,
                                        hiddenLayersCount = hidden,
                                        colorblindMode = save.settings.colorblindMode,
                                        lowEndGraphics = save.settings.lowEndGraphics,
                                        width = tubeW,
                                        height = tubeH,
                                        modifier = Modifier.onGloballyPositioned { coords ->
                                            val pos = coords.positionInRoot()
                                            bottleTopCenters[bIdx] = Offset(
                                                pos.x + coords.size.width * 0.5f,
                                                pos.y + coords.size.height * 0.16f
                                            )
                                        },
                                        onClick = { onTubeTapped(bIdx) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Action Dock + Banner Ad
            val canAutoFinishNow = !isCompleted && !isBlitzOver && !isMovingBall && !isAutoCompleting && HintEngine.canAutoComplete(st)
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (canAutoFinishNow) {
                    Surface(
                        color = AppTokens.Success,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .clickable { triggerAutoFinish() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = Color(0xFF06150E), modifier = Modifier.size(18.dp))
                            Text("Auto-Finish!", color = Color(0xFF06150E), fontSize = 13.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = AppTokens.cardSurface(theme),
                        shape = RoundedCornerShape(22.dp),
                        border = BorderStroke(1.dp, AppTokens.BorderSubtle),
                        modifier = Modifier.clickable(enabled = !isMovingBall && !isSolvingHint) {
                            if (activeHintPair != null) {
                                onToast("Follow highlighted tubes!")
                                return@clickable
                            }
                            if (SaveManager.current.hints > 0) {
                                activateGuidedHint(consumeFreeHint = true)
                            } else {
                                AdManager.showRewardedAd(
                                    activity = activity,
                                    onRewardEarned = { activateGuidedHint(consumeFreeHint = false) },
                                    onUnavailable = {
                                        if (EconomyManager.spendCoins(GameConfig.HINT_COST)) {
                                            activateGuidedHint(consumeFreeHint = false)
                                        } else {
                                            onToast("Ad loading... please try again in a moment.")
                                        }
                                    }
                                )
                            }
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                if (save.hints > 0) Icons.Rounded.Lightbulb else Icons.Rounded.PlayCircle,
                                contentDescription = "Hint",
                                tint = AppTokens.Gold,
                                modifier = Modifier.size(18.dp)
                            )
                            val hTxt = if (save.hints > 0) "Full Guide (${save.hints} Free)" else "Full Guide (Watch Ad)"
                            Text(hTxt, color = AppTokens.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Surface(
                        color = AppTokens.cardSurface(theme),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, AppTokens.BorderSubtle),
                        modifier = Modifier
                            .size(40.dp)
                            .clickable {
                                AudioManager.playSfx("click")
                                onOpenSettings()
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Settings", tint = AppTokens.TextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                AdMobBannerBar()
            }
        }

        // Flying Ball Motion Trail Overlay
        if (isMovingBall && movingFromIdx >= 0 && movingToIdx >= 0) {
            val p0 = bottleTopCenters[movingFromIdx]
            val p1 = bottleTopCenters[movingToIdx]
            if (p0 != null && p1 != null) {
                val t = ballFlightAnim.value
                val info = GameConfig.getLiquidColorInfo(movingColorId)
                val ballCount = movingAmount.coerceAtLeast(1)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (k in 0 until ballCount) {
                        val tk = ((t - k * 0.08f) / (1f - (ballCount - 1) * 0.08f).coerceAtLeast(0.5f)).coerceIn(0f, 1f)
                        val bx = p0.x + (p1.x - p0.x) * tk
                        val arcLift = kotlin.math.sin(tk * Math.PI).toFloat() * 70f
                        val by = p0.y + (p1.y - p0.y) * tk - arcLift
                        if (k == 0) {
                            drawLine(
                                brush = Brush.linearGradient(listOf(Color.Transparent, info.color.copy(alpha = 0.65f))),
                                start = p0,
                                end = Offset(bx, by),
                                strokeWidth = 22f,
                                cap = StrokeCap.Round
                            )
                        }
                        drawCircle(color = info.color, radius = 19f, center = Offset(bx, by))
                        drawCircle(color = Color(0xBBFFFFFF), radius = 5f, center = Offset(bx - 6f, by - 6f))
                    }
                }
            }
        }

        // Confetti Particle Shower on Victory
        if (isCompleted && confettiAnim.value in 0.01f..0.99f && !save.settings.lowEndGraphics) {
            val prog = confettiAnim.value
            Canvas(modifier = Modifier.fillMaxSize()) {
                for (c in confettiPieces) {
                    val x = (c.xFrac + c.drift * prog) * size.width
                    val y = (c.startYFrac + c.speed * prog) * size.height
                    if (y in 0f..size.height) {
                        drawRect(
                            color = c.color.copy(alpha = (1f - prog).coerceIn(0f, 1f)),
                            topLeft = Offset(x, y),
                            size = androidx.compose.ui.geometry.Size(c.size * 1.4f, c.size * 0.7f)
                        )
                    }
                }
            }
        }

        // Premium Glassmorphic Victory Overlay
        if (isCompleted) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xAA050814)),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    theme = theme,
                    cornerRadius = AppTokens.RadiusXL,
                    borderColor = theme.accent.copy(alpha = 0.45f),
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 28.dp)
                    ) {
                        Surface(
                            color = AppTokens.Gold.copy(alpha = 0.16f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, AppTokens.Gold.copy(alpha = 0.45f)),
                            modifier = Modifier.size(62.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = AppTokens.Gold, modifier = Modifier.size(32.dp))
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = if (isDailyChallenge) "Daily Victory!" else "Level $currentLevelId Cleared!",
                            color = AppTokens.TextPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(Modifier.height(14.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (starIdx in 1..3) {
                                val earned = starIdx <= winStars
                                Icon(
                                    Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = if (earned) AppTokens.Gold else Color(0x2EFFFFFF),
                                    modifier = Modifier.size(if (starIdx == 2) 42.dp else 32.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            VictoryStatPill("Reward", "+$winReward Coins", AppTokens.Gold, Modifier.weight(1f))
                            if (winGems > 0) {
                                VictoryStatPill("Gems", "+$winGems ◆", Color(0xFFA855F7), Modifier.weight(1f))
                            } else {
                                VictoryStatPill("Moves", "${st?.moveCount ?: 0}", AppTokens.TextPrimary, Modifier.weight(1f))
                            }
                        }

                        Spacer(Modifier.height(22.dp))

                        PrimaryPillButton(
                            text = if (isDailyChallenge || currentLevelId >= GameConfig.TOTAL_LEVELS) "Back Home" else "Continue",
                            containerColor = theme.accent,
                            contentColor = Color(0xFF06150E),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AudioManager.playSfx("click")
                            if (isDailyChallenge || currentLevelId >= GameConfig.TOTAL_LEVELS) {
                                onBackHome()
                            } else {
                                loadLevel(currentLevelId + 1)
                            }
                        }

                        if (isDailyChallenge) {
                            Spacer(Modifier.height(8.dp))
                            TextButton(onClick = {
                                val starsTxt = "★".repeat(winStars) + "☆".repeat(3 - winStars)
                                val ballEmojis = listOf("🔴", "🔵", "🟢", "🟡", "🟣", "🩵", "🟠", "🩷")
                                val gridPreview = st?.bottles
                                    ?.filter { !it.isEmpty() }
                                    ?.take(7)
                                    ?.joinToString(" ") { b -> ballEmojis[b.topColor().coerceIn(0, ballEmojis.lastIndex)] }
                                    ?: "🔴🔵🟢🟡🟣"
                                val shareMsg = buildString {
                                    appendLine("🎨 ${GameConfig.GAME_TITLE}")
                                    appendLine("📅 Daily ${SaveManager.getTodayDateKey()} • ${st?.moveCount ?: 0} Moves • $starsTxt")
                                    appendLine(gridPreview)
                                    if (save.dailyChallengeStreak > 1) appendLine("🔥 ${save.dailyChallengeStreak}-Day Streak")
                                    append("https://play.google.com/store/apps/details?id=${GameConfig.PLAY_STORE_PACKAGE}")
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareMsg)
                                }
                                try {
                                    context.startActivity(Intent.createChooser(intent, "Share Daily Score"))
                                } catch (_: Exception) {
                                    onToast("No sharing app available.")
                                }
                            }) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = AppTokens.TextPrimary, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Share Score", color = AppTokens.TextPrimary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Blitz Run Complete Overlay
        if (isBlitzOver) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xAA050814)),
                contentAlignment = Alignment.Center
            ) {
                GlassCard(
                    theme = theme,
                    cornerRadius = AppTokens.RadiusXL,
                    borderColor = AppTokens.Warning.copy(alpha = 0.55f),
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 360.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp)
                    ) {
                        Surface(
                            color = AppTokens.Warning.copy(alpha = 0.18f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, AppTokens.Warning.copy(alpha = 0.45f)),
                            modifier = Modifier.size(62.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Timer, contentDescription = null, tint = AppTokens.Warning, modifier = Modifier.size(32.dp))
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = "Time's Up!",
                            color = AppTokens.TextPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Best Blitz: ${maxOf(save.bestBlitzScore, blitzBoardsCleared)} Boards",
                            color = AppTokens.TextSecondary,
                            fontSize = 13.sp
                        )

                        Spacer(Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            VictoryStatPill("Cleared", "$blitzBoardsCleared Boards", AppTokens.Success, Modifier.weight(1f))
                            VictoryStatPill("Earned", "+$blitzCoinsEarned Coins", AppTokens.Gold, Modifier.weight(1f))
                        }

                        if (blitzBoardsCleared > 0) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "+$blitzBoardsCleared Gems added to Sanctuary ◆",
                                color = Color(0xFFC084FC),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Spacer(Modifier.height(22.dp))

                        PrimaryPillButton(
                            text = "Play Blitz Again",
                            containerColor = AppTokens.Warning,
                            contentColor = Color(0xFF06150E),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AudioManager.playSfx("click")
                            blitzTimeLeft = GameConfig.BLITZ_START_SECONDS
                            blitzBoardsCleared = 0
                            blitzCoinsEarned = 0
                            isBlitzOver = false
                            loadLevel(0)
                        }

                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = {
                            AudioManager.playSfx("click")
                            onBackHome()
                        }) {
                            Text("Back Home", color = AppTokens.TextSecondary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Restart Confirmation Dialog (guards against accidental resets after 6+ moves)
        if (showRestartConfirm) {
            PremiumAlertDialog(
                theme = theme,
                title = "Restart Level?",
                onDismiss = { showRestartConfirm = false },
                confirmButton = {
                    Button(
                        onClick = {
                            showRestartConfirm = false
                            triggerRestart(bypassConfirm = true)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AppTokens.Warning),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Restart", color = Color(0xFF071222), fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showRestartConfirm = false }) {
                        Text("Keep Playing", color = AppTokens.TextSecondary)
                    }
                }
            ) {
                Text(
                    "You have made ${st?.moveCount ?: 0} moves. Reset this level back to the start?",
                    color = AppTokens.TextSecondary,
                    fontSize = 14.sp
                )
            }
        }

        // Level 7 In-App Review Prompt
        if (showRateDialog) {
            PremiumAlertDialog(
                theme = theme,
                title = "Enjoying ${GameConfig.GAME_TITLE}?",
                onDismiss = { showRateDialog = false },
                confirmButton = {
                    Button(
                        onClick = {
                            showRateDialog = false
                            if (activity != null) {
                                val manager = ReviewManagerFactory.create(activity)
                                manager.requestReviewFlow().addOnCompleteListener { task ->
                                    if (task.isSuccessful) {
                                        manager.launchReviewFlow(activity, task.result)
                                    } else {
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${GameConfig.PLAY_STORE_PACKAGE}"))
                                            activity.startActivity(intent)
                                        } catch (_: Exception) {
                                        }
                                    }
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = AppTokens.Success),
                        shape = RoundedCornerShape(12.dp)
                    ) { Text("Rate on Google Play", color = Color(0xFF06150E), fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showRateDialog = false }) {
                        Text("Maybe Later", color = AppTokens.TextSecondary)
                    }
                }
            ) {
                Text(
                    "You're doing great! A quick 5-star rating on Google Play helps us grow and add more levels.",
                    color = AppTokens.TextSecondary,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun VictoryStatPill(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0x14FFFFFF),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, AppTokens.BorderSubtle),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp)
        ) {
            Text(label, color = AppTokens.TextSecondary, fontSize = 11.sp)
            Spacer(Modifier.height(2.dp))
            Text(value, color = valueColor, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DeadlockActionChip(
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Surface(
        color = color,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun HudIconButton(
    bg: Color,
    borderColor: Color,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .height(44.dp)
            .width(48.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            content()
        }
    }
}
