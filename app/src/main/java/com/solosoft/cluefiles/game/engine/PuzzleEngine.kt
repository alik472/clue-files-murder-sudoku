package com.solosoft.cluefiles.game.engine

import com.solosoft.cluefiles.game.model.Clue
import com.solosoft.cluefiles.game.model.Puzzle
import kotlin.math.abs
import kotlin.random.Random

sealed class HintResult {
    data class FixMistake(val row: Int, val col: Int, val suspectId: Int) : HintResult()
    data class PlaceSuspect(val row: Int, val col: Int, val suspectId: Int) : HintResult()
    data object AlreadySolved : HintResult()
}

/** Result of checking a fully placed board. */
data class Verdict(
    val solved: Boolean,
    val conflictCells: Set<Int>,
    val reason: Reason?,
    val failedClues: List<Int>,
) {
    enum class Reason { ROW, COLUMN, ROOM, VICTIM_CELL, CLUE }
}

/** Static board geometry the solver works against. */
data class Board(val size: Int, val rooms: List<Int>, val victimCell: Int)

/**
 * Pure-Kotlin deterministic Murder Sudoku engine.
 * - N suspects, one per row, column and room, never on the victim's cell.
 * - The suspect sharing the victim's room is the killer.
 */
object PuzzleEngine {

    // ------------------------------------------------------------------ clue evaluation

    private fun adjacentKing(a: Int, b: Int, n: Int): Boolean {
        val dr = abs(a / n - b / n); val dc = abs(a % n - b % n)
        return dr <= 1 && dc <= 1 && (dr + dc) > 0
    }

    private fun isEdge(cell: Int, n: Int): Boolean {
        val r = cell / n; val c = cell % n
        return r == 0 || c == 0 || r == n - 1 || c == n - 1
    }

    private fun isCorner(cell: Int, n: Int): Boolean {
        val r = cell / n; val c = cell % n
        return (r == 0 || r == n - 1) && (c == 0 || c == n - 1)
    }

    /** Unary check of a clue for one suspect at [cell]; returns null for binary clues. */
    fun unaryHolds(clue: Clue, cell: Int, board: Board): Boolean? {
        val n = board.size
        val r = cell / n; val c = cell % n
        val v = board.victimCell
        return when (clue) {
            is Clue.InRoom -> board.rooms[cell] == clue.room
            is Clue.NotInRoom -> board.rooms[cell] != clue.room
            is Clue.InRow -> r == clue.row
            is Clue.InCol -> c == clue.col
            is Clue.Corner -> isCorner(cell, n)
            is Clue.Edge -> isEdge(cell, n)
            is Clue.NotEdge -> !isEdge(cell, n)
            is Clue.AdjacentToVictim -> abs(r - v / n) + abs(c - v % n) == 1
            is Clue.NotAdjacentToVictim -> abs(r - v / n) + abs(c - v % n) != 1
            is Clue.SameRowAsVictim -> r == v / n
            is Clue.SameColAsVictim -> c == v % n
            else -> null
        }
    }

    fun binaryHolds(clue: Clue, cellA: Int, cellB: Int, n: Int): Boolean = when (clue) {
        is Clue.OrthogonalNeighbor -> adjacentKing(cellA, cellB, n)
        is Clue.NotAdjacent -> !adjacentKing(cellA, cellB, n)
        is Clue.AboveOf -> cellA / n < cellB / n
        is Clue.LeftOf -> cellA % n < cellB % n
        is Clue.RowDistance -> abs(cellA / n - cellB / n) == clue.distance
        else -> true
    }

    /** Does [clue] hold for a full assignment (suspect -> cell)? */
    fun holds(clue: Clue, pos: List<Int>, board: Board): Boolean {
        val s = clue.suspects
        return if (s.size == 1) unaryHolds(clue, pos[s[0]], board)!!
        else binaryHolds(clue, pos[s[0]], pos[s[1]], board.size)
    }

    // ------------------------------------------------------------------ solver

    /** All row->col permutations whose cells occupy N distinct rooms and avoid the victim cell. */
    fun validGeometries(board: Board): List<IntArray> {
        val n = board.size
        val out = ArrayList<IntArray>()
        val perm = IntArray(n)
        val usedCol = BooleanArray(n)
        val usedRoom = BooleanArray(n)
        fun rec(row: Int) {
            if (row == n) { out.add(perm.copyOf()); return }
            for (col in 0 until n) {
                if (usedCol[col]) continue
                val cell = row * n + col
                if (cell == board.victimCell) continue
                val room = board.rooms[cell]
                if (usedRoom[room]) continue
                usedCol[col] = true; usedRoom[room] = true; perm[row] = col
                rec(row + 1)
                usedCol[col] = false; usedRoom[room] = false
            }
        }
        rec(0)
        return out
    }

