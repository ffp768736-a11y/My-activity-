package com.example.features.aihub

import com.example.core.data.local.db.AiServiceEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object AiDirectoryCategories {
    const val ALL = "All"
    const val CHAT = "Chat"
    const val VIDEO_GENERATION = "Video Generation"
    const val IMAGE = "Image"
    const val CODING = "Coding"
    const val RESEARCH = "Research"
    const val AUDIO = "Audio"
    const val WORLD_3D = "3D/World Generation"
    const val PRODUCTIVITY = "Productivity"

    val allTabs = listOf(
        ALL,
        CHAT,
        VIDEO_GENERATION,
        IMAGE,
        CODING,
        RESEARCH,
        AUDIO,
        WORLD_3D,
        PRODUCTIVITY
    )
}

@Serializable
data class AiCatalogEntry(
    val catalogId: String,
    val name: String,
    val tagline: String,
    val category: String,
    val packageName: String = "",
    val officialUrl: String,
    val accentHex: String,
    val defaultPinned: Boolean = false,
    val defaultFavorite: Boolean = false
)

object AiDirectoryCatalog {
    const val CATALOG_VERSION = 2

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    val curatedCatalog: List<AiCatalogEntry> = listOf(
        // Chat & Core Assistants
        AiCatalogEntry(
            catalogId = "gemini",
            name = "Gemini",
            tagline = "Google Multimodal & Live AI",
            category = AiDirectoryCategories.CHAT,
            packageName = "com.google.android.apps.bard",
            officialUrl = "https://gemini.google.com",
            accentHex = "#22D3EE",
            defaultPinned = true,
            defaultFavorite = true
        ),
        AiCatalogEntry(
            catalogId = "chatgpt",
            name = "ChatGPT",
            tagline = "OpenAI Voice & Reasoning AI",
            category = AiDirectoryCategories.CHAT,
            packageName = "com.openai.chatgpt",
            officialUrl = "https://chatgpt.com",
            accentHex = "#10A37F",
            defaultPinned = true,
            defaultFavorite = true
        ),
        AiCatalogEntry(
            catalogId = "claude",
            name = "Claude",
            tagline = "Anthropic Deep Writing & Analysis",
            category = AiDirectoryCategories.CHAT,
            packageName = "com.anthropic.claude",
            officialUrl = "https://claude.ai",
            accentHex = "#F59E0B",
            defaultFavorite = true
        ),
        AiCatalogEntry(
            catalogId = "deepseek",
            name = "DeepSeek",
            tagline = "Fast R1 Reasoning & Code",
            category = AiDirectoryCategories.CHAT,
            packageName = "com.deepseek.chat",
            officialUrl = "https://chat.deepseek.com",
            accentHex = "#3B82F6"
        ),
        AiCatalogEntry(
            catalogId = "perplexity",
            name = "Perplexity",
            tagline = "Live Cited Answer Engine",
            category = AiDirectoryCategories.RESEARCH,
            packageName = "ai.perplexity.app.android",
            officialUrl = "https://www.perplexity.ai",
            accentHex = "#14B8A6",
            defaultPinned = true
        ),
        AiCatalogEntry(
            catalogId = "copilot",
            name = "Copilot",
            tagline = "Microsoft Workspace AI",
            category = AiDirectoryCategories.PRODUCTIVITY,
            packageName = "com.microsoft.copilot",
            officialUrl = "https://copilot.microsoft.com",
            accentHex = "#6366F1"
        ),
        AiCatalogEntry(
            catalogId = "nvidia_nemotron",
            name = "NVIDIA Nemotron",
            tagline = "NVIDIA NIM Enterprise & Agent Models",
            category = AiDirectoryCategories.CHAT,
            packageName = "",
            officialUrl = "https://build.nvidia.com/explore/discover",
            accentHex = "#76B900"
        ),
        AiCatalogEntry(
            catalogId = "grok",
            name = "Grok",
            tagline = "xAI Real-Time Search & Chat",
            category = AiDirectoryCategories.CHAT,
            packageName = "ai.x.grok",
            officialUrl = "https://grok.com",
            accentHex = "#E2E8F0"
        ),

        // Video Generation
        AiCatalogEntry(
            catalogId = "veo_3_1",
            name = "Veo 3.1",
            tagline = "Google DeepMind Cinematic Video + Audio",
            category = AiDirectoryCategories.VIDEO_GENERATION,
            packageName = "",
            officialUrl = "https://deepmind.google/technologies/veo/",
            accentHex = "#06B6D4",
            defaultFavorite = true
        ),
        AiCatalogEntry(
            catalogId = "sora",
            name = "Sora",
            tagline = "OpenAI Realistic Video Studio",
            category = AiDirectoryCategories.VIDEO_GENERATION,
            packageName = "",
            officialUrl = "https://sora.chatgpt.com",
            accentHex = "#A855F7"
        ),
        AiCatalogEntry(
            catalogId = "runway",
            name = "Runway Gen-4",
            tagline = "Filmmaker Video & Motion Brush",
            category = AiDirectoryCategories.VIDEO_GENERATION,
            packageName = "",
            officialUrl = "https://app.runwayml.com",
            accentHex = "#F43F5E"
        ),
        AiCatalogEntry(
            catalogId = "kling",
            name = "Kling AI",
            tagline = "High-Motion Video & Lip Sync",
            category = AiDirectoryCategories.VIDEO_GENERATION,
            packageName = "",
            officialUrl = "https://klingai.com",
            accentHex = "#22C55E"
        ),

        // Image
        AiCatalogEntry(
            catalogId = "midjourney",
            name = "Midjourney",
            tagline = "Flagship Art & Concept Render",
            category = AiDirectoryCategories.IMAGE,
            packageName = "",
            officialUrl = "https://www.midjourney.com",
            accentHex = "#8B5CF6"
        ),
        AiCatalogEntry(
            catalogId = "flux_bfl",
            name = "FLUX Studio",
            tagline = "Black Forest Labs Photoreal Gen",
            category = AiDirectoryCategories.IMAGE,
            packageName = "",
            officialUrl = "https://playground.bfl.ai",
            accentHex = "#F97316"
        ),
        AiCatalogEntry(
            catalogId = "ideogram",
            name = "Ideogram",
            tagline = "Typography & Poster Design AI",
            category = AiDirectoryCategories.IMAGE,
            packageName = "",
            officialUrl = "https://ideogram.ai",
            accentHex = "#EC4899"
        ),

        // Coding
        AiCatalogEntry(
            catalogId = "cursor",
            name = "Cursor",
            tagline = "AI-First Code Editor & Agent",
            category = AiDirectoryCategories.CODING,
            packageName = "",
            officialUrl = "https://www.cursor.com",
            accentHex = "#38BDF8"
        ),
        AiCatalogEntry(
            catalogId = "github_copilot",
            name = "GitHub Copilot",
            tagline = "GitHub Repo Chat & PR Agent",
            category = AiDirectoryCategories.CODING,
            packageName = "com.github.android",
            officialUrl = "https://github.com/copilot",
            accentHex = "#64748B"
        ),
        AiCatalogEntry(
            catalogId = "replit",
            name = "Replit Agent",
            tagline = "Prompt-to-App Cloud Builder",
            category = AiDirectoryCategories.CODING,
            packageName = "com.replit.app",
            officialUrl = "https://replit.com",
            accentHex = "#F97316"
        ),
        AiCatalogEntry(
            catalogId = "ai_studio",
            name = "Google AI Studio",
            tagline = "Gemini & Veo Developer Workbench",
            category = AiDirectoryCategories.CODING,
            packageName = "",
            officialUrl = "https://aistudio.google.com",
            accentHex = "#4285F4"
        ),

        // Research
        AiCatalogEntry(
            catalogId = "notebooklm",
            name = "NotebookLM",
            tagline = "Source-Grounded Audio & Notes",
            category = AiDirectoryCategories.RESEARCH,
            packageName = "",
            officialUrl = "https://notebooklm.google.com",
            accentHex = "#34D399"
        ),
        AiCatalogEntry(
            catalogId = "elicit",
            name = "Elicit",
            tagline = "Academic Paper Synthesis Engine",
            category = AiDirectoryCategories.RESEARCH,
            packageName = "",
            officialUrl = "https://elicit.com",
            accentHex = "#2DD4BF"
        ),

        // Audio
        AiCatalogEntry(
            catalogId = "elevenlabs",
            name = "ElevenLabs",
            tagline = "Ultra-Natural Voice & Dubbing",
            category = AiDirectoryCategories.AUDIO,
            packageName = "io.elevenlabs.app",
            officialUrl = "https://elevenlabs.io",
            accentHex = "#E2E8F0"
        ),
        AiCatalogEntry(
            catalogId = "suno",
            name = "Suno",
            tagline = "Full Song & Instrumental Creation",
            category = AiDirectoryCategories.AUDIO,
            packageName = "com.suno.android",
            officialUrl = "https://suno.com",
            accentHex = "#FB7185"
        ),

        // 3D / World Generation
        AiCatalogEntry(
            catalogId = "world_labs",
            name = "World Labs Marble",
            tagline = "Spatial 3D World Generation",
            category = AiDirectoryCategories.WORLD_3D,
            packageName = "",
            officialUrl = "https://www.worldlabs.ai",
            accentHex = "#818CF8"
        ),
        AiCatalogEntry(
            catalogId = "meshy",
            name = "Meshy 3D",
            tagline = "Text & Image to 3D PBR Assets",
            category = AiDirectoryCategories.WORLD_3D,
            packageName = "",
            officialUrl = "https://www.meshy.ai",
            accentHex = "#FBBF24"
        ),
        AiCatalogEntry(
            catalogId = "luma_genie",
            name = "Luma Dream Machine",
            tagline = "3D Scenes, Ray2 & Keyframe Motion",
            category = AiDirectoryCategories.WORLD_3D,
            packageName = "",
            officialUrl = "https://lumalabs.ai",
            accentHex = "#0EA5E9"
        ),

        // Productivity
        AiCatalogEntry(
            catalogId = "notion_ai",
            name = "Notion AI",
            tagline = "Docs, Projects & Knowledge Q&A",
            category = AiDirectoryCategories.PRODUCTIVITY,
            packageName = "notion.id",
            officialUrl = "https://www.notion.so/product/ai",
            accentHex = "#CBD5E1"
        ),
        AiCatalogEntry(
            catalogId = "gamma",
            name = "Gamma",
            tagline = "Instant Decks, Docs & Microsites",
            category = AiDirectoryCategories.PRODUCTIVITY,
            packageName = "",
            officialUrl = "https://gamma.app",
            accentHex = "#C084FC"
        )
    )

