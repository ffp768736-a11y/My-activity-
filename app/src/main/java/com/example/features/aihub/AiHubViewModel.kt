package com.example.features.aihub

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.local.db.AiChatMessageEntity
import com.example.core.data.local.db.AiServiceEntity
import com.example.core.data.local.db.PersonalOsDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.UUID

data class TimeGreetingInfo(
    val greeting: String,
    val emoji: String,
    val subline: String
)

fun computeGreetingForHour(hourOfDay: Int): TimeGreetingInfo = when (hourOfDay) {
    in 5..11 -> TimeGreetingInfo("Good Morning, Sandeep Sir", "☀️", "Fresh energy to build, train, and stay ahead.")
    in 12..16 -> TimeGreetingInfo("Good Afternoon, Sandeep Sir", "🌤️", "Keep momentum strong across work and daily goals.")
    in 17..20 -> TimeGreetingInfo("Good Evening, Sandeep Sir", "🌇", "Review today's wins, finances, and thoughts.")
    else -> TimeGreetingInfo("Good Night, Sandeep Sir", "🌙", "Wind down calmly and plan tomorrow's focus.")
}

data class AiServiceUiItem(
    val entity: AiServiceEntity,
    val isInstalled: Boolean
)

data class AiHubUiState(
    val userId: String = "local_default",
    val services: List<AiServiceUiItem> = emptyList(),
    val messages: List<AiChatMessageEntity> = emptyList(),
    val streamingDraft: String = "",
    val isStreaming: Boolean = false,
    val errorMessage: String? = null,
    val coachStyle: String = "Balanced",
    val activeFilter: String = "ALL",
    val selectedCategory: String = AiDirectoryCategories.ALL,
    val directorySearchQuery: String = "",
    val installedOnlyFilter: Boolean = false,
    val directoryUpdateStatus: String? = null
)

