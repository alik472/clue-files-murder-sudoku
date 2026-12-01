package com.solosoft.cluefiles.core.storage

import android.content.Context
import android.content.SharedPreferences
import com.solosoft.cluefiles.game.engine.BoardState
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class SolveRecord(val seconds: Long, val hints: Int)

data class Settings(
    val autoEliminate: Boolean = true,
    val haptics: Boolean = true,
    val showTimer: Boolean = true,
)

data class DailyStats(
    val current: Int = 0,
    val best: Int = 0,
    val lastSolved: String? = null,
)

/** JSON codec kept free of Android types so it is unit-testable on the JVM. */
object StateCodec {
    fun encode(state: BoardState): String = JSONObject().apply {
        put("size", state.size)
        put("placements", JSONArray(state.placements))
        put("eliminations", JSONArray(state.eliminations))
        put("notes", JSONArray(state.notes))
        put("checkedClues", JSONArray(state.checkedClues.sorted()))
        put("elapsedSeconds", state.elapsedSeconds)
        put("hintsUsed", state.hintsUsed)
        put("solved", state.solved)
    }.toString()

    fun decode(json: String): BoardState? = runCatching {
        val o = JSONObject(json)
        val size = o.getInt("size")
        fun ints(key: String) = o.getJSONArray(key).let { a -> List(a.length()) { a.getInt(it) } }
        val elim = o.getJSONArray("eliminations").let { a -> List(a.length()) { a.getBoolean(it) } }
        val state = BoardState(
            size = size,
            placements = ints("placements"),
            eliminations = elim,
            notes = ints("notes"),
            checkedClues = ints("checkedClues").toSet(),
            elapsedSeconds = o.optLong("elapsedSeconds", 0),
            hintsUsed = o.optInt("hintsUsed", 0),
            solved = o.optBoolean("solved", false),
        )
        require(state.placements.size == size * size && state.eliminations.size == size * size && state.notes.size == size * size)
        state
    }.getOrNull()

    /** Streak update when the daily for [date] is solved. */
    fun nextDaily(stats: DailyStats, date: LocalDate): DailyStats {
        val today = date.toString()
        if (stats.lastSolved == today) return stats
        val continues = stats.lastSolved == date.minusDays(1).toString()
        val current = if (continues) stats.current + 1 else 1
        return DailyStats(current, maxOf(stats.best, current), today)
    }

    /** Streak shown on the home screen: it lapses once a day is missed. */
    fun visibleStreak(stats: DailyStats, today: LocalDate): Int {
        val last = stats.lastSolved ?: return 0
        return if (last == today.toString() || last == today.minusDays(1).toString()) stats.current else 0
    }
}

