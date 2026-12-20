package com.example.features.activity

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.data.local.db.ActivityCategoryEntity
import com.example.core.data.local.db.ActivityCheckInEntity
import com.example.core.data.local.db.PersonalOsDatabase
import com.example.core.data.local.prefs.UserPreferencesStore
import com.example.features.diary.todayDateKey
import com.example.features.finance.WorkEarningsSyncManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class ActivityUiState(
    val userId: String = "local_default",
    val selectedDateKey: String = todayDateKey(),
    val selectedCategoryId: String? = null,
    val openCalendarCategoryId: String? = null,
    val categories: List<ActivityCategoryEntity> = emptyList(),
    val allCheckIns: List<ActivityCheckInEntity> = emptyList(),
    val customFieldsSchemas: Map<String, List<String>> = emptyMap(),
    val syncNotice: String? = null
)

class ActivityViewModel(
    application: Application,
    private val userId: String
) : AndroidViewModel(application) {

    private val database = PersonalOsDatabase.getInstance(application)
    private val prefsStore = UserPreferencesStore(application)
    private val _selectedDateKey = MutableStateFlow(todayDateKey())
    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    private val _openCalendarCategoryId = MutableStateFlow<String?>(null)
    private val _syncNotice = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ActivityUiState> = combine(
        database.activityCategoryDao().observeCategories(userId),
        database.activityCheckInDao().observeAll(userId),
        prefsStore.preferencesFlow.map { it.customFieldsSchemas },
        _selectedDateKey,
        _selectedCategoryId,
        _openCalendarCategoryId,
        _syncNotice
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val cats = values[0] as List<ActivityCategoryEntity>
        @Suppress("UNCHECKED_CAST")
        val checkIns = values[1] as List<ActivityCheckInEntity>
        @Suppress("UNCHECKED_CAST")
        val schemas = values[2] as Map<String, List<String>>
        val dateKey = values[3] as String
        val selectedCat = values[4] as String?
        val openCalendarCatId = values[5] as String?
        val notice = values[6] as String?

        ActivityUiState(
            userId = userId,
            selectedDateKey = dateKey,
            selectedCategoryId = selectedCat,
            openCalendarCategoryId = openCalendarCatId,
            categories = cats,
            allCheckIns = checkIns,
            customFieldsSchemas = schemas,
            syncNotice = notice
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ActivityUiState(userId = userId)
    )

    init {
        viewModelScope.launch {
            database.ensureSeededForUser(userId)
        }
    }

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun focusCategoryByType(categoryType: String) {
        val cat = uiState.value.categories.firstOrNull { it.categoryType == categoryType }
        _selectedCategoryId.value = cat?.id
        if (cat != null) {
            _openCalendarCategoryId.value = cat.id
        }
    }

    fun openCalendarForCategory(categoryId: String, initialDateKey: String? = null) {
        if (initialDateKey != null) {
            _selectedDateKey.value = initialDateKey
        }
        _selectedCategoryId.value = categoryId
        _openCalendarCategoryId.value = categoryId
    }

    fun closeCalendar() {
        _openCalendarCategoryId.value = null
    }

    fun clearSyncNotice() {
        _syncNotice.value = null
    }

    fun saveCheckIn(
        category: ActivityCategoryEntity,
        dateKey: String,
        status: String,
        hours: Double?,
        earnings: Double?,
        notes: String?,
        metricsPayload: ActivityMetricsPayload? = null
    ) {
        viewModelScope.launch {
            val existing = uiState.value.allCheckIns.firstOrNull {
                it.activityId == category.id && it.dateKey == dateKey
            }
            val resolvedMetricsJson = when {
                metricsPayload != null -> ActivityMetricsCodec.encode(metricsPayload)
                else -> existing?.metricsJson
            }
            val checkIn = ActivityCheckInEntity(
                id = existing?.id ?: "${userId}_${category.id}_$dateKey",
                userId = userId,
                activityId = category.id,
                dateKey = dateKey,
                status = status,
                hours = hours,
                earnings = earnings,
                notes = notes?.trim()?.takeIf { it.isNotBlank() },
                metricsJson = resolvedMetricsJson,
                updatedAtMillis = System.currentTimeMillis()
            )
            database.activityCheckInDao().upsert(checkIn)
            WorkEarningsSyncManager.syncSingleCheckIn(
                database = database,
                userId = userId,
                checkIn = checkIn,
                activityName = category.name,
                isWorkCategory = category.categoryType == "WORK"
            )
            if (category.categoryType == "WORK" && (earnings ?: 0.0) > 0.0) {
                _syncNotice.value = "Saved Work log ($dateKey) & synced ₹${earnings?.toInt()} to Finance"
            } else {
                _syncNotice.value = "Saved ${category.name} record for $dateKey"
            }
        }
    }

    fun deleteCheckIn(category: ActivityCategoryEntity, dateKey: String) {
        viewModelScope.launch {
            val existing = uiState.value.allCheckIns.firstOrNull {
                it.activityId == category.id && it.dateKey == dateKey
            } ?: return@launch
            database.activityCheckInDao().deleteById(userId, existing.id)
            if (category.categoryType == "WORK") {
                database.financeTransactionDao().deleteByLinkedCheckin(userId, existing.id)
            }
            _syncNotice.value = "Cleared ${category.name} record for $dateKey"
        }
    }

    fun updateCustomFieldsSchema(activityId: String, fields: List<String>) {
        viewModelScope.launch {
            prefsStore.updateActivityCustomFieldsSchema(activityId, fields)
            _syncNotice.value = "Updated custom check-in fields"
        }
    }

    fun addCustomCategory(
        name: String,
        colorHex: String,
        customFields: List<String> = emptyList()
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val nextOrder = (uiState.value.categories.maxOfOrNull { it.sortOrder } ?: 4) + 1
            val newId = "${userId}_cat_${UUID.randomUUID().toString().take(8)}"
            database.activityCategoryDao().upsert(
                ActivityCategoryEntity(
                    id = newId,
                    userId = userId,
                    name = name.trim(),
                    categoryType = "CUSTOM",
                    colorHex = colorHex.ifBlank { "#22D3EE" },
                    iconKey = "star",
                    sortOrder = nextOrder
                )
            )
            if (customFields.any { it.isNotBlank() }) {
                prefsStore.updateActivityCustomFieldsSchema(newId, customFields)
            }
        }
    }
}
