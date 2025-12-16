package pt.isel.chepd.domain

data class DiceRoll(
    val id: Int,
    val turn: Turn,
    val rollNumber: Int,
    val faces: List<DiceFace>,
) {
    init {
        require(faces.isNotEmpty()) { "faces must not be empty" }
    }
    private fun faceStr(face: DiceFace) = face.name.lowercase().replaceFirstChar { it.uppercase() }

    fun roll(heldDice: List<DiceFace> = emptyList()): DiceRoll {
        val diceCount = 5

        val toRoll = diceCount - heldDice.size
        val newFaces = heldDice + List(toRoll) { DiceFace.entries.drop(1).random() }

        return this.copy(rollNumber = this.rollNumber + 1, faces = newFaces)
    }

    fun calculateScore(): Pair<String, Int> {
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
                val face = counts.entries.first { it.value == 5 }.key
                Pair(
                    "five of a kind with ${faceStr(face)}'s",
                    five + face.ordinal
                )
            }
            // four of a Kind
            countsDesc[0] == 4 -> {
                val face = counts.entries.first { it.value == 4 }.key
                val kickerFace = counts.filterValues { it == 1 }.keys.maxByOrNull { it.ordinal } ?: face
                Pair(
                    "four of a kind with ${faceStr(face)}'s",
                    four + face.ordinal * 10 + kickerFace.ordinal
                )
            }
            // full House (3 + 2)
            countsDesc[0] == 3 && countsDesc[1] == 2 -> {
                val triple = counts.entries.first { it.value == 3 }.key
                val pairFace = counts.entries.first { it.value == 2 }.key
                Pair(
                    "full house with three ${faceStr(triple)}'s and two ${faceStr(pairFace)}'s",
                    full + triple.ordinal * 10 + pairFace.ordinal
                )
            }
            // straight: five unique and contiguous ordinals
            unique == 5 && maxOrd - minOrd == 4 -> {
                Pair(
                    "straight starting at ${faces.maxByOrNull { it.ordinal }?.name?.lowercase()}",
                    straight + maxOrd
                )
            }
            // three of a Kind
            countsDesc[0] == 3 -> {
                val face = counts.entries.first { it.value == 3 }.key
                val kickerFaces = counts.filterValues { it == 1 }.keys.sortedByDescending { it.ordinal }
                val highKicker = kickerFaces.getOrNull(0) ?: DiceFace.NONE
                Pair(
                    "three of a kind with ${faceStr(face)}'s",
                    three + face.ordinal * 10 + highKicker.ordinal
                )
            }
            // Two pair
            countsDesc[0] == 2 && countsDesc.getOrNull(1) == 2 -> {
                val pairFaces = counts.filterValues { it == 2 }.keys.sortedByDescending { it.ordinal }
                val highPairFace = pairFaces.getOrNull(0) ?: DiceFace.NONE
                val lowPairFace = pairFaces.getOrNull(1) ?: DiceFace.NONE
                val kickerFace = counts.filterValues { it == 1 }.keys.maxByOrNull { it.ordinal } ?: DiceFace.NONE
                Pair(
                    "two pair with ${faceStr(highPairFace)}'s",
                    twoPair + highPairFace.ordinal * 10 + lowPairFace.ordinal * 10 + kickerFace.ordinal
                )
            }
            // One pair
            countsDesc[0] == 2 -> {
                val face = counts.entries.first { it.value == 2 }.key
                val kickerFaces = counts.filterValues { it == 1 }.keys.sortedByDescending { it.ordinal }
                val highKicker = kickerFaces.getOrNull(0) ?: DiceFace.NONE
                Pair(
                    "one pair of ${faceStr(face)}'s",
                    pair + face.ordinal * 10 + highKicker.ordinal
                )
            }

            else -> {
                val highest = faces.maxByOrNull { it.ordinal } ?: DiceFace.NONE
                Pair(
                    "break with high card ${faceStr(highest)}",
                    maxOrd + 1
                )
            }
        }
    }
}
