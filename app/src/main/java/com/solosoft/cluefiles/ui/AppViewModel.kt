package com.solosoft.cluefiles.ui

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.solosoft.cluefiles.ClueFilesApp
import com.solosoft.cluefiles.R
import com.solosoft.cluefiles.core.billing.BillingState
import com.solosoft.cluefiles.core.billing.Products
import com.solosoft.cluefiles.core.billing.PurchaseOutcome
import com.solosoft.cluefiles.core.storage.DailyStats
import com.solosoft.cluefiles.core.storage.Settings
import com.solosoft.cluefiles.core.storage.SolveRecord
import com.solosoft.cluefiles.core.storage.StateCodec
import com.solosoft.cluefiles.game.data.CaseLibrary
import com.solosoft.cluefiles.game.engine.BoardActions
import com.solosoft.cluefiles.game.engine.BoardState
import com.solosoft.cluefiles.game.engine.HintResult
import com.solosoft.cluefiles.game.engine.PuzzleEngine
import com.solosoft.cluefiles.game.engine.Verdict
import com.solosoft.cluefiles.game.model.CasePack
import com.solosoft.cluefiles.game.model.CaseSpec
import com.solosoft.cluefiles.game.model.Puzzle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

sealed class Screen {
    data object Home : Screen()
    data class Pack(val packId: String) : Screen()
    data class Game(val caseKey: String) : Screen()
    data object Shop : Screen()
    data object Settings : Screen()
}

sealed class Tool {
    data class SuspectTool(val id: Int) : Tool()
    data object Eliminate : Tool()
}

data class Victory(
    val killer: Int,
    val killerRoom: Int,
    val seconds: Long,
    val hints: Int,
    val dailyNumber: Int?,
    val streak: Int?,
)

