package com.solosoft.cluefiles.game.data

import com.solosoft.cluefiles.R
import com.solosoft.cluefiles.game.engine.PuzzleEngine
import com.solosoft.cluefiles.game.model.CasePack
import com.solosoft.cluefiles.game.model.CaseRef
import com.solosoft.cluefiles.game.model.CaseSpec
import com.solosoft.cluefiles.game.model.Difficulty
import com.solosoft.cluefiles.game.model.Emblem
import com.solosoft.cluefiles.game.model.PackMotif
import com.solosoft.cluefiles.game.model.Puzzle
import com.solosoft.cluefiles.game.model.Suspect
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object CaseLibrary {
    const val CASES_PER_PACK = 25
    const val ROOKIE_COUNT = 8
    const val DETECTIVE_COUNT = 10
    const val INSPECTOR_COUNT = 7
    private val DAILY_EPOCH: LocalDate = LocalDate.of(2026, 1, 1)

    val packs: List<CasePack> = listOf(
        CasePack(
            id = "ashford_manor",
            nameRes = R.string.pack_ashford_name,
            taglineRes = R.string.pack_ashford_tagline,
            roomNameRes = listOf(
                R.string.room_ashford_0, R.string.room_ashford_1, R.string.room_ashford_2,
                R.string.room_ashford_3, R.string.room_ashford_4, R.string.room_ashford_5,
            ),
            suspects = listOf(
                Suspect(0, "Colonel Graves", 0xFF7A3B2EL, Emblem.HAT),
                Suspect(1, "Lady Vane", 0xFF8C3D6BL, Emblem.ROSE),
                Suspect(2, "Dr. Hale", 0xFF2F6A5AL, Emblem.MONOCLE),
                Suspect(3, "Mrs. Pike", 0xFF9A6A1FL, Emblem.TEACUP),
                Suspect(4, "Reverend Moss", 0xFF3D4E7AL, Emblem.BOOK),
                Suspect(5, "Butler Finch", 0xFF4A4038L, Emblem.KEY),
            ),
            victims = listOf("Lord Ashford", "Miss Thorne", "Uncle Basil", "Sir Edmund", "Nanny Clare", "Mr. Quill"),
            motif = PackMotif.MANOR,
            accentArgb = 0xFFB4282EL,
            productId = null,
            entitlement = null,
        ),
        CasePack(
            id = "midnight_express",
            nameRes = R.string.pack_express_name,
            taglineRes = R.string.pack_express_tagline,
            roomNameRes = listOf(
                R.string.room_express_0, R.string.room_express_1, R.string.room_express_2,
                R.string.room_express_3, R.string.room_express_4, R.string.room_express_5,
            ),
            suspects = listOf(
                Suspect(0, "Conductor Ruiz", 0xFF2E4A6BL, Emblem.TICKET),
                Suspect(1, "Countess Orlov", 0xFF7B2D4AL, Emblem.CROWN),
                Suspect(2, "Professor Lind", 0xFF3E6B4FL, Emblem.BOOK),
                Suspect(3, "Madame Dupré", 0xFF9B4E2AL, Emblem.FAN),
                Suspect(4, "Porter Jonas", 0xFF5A4A3AL, Emblem.LANTERN),
                Suspect(5, "Mr. Kessler", 0xFF4B3F72L, Emblem.PIPE),
            ),
            victims = listOf("Baron Weiss", "Agent Morrow", "Mrs. Albescu", "The Jeweller", "Captain Ivo", "Herr Brandt"),
            motif = PackMotif.TRAIN,
            accentArgb = 0xFF2E4A6BL,
            productId = "cluefiles_pack_express",
            entitlement = "pack_express",
        ),
        CasePack(
            id = "harbor_fog",
            nameRes = R.string.pack_harbor_name,
            taglineRes = R.string.pack_harbor_tagline,
            roomNameRes = listOf(
                R.string.room_harbor_0, R.string.room_harbor_1, R.string.room_harbor_2,
                R.string.room_harbor_3, R.string.room_harbor_4, R.string.room_harbor_5,
            ),
            suspects = listOf(
                Suspect(0, "Captain Brine", 0xFF1F4E5FL, Emblem.ANCHOR),
                Suspect(1, "Widow Marsh", 0xFF5E3A5AL, Emblem.ROSE),
                Suspect(2, "Keeper Odell", 0xFF8A6A1EL, Emblem.LANTERN),
                Suspect(3, "Fisher Tam", 0xFF3C6A47L, Emblem.HAT),
                Suspect(4, "Clerk Ames", 0xFF4D4D63L, Emblem.KEY),
                Suspect(5, "Smuggler Rook", 0xFF7A2F2FL, Emblem.PIPE),
            ),
            victims = listOf("Harbourmaster Cole", "Old Wren", "Ms. Galloway", "Deckhand Pip", "Mr. Saltash", "Inspector Day"),
            motif = PackMotif.HARBOR,
            accentArgb = 0xFF1F4E5FL,
            productId = "cluefiles_pack_harbor",
            entitlement = "pack_harbor",
        ),
        CasePack(
            id = "royal_masquerade",
            nameRes = R.string.pack_masquerade_name,
            taglineRes = R.string.pack_masquerade_tagline,
            roomNameRes = listOf(
                R.string.room_masq_0, R.string.room_masq_1, R.string.room_masq_2,
                R.string.room_masq_3, R.string.room_masq_4, R.string.room_masq_5,
            ),
            suspects = listOf(
                Suspect(0, "Duke Severin", 0xFF4B2E6BL, Emblem.CROWN),
                Suspect(1, "Contessa Bel", 0xFF8E2C48L, Emblem.MASK),
                Suspect(2, "Jester Pell", 0xFF2F6B60L, Emblem.FAN),
                Suspect(3, "Maestro Vico", 0xFF6B4A22L, Emblem.CANDLE),
                Suspect(4, "Lady Iris", 0xFF3F5D8CL, Emblem.ROSE),
                Suspect(5, "Envoy Strand", 0xFF55453BL, Emblem.MONOCLE),
            ),
            victims = listOf("Prince Aurel", "The Ambassador", "Madame Lys", "Count Ferro", "The Treasurer", "Princess Ana"),
            motif = PackMotif.MASQUERADE,
            accentArgb = 0xFF4B2E6BL,
            productId = "cluefiles_pack_masquerade",
            entitlement = "pack_masquerade",
        ),
        CasePack(
            id = "frostbite_lodge",
            nameRes = R.string.pack_lodge_name,
            taglineRes = R.string.pack_lodge_tagline,
            roomNameRes = listOf(
                R.string.room_lodge_0, R.string.room_lodge_1, R.string.room_lodge_2,
                R.string.room_lodge_3, R.string.room_lodge_4, R.string.room_lodge_5,
            ),
            suspects = listOf(
                Suspect(0, "Guide Torvald", 0xFF2C5A73L, Emblem.SKI),
                Suspect(1, "Heiress Noor", 0xFF84345AL, Emblem.CROWN),
                Suspect(2, "Chef Aubin", 0xFF8A5A22L, Emblem.TEACUP),
                Suspect(3, "Medic Sorensen", 0xFF2E6B52L, Emblem.SNOWFLAKE),
                Suspect(4, "Writer Holm", 0xFF4A4470L, Emblem.BOOK),
                Suspect(5, "Mr. Frost", 0xFF51473FL, Emblem.CANDLE),
            ),
            victims = listOf("Mr. Lindqvist", "The Climber", "Aunt Greta", "Ranger Pell", "Dr. Varga", "Ms. Eklund"),
            motif = PackMotif.LODGE,
            accentArgb = 0xFF2C5A73L,
            productId = "cluefiles_pack_lodge",
            entitlement = "pack_lodge",
        ),
    )

    fun pack(id: String): CasePack = packs.first { it.id == id }

    fun difficultyFor(index: Int): Difficulty = when {
        index < ROOKIE_COUNT -> Difficulty.ROOKIE
        index < ROOKIE_COUNT + DETECTIVE_COUNT -> Difficulty.DETECTIVE
        else -> Difficulty.INSPECTOR
    }

    /** Stable (JVM-spec String.hashCode) seed per case. */
    fun seedFor(packId: String, index: Int): Long = packId.hashCode().toLong() * 7919L + index * 104729L + 17L

    fun caseSpec(packId: String, index: Int): CaseSpec =
        CaseSpec(CaseRef(packId, index), difficultyFor(index), seedFor(packId, index))

    fun dailyDifficulty(date: LocalDate): Difficulty = when (date.dayOfWeek) {
        DayOfWeek.MONDAY, DayOfWeek.TUESDAY -> Difficulty.ROOKIE
        DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY -> Difficulty.DETECTIVE
        else -> Difficulty.INSPECTOR
    }

    fun dailyNumber(date: LocalDate): Int = (ChronoUnit.DAYS.between(DAILY_EPOCH, date) + 1).toInt()

    fun dailySpec(date: LocalDate): CaseSpec {
        val key = "daily-$date"
        return CaseSpec(CaseRef(dailyPackId(date), -1, date.toString()), dailyDifficulty(date), key.hashCode().toLong() * 31L + 7L)
    }

    /** The daily case rotates through the five packs' casts for variety. */
    fun dailyPackId(date: LocalDate): String = packs[Math.floorMod(dailyNumber(date), packs.size)].id

    private val cache = HashMap<String, Puzzle>()

    fun puzzleFor(spec: CaseSpec): Puzzle = synchronized(cache) {
        cache.getOrPut(spec.ref.key) { PuzzleEngine.generate(spec.difficulty.size, spec.seed) }
    }

    fun victimName(pack: CasePack, spec: CaseSpec): String =
        pack.victims[Math.floorMod(spec.seed, pack.victims.size.toLong()).toInt()]
}
