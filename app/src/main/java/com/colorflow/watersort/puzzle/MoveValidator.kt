package com.colorflow.watersort.puzzle

data class MoveCheck(
    val valid: Boolean,
    val amount: Int = 0,
    val reason: String = ""
)

data class MovePair(val fromIdx: Int, val toIdx: Int)

object MoveValidator {
    fun canPour(state: PuzzleState?, fromIdx: Int, toIdx: Int): MoveCheck {
        if (state == null) return MoveCheck(false, reason = "no_state")
        if (fromIdx == toIdx) return MoveCheck(false, reason = "same_bottle")
        if (fromIdx !in state.bottles.indices || toIdx !in state.bottles.indices) {
            return MoveCheck(false, reason = "out_of_bounds")
        }
        val src = state.bottles[fromIdx]
        val dst = state.bottles[toIdx]
        if (src.isEmpty()) return MoveCheck(false, reason = "source_empty")
        if (dst.isFull()) return MoveCheck(false, reason = "destination_full")
        if (src.isCompleted()) return MoveCheck(false, reason = "source_completed")

        val color = src.topColor()
        if (!dst.isEmpty() && dst.topColor() != color) {
            return MoveCheck(false, reason = "color_mismatch")
        }

        val amount = minOf(src.topRunLength(), dst.freeSpace())
        if (amount <= 0) return MoveCheck(false, reason = "no_space")
        return MoveCheck(true, amount = amount, reason = "ok")
    }

    fun getValidMoves(state: PuzzleState, pruneTrivial: Boolean = true): List<MovePair> {
        val moves = mutableListOf<MovePair>()
        for (i in state.bottles.indices) {
            val src = state.bottles[i]
            if (src.isEmpty() || src.isCompleted()) continue
            val srcUniform = src.isUniform()
            var usedEmptyDst = false
            for (j in state.bottles.indices) {
                if (i == j) continue
                val dst = state.bottles[j]
                if (pruneTrivial && dst.isEmpty()) {
                    if (srcUniform) continue
                    if (usedEmptyDst) continue
                }
                val check = canPour(state, i, j)
                if (check.valid) {
                    moves.add(MovePair(i, j))
                    if (pruneTrivial && dst.isEmpty()) {
                        usedEmptyDst = true
                    }
                }
            }
        }
        return moves
    }

    fun isDeadlocked(state: PuzzleState): Boolean =
        !state.isWon() && getValidMoves(state, false).isEmpty()
}
