package com.example.chess

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ChessSettings(
    val boardTheme: BoardTheme = BoardTheme.WALNUT,
    val showLegalMoves: Boolean = true,
    val showCoordinates: Boolean = true,
    val showEvalBar: Boolean = true,
    val autoFlipLocal: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
)

data class SavedMatch(
    val mode: GameMode,
    val difficulty: AiDifficulty,
    val playerColor: PieceColor,
    val timeControl: TimeControl,
    val whiteTimeMs: Long,
    val blackTimeMs: Long,
    val moveUcis: List<String>,
)

/**
 * Local SharedPreferences storage for board preferences and auto-saved unfinished matches.
 * Zero extra dependencies and instant offline resume across app restarts.
 */
class ChessPrefs(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("gambit_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): ChessSettings {
        val themeName = prefs.getString(KEY_THEME, BoardTheme.WALNUT.name)
        val theme = runCatching { BoardTheme.valueOf(themeName ?: "") }.getOrDefault(BoardTheme.WALNUT)
        return ChessSettings(
            boardTheme = theme,
            showLegalMoves = prefs.getBoolean(KEY_LEGAL, true),
            showCoordinates = prefs.getBoolean(KEY_COORDS, true),
            showEvalBar = prefs.getBoolean(KEY_EVAL, true),
            autoFlipLocal = prefs.getBoolean(KEY_AUTO_FLIP, false),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            soundEnabled = prefs.getBoolean(KEY_SOUND, true),
        )
    }

    fun saveSettings(settings: ChessSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.boardTheme.name)
            .putBoolean(KEY_LEGAL, settings.showLegalMoves)
            .putBoolean(KEY_COORDS, settings.showCoordinates)
            .putBoolean(KEY_EVAL, settings.showEvalBar)
            .putBoolean(KEY_AUTO_FLIP, settings.autoFlipLocal)
            .putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .apply()
    }

    fun saveMatch(match: SavedMatch?) {
        if (match == null) {
            prefs.edit().remove(KEY_SAVED_MATCH).apply()
            return
        }
        val json = JSONObject().apply {
            put("mode", match.mode.name)
            put("difficulty", match.difficulty.name)
            put("playerColor", match.playerColor.name)
            put("timeControl", match.timeControl.name)
            put("whiteTimeMs", match.whiteTimeMs)
            put("blackTimeMs", match.blackTimeMs)
            put("moves", JSONArray(match.moveUcis))
        }
        prefs.edit().putString(KEY_SAVED_MATCH, json.toString()).apply()
    }

    fun loadMatch(): SavedMatch? {
        val raw = prefs.getString(KEY_SAVED_MATCH, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            val arr = json.getJSONArray("moves")
            val moves = List(arr.length()) { arr.getString(it) }
            SavedMatch(
                mode = GameMode.valueOf(json.getString("mode")),
                difficulty = AiDifficulty.valueOf(json.getString("difficulty")),
                playerColor = PieceColor.valueOf(json.getString("playerColor")),
                timeControl = TimeControl.valueOf(json.getString("timeControl")),
                whiteTimeMs = json.optLong("whiteTimeMs", 0L),
                blackTimeMs = json.optLong("blackTimeMs", 0L),
                moveUcis = moves,
            )
        }.getOrNull()
    }

    companion object {
        private const val KEY_THEME = "board_theme"
        private const val KEY_LEGAL = "show_legal_moves"
        private const val KEY_COORDS = "show_coordinates"
        private const val KEY_EVAL = "show_eval_bar"
        private const val KEY_AUTO_FLIP = "auto_flip_local"
        private const val KEY_HAPTICS = "haptics_enabled"
        private const val KEY_SOUND = "sound_enabled"
        private const val KEY_SAVED_MATCH = "saved_match"
    }
}
