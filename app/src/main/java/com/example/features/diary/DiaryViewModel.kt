package com.example.features.diary

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.local.db.ActivityCategoryEntity
import com.example.core.data.local.db.DiaryEntryEntity
import com.example.core.data.local.db.DreamGoalEntity
import com.example.core.data.local.db.PersonalOsDatabase
import com.example.core.data.local.prefs.UserPreferencesStore
import com.example.features.aihub.GeminiAiCoachRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class DiaryDraft(
    val id: String = "",
    val dateKey: String = todayDateKey(),
    val title: String = "",
    val thoughts: String = "",
    val content: String = "",
    val mood: String = "Focused",
    val achievements: String = "",
    val moments: String = "",
    val linkedActivityIds: Set<String> = emptySet(),
    val aiThought: String = ""
)

data class DreamGoalsFilterState(
    val showDreamGoalsSection: Boolean = false,
    val searchQuery: String = "",
    val statusFilter: String = "ALL",
    val categoryFilter: String = "ALL"
)

data class DiaryUiState(
    val userId: String = "local_default",
    val selectedDateKey: String = todayDateKey(),
    val entries: List<DiaryEntryEntity> = emptyList(),
    val categories: List<ActivityCategoryEntity> = emptyList(),
    val draft: DiaryDraft = DiaryDraft(),
    val searchQuery: String = "",
    val moodFilter: String = "ALL",
    val saveStatus: String = "Ready",
    val isGeneratingThought: Boolean = false,
    val aiThoughtError: String? = null,
    val editorHeightLevel: Int = 1, // 0 = Compact, 1 = Medium, 2 = Tall
    val isFullScreenWriting: Boolean = false,
    val dreamGoals: List<DreamGoalEntity> = emptyList(),
    val dreamGoalsFilter: DreamGoalsFilterState = DreamGoalsFilterState()
)

fun todayDateKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

