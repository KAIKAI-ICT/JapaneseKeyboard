package com.kazumaproject.markdownhelperkeyboard.kana_typo

import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_LEARNED_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_USER_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_USER_TEMPLATE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate

object KanaTypoUserProtection {
    fun isProtectedCandidate(candidate: Candidate): Boolean =
        candidate.isManualLearnedScore ||
            candidate.type == CANDIDATE_TYPE_USER_DICTIONARY ||
            candidate.type == CANDIDATE_TYPE_LEARNED_DICTIONARY ||
            candidate.type == CANDIDATE_TYPE_USER_TEMPLATE
}
