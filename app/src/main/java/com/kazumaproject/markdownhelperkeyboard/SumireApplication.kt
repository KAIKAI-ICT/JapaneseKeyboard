package com.kazumaproject.markdownhelperkeyboard

import android.app.Application
import com.kazumaproject.markdownhelperkeyboard.converter.engine.JapaneseConversionEngine
import com.kazumaproject.markdownhelperkeyboard.converter.engine.SumireDictionaryStore
import com.kazumaproject.markdownhelperkeyboard.data.SumireRepository
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumirePreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class SumireApplication : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var repository: SumireRepository
        private set
    lateinit var preferences: SumirePreferences
        private set
    lateinit var dictionaryStore: SumireDictionaryStore
        private set
    lateinit var conversionEngine: JapaneseConversionEngine
        private set

    private val _systemDictionaryLoaded = MutableStateFlow(false)
    val systemDictionaryLoaded: StateFlow<Boolean> = _systemDictionaryLoaded.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        repository = SumireRepository(this)
        preferences = SumirePreferences(this)
        dictionaryStore = SumireDictionaryStore(this)
        conversionEngine = JapaneseConversionEngine(dictionaryStore, repository)

        appScope.launch {
            runCatching { repository.migratePlaintextSensitiveTemplates() }
            dictionaryStore.loadFastDictionaries()
            dictionaryStore.loadSystemDictionary()
            _systemDictionaryLoaded.value = dictionaryStore.isSystemReady
            dictionaryStore.loadEnglishDictionary()
            preferences.settingsFlow
                .map { it.enabledCategoryDictionaries }
                .distinctUntilChanged()
                .collect { enabledIds ->
                    dictionaryStore.syncCategoryDictionaries(enabledIds)
                }
        }
    }
}
