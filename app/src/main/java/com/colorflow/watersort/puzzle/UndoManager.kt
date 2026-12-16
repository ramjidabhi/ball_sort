package com.colorflow.watersort.puzzle

data class UndoEntry(
    val fromIdx: Int,
    val toIdx: Int,
    val colorId: Int,
    val amount: Int
)

class UndoManager {
    private val history = mutableListOf<UndoEntry>()

    fun canUndo(): Boolean = history.isNotEmpty()

    fun clear() = history.clear()

    fun recordMove(fromIdx: Int, toIdx: Int, colorId: Int, amount: Int) {
        history.add(UndoEntry(fromIdx, toIdx, colorId, amount))
    }

    fun undo(state: PuzzleState): MoveResult {
        if (history.isEmpty()) return MoveResult(false, reason = "empty_history")
        val entry = history.removeAt(history.lastIndex)
        if (entry.fromIdx !in state.bottles.indices || entry.toIdx !in state.bottles.indices) {
            return MoveResult(false, reason = "out_of_bounds")
        }
        val src = state.bottles[entry.fromIdx]
        val dst = state.bottles[entry.toIdx]
        repeat(entry.amount) {
            if (dst.layers.isNotEmpty()) {
                val popped = dst.layers.removeAt(dst.layers.lastIndex)
                src.layers.add(popped)
            }
        }
        state.moveCount = (state.moveCount - 1).coerceAtLeast(0)
        return MoveResult(true, entry.fromIdx, entry.toIdx, entry.colorId, entry.amount)
    }

    fun serialize(): List<UndoEntry> = history.toList()

    fun restore(entries: List<UndoEntry>) {
        history.clear()
        history.addAll(entries)
    }
}