    /**
     * Exact CSP solver. Returns up to [limit] assignments (suspect -> cell) satisfying all
     * placement rules and every clue.
     */
    fun solveAll(board: Board, clues: List<Clue>, limit: Int = 2): List<List<Int>> {
        val n = board.size
        val results = ArrayList<List<Int>>()
        val unary = Array(n) { ArrayList<Clue>() }
        val binary = ArrayList<Clue>()
        for (cl in clues) {
            if (cl.suspects.size == 1) unary[cl.suspects[0]].add(cl) else binary.add(cl)
        }
        val geometries = validGeometries(board)
        val pos = IntArray(n) { -1 }
        for (geo in geometries) {
            val cells = IntArray(n) { row -> row * n + geo[row] }
            // unary domain pruning
            val domains = Array(n) { s -> cells.filter { cell -> unary[s].all { unaryHolds(it, cell, board)!! } } }
            if (domains.any { it.isEmpty() }) continue
            val order = (0 until n).sortedBy { domains[it].size }
            val used = HashSet<Int>()
            fun consistent(s: Int): Boolean {
                for (cl in binary) {
                    val a = cl.suspects[0]; val b = cl.suspects[1]
                    if (a != s && b != s) continue
                    if (pos[a] < 0 || pos[b] < 0) continue
                    if (!binaryHolds(cl, pos[a], pos[b], n)) return false
                }
                return true
            }
            fun rec(i: Int): Boolean {
                if (i == n) {
                    results.add(pos.toList())
                    return results.size >= limit
                }
                val s = order[i]
                for (cell in domains[s]) {
                    if (cell in used) continue
                    pos[s] = cell; used.add(cell)
                    if (consistent(s) && rec(i + 1)) return true
                    used.remove(cell); pos[s] = -1
                }
                return false
            }
            if (rec(0)) return results
            pos.fill(-1)
        }
        return results
    }

    fun countSolutions(board: Board, clues: List<Clue>, limit: Int = 2): Int =
        solveAll(board, clues, limit).size

    fun boardOf(p: Puzzle) = Board(p.size, p.rooms, p.victimCell)

    // ------------------------------------------------------------------ generator

    /** Deterministically generate a puzzle of [size] from [seed]. */
    fun generate(size: Int, seed: Long): Puzzle {
        require(size in 4..6)
        val rnd = Random(seed)
        val maxGeometries = when (size) { 4 -> 12; 5 -> 40; else -> 90 }
        while (true) {
            val rooms = generateRooms(size, rnd) ?: continue
            val roomSizes = IntArray(size).also { s -> rooms.forEach { s[it]++ } }
            val victimCandidates = (0 until size * size).filter { roomSizes[rooms[it]] >= 2 }
            val victim = victimCandidates[rnd.nextInt(victimCandidates.size)]
            val board = Board(size, rooms, victim)
            val geometries = validGeometries(board)
            if (geometries.isEmpty() || geometries.size > maxGeometries) continue
            val geo = geometries[rnd.nextInt(geometries.size)]
            val cells = (0 until size).map { row -> row * size + geo[row] }.shuffled(rnd)
            val solution = cells // suspect i -> cells[i]
            val clues = selectClues(board, solution, geometries, rnd) ?: continue
            return Puzzle(size, rooms, victim, solution, clues, seed)
        }
    }

    /** Random connected partition of the grid into [n] rooms (grown from n random seeds). */
    fun generateRooms(n: Int, rnd: Random): List<Int>? {
        val total = n * n
        val room = IntArray(total) { -1 }
        val sizes = IntArray(n)
        val seeds = (0 until total).shuffled(rnd).take(n)
        seeds.forEachIndexed { i, cell -> room[cell] = i; sizes[i] = 1 }
        var assigned = n
        val maxRoom = n + n / 2 + 1
        while (assigned < total) {
            val frontier = ArrayList<Pair<Int, Int>>() // (cell, room)
            for (cell in 0 until total) {
                if (room[cell] != -1) continue
                for (nb in neighbors(cell, n)) {
                    val r = room[nb]
                    if (r >= 0 && sizes[r] < maxRoom) frontier.add(cell to r)
                }
            }
            if (frontier.isEmpty()) return null
            // prefer growing small rooms to keep the layout balanced
            val minSize = frontier.minOf { sizes[it.second] }
            val pool = frontier.filter { sizes[it.second] <= minSize + 1 }
            val (cell, r) = pool[rnd.nextInt(pool.size)]
            room[cell] = r; sizes[r]++; assigned++
        }
        return room.toList()
    }

