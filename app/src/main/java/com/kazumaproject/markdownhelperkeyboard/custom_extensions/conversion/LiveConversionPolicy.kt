package com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion

import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_PARTIAL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate

/**
 * Pure Kotlin policy for real-time Live Conversion (ライブ変換) previewing and commit behavior
 * shared between IMEService and the in-app sandbox.
 */
object LiveConversionPolicy {

    /**
     * Resolves the text that should be shown in the editor's composing span right after
     * candidate generation completes or updates.
     */
    fun resolveComposingPreview(
        reading: String,
        pendingRomaji: String,
        candidates: List<Candidate>,
        liveConversionEnabled: Boolean,
        isEnglishMode: Boolean,
        isSegmentAdjusted: Boolean,
        isManuallyConverting: Boolean,
        selectedCandidateIndex: Int
    ): String {
        if (reading.isEmpty()) return pendingRomaji
        if (isManuallyConverting && selectedCandidateIndex in candidates.indices) {
            return candidates[selectedCandidateIndex].commitText + pendingRomaji
        }
        if (!liveConversionEnabled || isEnglishMode || isSegmentAdjusted) {
            return reading + pendingRomaji
        }
        val top = selectPrimaryLiveCandidate(candidates) ?: return reading + pendingRomaji
        return top.commitText + pendingRomaji
    }

    /**
     * Selects the candidate to commit when Enter/Confirm is pressed while composing under
     * Live Conversion, or null when raw composing text should be committed.
     */
    fun resolveCandidateForCommit(
        candidates: List<Candidate>,
        selectedCandidateIndex: Int,
        isManuallyConverting: Boolean,
        liveConversionEnabled: Boolean,
        isEnglishMode: Boolean,
        isSegmentAdjusted: Boolean
    ): Candidate? {
        val selected = candidates.getOrNull(selectedCandidateIndex)
        if (selected != null && (isManuallyConverting || selectedCandidateIndex > 0)) {
            return selected
        }
        if (liveConversionEnabled && !isEnglishMode && !isSegmentAdjusted) {
            return selectPrimaryLiveCandidate(candidates)
        }
        return null
    }

    private fun selectPrimaryLiveCandidate(candidates: List<Candidate>): Candidate? =
        candidates.firstOrNull { it.type != CANDIDATE_TYPE_PARTIAL }

    /**
     * Builds fallback ASCII/Title/Upper variants from raw Romanized keystrokes typed in
     * QWERTY Romaji mode so users can pick the literal Latin spelling without switching to ABC.
     */
    fun buildRomajiLatinVariants(rawRomaji: String): List<String> {
        val clean = rawRomaji.trim()
        if (clean.isEmpty() || !clean.any { it in 'a'..'z' || it in 'A'..'Z' }) return emptyList()
        val lower = clean.lowercase()
        val title = lower.replaceFirstChar { it.uppercaseChar() }
        val upper = lower.uppercase()
        return listOf(clean, lower, title, upper).distinct()
    }
}