/** SharedPreferences-backed persistence for progress, streaks, hints, settings and in-progress boards. */
class ProgressStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("cluefiles_progress", Context.MODE_PRIVATE)

    // ---- solved cases
    fun solvedRecords(): Map<String, SolveRecord> {
        val raw = prefs.getString(KEY_SOLVED, null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            o.keys().asSequence().associateWith { k ->
                val r = o.getJSONObject(k); SolveRecord(r.getLong("t"), r.getInt("h"))
            }
        }.getOrDefault(emptyMap())
    }

    fun markSolved(key: String, seconds: Long, hints: Int) {
        val o = runCatching { JSONObject(prefs.getString(KEY_SOLVED, "{}")!!) }.getOrDefault(JSONObject())
        val prev = o.optJSONObject(key)
        if (prev == null || prev.getLong("t") > seconds) {
            o.put(key, JSONObject().put("t", seconds).put("h", hints))
        }
        prefs.edit().putString(KEY_SOLVED, o.toString()).putInt(KEY_SOLVE_COUNT, totalSolves() + 1).apply()
    }

    fun totalSolves(): Int = prefs.getInt(KEY_SOLVE_COUNT, 0)

    // ---- in-progress boards (kill-and-restore)
    fun saveBoard(key: String, state: BoardState) {
        prefs.edit().putString(KEY_BOARD + key, StateCodec.encode(state)).putString(KEY_LAST_CASE, key).apply()
    }

    fun loadBoard(key: String): BoardState? = prefs.getString(KEY_BOARD + key, null)?.let(StateCodec::decode)

    fun clearBoard(key: String) {
        prefs.edit().remove(KEY_BOARD + key).apply()
    }

    fun hasBoard(key: String) = prefs.contains(KEY_BOARD + key)

    /** The case that was open when the app was last killed (cleared on leaving a case normally). */
    var openCase: String?
        get() = prefs.getString(KEY_OPEN_CASE, null)
        set(value) { prefs.edit().putString(KEY_OPEN_CASE, value).apply() }

    // ---- hints
    var hints: Int
        get() = prefs.getInt(KEY_HINTS, STARTING_HINTS)
        set(value) { prefs.edit().putInt(KEY_HINTS, value.coerceAtLeast(0)).apply() }

    fun grantedTransactions(): Set<String> = prefs.getStringSet(KEY_TXNS, emptySet()) ?: emptySet()
    fun addGrantedTransaction(id: String) {
        prefs.edit().putStringSet(KEY_TXNS, grantedTransactions() + id).apply()
    }

    // ---- daily streak
    fun dailyStats(): DailyStats = DailyStats(
        current = prefs.getInt(KEY_DAILY_CUR, 0),
        best = prefs.getInt(KEY_DAILY_BEST, 0),
        lastSolved = prefs.getString(KEY_DAILY_LAST, null),
    )

    fun recordDailySolve(date: LocalDate): DailyStats {
        val next = StateCodec.nextDaily(dailyStats(), date)
        prefs.edit().putInt(KEY_DAILY_CUR, next.current).putInt(KEY_DAILY_BEST, next.best)
            .putString(KEY_DAILY_LAST, next.lastSolved).apply()
        return next
    }

    // ---- settings
    fun settings() = Settings(
        autoEliminate = prefs.getBoolean(KEY_AUTO_ELIM, true),
        haptics = prefs.getBoolean(KEY_HAPTICS, true),
        showTimer = prefs.getBoolean(KEY_TIMER, true),
    )

    fun saveSettings(s: Settings) {
        prefs.edit().putBoolean(KEY_AUTO_ELIM, s.autoEliminate).putBoolean(KEY_HAPTICS, s.haptics)
            .putBoolean(KEY_TIMER, s.showTimer).apply()
    }

    var seenTutorial: Boolean
        get() = prefs.getBoolean(KEY_TUTORIAL, false)
        set(value) { prefs.edit().putBoolean(KEY_TUTORIAL, value).apply() }

    var reviewAsked: Boolean
        get() = prefs.getBoolean(KEY_REVIEW, false)
        set(value) { prefs.edit().putBoolean(KEY_REVIEW, value).apply() }

    // ---- cached entitlements (offline)
    fun cachedEntitlements(): Set<String> = prefs.getStringSet(KEY_ENTITLEMENTS, emptySet()) ?: emptySet()
    fun cacheEntitlements(set: Set<String>) { prefs.edit().putStringSet(KEY_ENTITLEMENTS, set).apply() }

    companion object {
        const val STARTING_HINTS = 5
        private const val KEY_SOLVED = "solved"
        private const val KEY_SOLVE_COUNT = "solve_count"
        private const val KEY_BOARD = "board:"
        private const val KEY_LAST_CASE = "last_case"
        private const val KEY_OPEN_CASE = "open_case"
        private const val KEY_HINTS = "hints"
        private const val KEY_TXNS = "granted_txns"
        private const val KEY_DAILY_CUR = "daily_current"
        private const val KEY_DAILY_BEST = "daily_best"
        private const val KEY_DAILY_LAST = "daily_last"
        private const val KEY_AUTO_ELIM = "auto_eliminate"
        private const val KEY_HAPTICS = "haptics"
        private const val KEY_TIMER = "show_timer"
        private const val KEY_TUTORIAL = "seen_tutorial"
        private const val KEY_REVIEW = "review_asked"
        private const val KEY_ENTITLEMENTS = "entitlements"
    }
}
