package com.example.features.aihub

import com.example.core.data.local.db.PersonalOsDatabase
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class GeminiAiCoachRepository(
    private val database: PersonalOsDatabase
) {

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                temperature = 0.7f
                topP = 0.9f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                temperature = 0.7f
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    fun streamCoachResponse(
        userId: String,
        prompt: String,
        chatHistoryPairs: List<Pair<String, String>>,
        responseStyle: String = "Balanced"
    ): Flow<String> = flow {
        val lifeContext = buildRealUserContextSummary(userId)
        val systemInstruction = """
            You are Sandeep Sir's Personal Life OS AI Coach inside 'My Activity – Sandeep Sir'.
            Be respectful, practical, concise ($responseStyle style), and grounded ONLY in the real user data below.
            Never invent activities, transactions, or diary entries that are not present in the context.
            
            $lifeContext
        """.trimIndent()

        val historyContents = buildList {
            add(content(role = "user") { text(systemInstruction) })
            add(content(role = "model") { text("Understood. I am ready to assist Sandeep Sir based strictly on his real Personal Life OS records.") })
            chatHistoryPairs.takeLast(8).forEach { (role, msg) ->
                val geminiRole = if (role == "USER") "user" else "model"
                add(content(role = geminiRole) { text(msg) })
            }
        }

        val accumulated = StringBuilder()
        var primarySucceeded = false
        try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                val chat = primaryModel.startChat(history = historyContents)
                chat.sendMessageStream(prompt).collect { chunk ->
                    val delta = chunk.text.orEmpty()
                    if (delta.isNotEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
            primarySucceeded = accumulated.isNotBlank()
        } catch (e: CancellationException) {
            throw e
        } catch (primaryErr: Exception) {
            if (accumulated.isNotBlank()) {
                primarySucceeded = true
            }
        }

        if (!primarySucceeded) {
            accumulated.clear()
            withTimeout(FALLBACK_TIMEOUT_MS) {
                val chat = fallbackModel.startChat(history = historyContents)
                chat.sendMessageStream(prompt).collect { chunk ->
                    val delta = chunk.text.orEmpty()
                    if (delta.isNotEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
        }

        if (accumulated.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response. Please try again.")
        }
    }.flowOn(Dispatchers.IO)

    suspend fun generateNonRepeatingDailyThought(
        recentThoughts: List<String>,
        diaryNotes: String,
        mood: String
    ): Result<String> = withContext(Dispatchers.IO) {
        val avoidList = if (recentThoughts.isEmpty()) "None yet." else recentThoughts.joinToString("\n- ", prefix = "- ")
        val prompt = """
            Write ONE original, uplifting, thoughtful daily reflection (2-3 sentences max) addressed gently for Sandeep Sir's personal diary.
            Today's mood: $mood
            Recent notes context: ${diaryNotes.take(280).ifBlank { "No text written yet." }}
            
            Do NOT repeat or closely paraphrase any of these previously used thoughts:
            $avoidList
        """.trimIndent()

        runCatching {
            try {
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    primaryModel.generateContent(prompt).text?.trim()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    fallbackModel.generateContent(prompt).text?.trim()
                }
            }?.takeIf { it.isNotBlank() }
                ?: error("Unable to generate daily reflection right now.")
        }
    }

    suspend fun buildRealUserContextSummary(userId: String): String = withContext(Dispatchers.IO) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val categories = database.activityCategoryDao().getAllSnapshotCount(userId)
        val checkIns = database.activityCheckInDao().getAllSnapshot(userId)
        val todayCheckIns = checkIns.filter { it.dateKey == today }
        val transactions = database.financeTransactionDao().getAllSnapshot(userId)
        val diaryEntries = database.diaryEntryDao().getAllSnapshot(userId)

        val totalIncome = transactions.filter { it.type == "INCOME" }.sumOf { it.amount }
        val totalExpense = transactions.filter { it.type == "EXPENSE" }.sumOf { it.amount }
        val totalSaving = transactions.filter { it.type == "SAVING" }.sumOf { it.amount }

        val checkInLines = todayCheckIns.take(10).joinToString("; ") {
            "activity=${it.activityId}, status=${it.status}, hours=${it.hours ?: 0.0}, earnings=${it.earnings ?: 0.0}"
        }.ifBlank { "No check-ins logged yet for today ($today)." }

        val recentDiaryLines = diaryEntries.take(5).joinToString("\n") {
            "- [${it.dateKey}] (${it.mood}) ${it.title}: ${(it.thoughts + " " + it.content).trim().take(160)}"
        }.ifBlank { "No diary entries logged yet." }

        val recentTxLines = transactions.take(8).joinToString("\n") {
            "- [${it.dateKey}] ${it.type} ${it.amount} (${it.category}) - ${it.title}"
        }.ifBlank { "No finance transactions logged yet." }

        """
            REAL USER DATA SNAPSHOT (Today = $today):
            - Active Activity Categories Count: $categories
            - Today's Check-Ins (${todayCheckIns.size}): $checkInLines
            - Total Logged Check-Ins Overall: ${checkIns.size}
            - Finance Summary: Income=$totalIncome, Expenses=$totalExpense, Savings=$totalSaving, Balance=${totalIncome - totalExpense}
            - Recent Transactions:
            $recentTxLines
            - Recent Diary Entries:
            $recentDiaryLines
        """.trimIndent()
    }

    private suspend fun com.example.core.data.local.db.ActivityCategoryDao.getAllSnapshotCount(userId: String): Int =
        countForUser(userId)

    companion object {
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
    }
}
