package com.colorflow.watersort.puzzle

data class MoveResult(
    val success: Boolean,
    val fromIdx: Int = -1,
    val toIdx: Int = -1,
    val colorId: Int = -1,
    val amount: Int = 0,
    val reason: String = ""
)

object MoveExecutor {
    fun executeMove(state: PuzzleState, fromIdx: Int, toIdx: Int): MoveResult {
        val check = MoveValidator.canPour(state, fromIdx, toIdx)
        if (!check.valid) {
            return MoveResult(false, reason = check.reason)
        }
        val src = state.bottles[fromIdx]
        val dst = state.bottles[toIdx]
        val colorId = src.topColor()
        val amount = check.amount
        repeat(amount) {
            val popped = src.layers.removeAt(src.layers.lastIndex)
            dst.layers.add(popped)
        }
        state.moveCount++
        return MoveResult(true, fromIdx, toIdx, colorId, amount, "ok")
    }
}
