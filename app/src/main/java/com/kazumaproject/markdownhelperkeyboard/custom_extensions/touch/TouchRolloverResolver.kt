package com.kazumaproject.markdownhelperkeyboard.custom_extensions.touch

/**
 * Pure Kotlin helper deciding which already-held pointer sessions should be
 * committed and removed when a new pointer touches down on a key.
 * Only character-key sessions are rolled over; action keys (delete, space,
 * enter, shift, cursor, etc.) are left untouched.
 */
object TouchRolloverResolver {

    data class PointerEntry<K>(
        val pointerId: K,
        val isCharacterKey: Boolean
    )

    fun <K> pointerIdsToCommitOnNewKeyDown(
        activePointers: List<PointerEntry<K>>,
        newHitKeyPresent: Boolean
    ): List<K> {
        if (!newHitKeyPresent || activePointers.isEmpty()) return emptyList()
        return activePointers
            .asSequence()
            .filter { it.isCharacterKey }
            .map { it.pointerId }
            .toList()
    }
}
