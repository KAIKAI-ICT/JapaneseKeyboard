package com.kazumaproject.markdownhelperkeyboard.converter.engine

data class CategoryDictionaryGroup(
    val id: String,
    val title: String,
    val description: String,
    val approxSizeMb: Float,
    val defaultEnabled: Boolean,
    val assetDirs: List<String>
)

/**
 * Catalog of all bundled category dictionaries under `assets/categories/` (13 user-facing groups
 * covering all 143 leaf LOUDS bundles).
 */
object CategoryDictionaryCatalog {
    const val CATEGORY_SCORE_OFFSET = 4600
    const val MAX_HITS_PER_LEAF = 4
    const val MAX_TOTAL_CATEGORY_HITS = 12

    val ALL_GROUPS: List<CategoryDictionaryGroup> = listOf(
        CategoryDictionaryGroup(
            id = "address",
            title = "住所",
            description = "町域・番地などの住所表記",
            approxSizeMb = 2.0f,
            defaultEnabled = true,
            assetDirs = listOf("address")
        ),
        CategoryDictionaryGroup(
            id = "place",
            title = "地名",
            description = "国内外の地域・市区町村名",
            approxSizeMb = 0.6f,
            defaultEnabled = true,
            assetDirs = listOf("place")
        ),
        CategoryDictionaryGroup(
            id = "station",
            title = "駅名",
            description = "鉄道・地下鉄などの駅名",
            approxSizeMb = 0.2f,
            defaultEnabled = true,
            assetDirs = listOf("station")
        ),
        CategoryDictionaryGroup(
            id = "person",
            title = "人名",
            description = "姓・名・俳優・作家・スポーツ選手などの著名人",
            approxSizeMb = 3.4f,
            defaultEnabled = true,
            assetDirs = listOf(
                "person/actor",
                "person/art_design",
                "person/broadcaster",
                "person/business",
                "person/comedian",
                "person/competitive_games",
                "person/film_game_creator",
                "person/given_name_origin_foreign",
                "person/given_name_origin_japanese",
                "person/given_name_origin_unconfirmed",
                "person/idol",
                "person/manga_illustration",
                "person/musician",
                "person/online_creator",
                "person/other_identified",
                "person/performing_arts",
                "person/personal_name_origin_foreign",
                "person/personal_name_origin_japanese",
                "person/personal_name_origin_unconfirmed",
                "person/politics_public",
                "person/royalty_nobility",
                "person/science_education",
                "person/sports",
                "person/surname_origin_foreign",
                "person/surname_origin_japanese",
                "person/surname_origin_unconfirmed",
                "person/thought",
                "person/voice_actor",
                "person/writer"
            )
        ),
        CategoryDictionaryGroup(
            id = "facility",
            title = "施設",
            description = "学校・病院・商業施設・公園・寺社・空港など",
            approxSizeMb = 0.8f,
            defaultEnabled = false,
            assetDirs = listOf(
                "facility/commercial/market",
                "facility/commercial/restaurant",
                "facility/commercial/shopping",
                "facility/cultural/art_museum",
                "facility/cultural/library",
                "facility/cultural/memorial",
                "facility/cultural/museum",
                "facility/education/preschool",
                "facility/education/research",
                "facility/education/school",
                "facility/education/university",
                "facility/entertainment/amusement",
                "facility/entertainment/cinema",
                "facility/entertainment/live_venue",
                "facility/entertainment/theater",
                "facility/healthcare/care",
                "facility/healthcare/clinic",
                "facility/healthcare/hospital",
                "facility/heritage/archaeological_site",
                "facility/heritage/castle",
                "facility/heritage/historic_residence",
                "facility/hospitality/hot_spring",
                "facility/hospitality/hotel",
                "facility/hospitality/inn",
                "facility/industrial/communications",
                "facility/industrial/factory",
                "facility/industrial/logistics",
                "facility/industrial/power",
                "facility/infrastructure/bridge",
                "facility/infrastructure/dam",
                "facility/infrastructure/tunnel",
                "facility/infrastructure/water_control",
                "facility/military/base",
                "facility/military/garrison",
                "facility/military/training_ground",
                "facility/public/government",
                "facility/public/judicial",
                "facility/public/police_fire",
                "facility/public/postal",
                "facility/recreation/outdoor_nature",
                "facility/recreation/park_garden",
                "facility/recreation/zoo_aquarium",
                "facility/religious/church",
                "facility/religious/monastery",
                "facility/religious/shrine",
                "facility/religious/temple",
                "facility/residential/condominium",
                "facility/residential/housing_complex",
                "facility/residential/mixed_use_building",
                "facility/sports/aquatic",
                "facility/sports/golf",
                "facility/sports/gymnasium",
                "facility/sports/ski",
                "facility/sports/stadium",
                "facility/transport/airport",
                "facility/transport/harbor",
                "facility/transport/parking",
                "facility/transport/railway_facility",
                "facility/transport/road_facility"
            )
        ),
        CategoryDictionaryGroup(
            id = "organization",
            title = "組織・団体",
            description = "企業・自治体・学校法人・各種団体名",
            approxSizeMb = 0.9f,
            defaultEnabled = false,
            assetDirs = listOf("organization")
        ),
        CategoryDictionaryGroup(
            id = "transport",
            title = "路線・乗り物",
            description = "鉄道路線名・航空便・車両名など",
            approxSizeMb = 0.1f,
            defaultEnabled = false,
            assetDirs = listOf("transport_route", "vehicle")
        ),
        CategoryDictionaryGroup(
            id = "product",
            title = "製品・サービス",
            description = "商品名・ソフトウェア・ブランド・サービス名",
            approxSizeMb = 0.2f,
            defaultEnabled = false,
            assetDirs = listOf("product")
        ),
        CategoryDictionaryGroup(
            id = "event",
            title = "イベント・賞・制度",
            description = "歴史的出来事・災害・資格試験・賞・協定・施策",
            approxSizeMb = 0.3f,
            defaultEnabled = false,
            assetDirs = listOf(
                "event/history/conflict",
                "event/incident/natural_disaster",
                "event/incident/social_issue_litigation",
                "event/occasion/exam_qualification",
                "event/occasion/observance",
                "event/occasion/organized_event",
                "award",
                "agreement",
                "initiative"
            )
        ),
        CategoryDictionaryGroup(
            id = "medical",
            title = "医療・漢方",
            description = "病名・薬剤・診療用語・漢方処方名",
            approxSizeMb = 1.8f,
            defaultEnabled = false,
            assetDirs = listOf("medical", "kampo")
        ),
        CategoryDictionaryGroup(
            id = "term",
            title = "一般・専門用語",
            description = "新語・ネット用語・理工/経済/法律/文化の専門語",
            approxSizeMb = 1.9f,
            defaultEnabled = false,
            assetDirs = listOf(
                "term/general/food_drink_cooking",
                "term/general/internet_slang_culture",
                "term/general/neologisms_trends_youth_language",
                "term/general/other_general",
                "term/general/products_daily_goods",
                "term/specialist/chemistry_life_sciences",
                "term/specialist/culture_arts_sports",
                "term/specialist/earth_environment_resources",
                "term/specialist/economics_management",
                "term/specialist/engineering_technology",
                "term/specialist/humanities_social_sciences",
                "term/specialist/information_communications",
                "term/specialist/law_politics",
                "term/specialist/mathematics_physics",
                "term/specialist/transport_safety_defense"
            )
        ),
        CategoryDictionaryGroup(
            id = "works",
            title = "作品",
            description = "アニメ・映画・書籍・漫画・音楽・ゲーム・番組",
            approxSizeMb = 1.1f,
            defaultEnabled = false,
            assetDirs = listOf(
                "work_anime",
                "work_book",
                "work_film",
                "work_franchise",
                "work_game",
                "work_manga",
                "work_music",
                "work_other",
                "work_periodical",
                "work_program",
                "work_stage"
            )
        ),
        CategoryDictionaryGroup(
            id = "culture",
            title = "キャラクター・文化",
            description = "登場人物・神話・家系・媒体区分など",
            approxSizeMb = 0.5f,
            defaultEnabled = false,
            assetDirs = listOf(
                "character",
                "mythological_figure",
                "lineage",
                "media_demographic/audience/josei",
                "media_demographic/audience/kids",
                "media_demographic/audience/mixed",
                "media_demographic/audience/seinen",
                "media_demographic/audience/shojo",
                "media_demographic/audience/shonen",
                "media_demographic/audience/unspecified",
                "media_demographic/resolution/source_unverified"
            )
        )
    )

