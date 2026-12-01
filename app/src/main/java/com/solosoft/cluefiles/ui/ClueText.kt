package com.solosoft.cluefiles.ui

import android.content.Context
import com.solosoft.cluefiles.R
import com.solosoft.cluefiles.game.model.CasePack
import com.solosoft.cluefiles.game.model.Clue
import com.solosoft.cluefiles.game.model.Difficulty

fun columnLabel(col: Int): String = ('A' + col).toString()

/** Localized clue sentence built from string-resource templates. */
fun clueText(context: Context, clue: Clue, pack: CasePack): String {
    fun name(i: Int) = pack.suspects[i].name
    fun room(i: Int) = context.getString(pack.roomNameRes[i])
    return when (clue) {
        is Clue.InRoom -> context.getString(R.string.clue_in_room, name(clue.s), room(clue.room))
        is Clue.NotInRoom -> context.getString(R.string.clue_not_in_room, name(clue.s), room(clue.room))
        is Clue.InRow -> context.getString(R.string.clue_in_row, name(clue.s), clue.row + 1)
        is Clue.InCol -> context.getString(R.string.clue_in_col, name(clue.s), columnLabel(clue.col))
        is Clue.Corner -> context.getString(R.string.clue_corner, name(clue.s))
        is Clue.Edge -> context.getString(R.string.clue_edge, name(clue.s))
        is Clue.NotEdge -> context.getString(R.string.clue_not_edge, name(clue.s))
        is Clue.AdjacentToVictim -> context.getString(R.string.clue_adj_victim, name(clue.s))
        is Clue.NotAdjacentToVictim -> context.getString(R.string.clue_not_adj_victim, name(clue.s))
        is Clue.SameRowAsVictim -> context.getString(R.string.clue_same_row_victim, name(clue.s))
        is Clue.SameColAsVictim -> context.getString(R.string.clue_same_col_victim, name(clue.s))
        is Clue.OrthogonalNeighbor -> context.getString(R.string.clue_neighbor, name(clue.a), name(clue.b))
        is Clue.NotAdjacent -> context.getString(R.string.clue_not_adjacent, name(clue.a), name(clue.b))
        is Clue.AboveOf -> context.getString(R.string.clue_above, name(clue.a), name(clue.b))
        is Clue.LeftOf -> context.getString(R.string.clue_left, name(clue.a), name(clue.b))
        is Clue.RowDistance -> context.getString(R.string.clue_row_distance, name(clue.a), name(clue.b), clue.distance)
    }
}

fun difficultyLabel(d: Difficulty): Int = when (d) {
    Difficulty.ROOKIE -> R.string.difficulty_rookie
    Difficulty.DETECTIVE -> R.string.difficulty_detective
    Difficulty.INSPECTOR -> R.string.difficulty_inspector
}

fun formatTime(seconds: Long): String = "%02d:%02d".format(seconds / 60, seconds % 60)