data class GameUi(
    val spec: CaseSpec,
    val pack: CasePack,
    val puzzle: Puzzle,
    val board: BoardState,
    val undo: List<BoardState> = emptyList(),
    val tool: Tool? = null,
    val notesMode: Boolean = false,
    val verdict: Verdict? = null,
    val shakeTick: Int = 0,
    val hintCell: Int? = null,
    val popCell: Int? = null,
    val victory: Victory? = null,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ClueFilesApp
    private val store = app.store
    val billing = app.billing

    private val _stack = MutableStateFlow<List<Screen>>(listOf(Screen.Home))
    val stack: StateFlow<List<Screen>> = _stack.asStateFlow()

    private val _settings = MutableStateFlow(store.settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _hints = MutableStateFlow(store.hints)
    val hints: StateFlow<Int> = _hints.asStateFlow()

    private val _solved = MutableStateFlow(store.solvedRecords())
    val solved: StateFlow<Map<String, SolveRecord>> = _solved.asStateFlow()

    private val _daily = MutableStateFlow(store.dailyStats())
    val daily: StateFlow<DailyStats> = _daily.asStateFlow()

    private val _game = MutableStateFlow<GameUi?>(null)
    val game: StateFlow<GameUi?> = _game.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _toast = MutableStateFlow<String?>(null)
    val toast: StateFlow<String?> = _toast.asStateFlow()

    private val _showTutorial = MutableStateFlow(!store.seenTutorial)
    val showTutorial: StateFlow<Boolean> = _showTutorial.asStateFlow()

    private var toastJob: Job? = null
    private var effectJob: Job? = null

    val billingState: StateFlow<BillingState> get() = billing.state

    init {
        // Kill-and-restore: reopen the case that was on screen.
        store.openCase?.let { key ->
            val spec = specForKey(key)
            if (spec != null) {
                val base = if (spec.ref.isDaily) listOf(Screen.Home) else listOf(Screen.Home, Screen.Pack(spec.ref.packId))
                _stack.value = base + Screen.Game(key)
                loadCase(key)
            } else store.openCase = null
        }
    }

    private fun str(id: Int, vararg args: Any) = getApplication<Application>().getString(id, *args)

    fun showToast(message: String) {
        toastJob?.cancel()
        _toast.value = message
        toastJob = viewModelScope.launch { delay(2600); _toast.value = null }
    }

    // ------------------------------------------------------------------ navigation
    fun navigate(screen: Screen) { _stack.update { it + screen } }

    fun back(): Boolean {
        val s = _stack.value
        if (s.size <= 1) return false
        if (s.last() is Screen.Game) leaveGame()
        _stack.value = s.dropLast(1)
        return true
    }

    fun dismissTutorial() { store.seenTutorial = true; _showTutorial.value = false }
    fun openTutorial() { _showTutorial.value = true }

    // ------------------------------------------------------------------ cases
    fun today(): LocalDate = LocalDate.now()

    fun specForKey(key: String): CaseSpec? = runCatching {
        if (key.startsWith("daily:")) CaseLibrary.dailySpec(LocalDate.parse(key.removePrefix("daily:")))
        else {
            val (pack, idx) = key.split(":")
            CaseLibrary.packs.first { it.id == pack }
            CaseLibrary.caseSpec(pack, idx.toInt())
        }
    }.getOrNull()

    fun packOwned(pack: CasePack) = billing.state.value.owns(pack.entitlement)

    fun solvedInPack(packId: String, solved: Map<String, SolveRecord>): Int =
        (0 until CaseLibrary.CASES_PER_PACK).count { "$packId:$it" in solved }

    /** Cases open progressively: three files ahead of the furthest closed one. */
    fun caseUnlocked(packId: String, index: Int, solved: Map<String, SolveRecord>): Boolean {
        val highest = (0 until CaseLibrary.CASES_PER_PACK).lastOrNull { "$packId:$it" in solved } ?: -1
        return index <= highest + 3
    }

    fun hasProgress(key: String) = store.hasBoard(key)

    fun openCase(key: String) {
        navigate(Screen.Game(key))
        loadCase(key)
    }

    fun openDaily() = openCase("daily:${today()}")

    private fun loadCase(key: String) {
        val spec = specForKey(key) ?: return
        store.openCase = key
        _game.value = null
        _loading.value = true
        viewModelScope.launch {
            val puzzle = withContext(Dispatchers.Default) { CaseLibrary.puzzleFor(spec) }
            val pack = CaseLibrary.pack(spec.ref.packId)
            val saved = store.loadBoard(key)?.takeIf { it.size == puzzle.size && !it.solved }
            _game.value = GameUi(spec, pack, puzzle, saved ?: BoardState.empty(puzzle.size))
            _loading.value = false
        }
    }

    private fun leaveGame() {
        _game.value?.let { g -> if (g.victory == null) store.saveBoard(g.spec.ref.key, g.board) }
        store.openCase = null
        _game.value = null
    }

    fun persistGame() {
        _game.value?.let { g -> if (g.victory == null && !g.board.solved) store.saveBoard(g.spec.ref.key, g.board) }
    }

    fun tick() {
        val g = _game.value ?: return
        if (g.victory != null || g.board.solved) return
        _game.value = g.copy(board = g.board.copy(elapsedSeconds = g.board.elapsedSeconds + 1))
        if (g.board.elapsedSeconds % 5 == 0L) persistGame()
    }

    // ------------------------------------------------------------------ moves
    fun selectTool(tool: Tool) {
        _game.update { g -> g?.copy(tool = if (g.tool == tool) null else tool) }
    }

    fun toggleNotes() { _game.update { it?.copy(notesMode = !it.notesMode) } }

    private fun commit(g: GameUi, next: BoardState, pop: Int? = null) {
        if (next == g.board) return
        val updated = g.copy(board = next, undo = (g.undo + g.board).takeLast(100), verdict = null, popCell = pop, hintCell = null)
        _game.value = updated
        store.saveBoard(g.spec.ref.key, next)
        if (next.isFull) checkBoard()
    }

    fun tapCell(cell: Int) {
        val g = _game.value ?: return
        if (g.victory != null) return
        if (cell == g.puzzle.victimCell) { showToast(str(R.string.victim_cell_blocked)); return }
        when (val tool = g.tool) {
            null -> {
                val occupant = g.board.placements[cell]
                if (occupant >= 0) commit(g, BoardActions.removeAt(g.board, cell))
                else showToast(str(R.string.pick_suspect_first))
            }
            Tool.Eliminate -> commit(g, BoardActions.toggleEliminate(g.board, g.puzzle, cell))
            is Tool.SuspectTool -> {
                if (g.notesMode && g.board.placements[cell] < 0) {
                    commit(g, BoardActions.toggleNote(g.board, g.puzzle, cell, tool.id))
                } else {
                    val next = BoardActions.place(g.board, g.puzzle, cell, tool.id, _settings.value.autoEliminate)
                    commit(g, next, pop = if (next.placements[cell] == tool.id) cell else null)
                }
            }
        }
    }

    fun longPressCell(cell: Int) {
        val g = _game.value ?: return
        if (g.victory != null || cell == g.puzzle.victimCell) return
        commit(g, BoardActions.toggleEliminate(g.board, g.puzzle, cell))
    }

    fun toggleClue(index: Int) {
        val g = _game.value ?: return
        val next = BoardActions.toggleClue(g.board, index)
        _game.value = g.copy(board = next)
        store.saveBoard(g.spec.ref.key, next)
    }

    fun undo() {
        val g = _game.value ?: return
        val prev = g.undo.lastOrNull() ?: return
        val restored = prev.copy(elapsedSeconds = g.board.elapsedSeconds, hintsUsed = g.board.hintsUsed, checkedClues = g.board.checkedClues)
        _game.value = g.copy(board = restored, undo = g.undo.dropLast(1), verdict = null, popCell = null)
        store.saveBoard(g.spec.ref.key, restored)
    }

    fun restart() {
        val g = _game.value ?: return
        val fresh = BoardState.empty(g.puzzle.size).copy(elapsedSeconds = g.board.elapsedSeconds, hintsUsed = g.board.hintsUsed)
        _game.value = g.copy(board = fresh, undo = emptyList(), verdict = null, tool = null)
        store.saveBoard(g.spec.ref.key, fresh)
    }

    private fun checkBoard() {
        val g = _game.value ?: return
        val verdict = PuzzleEngine.verify(g.puzzle, g.board.placements)
        if (verdict.solved) onSolved(g) else {
            _game.value = g.copy(verdict = verdict, shakeTick = g.shakeTick + 1)
            val msg = when (verdict.reason) {
                Verdict.Reason.ROW -> str(R.string.mistake_row)
                Verdict.Reason.COLUMN -> str(R.string.mistake_col)
                Verdict.Reason.ROOM -> str(R.string.mistake_room)
                Verdict.Reason.VICTIM_CELL -> str(R.string.mistake_victim)
                else -> str(R.string.mistake_clue, verdict.failedClues.joinToString(", ") { "#${it + 1}" })
            }
            showToast(msg)
        }
    }

    private fun onSolved(g: GameUi) {
        val key = g.spec.ref.key
        val board = g.board.copy(solved = true)
        val wasAlreadySolved = key in _solved.value
        store.markSolved(key, board.elapsedSeconds, board.hintsUsed)
        store.clearBoard(key)
        _solved.value = store.solvedRecords()
        if (!wasAlreadySolved && store.totalSolves() % 3 == 0) {
            addHints(1)
            showToast(str(R.string.hint_earned_solve))
        }
        var streak: Int? = null
        var dailyNo: Int? = null
        g.spec.ref.dailyDate?.let { d ->
            val date = LocalDate.parse(d)
            dailyNo = CaseLibrary.dailyNumber(date)
            val stats = store.recordDailySolve(date)
            _daily.value = stats
            streak = stats.current
        }
        val killer = g.puzzle.killer
        _game.value = g.copy(
            board = board,
            verdict = null,
            tool = null,
            victory = Victory(killer, g.puzzle.victimRoom, board.elapsedSeconds, board.hintsUsed, dailyNo, streak),
        )
    }

    fun visibleStreak(): Int = StateCodec.visibleStreak(_daily.value, today())

    /** Next case in the same pack, if any and unlocked. */
    fun nextCaseKey(): String? {
        val g = _game.value ?: return null
        if (g.spec.ref.isDaily) return null
        val next = g.spec.ref.index + 1
        if (next >= CaseLibrary.CASES_PER_PACK) return null
        return "${g.spec.ref.packId}:$next"
    }

    fun goNextCase() {
        val nextKey = nextCaseKey()
        store.openCase = null
        _game.value = null
        _stack.update { it.dropLast(1) }
        if (nextKey != null) openCase(nextKey)
    }

    fun closeVictory() {
        store.openCase = null
        _game.value = null
        _stack.update { if (it.size > 1) it.dropLast(1) else it }
    }

    fun shouldAskReview(): Boolean = !store.reviewAsked && store.totalSolves() >= 4
    fun markReviewAsked() { store.reviewAsked = true }

    // ------------------------------------------------------------------ hints
    fun useHint() {
        val g = _game.value ?: return
        if (_hints.value <= 0) return
        val hint = PuzzleEngine.computeHint(g.puzzle, g.board.placements)
        if (hint == HintResult.AlreadySolved) return
        _hints.value = _hints.value - 1
        store.hints = _hints.value
        val next = BoardActions.applyHint(g.board, g.puzzle, hint)
        val n = g.puzzle.size
        val (cell, msg) = when (hint) {
            is HintResult.FixMistake -> (hint.row * n + hint.col) to str(R.string.hint_fix, g.pack.suspects[hint.suspectId].name)
            is HintResult.PlaceSuspect -> (hint.row * n + hint.col) to str(R.string.hint_place, g.pack.suspects[hint.suspectId].name)
            HintResult.AlreadySolved -> null to ""
        }
        _game.value = g.copy(board = next, undo = (g.undo + g.board).takeLast(100), verdict = null, hintCell = cell, popCell = cell)
        store.saveBoard(g.spec.ref.key, next)
        showToast(msg)
        effectJob?.cancel()
        effectJob = viewModelScope.launch {
            delay(2400)
            _game.update { it?.copy(hintCell = null) }
        }
        if (next.isFull) checkBoard()
    }

    fun addHints(count: Int) {
        _hints.value = _hints.value + count
        store.hints = _hints.value
    }

    // ------------------------------------------------------------------ purchases
    fun purchase(activity: Activity?, productId: String) {
        if (activity == null) return
        billing.purchase(activity, productId) { outcome, txn ->
            when (outcome) {
                PurchaseOutcome.Success -> {
                    if (productId == Products.HINTS_25) {
                        val id = txn ?: "hints-${System.currentTimeMillis()}"
                        if (id !in store.grantedTransactions()) {
                            store.addGrantedTransaction(id)
                            addHints(Products.HINTS_PER_PACK)
                        }
                    }
                    showToast(str(R.string.purchase_success))
                }
                PurchaseOutcome.Cancelled -> Unit
                PurchaseOutcome.Unavailable -> showToast(str(R.string.billing_unavailable))
                is PurchaseOutcome.Failed -> showToast(str(R.string.purchase_failed, outcome.message))
            }
        }
    }

    fun restorePurchases() {
        billing.restore { outcome, any ->
            when (outcome) {
                PurchaseOutcome.Success -> showToast(str(if (any) R.string.restore_done else R.string.restore_none))
                PurchaseOutcome.Unavailable -> showToast(str(R.string.billing_unavailable))
                is PurchaseOutcome.Failed -> showToast(str(R.string.purchase_failed, outcome.message))
                PurchaseOutcome.Cancelled -> Unit
            }
        }
    }

    // ------------------------------------------------------------------ settings
    fun updateSettings(s: Settings) { _settings.value = s; store.saveSettings(s) }

    fun shareText(): String? {
        val g = _game.value ?: return null
        val v = g.victory ?: return null
        val ctx = getApplication<Application>()
        return if (v.dailyNumber != null) {
            val n = g.puzzle.size
            val squares = "🔍" + (0 until n).joinToString("") { if (it < v.hints) "🟨" else "🟩" }
            ctx.getString(R.string.share_daily, v.dailyNumber, n, formatTime(v.seconds), v.hints, v.streak ?: 1) + "\n" + squares
        } else {
            ctx.getString(R.string.share_case, ctx.getString(g.pack.nameRes), g.spec.ref.index + 1, formatTime(v.seconds)) +
                "\nhttps://play.google.com/store/apps/details?id=com.solosoft.cluefiles"
        }
    }
}
