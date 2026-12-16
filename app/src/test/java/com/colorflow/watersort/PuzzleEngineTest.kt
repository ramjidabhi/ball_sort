package com.colorflow.watersort

import com.colorflow.watersort.generator.PuzzleGenerator
import com.colorflow.watersort.levels.LevelManager
import com.colorflow.watersort.puzzle.HintEngine
import com.colorflow.watersort.puzzle.MoveExecutor
import com.colorflow.watersort.puzzle.MoveValidator
import com.colorflow.watersort.puzzle.PuzzleState
import com.colorflow.watersort.puzzle.UndoManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PuzzleEngineTest {
    @Test
    fun pourAndUndoWorksCorrectly() {
        val state = PuzzleState.fromConfig(
            listOf(
                listOf(0, 1, 1, 0),
                listOf(1, 0, 0, 1),
                emptyList()
            ),
            4
        )
        val undo = UndoManager()

        // Invalid pour onto different top color
        assertFalse(MoveValidator.canPour(state, 0, 1).valid)

        // Valid pour into empty bottle
        val res = MoveExecutor.executeMove(state, 0, 2)
        assertTrue(res.success)
        assertEquals(1, res.amount)
        assertEquals(1, state.moveCount)
        undo.recordMove(res.fromIdx, res.toIdx, res.colorId, res.amount)

        val uRes = undo.undo(state)
        assertTrue(uRes.success)
        assertEquals(0, state.moveCount)
        assertEquals(listOf(0, 1, 1, 0), state.bottles[0].layers)
        assertTrue(state.bottles[2].isEmpty())
    }

    @Test
    fun guidedHintSolvesPuzzleCompletely() {
        val state = PuzzleState.fromConfig(
            listOf(
                listOf(0, 1, 0, 1),
                listOf(1, 0, 1, 0),
                emptyList()
            ),
            4
        )
        val guided = HintEngine.getGuidedHint(state)
        assertTrue(guided.found)
        assertTrue(guided.exact)
        assertTrue(guided.moves.isNotEmpty())

        for (mv in guided.moves) {
            val res = MoveExecutor.executeMove(state, mv.fromIdx, mv.toIdx)
            assertTrue(res.success)
        }
        assertTrue(state.isWon())
    }

    @Test
    fun dailyGeneratorProducesSolvablePuzzle() {
        val level = PuzzleGenerator.generateLevel(0, 5, 2, 4, "daily", 20261208L, 28)
        assertNotNull(level)
        val st = PuzzleState.fromConfig(level!!.config, level.capacity)
        assertFalse(st.isWon())
        val guided = HintEngine.getGuidedHint(st)
        assertTrue(guided.found)
    }

    @Test
    fun all1000LevelsLoadAndHintsSolveCleanly() {
        val file = File("src/main/assets/levels.json")
        assertTrue("levels.json missing at ${file.absolutePath}", file.exists())
        LevelManager.loadFromJson(file.readText())
        assertEquals(1000, LevelManager.getLevelCount())

        var exactSolvedCount = 0
        for (lvlId in 1..1000) {
            val data = LevelManager.getLevel(lvlId)
            assertNotNull("Missing level $lvlId", data)
            val st = PuzzleState.fromConfig(data!!.config, data.capacity)
            assertFalse("Level $lvlId is already won at start", st.isWon())

            // Verify color balance (each color appears a multiple of capacity times)
            val colorCounts = HashMap<Int, Int>()
            for (b in st.bottles) {
                for (cid in b.layers) {
                    colorCounts[cid] = (colorCounts[cid] ?: 0) + 1
                }
            }
            for ((cid, cnt) in colorCounts) {
                assertEquals("Level $lvlId color $cid count $cnt not divisible by ${data.capacity}", 0, cnt % data.capacity)
            }

            // Verify HintEngine produces a valid guided hint; when exact, replay all moves to win!
            val guided = HintEngine.getGuidedHint(st)
            assertTrue("Level $lvlId hint not found", guided.found)
            assertTrue("Level $lvlId hint moves empty", guided.moves.isNotEmpty())
            if (guided.exact) {
                exactSolvedCount++
                val sim = st.duplicate()
                for (mv in guided.moves) {
                    val res = MoveExecutor.executeMove(sim, mv.fromIdx, mv.toIdx)
                    assertTrue("Level $lvlId invalid guided move $mv", res.success)
                }
                assertTrue("Level $lvlId guided moves did not win", sim.isWon())
            } else {
                // Verify heuristic fallback move is at least legal
                val first = guided.moves.first()
                assertTrue("Level $lvlId fallback move invalid", MoveValidator.canPour(st, first.fromIdx, first.toIdx).valid)
            }
        }
        println("Verified all 1000 levels! Full exact guided solutions: $exactSolvedCount / 1000")
        assertEquals("Expected all 1000 levels to have full exact guided solutions", 1000, exactSolvedCount)
    }
}
