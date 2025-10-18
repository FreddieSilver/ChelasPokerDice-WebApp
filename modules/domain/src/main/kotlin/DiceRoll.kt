package chepd.domain

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class DiceRoll(
    val turn: Turn,
    val rollNumber: Int,
    val faces: List<DiceFace>,
) {
    init {
        require(faces.isNotEmpty()) { "faces must not be empty" }
    }

    fun roll(): DiceRoll {
        if (rollNumber < 3)  {
            return this
        }
        val newFaces = faces.map { DiceFace.values().random() }
        return this.copy(faces = newFaces)
    }

    fun calculateScore(): Int {
        val counts = faces.groupingBy { it }.eachCount()
        val countsDesc = counts.values.sortedDescending()
        val maxOrd = faces.maxOf { it.ordinal }
        val minOrd = faces.minOf { it.ordinal }
        val unique = counts.size

        val FIVE = 800_000
        val FOUR = 400_000
        val FULL = 300_000
        val STRAIGHT = 200_000
        val THREE = 100_000
        val TWO_PAIR = 50_000
        val PAIR = 10_000

        return when {
            // Five of a Kind
            countsDesc[0] == 5 -> {
                val faceOrd = counts.entries.first { it.value == 5 }.key.ordinal
                FIVE + faceOrd
            }
            // Four of a Kind
            countsDesc[0] == 4 -> {
                val faceOrd = counts.entries.first { it.value == 4 }.key.ordinal
                FOUR + faceOrd
            }
            // Full House (3 + 2)
            countsDesc[0] == 3 && countsDesc[1] == 2  -> {
                val tripleOrd = counts.entries.first { it.value == 3 }.key.ordinal
                val pairOrd = counts.entries.first { it.value == 2 }.key.ordinal
                FULL + tripleOrd * 10 + pairOrd
            }
            // Straight: five unique and contiguous ordinals
            unique == 5 && maxOrd - minOrd == 4 -> {
                STRAIGHT + maxOrd
            }
            // Three of a Kind
            countsDesc[0] == 3 -> {
                val faceOrd = counts.entries.first { it.value == 3 }.key.ordinal
                THREE + faceOrd
            }
            // Two Pair
            countsDesc[0] == 2 && countsDesc.getOrNull(1) == 2 -> {
                val pairOrds = counts.filterValues { it == 2 }.keys.map { it.ordinal }
                val highPair = pairOrds.maxOrNull() ?: 0
                TWO_PAIR + highPair
            }
            // One Pair
            countsDesc[0] == 2 -> {
                val pairOrd = counts.entries.first { it.value == 2 }.key.ordinal
                PAIR + pairOrd
            }

            else -> {
                maxOrd + 1
            }
        }
    }
}