    val knownPackageNames: List<String> =
        curatedCatalog.mapNotNull { it.packageName.takeIf { pkg -> pkg.isNotBlank() } }.distinct()

    /**
     * Merges catalog updates into existing Room entities without removing user custom services,
     * pins, favorites, hidden states, or custom ordering.
     */
    fun mergeDirectoryUpdates(
        userId: String,
        existing: List<AiServiceEntity>,
        catalog: List<AiCatalogEntry> = curatedCatalog
    ): List<AiServiceEntity> {
        val byCatalogOrUrl = HashMap<String, AiServiceEntity>(existing.size * 2)
        existing.forEach { item ->
            if (item.catalogId.isNotBlank()) byCatalogOrUrl[item.catalogId] = item
            byCatalogOrUrl[item.id] = item
            val normalizedUrl = item.officialUrl.trim().lowercase().trimEnd('/')
            if (normalizedUrl.isNotBlank()) byCatalogOrUrl["url:$normalizedUrl"] = item
            byCatalogOrUrl["name:${item.name.trim().lowercase()}"] = item
        }

        val toUpsert = mutableListOf<AiServiceEntity>()
        var nextOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1

        catalog.forEachIndexed { idx, entry ->
            val entityId = "${userId}_${entry.catalogId}"
            val normUrl = entry.officialUrl.trim().lowercase().trimEnd('/')
            val match = byCatalogOrUrl[entry.catalogId]
                ?: byCatalogOrUrl[entityId]
                ?: byCatalogOrUrl["url:$normUrl"]
                ?: byCatalogOrUrl["name:${entry.name.trim().lowercase()}"]

            val badge = if (entry.packageName.isNotBlank()) "App / Web" else "Web"

            if (match == null) {
                toUpsert += AiServiceEntity(
                    id = entityId,
                    userId = userId,
                    name = entry.name,
                    tagline = entry.tagline,
                    packageName = entry.packageName,
                    officialUrl = entry.officialUrl,
                    accentHex = entry.accentHex,
                    isPinned = entry.defaultPinned && existing.isEmpty(),
                    isFavorite = entry.defaultFavorite && existing.isEmpty(),
                    isHidden = false,
                    isCustom = false,
                    sortOrder = if (existing.isEmpty()) idx else nextOrder++,
                    category = entry.category,
                    platformBadge = badge,
                    catalogId = entry.catalogId,
                    updatedAtMillis = System.currentTimeMillis()
                )
            } else if (!match.isCustom &&
                (match.catalogId != entry.catalogId ||
                    match.category != entry.category ||
                    match.platformBadge != badge ||
                    (match.packageName.isBlank() && entry.packageName.isNotBlank()))
            ) {
                toUpsert += match.copy(
                    catalogId = entry.catalogId,
                    category = entry.category,
                    platformBadge = badge,
                    packageName = match.packageName.ifBlank { entry.packageName },
                    updatedAtMillis = System.currentTimeMillis()
                )
            }
        }
        return toUpsert
    }

    fun parseImportedCatalogJson(rawJson: String): Result<List<AiCatalogEntry>> = runCatching {
        val cleaned = rawJson.trim()
        require(cleaned.isNotEmpty()) { "JSON payload is empty" }
        val entries = json.decodeFromString<List<AiCatalogEntry>>(cleaned)
        require(entries.isNotEmpty()) { "No AI entries found in JSON" }
        entries.mapIndexed { idx, e ->
            e.copy(
                catalogId = e.catalogId.ifBlank { "imp_${e.name.lowercase().replace(Regex("[^a-z0-9]+"), "_")}_$idx" },
                category = e.category.ifBlank { AiDirectoryCategories.CHAT },
                officialUrl = e.officialUrl.trim().let {
                    if (it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
                },
                accentHex = e.accentHex.ifBlank { "#22D3EE" }
            )
        }
    }
}
