package com.kazumaproject.markdownhelperkeyboard.ime_service

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype

/**
 * Resolves enabled OS voice input subtypes (`mode == "voice"`) and switches directly
 * without falling back to general keyboard cycling.
 */
object VoiceInputCoordinator {

    fun findVoiceTarget(imm: InputMethodManager?): Pair<String, InputMethodSubtype>? {
        if (imm == null) return null
        for (imi in imm.enabledInputMethodList) {
            val enabledSubtypes = imm.getEnabledInputMethodSubtypeList(imi, true)
            val voiceSubtype = enabledSubtypes.firstOrNull { subtype ->
                subtype.mode.equals("voice", ignoreCase = true)
            }
            if (voiceSubtype != null) {
                return imi.id to voiceSubtype
            }
        }
        return null
    }

    fun switchToVoiceInput(service: InputMethodService): Boolean {
        val imm = service.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            ?: return false
        val target = findVoiceTarget(imm) ?: return false
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                service.switchInputMethod(target.first, target.second)
                true
            } else {
                val token = service.window?.window?.attributes?.token ?: return false
                @Suppress("DEPRECATION")
                imm.setInputMethodAndSubtype(token, target.first, target.second)
                true
            }
        }.getOrDefault(false)
    }
}