    private fun neighbors(cell: Int, n: Int): List<Int> {
        val r = cell / n; val c = cell % n
        val out = ArrayList<Int>(4)
        if (r > 0) out.add(cell - n)
        if (r < n - 1) out.add(cell + n)
        if (c > 0) out.add(cell - 1)
        if (c < n - 1) out.add(cell + 1)
        return out
    }

    fun isConnected(rooms: List<Int>, n: Int, room: Int): Boolean {
        val cells = rooms.indices.filter { rooms[it] == room }
        if (cells.isEmpty()) return false
        val seen = HashSet<Int>(); val stack = ArrayDeque<Int>()
        stack.add(cells[0]); seen.add(cells[0])
        while (stack.isNotEmpty()) {
            val c = stack.removeLast()
            for (nb in neighbors(c, n)) if (rooms[nb] == room && seen.add(nb)) stack.add(nb)
        }
        return seen.size == cells.size
    }

    /** All true clues about [solution], excluding the trivial "killer in victim's room". */
    fun candidateClues(board: Board, solution: List<Int>): List<Clue> {
        val n = board.size
        val v = board.victimCell
        val victimRoom = board.rooms[v]
        val out = ArrayList<Clue>()
        for (s in 0 until n) {
            val cell = solution[s]
            val r = cell / n; val c = cell % n
            val room = board.rooms[cell]
            if (room != victimRoom) out.add(Clue.InRoom(s, room))
            for (x in 0 until n) if (x != room) out.add(Clue.NotInRoom(s, x))
            out.add(Clue.InRow(s, r))
            out.add(Clue.InCol(s, c))
            if (isCorner(cell, n)) out.add(Clue.Corner(s))
            if (isEdge(cell, n)) out.add(Clue.Edge(s)) else out.add(Clue.NotEdge(s))
            if (abs(r - v / n) + abs(c - v % n) == 1) out.add(Clue.AdjacentToVictim(s))
            else out.add(Clue.NotAdjacentToVictim(s))
            if (r == v / n) out.add(Clue.SameRowAsVictim(s))
            if (c == v % n) out.add(Clue.SameColAsVictim(s))
        }
        for (a in 0 until n) for (b in 0 until n) {
            if (a == b) continue
            val ca = solution[a]; val cb = solution[b]
            if (a < b) {
                if (adjacentKing(ca, cb, n)) out.add(Clue.OrthogonalNeighbor(a, b))
                else out.add(Clue.NotAdjacent(a, b))
                val d = abs(ca / n - cb / n)
                if (d >= 2) out.add(Clue.RowDistance(a, b, d))
            }
            if (ca / n < cb / n) out.add(Clue.AboveOf(a, b))
            if (ca % n < cb % n) out.add(Clue.LeftOf(a, b))
        }
        return out
    }

    private fun typeWeight(clue: Clue): Double = when (clue) {
        is Clue.InRow, is Clue.InCol -> 0.4
        is Clue.InRoom -> 0.65
        is Clue.NotInRoom -> 0.9
        is Clue.Corner, is Clue.Edge, is Clue.NotEdge -> 1.0
        is Clue.AdjacentToVictim, is Clue.NotAdjacentToVictim,
        is Clue.SameRowAsVictim, is Clue.SameColAsVictim -> 1.1
        else -> 1.25
    }

    private fun typeKey(clue: Clue) = clue::class.simpleName ?: "?"

    /**
     * Greedy clue selection over the explicit solution space, followed by redundancy pruning.
     * Returns null when the size budget can't be met (caller retries with a new layout).
     */
    private fun selectClues(board: Board, solution: List<Int>, geometries: List<IntArray>, rnd: Random): List<Clue>? {
        val n = board.size
        // Enumerate the full (clue-free) solution space: every geometry x every suspect permutation.
        val perms = permutations(n)
        val space = ArrayList<IntArray>(geometries.size * perms.size)
        for (geo in geometries) {
            val cells = IntArray(n) { row -> row * n + geo[row] }
            for (p in perms) space.add(IntArray(n) { s -> cells[p[s]] })
        }
        val candidates = candidateClues(board, solution).shuffled(rnd).toMutableList()
        fun holdsArr(cl: Clue, pos: IntArray): Boolean {
            val s = cl.suspects
            return if (s.size == 1) unaryHolds(cl, pos[s[0]], board)!! else binaryHolds(cl, pos[s[0]], pos[s[1]], n)
        }
        var remaining: List<IntArray> = space
        val chosen = ArrayList<Clue>()
        val typeUse = HashMap<String, Int>()
        val perSuspect = IntArray(n)
        while (remaining.size > 1) {
            var best: Clue? = null
            var bestScore = -1.0
            var bestRemaining: List<IntArray>? = null
            for (cl in candidates) {
                val kept = remaining.filter { holdsArr(cl, it) }
                if (kept.size == remaining.size) continue
                val reduction = 1.0 - kept.size.toDouble() / remaining.size
                val repeat = (typeUse[typeKey(cl)] ?: 0)
                val spread = cl.suspects.maxOf { perSuspect[it] }
                val score = reduction * typeWeight(cl) / (1.0 + 0.6 * repeat + 0.25 * spread) * (0.55 + 0.45 * rnd.nextDouble())
                if (score > bestScore) { bestScore = score; best = cl; bestRemaining = kept }
            }
            if (best == null) return null
            chosen.add(best)
            candidates.remove(best)
            typeUse[typeKey(best)] = (typeUse[typeKey(best)] ?: 0) + 1
            best.suspects.forEach { perSuspect[it]++ }
            remaining = bestRemaining!!
        }
        // Prune redundant clues (random order) while keeping uniqueness.
        val result = chosen.toMutableList()
        for (cl in chosen.shuffled(rnd)) {
            val without = result.filter { it != cl }
            val count = space.count { pos -> without.all { holdsArr(it, pos) } }
            if (count == 1) result.remove(cl)
        }
        val (lo, hi) = clueBudget(n)
        if (result.size !in lo..hi) return null
        // Order: unary clues first, then relations — reads like a case file.
        return result.sortedBy { if (it.suspects.size == 1) 0 else 1 }
    }