class AiHubViewModel(
    application: Application,
    private val userId: String
) : AndroidViewModel(application) {

    private val database = PersonalOsDatabase.getInstance(application)
    private val coachRepo = GeminiAiCoachRepository(database)

    private val _installedPackages = MutableStateFlow<Set<String>>(emptySet())
    private val _streamingDraft = MutableStateFlow("")
    private val _isStreaming = MutableStateFlow(false)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _coachStyle = MutableStateFlow("Balanced")
    private val _activeFilter = MutableStateFlow("ALL")
    private val _selectedCategory = MutableStateFlow(AiDirectoryCategories.ALL)
    private val _directorySearchQuery = MutableStateFlow("")
    private val _installedOnlyFilter = MutableStateFlow(false)
    private val _directoryUpdateStatus = MutableStateFlow<String?>(null)

    private var activeStreamJob: Job? = null

    private data class DirectoryFilterState(
        val selectedCategory: String = AiDirectoryCategories.ALL,
        val searchQuery: String = "",
        val installedOnly: Boolean = false,
        val statusMessage: String? = null
    )

    private val directoryFilterFlow = combine(
        _selectedCategory,
        _directorySearchQuery,
        _installedOnlyFilter,
        _directoryUpdateStatus
    ) { cat, query, instOnly, status ->
        DirectoryFilterState(cat, query, instOnly, status)
    }

    val uiState: StateFlow<AiHubUiState> = combine(
        database.aiServiceDao().observeAll(userId),
        database.aiChatMessageDao().observeAll(userId),
        _installedPackages,
        _streamingDraft,
        _isStreaming,
        _errorMessage,
        _coachStyle,
        _activeFilter,
        directoryFilterFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val services = values[0] as List<AiServiceEntity>
        @Suppress("UNCHECKED_CAST")
        val messages = values[1] as List<AiChatMessageEntity>
        @Suppress("UNCHECKED_CAST")
        val installed = values[2] as Set<String>
        val draft = values[3] as String
        val streaming = values[4] as Boolean
        val error = values[5] as String?
        val style = values[6] as String
        val filter = values[7] as String
        val dirFilter = values[8] as DirectoryFilterState

        AiHubUiState(
            userId = userId,
            services = services.map { AiServiceUiItem(it, it.packageName.isNotBlank() && installed.contains(it.packageName)) },
            messages = messages,
            streamingDraft = draft,
            isStreaming = streaming,
            errorMessage = error,
            coachStyle = style,
            activeFilter = filter,
            selectedCategory = dirFilter.selectedCategory,
            directorySearchQuery = dirFilter.searchQuery,
            installedOnlyFilter = dirFilter.installedOnly,
            directoryUpdateStatus = dirFilter.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = AiHubUiState(userId = userId)
    )

    init {
        viewModelScope.launch {
            database.ensureSeededForUser(userId)
            refreshInstalledDetection()
        }
    }

    fun refreshInstalledDetection() {
        viewModelScope.launch {
            val ctx = getApplication<Application>()
            val pkgs = withContext(Dispatchers.IO) {
                val pm = ctx.packageManager
                val known = AiDirectoryCatalog.knownPackageNames
                known.filter { isPackageInstalled(pm, it) }.toMutableSet().apply {
                    val saved = database.aiServiceDao().getAllSnapshot(userId)
                        .mapNotNull { it.packageName.takeIf { p -> p.isNotBlank() } }
                    saved.forEach { if (isPackageInstalled(pm, it)) add(it) }
                }
            }
            _installedPackages.value = pkgs
        }
    }

    private fun isPackageInstalled(pm: PackageManager, pkg: String): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(pkg, 0)
            }
            true
        }.getOrDefault(false)
    }

    fun setCoachStyle(style: String) {
        _coachStyle.value = style
    }

    fun setFilter(filter: String) {
        _activeFilter.value = filter
    }

    fun setDirectorySearchQuery(query: String) {
        _directorySearchQuery.value = query
    }

    fun setCategory(category: String) {
        _selectedCategory.value = category
    }

    fun toggleInstalledOnly() {
        _installedOnlyFilter.value = !_installedOnlyFilter.value
    }

    fun clearDirectoryStatus() {
        _directoryUpdateStatus.value = null
    }

    fun syncDirectoryCatalog() {
        viewModelScope.launch {
            val existing = database.aiServiceDao().getAllSnapshot(userId)
            val delta = AiDirectoryCatalog.mergeDirectoryUpdates(userId, existing, AiDirectoryCatalog.curatedCatalog)
            if (delta.isNotEmpty()) {
                database.aiServiceDao().upsertAll(delta)
                _directoryUpdateStatus.value = "Updated ${delta.size} AI tool(s) in catalog"
            } else {
                _directoryUpdateStatus.value = "AI Directory is up to date (${existing.size} tools)"
            }
            refreshInstalledDetection()
        }
    }

    fun importDirectoryJson(rawJson: String) {
        viewModelScope.launch {
            val parsed = AiDirectoryCatalog.parseImportedCatalogJson(rawJson)
            parsed.onSuccess { entries ->
                val existing = database.aiServiceDao().getAllSnapshot(userId)
                val delta = AiDirectoryCatalog.mergeDirectoryUpdates(userId, existing, entries)
                if (delta.isNotEmpty()) {
                    database.aiServiceDao().upsertAll(delta)
                }
                _directoryUpdateStatus.value = "Synced ${entries.size} catalog item(s) (${delta.size} added/updated)"
                refreshInstalledDetection()
            }.onFailure { err ->
                _directoryUpdateStatus.value = "Import failed: ${err.message ?: "Invalid JSON"}"
            }
        }
    }

    fun dismissError() {
        _errorMessage.value = null
    }

    fun togglePin(service: AiServiceEntity) {
        viewModelScope.launch {
            database.aiServiceDao().upsert(service.copy(isPinned = !service.isPinned, updatedAtMillis = System.currentTimeMillis()))
        }
    }

    fun toggleFavorite(service: AiServiceEntity) {
        viewModelScope.launch {
            database.aiServiceDao().upsert(service.copy(isFavorite = !service.isFavorite, updatedAtMillis = System.currentTimeMillis()))
        }
    }

    fun toggleHidden(service: AiServiceEntity) {
        viewModelScope.launch {
            database.aiServiceDao().upsert(service.copy(isHidden = !service.isHidden, updatedAtMillis = System.currentTimeMillis()))
        }
    }

    fun moveService(serviceId: String, delta: Int) {
        viewModelScope.launch {
            val current = uiState.value.services.map { it.entity }.sortedBy { it.sortOrder }.toMutableList()
            val idx = current.indexOfFirst { it.id == serviceId }
            if (idx < 0 || current.isEmpty()) return@launch
            val dest = (idx + delta).coerceIn(0, current.lastIndex)
            if (dest != idx) {
                val moved = current.removeAt(idx)
                current.add(dest, moved)
                database.aiServiceDao().upsertAll(
                    current.mapIndexed { index, entity -> entity.copy(sortOrder = index, updatedAtMillis = System.currentTimeMillis()) }
                )
            }
        }
    }

    fun upsertCustomService(
        existing: AiServiceEntity? = null,
        name: String,
        tagline: String,
        packageName: String,
        officialUrl: String,
        accentHex: String,
        category: String = AiDirectoryCategories.CHAT
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val nextOrder = (uiState.value.services.maxOfOrNull { it.entity.sortOrder } ?: -1) + 1
            val cleanUrl = officialUrl.trim().let {
                if (it.isBlank() || it.startsWith("http://") || it.startsWith("https://")) it else "https://$it"
            }
            val cleanPkg = packageName.trim()
            val badge = if (cleanPkg.isNotBlank()) "App / Web" else "Web"
            val entity = existing?.copy(
                name = name.trim(),
                tagline = tagline.trim().ifBlank { "Custom AI Assistant" },
                packageName = cleanPkg,
                officialUrl = cleanUrl,
                accentHex = accentHex.ifBlank { "#22D3EE" },
                category = category.ifBlank { AiDirectoryCategories.CHAT },
                platformBadge = badge,
                updatedAtMillis = System.currentTimeMillis()
            ) ?: AiServiceEntity(
                id = "${userId}_custom_${UUID.randomUUID()}",
                userId = userId,
                name = name.trim(),
                tagline = tagline.trim().ifBlank { "Custom AI Assistant" },
                packageName = cleanPkg,
                officialUrl = cleanUrl,
                accentHex = accentHex.ifBlank { "#22D3EE" },
                isPinned = false,
                isFavorite = false,
                isHidden = false,
                isCustom = true,
                sortOrder = nextOrder,
                category = category.ifBlank { AiDirectoryCategories.CHAT },
                platformBadge = badge
            )
            database.aiServiceDao().upsert(entity)
            refreshInstalledDetection()
        }
    }

    fun deleteCustomService(id: String) {
        viewModelScope.launch {
            database.aiServiceDao().deleteById(userId, id)
        }
    }

    fun sendCoachPrompt(rawPrompt: String, tag: String = "CHAT") {
        val prompt = rawPrompt.trim()
        if (prompt.isBlank() || _isStreaming.value) return

        activeStreamJob?.cancel()
        activeStreamJob = viewModelScope.launch {
            _errorMessage.value = null
            _isStreaming.value = true
            _streamingDraft.value = ""

            val userMsg = AiChatMessageEntity(
                id = UUID.randomUUID().toString(),
                userId = userId,
                role = "USER",
                content = prompt,
                tag = tag,
                createdAtMillis = System.currentTimeMillis()
            )
            database.aiChatMessageDao().insert(userMsg)

            val historyPairs = uiState.value.messages
                .filter { it.role == "USER" || it.role == "ASSISTANT" }
                .takeLast(8)
                .map { it.role to it.content }

            try {
                var finalResponse = ""
                coachRepo.streamCoachResponse(
                    userId = userId,
                    prompt = prompt,
                    chatHistoryPairs = historyPairs,
                    responseStyle = _coachStyle.value
                ).collect { partial ->
                    finalResponse = partial
                    _streamingDraft.value = partial
                }
                if (finalResponse.isNotBlank()) {
                    database.aiChatMessageDao().insert(
                        AiChatMessageEntity(
                            id = UUID.randomUUID().toString(),
                            userId = userId,
                            role = "ASSISTANT",
                            content = finalResponse.trim(),
                            tag = tag,
                            createdAtMillis = System.currentTimeMillis()
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Unable to reach Gemini AI Coach. Check network or App Check."
                _errorMessage.value = msg
            } finally {
                _streamingDraft.value = ""
                _isStreaming.value = false
            }
        }
    }

    fun triggerCoachPreset(preset: String) {
        when (preset) {
            "UNDERSTAND_DAY" -> sendCoachPrompt(
                rawPrompt = "Understand My Day: summarize my real activities, productivity, mood/diary context, and financial status today with 3 actionable priorities for the rest of my day.",
                tag = "UNDERSTAND_DAY"
            )
            "DIARY_ANALYSIS" -> sendCoachPrompt(
                rawPrompt = "Analyze my recent diary entries carefully: spot recurring patterns in my mood, achievements, and thoughts, and give me constructive reflection feedback.",
                tag = "DIARY_ANALYSIS"
            )
            "ACTIVITY_INSIGHTS" -> sendCoachPrompt(
                rawPrompt = "Analyze my activity tracking logs (Work, Gym, Skin Care, Skill Development, Planning): identify consistency strengths, missed streaks, and suggest improvements.",
                tag = "ACTIVITY_INSIGHTS"
            )
        }
    }

    fun stopStreaming() {
        activeStreamJob?.cancel()
        _isStreaming.value = false
        _streamingDraft.value = ""
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            database.aiChatMessageDao().clearAll(userId)
        }
    }

    fun currentGreeting(): TimeGreetingInfo {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return computeGreetingForHour(hour)
    }
}