fun buildRecentDateKeys(centerDateKey: String, daysRadius: Int = 10): List<String> {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val cal = Calendar.getInstance()
    val parsed = runCatching { sdf.parse(centerDateKey) }.getOrNull()
    if (parsed != null) cal.time = parsed
    cal.add(Calendar.DAY_OF_YEAR, -daysRadius)
    return buildList {
        repeat(daysRadius * 2 + 1) {
            add(sdf.format(cal.time))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
    }
}

fun encodeLinkedActivities(ids: Set<String>): String =
    Json.encodeToString(ids.toList().sorted())

fun decodeLinkedActivities(raw: String?): Set<String> {
    if (raw.isNullOrBlank()) return emptySet()
    return runCatching {
        Json.decodeFromString<List<String>>(raw).toSet()
    }.getOrDefault(emptySet())
}

class DiaryViewModel(
    application: Application,
    private val userId: String
) : AndroidViewModel(application) {

    private val database = PersonalOsDatabase.getInstance(application)
    private val prefsStore = UserPreferencesStore(application)
    private val coachRepo = GeminiAiCoachRepository(database)

    private val _selectedDateKey = MutableStateFlow(todayDateKey())
    private val _draft = MutableStateFlow(DiaryDraft(id = "${userId}_${todayDateKey()}", dateKey = todayDateKey()))
    private val _searchQuery = MutableStateFlow("")
    private val _moodFilter = MutableStateFlow("ALL")
    private val _saveStatus = MutableStateFlow("Auto-save active")
    private val _isGeneratingThought = MutableStateFlow(false)
    private val _aiThoughtError = MutableStateFlow<String?>(null)
    private val _editorHeightLevel = MutableStateFlow(1)
    private val _isFullScreenWriting = MutableStateFlow(false)
    private val _dreamGoalsFilter = MutableStateFlow(DreamGoalsFilterState())

    private var autoSaveJob: Job? = null

    val uiState: StateFlow<DiaryUiState> = combine(
        database.diaryEntryDao().observeAll(userId),
        database.activityCategoryDao().observeCategories(userId),
        database.dreamGoalDao().observeAll(userId),
        _selectedDateKey,
        _draft,
        _searchQuery,
        _moodFilter,
        _saveStatus,
        _isGeneratingThought,
        _aiThoughtError,
        _editorHeightLevel,
        _isFullScreenWriting,
        _dreamGoalsFilter
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val entries = values[0] as List<DiaryEntryEntity>
        @Suppress("UNCHECKED_CAST")
        val categories = values[1] as List<ActivityCategoryEntity>
        @Suppress("UNCHECKED_CAST")
        val dreamGoals = values[2] as List<DreamGoalEntity>
        val selectedDate = values[3] as String
        val draft = values[4] as DiaryDraft
        val query = values[5] as String
        val moodFilter = values[6] as String
        val saveStatus = values[7] as String
        val generating = values[8] as Boolean
        val aiError = values[9] as String?
        val heightLevel = values[10] as Int
        val fullScreen = values[11] as Boolean
        val dreamFilter = values[12] as DreamGoalsFilterState

        DiaryUiState(
            userId = userId,
            selectedDateKey = selectedDate,
            entries = entries,
            categories = categories,
            draft = draft,
            searchQuery = query,
            moodFilter = moodFilter,
            saveStatus = saveStatus,
            isGeneratingThought = generating,
            aiThoughtError = aiError,
            editorHeightLevel = heightLevel,
            isFullScreenWriting = fullScreen,
            dreamGoals = dreamGoals,
            dreamGoalsFilter = dreamFilter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = DiaryUiState(userId = userId)
    )

    init {
        viewModelScope.launch {
            database.ensureSeededForUser(userId)
            loadDate(todayDateKey())
        }
    }

    fun selectDate(dateKey: String) {
        if (dateKey == _selectedDateKey.value) return
        autoSaveJob?.cancel()
        viewModelScope.launch {
            // Persist current unsaved draft immediately if it has user content before switching dates
            val current = _draft.value
            if (hasMeaningfulContent(current)) {
                persistDraftToRoom(current)
            }
            loadDate(dateKey)
        }
    }

    private suspend fun loadDate(dateKey: String) {
        _selectedDateKey.value = dateKey
        _aiThoughtError.value = null
        val existing = database.diaryEntryDao().getByDate(userId, dateKey)
        _draft.value = if (existing != null) {
            DiaryDraft(
                id = existing.id,
                dateKey = existing.dateKey,
                title = existing.title,
                thoughts = existing.thoughts,
                content = existing.content,
                mood = existing.mood,
                achievements = existing.achievements,
                moments = existing.moments,
                linkedActivityIds = decodeLinkedActivities(existing.linkedActivitiesJson),
                aiThought = existing.aiThought
            )
        } else {
            DiaryDraft(
                id = "${userId}_$dateKey",
                dateKey = dateKey
            )
        }
        _saveStatus.value = if (existing != null) "Loaded $dateKey" else "New page • $dateKey"
    }

    fun updateDraft(transform: (DiaryDraft) -> DiaryDraft) {
        val updated = transform(_draft.value)
        _draft.value = updated
        scheduleAutoSave(updated)
    }

    fun toggleLinkedActivity(activityId: String) {
        updateDraft { d ->
            val next = d.linkedActivityIds.toMutableSet()
            if (!next.add(activityId)) next.remove(activityId)
            d.copy(linkedActivityIds = next)
        }
    }

    private fun scheduleAutoSave(draft: DiaryDraft) {
        autoSaveJob?.cancel()
        if (!hasMeaningfulContent(draft)) {
            _saveStatus.value = "Type to start auto-saving..."
            return
        }
        _saveStatus.value = "Typing • auto-save queued..."
        autoSaveJob = viewModelScope.launch {
            delay(450L)
            persistDraftToRoom(draft)
            _saveStatus.value = "Auto-saved ${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())}"
        }
    }

    fun saveNow() {
        autoSaveJob?.cancel()
        viewModelScope.launch {
            val current = _draft.value
            if (hasMeaningfulContent(current)) {
                persistDraftToRoom(current)
                _saveStatus.value = "Saved at ${SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())}"
            }
        }
    }

    private suspend fun persistDraftToRoom(draft: DiaryDraft) {
        val entry = DiaryEntryEntity(
            id = draft.id.ifBlank { "${userId}_${draft.dateKey}" },
            userId = userId,
            dateKey = draft.dateKey,
            title = draft.title.ifBlank { "Journal • ${draft.dateKey}" },
            content = draft.content,
            mood = draft.mood,
            thoughts = draft.thoughts,
            achievements = draft.achievements,
            moments = draft.moments,
            linkedActivitiesJson = encodeLinkedActivities(draft.linkedActivityIds),
            aiThought = draft.aiThought,
            updatedAtMillis = System.currentTimeMillis()
        )
        database.diaryEntryDao().upsert(entry)
    }

    fun deleteEntry(entry: DiaryEntryEntity) {
        viewModelScope.launch {
            database.diaryEntryDao().deleteById(userId, entry.id)
            if (entry.dateKey == _selectedDateKey.value) {
                loadDate(entry.dateKey)
            }
        }
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setMoodFilter(mood: String) {
        _moodFilter.value = mood
    }

    fun cycleEditorHeight() {
        _editorHeightLevel.value = (_editorHeightLevel.value + 1) % 3
    }

    fun setFullScreenWriting(enabled: Boolean) {
        _isFullScreenWriting.value = enabled
    }

    fun generateDailyAiThought() {
        if (_isGeneratingThought.value) return
        viewModelScope.launch {
            _isGeneratingThought.value = true
            _aiThoughtError.value = null
            val prefs = prefsStore.preferencesFlow.first()
            val d = _draft.value
            val notes = listOf(d.title, d.thoughts, d.content, d.achievements)
                .filter { it.isNotBlank() }
                .joinToString(" | ")
            val result = coachRepo.generateNonRepeatingDailyThought(
                recentThoughts = prefs.recentAiThoughts,
                diaryNotes = notes,
                mood = d.mood
            )
            result.onSuccess { thought ->
                prefsStore.recordAiThought(thought)
                val next = _draft.value.copy(aiThought = thought)
                _draft.value = next
                persistDraftToRoom(next)
                _saveStatus.value = "AI thought saved"
            }.onFailure { err ->
                _aiThoughtError.value = err.localizedMessage ?: "Failed to generate AI thought."
            }
            _isGeneratingThought.value = false
        }
    }

    // --- Dream Goals Section Actions ---

    fun setShowDreamGoalsSection(show: Boolean) {
        _dreamGoalsFilter.value = _dreamGoalsFilter.value.copy(showDreamGoalsSection = show)
    }

    fun setDreamSearchQuery(query: String) {
        _dreamGoalsFilter.value = _dreamGoalsFilter.value.copy(searchQuery = query)
    }

    fun setDreamStatusFilter(status: String) {
        _dreamGoalsFilter.value = _dreamGoalsFilter.value.copy(statusFilter = status)
    }

    fun setDreamCategoryFilter(category: String) {
        _dreamGoalsFilter.value = _dreamGoalsFilter.value.copy(categoryFilter = category)
    }

    fun saveDreamGoal(
        existing: DreamGoalEntity?,
        title: String,
        description: String,
        pickedImageUri: String?,
        targetDateKey: String?,
        category: String,
        status: String,
        progressPercent: Int,
        isPinned: Boolean,
        priority: Int,
        milestones: List<DreamMilestone>
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            val resolvedImageUri = when {
                pickedImageUri.isNullOrBlank() -> {
                    cleanupDreamImageIfLocal(existing?.imageUri)
                    null
                }
                pickedImageUri == existing?.imageUri -> existing.imageUri
                pickedImageUri.startsWith("file://") -> pickedImageUri
                else -> {
                    val copied = copyDreamImageToInternal(Uri.parse(pickedImageUri))
                    if (copied != null) {
                        cleanupDreamImageIfLocal(existing?.imageUri)
                        copied
                    } else {
                        existing?.imageUri
                    }
                }
            }

            val finalProgress = if (status == DreamStatus.COMPLETED.key && progressPercent < 100) {
                100
            } else {
                progressPercent.coerceIn(0, 100)
            }

            val now = System.currentTimeMillis()
            val entity = DreamGoalEntity(
                id = existing?.id ?: "${userId}_dream_${UUID.randomUUID()}",
                userId = userId,
                title = cleanTitle,
                description = description.trim(),
                imageUri = resolvedImageUri,
                targetDateKey = targetDateKey?.trim()?.takeIf { it.isNotEmpty() },
                category = category.ifBlank { "Personal" },
                status = DreamStatus.fromKey(status).key,
                progressPercent = finalProgress,
                isPinned = isPinned,
                priority = priority.coerceIn(1, 4),
                milestonesJson = DreamGoalsLogic.encodeMilestones(milestones),
                updatesJson = existing?.updatesJson ?: "[]",
                sortOrder = existing?.sortOrder ?: 0,
                createdAtMillis = existing?.createdAtMillis ?: now,
                updatedAtMillis = now
            )
            database.dreamGoalDao().upsert(entity)
        }
    }

    fun deleteDreamGoal(goal: DreamGoalEntity) {
        viewModelScope.launch {
            cleanupDreamImageIfLocal(goal.imageUri)
            database.dreamGoalDao().deleteById(userId, goal.id)
        }
    }

    fun togglePinDreamGoal(goal: DreamGoalEntity) {
        viewModelScope.launch {
            database.dreamGoalDao().upsert(
                goal.copy(isPinned = !goal.isPinned, updatedAtMillis = System.currentTimeMillis())
            )
        }
    }

    fun updateDreamGoalProgress(goal: DreamGoalEntity, percent: Int) {
        viewModelScope.launch {
            val clamped = percent.coerceIn(0, 100)
            database.dreamGoalDao().upsert(
                goal.copy(progressPercent = clamped, updatedAtMillis = System.currentTimeMillis())
            )
        }
    }

    fun setDreamGoalStatus(goal: DreamGoalEntity, status: DreamStatus) {
        viewModelScope.launch {
            val nextProgress = if (status == DreamStatus.COMPLETED && goal.progressPercent < 100) {
                100
            } else {
                goal.progressPercent
            }
            database.dreamGoalDao().upsert(
                goal.copy(
                    status = status.key,
                    progressPercent = nextProgress,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun setDreamGoalPriority(goal: DreamGoalEntity, priority: DreamPriority) {
        viewModelScope.launch {
            database.dreamGoalDao().upsert(
                goal.copy(priority = priority.level, updatedAtMillis = System.currentTimeMillis())
            )
        }
    }

    fun addDreamMilestone(goal: DreamGoalEntity, title: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val current = DreamGoalsLogic.decodeMilestones(goal.milestonesJson)
            val updated = current + DreamMilestone(
                id = UUID.randomUUID().toString(),
                title = clean,
                completed = false
            )
            val nextProgress = DreamGoalsLogic.computeMilestoneProgressPercent(updated, goal.progressPercent)
            database.dreamGoalDao().upsert(
                goal.copy(
                    milestonesJson = DreamGoalsLogic.encodeMilestones(updated),
                    progressPercent = nextProgress,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun toggleDreamMilestone(goal: DreamGoalEntity, milestoneId: String) {
        viewModelScope.launch {
            val current = DreamGoalsLogic.decodeMilestones(goal.milestonesJson)
            val updated = current.map { m ->
                if (m.id == milestoneId) m.copy(completed = !m.completed) else m
            }
            val nextProgress = DreamGoalsLogic.computeMilestoneProgressPercent(updated, goal.progressPercent)
            database.dreamGoalDao().upsert(
                goal.copy(
                    milestonesJson = DreamGoalsLogic.encodeMilestones(updated),
                    progressPercent = nextProgress,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteDreamMilestone(goal: DreamGoalEntity, milestoneId: String) {
        viewModelScope.launch {
            val current = DreamGoalsLogic.decodeMilestones(goal.milestonesJson)
            val updated = current.filterNot { it.id == milestoneId }
            val nextProgress = if (updated.isEmpty()) {
                goal.progressPercent
            } else {
                DreamGoalsLogic.computeMilestoneProgressPercent(updated, goal.progressPercent)
            }
            database.dreamGoalDao().upsert(
                goal.copy(
                    milestonesJson = DreamGoalsLogic.encodeMilestones(updated),
                    progressPercent = nextProgress,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun addDreamUpdate(goal: DreamGoalEntity, kind: String, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val current = DreamGoalsLogic.decodeUpdates(goal.updatesJson)
            val entry = DreamUpdateEntry(
                id = UUID.randomUUID().toString(),
                kind = kind,
                text = clean,
                dateKey = todayDateKey(),
                createdAtMillis = System.currentTimeMillis()
            )
            val updated = listOf(entry) + current
            database.dreamGoalDao().upsert(
                goal.copy(
                    updatesJson = DreamGoalsLogic.encodeUpdates(updated),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteDreamUpdate(goal: DreamGoalEntity, updateId: String) {
        viewModelScope.launch {
            val current = DreamGoalsLogic.decodeUpdates(goal.updatesJson)
            val updated = current.filterNot { it.id == updateId }
            database.dreamGoalDao().upsert(
                goal.copy(
                    updatesJson = DreamGoalsLogic.encodeUpdates(updated),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    private suspend fun copyDreamImageToInternal(sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val app = getApplication<Application>()
            val dir = File(app.filesDir, "dream_goal_images")
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, "dream_${UUID.randomUUID()}.jpg")
            app.contentResolver.openInputStream(sourceUri)?.use { input ->
                outFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null
            Uri.fromFile(outFile).toString()
        }.getOrNull()
    }

    private fun cleanupDreamImageIfLocal(uriString: String?) {
        if (uriString.isNullOrBlank()) return
        runCatching {
            val uri = Uri.parse(uriString)
            if (uri.scheme == "file") {
                val file = uri.path?.let { File(it) }
                val expectedParent = File(getApplication<Application>().filesDir, "dream_goal_images")
                if (file != null && file.parentFile?.absolutePath == expectedParent.absolutePath && file.exists()) {
                    file.delete()
                }
            }
        }
    }

    private fun hasMeaningfulContent(draft: DiaryDraft): Boolean =
        draft.title.isNotBlank() ||
            draft.thoughts.isNotBlank() ||
            draft.content.isNotBlank() ||
            draft.achievements.isNotBlank() ||
            draft.moments.isNotBlank() ||
            draft.aiThought.isNotBlank() ||
            draft.linkedActivityIds.isNotEmpty()
}
