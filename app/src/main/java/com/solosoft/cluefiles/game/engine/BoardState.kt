package com.solosoft.cluefiles.game.engine

import com.solosoft.cluefiles.game.model.Puzzle

/**
 * Immutable in-progress board. Cells are indexed `row * size + col`.
 * - [placements]: suspect id per cell or -1
 * - [eliminations]: × marks
 * - [notes]: bitmask of pencilled suspect ids per cell
 */
data class BoardState(
    val size: Int,
    val placements: List<Int>,
    val eliminations: List<Boolean>,
    val notes: List<Int>,
    val checkedClues: Set<Int> = emptySet(),
    val elapsedSeconds: Long = 0,
    val hintsUsed: Int = 0,
    val solved: Boolean = false,
) {
    val placedCount: Int get() = placements.count { it >= 0 }
    fun cellOf(suspect: Int): Int = placements.indexOf(suspect)
    val isFull: Boolean get() = placedCount == size

    companion object {
        fun empty(size: Int) = BoardState(
            size = size,
            placements = List(size * size) { -1 },
            eliminations = List(size * size) { false },
            notes = List(size * size) { 0 },
        )
    }
}

/** Pure move reducer so every interaction is testable and undoable. */
object BoardActions {

    /**
     * Place [suspect] on [cell]. If the cell already holds that suspect it is removed instead.
     * When [autoEliminate] is on, × marks are added to empty cells sharing the row, column or room.
     */
    fun place(state: BoardState, puzzle: Puzzle, cell: Int, suspect: Int, autoEliminate: Boolean): BoardState {
        if (cell == puzzle.victimCell) return state
        val placements = state.placements.toMutableList()
        val elim = state.eliminations.toMutableList()
        val notes = state.notes.toMutableList()
        if (placements[cell] == suspect) {
            placements[cell] = -1
            return state.copy(placements = placements)
        }
        val previous = placements.indexOf(suspect)
        if (previous >= 0) placements[previous] = -1
        placements[cell] = suspect
        elim[cell] = false
        notes[cell] = 0
        if (autoEliminate) {
            val n = puzzle.size
            val r = cell / n; val c = cell % n; val room = puzzle.rooms[cell]
            for (other in 0 until n * n) {
                if (other == cell || other == puzzle.victimCell || placements[other] >= 0) continue
                if (other / n == r || other % n == c || puzzle.rooms[other] == room) elim[other] = true
            }
        }
        return state.copy(placements = placements, eliminations = elim, notes = notes)
    }

    fun toggleEliminate(state: BoardState, puzzle: Puzzle, cell: Int): BoardState {
        if (cell == puzzle.victimCell || state.placements[cell] >= 0) return state
        val elim = state.eliminations.toMutableList()
        elim[cell] = !elim[cell]
        return state.copy(eliminations = elim)
    }

    fun toggleNote(state: BoardState, puzzle: Puzzle, cell: Int, suspect: Int): BoardState {
        if (cell == puzzle.victimCell || state.placements[cell] >= 0) return state
        val notes = state.notes.toMutableList()
        notes[cell] = notes[cell] xor (1 shl suspect)
        return state.copy(notes = notes)
    }

    fun removeAt(state: BoardState, cell: Int): BoardState {
        if (state.placements[cell] < 0) return state
        val placements = state.placements.toMutableList()
        placements[cell] = -1
        return state.copy(placements = placements)
    }

    fun toggleClue(state: BoardState, index: Int): BoardState =
        state.copy(checkedClues = if (index in state.checkedClues) state.checkedClues - index else state.checkedClues + index)

    /** Apply a hint result; returns the new state (hint counter incremented). */
    fun applyHint(state: BoardState, puzzle: Puzzle, hint: HintResult): BoardState = when (hint) {
        is HintResult.FixMistake -> removeAt(state, hint.row * puzzle.size + hint.col).copy(hintsUsed = state.hintsUsed + 1)
        is HintResult.PlaceSuspect -> place(state, puzzle, hint.row * puzzle.size + hint.col, hint.suspectId, autoEliminate = false)
            .copy(hintsUsed = state.hintsUsed + 1)
        HintResult.AlreadySolved -> state
    }
}
