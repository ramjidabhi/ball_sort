package com.colorflow.watersort

import com.colorflow.watersort.core.GameConfig
import com.colorflow.watersort.economy.EconomyManager
import com.colorflow.watersort.generator.PuzzleGenerator
import com.colorflow.watersort.levels.LevelManager
import com.colorflow.watersort.puzzle.BottleData
import com.colorflow.watersort.puzzle.HintEngine
import com.colorflow.watersort.puzzle.MoveExecutor
import com.colorflow.watersort.puzzle.MoveValidator
import com.colorflow.watersort.puzzle.PuzzleState
import com.colorflow.watersort.puzzle.UndoEntry
import com.colorflow.watersort.puzzle.UndoManager
import com.colorflow.watersort.save.SaveManager
import com.colorflow.watersort.solver.PuzzleSolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Comprehensive QA & Developer Test Suite for Color Flow: Ball Sort.
 * Covers:
 *  1. Puzzle rules, edge cases, deadlock detection, and undo bounds safety
 *  2. Solver & HintEngine (solvable, won, and deadlocked states)
 *  3. Daily PuzzleGenerator determinism & solvability
 *  4. SaveManager persistence, SHA-256 corruption fallback, and active puzzle restore
 *  5. EconomyManager rewards, streak bonus order, daily rewards, and shop unlocks
 *  6. GameConfig integrity (colors, tiers, themes, skins, levels.json)
 */
class QAFullSuiteTest {

    @get:Rule
    val tempDir = TemporaryFolder()

    @Before
    fun setupSave() {
        SaveManager.initWithDir(tempDir.newFolder("save_test"))
        SaveManager.resetProgress()
    }

    // -------------------------------------------------------------------------
    // 1. PUZZLE RULES & EDGE CASES
    // -------------------------------------------------------------------------

    @Test
    fun bottleDataPropertiesAndEdgeCases() {
        val empty = BottleData(4)
        assertTrue(empty.isEmpty())
        assertFalse(empty.isFull())
        assertEquals(4, empty.freeSpace())
        assertEquals(-1, empty.topColor())
        assertEquals(0, empty.topRunLength())
        assertFalse(empty.isUniform())
        assertFalse(empty.isCompleted())

        val partialUniform = BottleData(4, listOf(2, 2))
        assertFalse(partialUniform.isEmpty())
        assertFalse(partialUniform.isFull())
        assertEquals(2, partialUniform.freeSpace())
        assertEquals(2, partialUniform.topColor())
        assertEquals(2, partialUniform.topRunLength())
        assertTrue(partialUniform.isUniform())
        assertFalse(partialUniform.isCompleted())

        val completed = BottleData(4, listOf(3, 3, 3, 3))
        assertTrue(completed.isFull())
        assertTrue(completed.isUniform())
        assertTrue(completed.isCompleted())
        assertEquals(0, completed.freeSpace())
    }

    @Test
    fun moveValidatorRejectsAllInvalidMoves() {
        val state = PuzzleState.fromConfig(
            listOf(
                listOf(0, 0, 1, 1), // 0: top run = 2 of color 1
                listOf(2, 2, 2, 2), // 1: completed
                listOf(0, 1, 2, 0), // 2: full
                emptyList()         // 3: empty
            ),
            4
        )

        assertFalse(MoveValidator.canPour(null, 0, 3).valid)
        assertFalse(MoveValidator.canPour(state, 0, 0).valid)
        assertFalse(MoveValidator.canPour(state, -1, 3).valid)
        assertFalse(MoveValidator.canPour(state, 0, 99).valid)
        assertFalse(MoveValidator.canPour(state, 3, 0).valid) // empty source
        assertFalse(MoveValidator.canPour(state, 0, 2).valid) // full destination
        assertFalse(MoveValidator.canPour(state, 1, 3).valid) // completed source
        assertFalse(MoveValidator.canPour(state, 0, 2).valid) // color mismatch & full

        val validToEmpty = MoveValidator.canPour(state, 0, 3)
        assertTrue(validToEmpty.valid)
        assertEquals(2, validToEmpty.amount)
    }

