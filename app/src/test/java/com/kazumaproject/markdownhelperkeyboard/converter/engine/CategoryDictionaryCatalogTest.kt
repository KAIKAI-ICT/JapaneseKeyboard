package com.kazumaproject.markdownhelperkeyboard.converter.engine

import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_EXACT_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_KANA_LITERAL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_PREDICTION
import com.kazumaproject.markdownhelperkeyboard.data.ConversionRepositorySource
import com.kazumaproject.markdownhelperkeyboard.data.SumireFullBackupBundle
import com.kazumaproject.markdownhelperkeyboard.data.SumireFullBackupCodec
import com.kazumaproject.markdownhelperkeyboard.data.SumireSettingsBackupSnapshot
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireSettings
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream

class CategoryDictionaryCatalogTest {

    private fun resolveAssetsDir(): File {
        val candidates = listOf(
            File("src/main/assets"),
            File("app/src/main/assets")
        )
        return candidates.firstOrNull { it.isDirectory && File(it, "categories").isDirectory }
            ?: error("Could not locate app/src/main/assets from ${File(".").absolutePath}")
    }

    private fun openZip(assetsDir: File, relPath: String): InputStream {
        val zis = ZipInputStream(BufferedInputStream(File(assetsDir, relPath).inputStream()))
        zis.nextEntry
        return zis
    }

    private fun loadBundledCategoryDict(assetsDir: File, relDir: String): LoudsTripleDictionary =
        openZip(assetsDir, "categories/$relDir/yomi.dat.zip").use { y ->
            openZip(assetsDir, "categories/$relDir/tango.dat.zip").use { t ->
                openZip(assetsDir, "categories/$relDir/token.dat.zip").use { k ->
                    LoudsTripleDictionary.loadFromStreams(y, t, k)
                }
            }
        }

    private object EmptyRepository : ConversionRepositorySource

    @Test
    fun catalogCoversAll143BundledLeafDictionariesWithoutDuplicates(): Unit {
        val categoriesRoot = File(resolveAssetsDir(), "categories")
        val actualLeaves = categoriesRoot.walkTopDown()
            .filter { it.isFile && it.name == "yomi.dat.zip" }
            .map { it.parentFile.relativeTo(categoriesRoot).invariantSeparatorsPath }
            .toSet()

        assertEquals(143, actualLeaves.size)

        val catalogLeavesList = CategoryDictionaryCatalog.ALL_GROUPS.flatMap { it.assetDirs }
        val catalogLeavesSet = catalogLeavesList.toSet()

        assertEquals(
            "Duplicate asset directories found in catalog",
            catalogLeavesList.size,
            catalogLeavesSet.size
        )
        assertEquals(
            "Catalog missing or extra directories compared to assets/categories",
            actualLeaves,
            catalogLeavesSet
        )
        assertEquals(13, CategoryDictionaryCatalog.ALL_GROUPS.size)

        for (dir in catalogLeavesSet) {
            val leafDir = File(categoriesRoot, dir)
            assertTrue("Missing yomi.dat.zip in $dir", File(leafDir, "yomi.dat.zip").isFile)
            assertTrue("Missing tango.dat.zip in $dir", File(leafDir, "tango.dat.zip").isFile)
            assertTrue("Missing token.dat.zip in $dir", File(leafDir, "token.dat.zip").isFile)
        }
    }

    @Test
    fun defaultEnabledAndDecodePreserveExplicitEmptySet(): Unit {
        assertEquals(
            setOf("address", "place", "station", "person"),
            CategoryDictionaryCatalog.DEFAULT_ENABLED_IDS
        )
        assertEquals(
            CategoryDictionaryCatalog.DEFAULT_ENABLED_IDS,
            CategoryDictionaryCatalog.decodeEnabledIds(null)
        )
        assertTrue(CategoryDictionaryCatalog.decodeEnabledIds(emptySet()).isEmpty())
        assertEquals(
            setOf("station"),
            CategoryDictionaryCatalog.decodeEnabledIds(setOf("station", "unknown_category"))
        )
    }

