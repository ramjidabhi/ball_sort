package com.colorflow.watersort.puzzle

class PuzzleState(
    val bottles: MutableList<BottleData> = mutableListOf(),
    val capacity: Int = 4,
    var moveCount: Int = 0,
    var extraBottlesAdded: Int = 0
) {
    fun isWon(): Boolean = bottles.all { it.isEmpty() || it.isCompleted() }

    fun addEmptyBottle() {
        bottles.add(BottleData(capacity))
        extraBottlesAdded++
    }

    fun duplicate(): PuzzleState = PuzzleState(
        bottles = bottles.map { it.duplicate() }.toMutableList(),
        capacity = capacity,
        moveCount = moveCount,
        extraBottlesAdded = extraBottlesAdded
    )

    fun canonicalKey(): String =
        bottles.map { it.canonicalKey() }.sorted().joinToString("|")

    companion object {
        fun fromConfig(config: List<List<Int>>, capacity: Int = 4): PuzzleState {
            val list = config.map { BottleData(capacity, it) }.toMutableList()
            return PuzzleState(list, capacity)
        }
    }
}
