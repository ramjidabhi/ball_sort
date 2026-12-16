package com.colorflow.watersort.solver

import com.colorflow.watersort.puzzle.MoveExecutor
import com.colorflow.watersort.puzzle.MovePair
import com.colorflow.watersort.puzzle.MoveValidator
import com.colorflow.watersort.puzzle.PuzzleState
import java.util.PriorityQueue

data class SolveResult(
    val solvable: Boolean,
    val moves: List<MovePair> = emptyList(),
    val statesVisited: Int = 0
)

private class SolverNode(
    val state: PuzzleState,
    val depth: Int,
    val priority: Int,
    val parent: SolverNode?,
    val move: MovePair?
) : Comparable<SolverNode> {
    override fun compareTo(other: SolverNode): Int = priority.compareTo(other.priority)
}

object PuzzleSolver {
    fun solve(initialState: PuzzleState, maxStates: Int = 12000): SolveResult {
        if (initialState.isWon()) {
            return SolveResult(true, emptyList(), 1)
        }

        val start = initialState.duplicate()
        val visited = HashSet<String>(minOf(maxStates, 4096))
        visited.add(start.canonicalKey())

        val queue = PriorityQueue<SolverNode>()
        queue.add(SolverNode(start, 0, heuristic(start), null, null))

        var visitedCount = 0
        while (queue.isNotEmpty() && visitedCount < maxStates) {
            val current = queue.poll() ?: break
            visitedCount++

            if (current.state.isWon()) {
                val path = ArrayList<MovePair>(current.depth)
                var node: SolverNode? = current
                while (node?.move != null) {
                    path.add(node.move!!)
                    node = node.parent
                }
                path.reverse()
                return SolveResult(true, path, visitedCount)
            }

            val moves = MoveValidator.getValidMoves(current.state, true)
            for (mv in moves) {
                val nextState = current.state.duplicate()
                val res = MoveExecutor.executeMove(nextState, mv.fromIdx, mv.toIdx)
                if (!res.success) continue
                val key = nextState.canonicalKey()
                if (visited.add(key)) {
                    val h = heuristic(nextState)
                    val prio = (current.depth + 1) + h * 4
                    queue.add(SolverNode(nextState, current.depth + 1, prio, current, mv))
                }
            }
        }

        return SolveResult(false, emptyList(), visitedCount)
    }

    private fun heuristic(state: PuzzleState): Int {
        var score = 0
        for (b in state.bottles) {
            if (b.isEmpty() || b.isCompleted()) continue
            var transitions = 0
            for (i in 1 until b.layers.size) {
                if (b.layers[i] != b.layers[i - 1]) transitions++
            }
            score += transitions * 3 + (if (b.isUniform()) 1 else 3)
        }
        return score
    }
}
