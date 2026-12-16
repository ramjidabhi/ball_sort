package com.colorflow.watersort.puzzle

class BottleData(
    val capacity: Int = 4,
    initialLayers: List<Int> = emptyList()
) {
    val layers: MutableList<Int> = initialLayers.toMutableList()

    fun isEmpty(): Boolean = layers.isEmpty()

    fun isFull(): Boolean = layers.size >= capacity

    fun freeSpace(): Int = (capacity - layers.size).coerceAtLeast(0)

    fun topColor(): Int = if (layers.isEmpty()) -1 else layers.last()

    fun topRunLength(): Int {
        if (layers.isEmpty()) return 0
        val top = layers.last()
        var count = 0
        for (i in layers.size - 1 downTo 0) {
            if (layers[i] == top) count++ else break
        }
        return count
    }

    fun isUniform(): Boolean {
        if (layers.isEmpty()) return false
        val first = layers[0]
        return layers.all { it == first }
    }

    fun isCompleted(): Boolean = isFull() && isUniform()

    fun duplicate(): BottleData = BottleData(capacity, layers)

    fun canonicalKey(): String = layers.joinToString(",")
}
