package com.solosoft.cluefiles

import com.solosoft.cluefiles.game.data.CaseLibrary
import com.solosoft.cluefiles.game.engine.HintResult
import com.solosoft.cluefiles.game.engine.PuzzleEngine
import com.solosoft.cluefiles.game.model.CaseSpec
import com.solosoft.cluefiles.game.model.Clue
import com.solosoft.cluefiles.game.model.Puzzle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PuzzleEngineTest {

    private fun allSpecs(): List<CaseSpec> {
        val packSpecs = CaseLibrary.packs.flatMap { pack ->
            (0 until CaseLibrary.CASES_PER_PACK).map { CaseLibrary.caseSpec(pack.id, it) }
        }
        val start = LocalDate.of(2026, 12, 1)
        val daily = (0 until 30).map { CaseLibrary.dailySpec(start.plusDays(it.toLong())) }
        return packSpecs + daily
    }

    private fun assertValid(p: Puzzle, label: String) {
        val n = p.size
        val board = PuzzleEngine.boardOf(p)
        // rooms: exactly n, all connected
        assertEquals("$label room ids", (0 until n).toSet(), p.rooms.toSet())
        for (r in 0 until n) assertTrue("$label room $r connected", PuzzleEngine.isConnected(p.rooms, n, r))
        assertTrue("$label victim room >= 2", p.roomSize(p.victimRoom) >= 2)
        // solution rules
        val cells = p.solution
        assertEquals(n, cells.toSet().size)
        assertEquals("$label rows", (0 until n).toSet(), cells.map { it / n }.toSet())
        assertEquals("$label cols", (0 until n).toSet(), cells.map { it % n }.toSet())
        assertEquals("$label rooms", (0 until n).toSet(), cells.map { p.rooms[it] }.toSet())
        assertFalse("$label victim cell free", p.victimCell in cells)
        // killer
        val killer = p.killer
        assertTrue(killer >= 0)
        assertEquals(p.victimRoom, p.rooms[p.solution[killer]])
        assertEquals(1, cells.count { p.rooms[it] == p.victimRoom })
        // clues
        for (cl in p.clues) assertTrue("$label clue holds $cl", PuzzleEngine.holds(cl, p.solution, board))
        assertFalse("$label no trivial killer clue",
            p.clues.any { it is Clue.InRoom && it.s == killer && it.room == p.victimRoom })
        val sols = PuzzleEngine.solveAll(board, p.clues, limit = 2)
        assertEquals("$label unique", 1, sols.size)
        assertEquals("$label solver matches", p.solution, sols[0])
        val (lo, hi) = PuzzleEngine.clueBudget(n)
        assertTrue("$label clue count ${p.clues.size}", p.clues.size in lo..hi)
    }

    @Test
    fun allPackAndDailyCasesAreValidAndUnique() {
        val specs = allSpecs()
        assertEquals(155, specs.size)
        val t0 = System.currentTimeMillis()
        var worst = 0L
        val counts = HashMap<Int, MutableList<Int>>()
        for (spec in specs) {
            val s = System.currentTimeMillis()
            val p = PuzzleEngine.generate(spec.difficulty.size, spec.seed)
            val dt = System.currentTimeMillis() - s
            worst = maxOf(worst, dt)
            assertEquals(spec.difficulty.size, p.size)
            assertValid(p, spec.ref.key)
            counts.getOrPut(p.size) { mutableListOf() }.add(p.clues.size)
        }
        val total = System.currentTimeMillis() - t0
        println("Generated+verified ${specs.size} cases in ${total}ms (worst single gen ${worst}ms)")
        counts.toSortedMap().forEach { (n, c) -> println("${n}x$n clues: min ${c.min()} max ${c.max()} avg ${"%.1f".format(c.average())}") }
        assertTrue("generation too slow: worst ${worst}ms", worst < 5000)
    }

    @Test
    fun generationIsDeterministic() {
        for (size in 4..6) {
            val a = PuzzleEngine.generate(size, 12345L + size)
            val b = PuzzleEngine.generate(size, 12345L + size)
            assertEquals(a, b)
        }
    }

    @Test
    fun casesAreDistinct() {
        val boards = CaseLibrary.packs.flatMap { pack ->
            (0 until CaseLibrary.CASES_PER_PACK).map {
                val p = CaseLibrary.puzzleFor(CaseLibrary.caseSpec(pack.id, it))
                p.rooms to p.victimCell
            }
        }
        assertTrue(boards.toSet().size >= boards.size - 2)
    }

    @Test
    fun hintFixesMistakeThenPlaces() {
        val p = PuzzleEngine.generate(5, 99L)
        val n = p.size
        val board = MutableList(n * n) { -1 }
        // misplace suspect 0 on a wrong, non-victim cell
        val wrong = (0 until n * n).first { it != p.solution[0] && it != p.victimCell && it !in p.solution }
        board[wrong] = 0
        val h1 = PuzzleEngine.computeHint(p, board)
        assertEquals(HintResult.FixMistake(wrong / n, wrong % n, 0), h1)
        board[wrong] = -1
        val h2 = PuzzleEngine.computeHint(p, board)
        assertTrue(h2 is HintResult.PlaceSuspect)
        h2 as HintResult.PlaceSuspect
        assertEquals(p.solution[h2.suspectId], h2.row * n + h2.col)
        assertTrue("killer revealed last", h2.suspectId != p.killer)
        // fill fully -> solved
        p.solution.forEachIndexed { s, cell -> board[cell] = s }
        assertEquals(HintResult.AlreadySolved, PuzzleEngine.computeHint(p, board))
        assertTrue(PuzzleEngine.verify(p, board).solved)
    }

    @Test
    fun verifyReportsConflicts() {
        val p = PuzzleEngine.generate(4, 7L)
        val n = p.size
        val board = MutableList(n * n) { -1 }
        p.solution.forEachIndexed { s, cell -> board[cell] = s }
        // swap two suspects -> must be detected as a clue violation (unique solution)
        val a = p.solution[0]; val b = p.solution[1]
        board[a] = 1; board[b] = 0
        val v = PuzzleEngine.verify(p, board)
        assertFalse(v.solved)
        assertTrue(v.conflictCells.isNotEmpty())
    }
}