    val ALL_IDS: Set<String> = ALL_GROUPS.map { it.id }.toSet()

    val DEFAULT_ENABLED_IDS: Set<String> = ALL_GROUPS
        .filter { it.defaultEnabled }
        .map { it.id }
        .toSet()

    private val GROUPS_BY_ID: Map<String, CategoryDictionaryGroup> =
        ALL_GROUPS.associateBy { it.id }

    fun groupById(id: String): CategoryDictionaryGroup? = GROUPS_BY_ID[id]

    /**
     * Filters out unknown IDs while intentionally preserving an empty set
     * (so turning all categories OFF stays OFF).
     */
    fun normalizeIds(ids: Set<String>): Set<String> =
        ids.filterTo(LinkedHashSet()) { it in ALL_IDS }

    /**
     * Decodes a persisted DataStore string set: `null` means unset (defaults apply),
     * while an explicit empty set stays empty.
     */
    fun decodeEnabledIds(stored: Set<String>?): Set<String> =
        if (stored == null) DEFAULT_ENABLED_IDS else normalizeIds(stored)

    fun totalSizeMb(enabledIds: Set<String>): Float =
        ALL_GROUPS
            .filter { it.id in enabledIds }
            .sumOf { it.approxSizeMb.toDouble() }
            .toFloat()

    fun totalLeafCount(enabledIds: Set<String>): Int =
        ALL_GROUPS
            .filter { it.id in enabledIds }
            .sumOf { it.assetDirs.size }

    /**
     * Aggregates exact-search hits across enabled category dictionaries, capping per leaf and
     * deduplicating by surface while retaining the lowest cost per surface.
     */
    fun collectCategoryHits(
        reading: String,
        enabledIds: Set<String>,
        loadedByGroup: Map<String, List<LoudsTripleDictionary>>,
        maxPerLeaf: Int = MAX_HITS_PER_LEAF,
        maxTotal: Int = MAX_TOTAL_CATEGORY_HITS
    ): List<DictHit> {
        if (reading.isEmpty() || enabledIds.isEmpty() || loadedByGroup.isEmpty() || maxTotal <= 0) {
            return emptyList()
        }
        val bestBySurface = HashMap<String, DictHit>()
        for (group in ALL_GROUPS) {
            if (group.id !in enabledIds) continue
            val dicts = loadedByGroup[group.id] ?: continue
            for (dict in dicts) {
                val hits = dict.exactSearch(reading, limit = maxPerLeaf)
                for (hit in hits) {
                    val prev = bestBySurface[hit.surface]
                    if (prev == null || hit.cost < prev.cost) {
                        bestBySurface[hit.surface] = hit
                    }
                }
            }
        }
        if (bestBySurface.isEmpty()) return emptyList()
        return bestBySurface.values
            .sortedBy { it.cost }
            .take(maxTotal)
    }
}
