package com.colorflow.watersort.levels

import android.content.Context
import org.json.JSONObject

data class LevelData(
    val id: Int,
    val capacity: Int,
    val difficulty: String,
    val config: List<List<Int>>,
    val moveTarget: Int,
    val tutorialHint: String
)

object LevelManager {
    private val levelsById = HashMap<Int, LevelData>(1024)
    private var loaded = false

    fun ensureLoaded(context: Context) {
        if (loaded && levelsById.isNotEmpty()) return
        val jsonText = context.assets.open("levels.json").bufferedReader().use { it.readText() }
        loadFromJson(jsonText)
    }

    fun loadFromJson(jsonText: String) {
        levelsById.clear()
        val root = JSONObject(jsonText)
        val arr = root.getJSONArray("levels")
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val id = obj.getInt("id")
            val capacity = obj.optInt("capacity", 4)
            val difficulty = obj.optString("difficulty", "normal")
            val moveTarget = obj.optInt("move_target", 20)
            val tutorialHint = obj.optString("tutorial_hint", "")
            val cfgArr = obj.getJSONArray("config")
            val config = ArrayList<List<Int>>(cfgArr.length())
            for (b in 0 until cfgArr.length()) {
                val bArr = cfgArr.getJSONArray(b)
                val layers = ArrayList<Int>(bArr.length())
                for (l in 0 until bArr.length()) {
                    layers.add(bArr.getInt(l))
                }
                config.add(layers)
            }
            levelsById[id] = LevelData(id, capacity, difficulty, config, moveTarget, tutorialHint)
        }
        loaded = levelsById.isNotEmpty()
    }

    fun getLevel(levelId: Int): LevelData? = levelsById[levelId]

    fun getLevelCount(): Int = levelsById.size
}