    @Test
    fun moveExecutorPartialPourWhenDestinationHasLimitedSpace() {
        val state = PuzzleState.fromConfig(
            listOf(
                listOf(0, 1, 1, 1), // top run = 3 of color 1
                listOf(2, 2, 1)     // free space = 1, top = color 1
            ),
            4
        )

        val res = MoveExecutor.executeMove(state, 0, 1)
        assertTrue(res.success)
        assertEquals(1, res.amount)
        assertEquals(listOf(0, 1, 1), state.bottles[0].layers)
        assertEquals(listOf(2, 2, 1, 1), state.bottles[1].layers)
        assertEquals(1, state.moveCount)
    }

    @Test
    fun deadlockDetectionWorksCorrectly() {
        val deadlocked = PuzzleState.fromConfig(
            listOf(
                listOf(0, 1, 0, 1),
                listOf(1, 0, 1, 0)
            ),
            4
        )
        assertTrue(MoveValidator.isDeadlocked(deadlocked))
        assertFalse(deadlocked.isWon())

        // Adding an extra tube breaks the deadlock
        deadlocked.addEmptyBottle()
        assertFalse(MoveValidator.isDeadlocked(deadlocked))
        assertEquals(1, deadlocked.extraBottlesAdded)
    }

    @Test
    fun undoManagerHandlesNormalRestoreAndOutOfBoundsSafely() {
        val state = PuzzleState.fromConfig(
            listOf(
                listOf(0, 1, 1),
                emptyList()
            ),
            4
        )
        val undo = UndoManager()
        assertFalse(undo.canUndo())
        assertFalse(undo.undo(state).success)

        val move = MoveExecutor.executeMove(state, 0, 1)
        assertTrue(move.success)
        assertEquals(2, move.amount)
        undo.recordMove(move.fromIdx, move.toIdx, move.colorId, move.amount)

        // Serialize & restore
        val savedEntries = undo.serialize()
        val restored = UndoManager().apply { restore(savedEntries) }
        assertTrue(restored.canUndo())
        assertTrue(restored.undo(state).success)
        assertEquals(listOf(0, 1, 1), state.bottles[0].layers)
        assertTrue(state.bottles[1].isEmpty())
        assertEquals(0, state.moveCount)

        // Out-of-bounds undo entry must fail gracefully without throwing
        restored.restore(listOf(UndoEntry(fromIdx = 0, toIdx = 10, colorId = 0, amount = 1)))
        val oobResult = restored.undo(state)
        assertFalse(oobResult.success)
        assertEquals("out_of_bounds", oobResult.reason)
    }

    // -------------------------------------------------------------------------
    // 2. SOLVER & HINT ENGINE
    // -------------------------------------------------------------------------

    @Test
    fun solverAndHintHandleWonAndDeadlockedStates() {
        val won = PuzzleState.fromConfig(
            listOf(listOf(0, 0, 0, 0), emptyList()),
            4
        )
        assertTrue(won.isWon())
        assertTrue(PuzzleSolver.solve(won).solvable)
        assertFalse(HintEngine.getGuidedHint(won).found)
        assertNull(HintEngine.getHint(won))

        val deadlocked = PuzzleState.fromConfig(
            listOf(listOf(0, 1, 0, 1), listOf(1, 0, 1, 0)),
            4
        )
        assertFalse(PuzzleSolver.solve(deadlocked).solvable)
        assertFalse(HintEngine.getGuidedHint(deadlocked).found)
        assertNull(HintEngine.getHint(deadlocked))
    }

    // -------------------------------------------------------------------------
    // 3. DAILY PUZZLE GENERATOR
    // -------------------------------------------------------------------------

    @Test
    fun dailyGeneratorIsDeterministicAndSolvable() {
        val a = PuzzleGenerator.generateLevel(0, 6, 2, 4, "daily", 20261213L, 32)
        val b = PuzzleGenerator.generateLevel(0, 6, 2, 4, "daily", 20261213L, 32)
        assertNotNull(a)
        assertNotNull(b)
        assertEquals(a!!.config, b!!.config)
        assertEquals(a.moveTarget, b.moveTarget)

        val state = PuzzleState.fromConfig(a.config, a.capacity)
        assertFalse(state.isWon())
        val solveRes = PuzzleSolver.solve(state, 20000)
        assertTrue(solveRes.solvable)
    }

