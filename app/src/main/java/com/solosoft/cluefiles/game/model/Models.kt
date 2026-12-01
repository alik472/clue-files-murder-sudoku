package com.solosoft.cluefiles.game.model

/** Difficulty tiers map 1:1 to grid size. */
enum class Difficulty(val size: Int) {
    ROOKIE(4), DETECTIVE(5), INSPECTOR(6);

    companion object {
        fun forSize(size: Int): Difficulty = entries.first { it.size == size }
    }
}

/** Canvas-drawn emblem shown inside a suspect avatar. */
enum class Emblem { HAT, PIPE, KEY, ROSE, MONOCLE, TEACUP, CROWN, ANCHOR, MASK, SNOWFLAKE, CANDLE, BOOK, TICKET, LANTERN, FAN, SKI }

/** Visual motif used by a pack's banner art. */
enum class PackMotif { MANOR, TRAIN, HARBOR, MASQUERADE, LODGE }

data class Suspect(
    val id: Int,
    val name: String,
    val colorArgb: Long,
    val emblem: Emblem,
) {
    val initial: Char get() = name.substringAfterLast(' ').first()
    val shortName: String get() = if (name.length <= 12) name else name.substringAfterLast(' ')
}

/**
 * A clue about the (unique) solution. Suspect ids are indexes into the pack's suspect list.
 * Two suspects never share a row or column, so "touching" relations are diagonal contact.
 */
sealed class Clue {
    abstract val suspects: List<Int>

    data class InRoom(val s: Int, val room: Int) : Clue() { override val suspects get() = listOf(s) }
    data class NotInRoom(val s: Int, val room: Int) : Clue() { override val suspects get() = listOf(s) }
    data class InRow(val s: Int, val row: Int) : Clue() { override val suspects get() = listOf(s) }
    data class InCol(val s: Int, val col: Int) : Clue() { override val suspects get() = listOf(s) }
    data class Corner(val s: Int) : Clue() { override val suspects get() = listOf(s) }
    data class Edge(val s: Int) : Clue() { override val suspects get() = listOf(s) }
    data class NotEdge(val s: Int) : Clue() { override val suspects get() = listOf(s) }
    data class AdjacentToVictim(val s: Int) : Clue() { override val suspects get() = listOf(s) }
    data class NotAdjacentToVictim(val s: Int) : Clue() { override val suspects get() = listOf(s) }
    data class SameRowAsVictim(val s: Int) : Clue() { override val suspects get() = listOf(s) }
    data class SameColAsVictim(val s: Int) : Clue() { override val suspects get() = listOf(s) }
    /** The two suspects touch diagonally (they can never touch orthogonally). */
    data class OrthogonalNeighbor(val a: Int, val b: Int) : Clue() { override val suspects get() = listOf(a, b) }
    data class NotAdjacent(val a: Int, val b: Int) : Clue() { override val suspects get() = listOf(a, b) }
    /** a sits in a row above b. */
    data class AboveOf(val a: Int, val b: Int) : Clue() { override val suspects get() = listOf(a, b) }
    /** a sits in a column left of b. */
    data class LeftOf(val a: Int, val b: Int) : Clue() { override val suspects get() = listOf(a, b) }
    data class RowDistance(val a: Int, val b: Int, val distance: Int) : Clue() { override val suspects get() = listOf(a, b) }
}

/**
 * Immutable puzzle. Cells are indexed `row * size + col`.
 * [solution] maps suspect id -> cell index.
 */
data class Puzzle(
    val size: Int,
    val rooms: List<Int>,
    val victimCell: Int,
    val solution: List<Int>,
    val clues: List<Clue>,
    val seed: Long,
) {
    val victimRow: Int get() = victimCell / size
    val victimCol: Int get() = victimCell % size
    val victimRoom: Int get() = rooms[victimCell]
    val killer: Int get() = solution.indexOfFirst { rooms[it] == victimRoom }
    fun roomOf(row: Int, col: Int) = rooms[row * size + col]
    fun roomSize(room: Int) = rooms.count { it == room }
}

data class CasePack(
    val id: String,
    val nameRes: Int,
    val taglineRes: Int,
    val roomNameRes: List<Int>,
    val suspects: List<Suspect>,
    val victims: List<String>,
    val motif: PackMotif,
    val accentArgb: Long,
    val productId: String?,
    val entitlement: String?,
) {
    val isFree: Boolean get() = productId == null
}

/** Reference to a playable case: either a pack case or a daily case. */
data class CaseRef(val packId: String, val index: Int, val dailyDate: String? = null) {
    val key: String get() = dailyDate?.let { "daily:$it" } ?: "$packId:$index"
    val isDaily: Boolean get() = dailyDate != null
}

data class CaseSpec(
    val ref: CaseRef,
    val difficulty: Difficulty,
    val seed: Long,
)
