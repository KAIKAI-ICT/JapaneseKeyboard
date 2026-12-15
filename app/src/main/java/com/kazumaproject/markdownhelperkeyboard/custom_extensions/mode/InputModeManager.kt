package com.kazumaproject.markdownhelperkeyboard.custom_extensions.mode

import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode

/**
 * Pure Kotlin policy & transition manager for enabling/disabling [KeyboardInputMode]s,
 * enforcing the minimum-one-enabled-mode invariant, cycling enabled modes, and guarding
 * direct mode transitions and startup/runtime fallbacks.
 */
object InputModeManager {

    val DEFAULT_ENABLED_MODES: Set<KeyboardInputMode> = KeyboardInputMode.entries.toSet()

    fun sanitizeEnabledModes(modes: Set<KeyboardInputMode>): Set<KeyboardInputMode> {
        val ordered = KeyboardInputMode.entries.filterTo(LinkedHashSet()) { it in modes }
        return if (ordered.isEmpty()) setOf(KeyboardInputMode.TENKEY_FLICK) else ordered
    }

    fun orderedEnabledModes(enabledModes: Set<KeyboardInputMode>): List<KeyboardInputMode> {
        val sanitized = sanitizeEnabledModes(enabledModes)
        return KeyboardInputMode.entries.filter { it in sanitized }
    }

    fun canDisableMode(enabledModes: Set<KeyboardInputMode>, target: KeyboardInputMode): Boolean {
        val sanitized = sanitizeEnabledModes(enabledModes)
        return target !in sanitized || sanitized.size > 1
    }

    /**
     * Toggles [target] on or off while guaranteeing at least 1 mode remains enabled.
     */
    fun setModeEnabled(
        enabledModes: Set<KeyboardInputMode>,
        target: KeyboardInputMode,
        enabled: Boolean
    ): Set<KeyboardInputMode> {
        val current = sanitizeEnabledModes(enabledModes)
        if (enabled) {
            return sanitizeEnabledModes(current + target)
        }
        if (current.size <= 1 && target in current) {
            return current
        }
        return sanitizeEnabledModes(current - target)
    }

    /**
     * Ensures a valid enabled mode is returned, falling back to [preferredFallback] (if enabled)
     * or the first enabled mode in canonical order.
     */
    fun resolveValidMode(
        candidateMode: KeyboardInputMode,
        enabledModes: Set<KeyboardInputMode>,
        preferredFallback: KeyboardInputMode? = null
    ): KeyboardInputMode {
        val ordered = orderedEnabledModes(enabledModes)
        if (candidateMode in ordered) return candidateMode
        if (preferredFallback != null && preferredFallback in ordered) return preferredFallback
        return ordered.first()
    }

    /**
     * Advances to the next enabled mode in canonical order, skipping all disabled modes.
     */
    fun nextCycledMode(
        currentMode: KeyboardInputMode,
        enabledModes: Set<KeyboardInputMode>
    ): KeyboardInputMode {
        val ordered = orderedEnabledModes(enabledModes)
        if (ordered.size == 1) return ordered.first()
        val idx = ordered.indexOf(currentMode)
        return if (idx >= 0) ordered[(idx + 1) % ordered.size] else ordered.first()
    }

    /**
     * Returns the short label of the destination mode that [nextCycledMode] will switch to,
     * so mode-cycling keys (e.g. bottom-left in ABC mode) display the next target rather than
     * repeating the currently active mode label.
     */
    fun modeSwitchLabel(
        currentMode: KeyboardInputMode,
        enabledModes: Set<KeyboardInputMode>
    ): String = nextCycledMode(currentMode, enabledModes).shortLabel

    /**
     * Guards direct mode switches (such as the TenKey "ABC" key).
     * If [targetMode] is disabled, keeps the current valid mode instead of entering a disabled mode.
     */
    fun resolveDirectSwitch(
        currentMode: KeyboardInputMode,
        targetMode: KeyboardInputMode,
        enabledModes: Set<KeyboardInputMode>
    ): KeyboardInputMode {
        val ordered = orderedEnabledModes(enabledModes)
        if (targetMode in ordered) return targetMode
        return resolveValidMode(currentMode, enabledModes)
    }

    fun encodeEnabledModes(enabledModes: Set<KeyboardInputMode>): Set<String> =
        sanitizeEnabledModes(enabledModes).mapTo(LinkedHashSet()) { it.name }

    /**
     * Decodes persisted mode names. Null (fresh install) enables all modes;
     * empty or unrecognized sets fall back safely to at least one enabled mode.
     */
    fun decodeEnabledModes(raw: Set<String>?): Set<KeyboardInputMode> {
        if (raw == null) return DEFAULT_ENABLED_MODES
        val parsed = raw.mapNotNull { name ->
            KeyboardInputMode.entries.firstOrNull { it.name == name }
        }.toSet()
        return sanitizeEnabledModes(parsed)
    }
}
