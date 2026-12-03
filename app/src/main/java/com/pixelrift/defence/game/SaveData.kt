package com.pixelrift.defence.game

import android.content.Context

/**
 * Sauvegarde du record (meilleur score et vague atteinte) via SharedPreferences.
 */
object SaveData {

    private var prefs: android.content.SharedPreferences? = null

    var bestScore = 0
        private set
    var bestWave = 0
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("pixelrift", Context.MODE_PRIVATE)
        bestScore = prefs?.getInt("best_score", 0) ?: 0
        bestWave = prefs?.getInt("best_wave", 0) ?: 0
    }

    fun submit(score: Int, wave: Int): Boolean {
        var record = false
        if (score > bestScore) {
            bestScore = score
            record = true
        }
        if (wave > bestWave) {
            bestWave = wave
            record = true
        }
        if (record) {
            prefs?.edit()
                ?.putInt("best_score", bestScore)
                ?.putInt("best_wave", bestWave)
                ?.apply()
        }
        return record
    }
}