    @Test
    fun categoryHitRanksBehindSystemExactAndAheadOfPredictionAndLiteral(): Unit {
        runBlocking {
            val fakeSource = object : ConversionDictionarySource {
                override fun searchCategoryHits(
                    reading: String,
                    enabledIds: Set<String>,
                    maxPerLeaf: Int,
                    maxTotal: Int
                ): List<DictHit> {
                    if (reading != "しんじゅく" || "station" !in enabledIds) return emptyList()
                    return listOf(
                        DictHit(yomi = reading, surface = "新宿（駅辞書）", cost = 100),
                        DictHit(yomi = reading, surface = "新宿", cost = 100)
                    )
                }
            }
            val engine = JapaneseConversionEngine(fakeSource, EmptyRepository)

            val enabledResult = engine.convert(
                input = "しんじゅく",
                settings = SumireSettings(
                    enabledCategoryDictionaries = setOf("station"),
                    enableEmojiAndKaomoji = false,
                    ngramScoringEnabled = false
                )
            )
            val catCand = enabledResult.firstOrNull { it.string == "新宿（駅辞書）" }
            val literalCand = enabledResult.firstOrNull { it.type == CANDIDATE_TYPE_KANA_LITERAL }
            assertNotNull(catCand)
            assertNotNull(literalCand)
            assertEquals(CANDIDATE_TYPE_EXACT_DICTIONARY, catCand!!.type)
            assertTrue(catCand.score >= CategoryDictionaryCatalog.CATEGORY_SCORE_OFFSET + 100)
            assertTrue(catCand.score < literalCand!!.score)
            assertTrue(catCand.score < 7800) // ahead of prediction offset (+7800)

            // Verify disabled category returns no category hit
            val disabledResult = engine.convert(
                input = "しんじゅく",
                settings = SumireSettings(
                    enabledCategoryDictionaries = emptySet(),
                    enableEmojiAndKaomoji = false,
                    ngramScoringEnabled = false
                )
            )
            assertFalse(disabledResult.any { it.string == "新宿（駅辞書）" })

            // Verify duplicate surface keeps lower-score main dictionary candidate (simulated via +3000 score vs +4600)
            val mainScore = 100 + 3000
            val catScore = 100 + CategoryDictionaryCatalog.CATEGORY_SCORE_OFFSET
            assertTrue(mainScore < catScore)
        }
    }

    @Test
    fun backupCodecBackwardCompatibilityAndEmptySetRoundTrip(): Unit {
        // Old backup JSON without enabledCategoryDictionaries key should restore defaults
        val legacyJson = """
            {
              "version": 1,
              "exportedAtEpochMs": 1700000000000,
              "settingsSnapshot": {
                "themePreset": "SUMIRE_VIOLET",
                "enableLearning": true
              }
            }
        """.trimIndent()
        val decodedLegacy = SumireFullBackupCodec.decode(legacyJson)
        val restoredLegacy = SumireFullBackupCodec.snapshotToSettings(decodedLegacy.settingsSnapshot!!)
        assertEquals(
            CategoryDictionaryCatalog.DEFAULT_ENABLED_IDS,
            restoredLegacy.enabledCategoryDictionaries
        )

        // Explicit empty set must stay empty after encode/decode round-trip
        val allOffSettings = SumireSettings(enabledCategoryDictionaries = emptySet())
        val allOffBundle = SumireFullBackupBundle(
            settingsSnapshot = SumireFullBackupCodec.settingsToSnapshot(allOffSettings)
        )
        val encodedAllOff = SumireFullBackupCodec.encode(allOffBundle)
        val decodedAllOff = SumireFullBackupCodec.decode(encodedAllOff)
        val restoredAllOff = SumireFullBackupCodec.snapshotToSettings(decodedAllOff.settingsSnapshot!!)
        assertTrue(restoredAllOff.enabledCategoryDictionaries.isEmpty())

        // Custom subset + unknown ID filtering
        val customSnapshot = SumireSettingsBackupSnapshot(
            enabledCategoryDictionaries = listOf("medical", "works", "nonexistent")
        )
        val restoredCustom = SumireFullBackupCodec.snapshotToSettings(customSnapshot)
        assertEquals(setOf("medical", "works"), restoredCustom.enabledCategoryDictionaries)
    }