    // -------------------------------------------------------------------------
    // 4. SAVE MANAGER & CORRUPTION RECOVERY
    // -------------------------------------------------------------------------

    @Test
    fun saveManagerPersistsAndRecoversFromCorruptedPrimaryFile() {
        val dir = tempDir.newFolder("corrupt_test")
        SaveManager.initWithDir(dir)
        SaveManager.update { it.copy(coins = 999, currentLevel = 12, highestUnlockedLevel = 12) }
        // Second save ensures backup file has valid data too
        SaveManager.update { it.copy(coins = 1234) }

        val primary = File(dir, "color_flow_save.json")
        assertTrue(primary.exists())
        // Tamper primary file to invalidate SHA-256 checksum
        primary.writeText("{\"checksum\":\"bad\",\"payload_json\":\"{}\"}")

        // Re-init should fall back to backup file without crashing
        SaveManager.initWithDir(dir)
        assertTrue(SaveManager.current.coins >= 999)
    }

    @Test
    fun activePuzzleSaveAndRestoreRoundTrip() {
        val state = PuzzleState.fromConfig(listOf(listOf(0, 1, 0, 1), listOf(1, 0, 1, 0), emptyList()), 4)
        val undo = UndoManager()
        val res = MoveExecutor.executeMove(state, 0, 2)
        undo.recordMove(res.fromIdx, res.toIdx, res.colorId, res.amount)

        SaveManager.saveActivePuzzle(levelId = 5, puzzleState = state, undoEntries = undo.serialize())
        val active = SaveManager.current.activePuzzle
        assertNotNull(active)
        assertEquals(5, active!!.levelId)
        assertEquals(1, active.moveCount)
        assertEquals(1, active.undoHistory.size)

        SaveManager.clearActivePuzzle()
        assertNull(SaveManager.current.activePuzzle)
    }

    // -------------------------------------------------------------------------
    // 5. ECONOMY & PROGRESSION LOGIC
    // -------------------------------------------------------------------------

    @Test
    fun levelCompletionUpdatesStreakBeforeRewardCalculation() {
        assertEquals(0, SaveManager.current.winStreak)
        SaveManager.recordLevelCompletion(levelId = 1, moves = 5, stars = 3)
        assertEquals(1, SaveManager.current.winStreak)
        assertEquals(2, SaveManager.current.highestUnlockedLevel)

        // Expected reward = BASE(20) + (3-1)*5(10) + streak(1)*5(5) = 35
        val reward = EconomyManager.calculateLevelReward(3)
        assertEquals(35, reward)

        // Replaying level 1 should NOT increment winStreak again
        SaveManager.recordLevelCompletion(levelId = 1, moves = 4, stars = 3)
        assertEquals(1, SaveManager.current.winStreak)
    }

    @Test
    fun shopPurchasesThemesSkinsAndDailyRewardsWorkCorrectly() {
        EconomyManager.addCoins(2000)
        val startCoins = SaveManager.current.coins

        assertTrue(EconomyManager.buyHintPack())
        assertEquals(GameConfig.STARTING_HINTS + 1, SaveManager.current.hints)
        assertEquals(startCoins - GameConfig.HINT_COST, SaveManager.current.coins)

        assertTrue(EconomyManager.buyExtraBottlePack())
        assertEquals(GameConfig.STARTING_EXTRA_BOTTLES + 1, SaveManager.current.extraBottles)

        assertTrue(EconomyManager.unlockOrSelectTheme("deep_ocean"))
        assertEquals("deep_ocean", SaveManager.current.selectedTheme)
        assertTrue(SaveManager.current.unlockedThemes.contains("deep_ocean"))

        assertTrue(EconomyManager.unlockOrSelectSkin("crystal_flask"))
        assertEquals("crystal_flask", SaveManager.current.selectedSkin)

        // Daily reward can only be claimed once per day
        assertTrue(EconomyManager.canClaimDailyReward())
        val claimed = EconomyManager.claimDailyReward()
        assertEquals(GameConfig.DAILY_REWARDS[0], claimed)
        assertFalse(EconomyManager.canClaimDailyReward())
        assertEquals(0, EconomyManager.claimDailyReward())

        // Resetting progress preserves settings and removeAds, resets coins/levels
        SaveManager.update { it.copy(removeAds = true) }
        SaveManager.resetProgress()
        assertEquals(1, SaveManager.current.currentLevel)
        assertEquals(GameConfig.STARTING_COINS, SaveManager.current.coins)
        assertTrue(SaveManager.current.removeAds)
    }

