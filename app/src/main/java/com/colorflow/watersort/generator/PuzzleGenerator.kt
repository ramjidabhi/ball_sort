package com.colorflow.watersort.generator

import com.colorflow.watersort.levels.LevelData
import com.colorflow.watersort.puzzle.BottleData
import com.colorflow.watersort.puzzle.PuzzleState
import com.colorflow.watersort.solver.PuzzleSolver
import kotlin.math.ceil
import kotlin.random.Random

object PuzzleGenerator {
    fun generateLevel(
        levelId: Int,
        colorCount: Int,
        emptyBottles: Int,
        capacity: Int,
        difficulty: String,
        seedValue: Long,
        reverseSteps: Int = 36
    ): LevelData? {
        val rng = Random(seedValue)
        for (attempt in 0 until 40) {
            val state = createSolvedState(colorCount, emptyBottles, capacity)
            reverseScramble(state, rng, reverseSteps + attempt * 2)

            if (state.isWon()) continue
            if (colorCount >= 3 && state.bottles.any { it.isCompleted() }) continue

            val solveRes = PuzzleSolver.solve(state, 16000)
            if (!solveRes.solvable) continue
            val minMoves = solveRes.moves.size
            if (minMoves < maxOf(2, colorCount)) continue

            val config = state.bottles.map { it.layers.toList() }
            val moveTarget = minMoves + maxOf(2, ceil(minMoves * 0.35).toInt())
            return LevelData(
                id = levelId,
                capacity = capacity,
                difficulty = difficulty,
                config = config,
                moveTarget = moveTarget,
                tutorialHint = ""
            )
        }
        return null
    }

    private fun createSolvedState(colorCount: Int, emptyBottles: Int, capacity: Int): PuzzleState {
        val bottles = mutableListOf<BottleData>()
        for (c in 0 until colorCount) {
            bottles.add(BottleData(capacity, List(capacity) { c }))
        }
        repeat(emptyBottles) {
            bottles.add(BottleData(capacity))
        }
        return PuzzleState(bottles, capacity)
    }

    private fun reverseScramble(state: PuzzleState, rng: Random, steps: Int) {
        val n = state.bottles.size
        repeat(steps) {
            val nonEmpty = (0 until n).filter { !state.bottles[it].isEmpty() }
            val hasSpace = (0 until n).filter { !state.bottles[it].isFull() }
            if (nonEmpty.isEmpty() || hasSpace.isEmpty()) return
            val srcIdx = nonEmpty[rng.nextInt(nonEmpty.size)]
            val candidates = hasSpace.filter { it != srcIdx }
            if (candidates.isEmpty()) return
            val dstIdx = candidates[rng.nextInt(candidates.size)]
            val layer = state.bottles[srcIdx].layers.removeAt(state.bottles[srcIdx].layers.lastIndex)
            state.bottles[dstIdx].layers.add(layer)
        }
    }
}
