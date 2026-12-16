package com.colorflow.watersort.puzzle

import com.colorflow.watersort.solver.PuzzleSolver

data class GuidedHintResult(
    val found: Boolean,
    val moves: List<MovePair> = emptyList(),
    val exact: Boolean = false
)

object HintEngine {
    private const val ON_DEVICE_MAX_STATES = 4000
    private const val GUIDED_MAX_STATES = 100000

    fun canAutoComplete(state: PuzzleState?): Boolean {
        if (state == null || state.isWon()) return false
        return state.bottles.all { it.isEmpty() || it.isUniform() }
    }

    fun getGuidedHint(state: PuzzleState?): GuidedHintResult {
        if (state == null || state.isWon()) return GuidedHintResult(false)

        val res = PuzzleSolver.solve(state, GUIDED_MAX_STATES)
        if (res.solvable && res.moves.isNotEmpty()) {
            return GuidedHintResult(true, res.moves, exact = true)
        }

        val fallback = getBestHeuristicMove(state)
        return if (fallback != null) {
            GuidedHintResult(true, listOf(fallback), exact = false)
        } else {
            GuidedHintResult(false)
        }
    }

    fun getHint(state: PuzzleState?): MovePair? {
        if (state == null || state.isWon()) return null
        val res = PuzzleSolver.solve(state, ON_DEVICE_MAX_STATES)
        if (res.solvable && res.moves.isNotEmpty()) return res.moves.first()
        return getBestHeuristicMove(state)
    }

    private fun getBestHeuristicMove(state: PuzzleState): MovePair? {
        var validMoves = MoveValidator.getValidMoves(state, true)
        if (validMoves.isEmpty()) {
            validMoves = MoveValidator.getValidMoves(state, false)
        }
        if (validMoves.isEmpty()) return null

        var bestMove = validMoves.first()
        var bestScore = Int.MIN_VALUE
        for (mv in validMoves) {
            val candidate = state.duplicate()
            MoveExecutor.executeMove(candidate, mv.fromIdx, mv.toIdx)
            val score = evaluateMove(state, candidate, mv)
            if (score > bestScore) {
                bestScore = score
                bestMove = mv
            }
        }
        return bestMove
    }

    private fun evaluateMove(before: PuzzleState, after: PuzzleState, mv: MovePair): Int {
        var score = 0
        val dstAfter = after.bottles[mv.toIdx]
        val srcAfter = after.bottles[mv.fromIdx]
        if (dstAfter.isCompleted()) score += 50
        if (srcAfter.isEmpty()) score += 20
        if (!dstAfter.isEmpty() && dstAfter.isUniform()) score += 15
        if (before.bottles[mv.toIdx].isEmpty()) score -= 5
        return score
    }
}