    fun clueBudget(n: Int): Pair<Int, Int> = when (n) { 4 -> 4 to 6; 5 -> 5 to 8; else -> 6 to 10 }

    private val permCache = HashMap<Int, List<IntArray>>()

    private fun permutations(n: Int): List<IntArray> = synchronized(permCache) {
        permCache.getOrPut(n) {
            val out = ArrayList<IntArray>()
            fun rec(prefix: IntArray, used: BooleanArray, i: Int) {
                if (i == n) { out.add(prefix.copyOf()); return }
                for (x in 0 until n) if (!used[x]) {
                    used[x] = true; prefix[i] = x; rec(prefix, used, i + 1); used[x] = false
                }
            }
            rec(IntArray(n), BooleanArray(n), 0)
            out
        }
    }

    // ------------------------------------------------------------------ player helpers

    /**
     * Smart hint. [placements] maps cell -> suspect id (or -1).
     * 1) Fix a wrongly placed suspect; 2) otherwise reveal the next unplaced suspect.
     */
    fun computeHint(puzzle: Puzzle, placements: List<Int>): HintResult {
        val n = puzzle.size
        for (cell in placements.indices) {
            val s = placements[cell]
            if (s >= 0 && puzzle.solution[s] != cell) return HintResult.FixMistake(cell / n, cell % n, s)
        }
        val placed = placements.filter { it >= 0 }.toSet()
        // Reveal the killer last so a hint never spoils the twist early.
        val order = (0 until n).sortedBy { if (it == puzzle.killer) 1 else 0 }
        val s = order.firstOrNull { it !in placed } ?: return HintResult.AlreadySolved
        val cell = puzzle.solution[s]
        return HintResult.PlaceSuspect(cell / n, cell % n, s)
    }

    /** Check a board on which every suspect is placed. */
    fun verify(puzzle: Puzzle, placements: List<Int>): Verdict {
        val n = puzzle.size
        val pos = IntArray(n) { -1 }
        placements.forEachIndexed { cell, s -> if (s >= 0) pos[s] = cell }
        if (pos.all { it >= 0 } && pos.toList() == puzzle.solution) return Verdict(true, emptySet(), null, emptyList())
        val occupied = placements.indices.filter { placements[it] >= 0 }
        fun conflictsBy(key: (Int) -> Int): Set<Int> =
            occupied.groupBy(key).values.filter { it.size > 1 }.flatten().toSet()
        if (puzzle.victimCell in occupied) return Verdict(false, setOf(puzzle.victimCell), Verdict.Reason.VICTIM_CELL, emptyList())
        conflictsBy { it / n }.takeIf { it.isNotEmpty() }?.let { return Verdict(false, it, Verdict.Reason.ROW, emptyList()) }
        conflictsBy { it % n }.takeIf { it.isNotEmpty() }?.let { return Verdict(false, it, Verdict.Reason.COLUMN, emptyList()) }
        conflictsBy { puzzle.rooms[it] }.takeIf { it.isNotEmpty() }?.let { return Verdict(false, it, Verdict.Reason.ROOM, emptyList()) }
        val board = boardOf(puzzle)
        val posList = pos.toList()
        val failed = puzzle.clues.indices.filter { !holds(puzzle.clues[it], posList, board) }
        val cells = failed.flatMap { puzzle.clues[it].suspects.map { s -> posList[s] } }.toSet()
        return Verdict(false, cells, Verdict.Reason.CLUE, failed)
    }
}