    // -------------------------------------------------------------------------
    // 6. GAME CONFIG & LEVELS.JSON INTEGRITY
    // -------------------------------------------------------------------------

    @Test
    fun gameConfigTiersAndColorsAreValid() {
        assertEquals(1, GameConfig.DIFFICULTY_TIERS.first().minLevel)
        assertEquals(GameConfig.TOTAL_LEVELS, GameConfig.DIFFICULTY_TIERS.last().maxLevel)
        for (i in 0 until GameConfig.DIFFICULTY_TIERS.size - 1) {
            val cur = GameConfig.DIFFICULTY_TIERS[i]
            val next = GameConfig.DIFFICULTY_TIERS[i + 1]
            assertEquals("Tier gap/overlap at ${cur.id}", cur.maxLevel + 1, next.minLevel)
        }
        assertTrue(GameConfig.LIQUID_COLORS.size >= 12)
        assertTrue(GameConfig.THEMES.containsKey("midnight_aurora"))
        assertTrue(GameConfig.BOTTLE_SKINS.containsKey("classic_vial"))

        val file = File("src/main/assets/levels.json")
        assertTrue("levels.json missing", file.exists())
        LevelManager.loadFromJson(file.readText())
        assertEquals(GameConfig.TOTAL_LEVELS, LevelManager.getLevelCount())
    }

    // -------------------------------------------------------------------------
    // 7. AUTO-COMPLETE, BLITZ MODE & CRYSTAL SANCTUARY
    // -------------------------------------------------------------------------

    @Test
    fun autoCompleteDetectsTrivialEndgameAndSolvesCleanly() {
        val mixed = PuzzleState.fromConfig(listOf(listOf(0, 1, 0, 1), listOf(1, 0, 1, 0), emptyList()), 4)
        assertFalse(HintEngine.canAutoComplete(mixed))

        val trivial = PuzzleState.fromConfig(
            listOf(
                listOf(0, 0),
                listOf(0, 0),
                listOf(1, 1, 1),
                listOf(1),
                emptyList()
            ),
            4
        )
        assertTrue(HintEngine.canAutoComplete(trivial))
        val guided = HintEngine.getGuidedHint(trivial)
        assertTrue(guided.found && guided.exact)
        for (mv in guided.moves) {
            assertTrue(MoveExecutor.executeMove(trivial, mv.fromIdx, mv.toIdx).success)
        }
        assertTrue(trivial.isWon())
        assertFalse(HintEngine.canAutoComplete(trivial))
    }

    @Test
    fun blitzRunAndSanctuaryArtifactsPersistCorrectly() {
        assertEquals(0, SaveManager.current.gems)
        assertEquals(0, SaveManager.current.bestBlitzScore)

        SaveManager.recordBlitzRun(boardsCleared = 4)
        assertEquals(4, SaveManager.current.bestBlitzScore)
        assertEquals(4, SaveManager.current.gems)

        val firstArtifact = GameConfig.SANCTUARY_ARTIFACTS.first()
        assertTrue(SaveManager.unlockSanctuaryArtifact(firstArtifact.id))
        assertTrue(SaveManager.current.unlockedArtifacts.contains(firstArtifact.id))
        assertEquals(4 - firstArtifact.gemCost, SaveManager.current.gems)

        val expensiveArtifact = GameConfig.SANCTUARY_ARTIFACTS.last()
        assertFalse(SaveManager.unlockSanctuaryArtifact(expensiveArtifact.id))
    }
}
