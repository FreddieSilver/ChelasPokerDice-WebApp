package chepd.domain

import kotlinx.serialization.Serializable

@Serializable
data class DiceRoll(
    val turn: Turn,
    val rollNumber: Int,
    val faces: List<DiceFace>,
) {
    init {
        require(faces.isNotEmpty()) { "faces must not be empty" }
    }

    fun roll(heldDice: List<DiceFace> = emptyList()): DiceRoll {
        val diceCount = 5

        val toRoll = diceCount - heldDice.size
        val newFaces = heldDice + List(toRoll) { DiceFace.entries.toTypedArray().random() }

        return this.copy(rollNumber = this.rollNumber + 1, faces = newFaces)
    }

    fun calculateScore(): Int {
        val counts = faces.groupingBy { it }.eachCount()
        val countsDesc = counts.values.sortedDescending()
        val maxOrd = faces.maxOf { it.ordinal }
        val minOrd = faces.minOf { it.ordinal }
        val unique = counts.size

        val five = 800_000
        val four = 400_000
        val full = 300_000
        val straight = 200_000
        val three = 100_000
        val twoPair = 50_000
        val pair = 10_000

        return when {
            // five of a Kind
            countsDesc[0] == 5 -> {
                val faceOrd = counts.entries.first { it.value == 5 }.key.ordinal
                five + faceOrd
            }
            // four of a Kind
            countsDesc[0] == 4 -> {
                val faceOrd = counts.entries.first { it.value == 4 }.key.ordinal
                four + faceOrd
            }
            // full House (3 + 2)
            countsDesc[0] == 3 && countsDesc[1] == 2 -> {
                val tripleOrd = counts.entries.first { it.value == 3 }.key.ordinal
                val pairOrd = counts.entries.first { it.value == 2 }.key.ordinal
                full + tripleOrd * 10 + pairOrd
            }
            // straight: five unique and contiguous ordinals
            unique == 5 && maxOrd - minOrd == 4 -> {
                straight + maxOrd
            }
            // three of a Kind
            countsDesc[0] == 3 -> {
                val faceOrd = counts.entries.first { it.value == 3 }.key.ordinal
                three + faceOrd
            }
            // Two pair
            countsDesc[0] == 2 && countsDesc.getOrNull(1) == 2 -> {
                val pairOrds = counts.filterValues { it == 2 }.keys.map { it.ordinal }
                val highpair = pairOrds.maxOrNull() ?: 0
                twoPair + highpair
            }
            // One pair
            countsDesc[0] == 2 -> {
                val pairOrd = counts.entries.first { it.value == 2 }.key.ordinal
                pair + pairOrd
            }

            else -> {
                maxOrd + 1
            }
        }
    }
}
