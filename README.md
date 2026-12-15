# Sumire (スミレ) — Offline Privacy-First Japanese Keyboard

Sumire is a privacy-first Japanese & English Android Input Method (`IMEService`) and companion studio rewritten in **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, and **DataStore** using Gradle Kotlin DSL (`settings.gradle.kts` / `app/build.gradle.kts`).

## Core Capabilities

- **100% Offline Privacy**: Declares no `INTERNET` permission (`VIBRATE` only). All kana-kanji conversion, prediction, learning, clipboard history, and custom dictionaries execute locally on-device.
- **Android IME Service & Live Compose Sandbox**: Shares the same Jetpack Compose keyboard UI (`SumireKeyboardPanel`) across the system `InputMethodService` and the in-app interactive testing sandbox (`StudioHomeScreen`).
- **Multiple Input Modes**:
  - **TenKey Flick (`かな`)**: 5-direction Japanese flick input with floating directional preview popups and `゛゜小` cycling.
  - **QWERTY Romaji (`ローマ`)**: Stateful romaji-to-hiragana automaton.
  - **QWERTY English (`ABC`)**: Direct ASCII input with Shift/Caps and symbol page.
  - **50音 Grid (`50音`)**: Direct 10×5 hiragana grid.
  - **Custom FreeFlick Layouts (`カスタム`)**: User-defined grids editable per key across all 5 flick directions.
- **Offline Conversion Engine**:
  - Pure-Kotlin `LoudsTripleDictionary` reading the bundled Mozc LOUDS binary dictionaries (`assets/system/*.dat.zip`) alongside emoji, emoticon, symbol, kotowaza, single-kanji, and reading-correction dictionaries.
  - DP bunsetsu segmentation + predictive search + numeral/counter orthography (`NumeralCounterOrthography`).
  - Date/Time/Japanese Era (`DateCandidateGenerator`), Math Formula `[文字]`/`[TeX]` & Arithmetic Calculator (`FormulaEngine`), User Dictionary, Snippets/Templates, Learned Words, and Candidate Order Overrides.
- **Companion Studio Screens**:
  - **Studio**: Live typing & conversion sandbox, IME enable/picker shortcuts, quick sample chips.
  - **Dictionary Hub**: User Dictionary (JSON export/import), Snippets/Templates (JSON export/import), Candidate Order Override editor, and Learned Words manager.
  - **Custom Layouts**: Visual FreeFlick layout builder and 5-direction key editor.
  - **Clipboard History**: Local Room + file-backed clipboard history with pin/unpin, edit, search, capture, and JSON export/import.
  - **Settings**: 5 keyboard theme presets (`Sumire Violet`, `Midnight Obsidian`, `Classic Paper`, `Sakura Pastel`, `High Contrast`), key height & flick sensitivity sliders, engine feature toggles, and offline open-source notices.

## Omitted / Stubbed Components from Upstream

- Upstream native C++/JNI NDK libraries (`louds_native.cpp`, Zenz/Gemma `ai-runtime` GGUF LLM inference, Vulkan reranker) and external Mushroom plugin IPC AIDL interfaces were omitted in favor of the pure-Kotlin LOUDS engine (`ConverterNativeBridge` reports unavailable so all conversion runs cleanly on JVM/ART without NDK build dependencies).
- Product flavors (`full`, `lite`, `fdroid`, etc.) and XML/Fragment UI were consolidated into a single Jetpack Compose app module (`:app`).

## Build

```bash
./gradlew :app:assembleDebug
```