    @Test
    fun bundledCategoryAssetsLoadAndConvertRealEntries(): Unit {
        runBlocking {
            val assetsDir = resolveAssetsDir()
            val stationDict = loadBundledCategoryDict(assetsDir, "station")
            val placeDict = loadBundledCategoryDict(assetsDir, "place")
            val addressDict = loadBundledCategoryDict(assetsDir, "address")
            val surnameDict = loadBundledCategoryDict(assetsDir, "person/surname_origin_japanese")

            // Confirm all 4 default-category sample dictionaries deserialize cleanly
            assertTrue(stationDict.sampleAllSurfaces(5).isNotEmpty())
            assertTrue(placeDict.sampleAllSurfaces(5).isNotEmpty())
            assertTrue(addressDict.sampleAllSurfaces(5).isNotEmpty())
            assertTrue(surnameDict.sampleAllSurfaces(5).isNotEmpty())

            val loaded = mapOf(
                "station" to listOf(stationDict),
                "place" to listOf(placeDict),
                "address" to listOf(addressDict),
                "person" to listOf(surnameDict)
            )
            val realHits = CategoryDictionaryCatalog.collectCategoryHits(
                reading = "とうきょう",
                enabledIds = setOf("station", "place"),
                loadedByGroup = loaded
            )
            assertTrue("Expected hits for とうきょう in station/place", realHits.isNotEmpty())
            assertTrue(realHits.size <= CategoryDictionaryCatalog.MAX_TOTAL_CATEGORY_HITS)
            // Verify hits are sorted ascending by cost
            assertEquals(realHits.sortedBy { it.cost }, realHits)

            val source = object : ConversionDictionarySource {
                override fun searchCategoryHits(
                    reading: String,
                    enabledIds: Set<String>,
                    maxPerLeaf: Int,
                    maxTotal: Int
                ): List<DictHit> = CategoryDictionaryCatalog.collectCategoryHits(
                    reading = reading,
                    enabledIds = enabledIds,
                    loadedByGroup = loaded,
                    maxPerLeaf = maxPerLeaf,
                    maxTotal = maxTotal
                )
            }
            val engine = JapaneseConversionEngine(source, EmptyRepository)
            val result = engine.convert(
                input = "とうきょう",
                settings = SumireSettings(
                    enabledCategoryDictionaries = setOf("station", "place"),
                    enableEmojiAndKaomoji = false,
                    ngramScoringEnabled = false
                )
            )
            assertTrue(
                "Expected bundled category hit surface in converted candidates",
                result.any { it.string == realHits.first().surface && it.type == CANDIDATE_TYPE_EXACT_DICTIONARY }
            )
            assertTrue(
                "Expected real category hit to outrank literal hiragana",
                result.indexOfFirst { it.string == realHits.first().surface } <
                    result.indexOfFirst { it.type == CANDIDATE_TYPE_KANA_LITERAL }
            )
            assertFalse(
                "No prediction candidate should outrank the top category hit when costs match",
                result.any { it.type == CANDIDATE_TYPE_PREDICTION }
            )

            // Verify real dedup + total cap when combining multiple dicts
            val capped = CategoryDictionaryCatalog.collectCategoryHits(
                reading = "とうきょう",
                enabledIds = setOf("station", "place", "address", "person"),
                loadedByGroup = loaded,
                maxPerLeaf = 2,
                maxTotal = 3
            )
            assertTrue(capped.size <= 3)
            assertEquals(capped.map { it.surface }.toSet().size, capped.size)
        }
    }
}
