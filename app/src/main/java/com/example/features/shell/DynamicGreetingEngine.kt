package com.example.features.shell

import androidx.compose.runtime.Immutable
import com.example.core.navigation.MainSection
import kotlin.random.Random

@Immutable
data class GreetingStripContent(
    val timeGreeting: String,
    val emoji: String,
    val primaryText: String,
    val secondaryText: String
)

object DynamicGreetingEngine {

    fun timeGreetingForHour(hourOfDay: Int): Pair<String, String> = when (hourOfDay) {
        in 5..11 -> "Good Morning" to "☀️"
        in 12..16 -> "Good Afternoon" to "🌤️"
        in 17..20 -> "Good Evening" to "🌇"
        else -> "Good Night" to "🌙"
    }

    private fun generalTimeGreetingPool(timeGreeting: String): List<String> = listOf(
        "$timeGreeting, Sandeep Sir! क्या हाल है?",
        "$timeGreeting, Sandeep Sir! दिन कैसा रहा?",
        "Sandeep Sir, आज कैसे हैं आप?",
        "Sandeep Sir, आपका दिन शुभ हो!",
        "Sandeep Sir, आज कुछ नया करें?"
    )

    private val homeMessages = listOf(
        "Sandeep Sir, क्या हाल है?",
        "Sandeep Sir, आज का दिन कैसा चल रहा है?",
        "Sandeep Sir, आज कैसे हैं आप?",
        "Sandeep Sir, आपका दिन शुभ हो!",
        "Sandeep Sir, आज कुछ नया करें?"
    )

    private val workMessages = listOf(
        "Sandeep Sir, आज काम कैसा चल रहा है?",
        "Sandeep Sir, आज के काम पूरे करें?",
        "Sandeep Sir, आज का फोकस शानदार रहे!",
        "Sandeep Sir, Deep work शुरू करें?",
        "Sandeep Sir, लक्ष्य की ओर बढ़ें!"
    )

    private val gymMessages = listOf(
        "Sandeep Sir, आज Workout का क्या प्लान है?",
        "Sandeep Sir, आज Fitness पर ध्यान दें?",
        "Sandeep Sir, आज की मेहनत कैसी रही?",
        "Sandeep Sir, ऊर्जा और दम बनाए रखें!",
        "Sandeep Sir, आज का सेशन शानदार हो!"
    )

    private val skincareMessages = listOf(
        "Sandeep Sir, आज का routine कैसा रहा?",
        "Sandeep Sir, खुद की देखभाल भी जरूरी है!",
        "Sandeep Sir, Fresh और energized रहें!",
        "Sandeep Sir, Skin care समय पर पूरा करें।"
    )

    private val skillMessages = listOf(
        "Sandeep Sir, आज कौन-सी skill निखारें?",
        "Sandeep Sir, आज थोड़ी practice हो जाए?",
        "Sandeep Sir, हर दिन 1% बेहतर बनें!",
        "Sandeep Sir, सीखने की रफ़्तार बनाए रखें!"
    )

    private val activityMessages = listOf(
        "Sandeep Sir, आज के goals कितने पूरे हुए?",
        "Sandeep Sir, आज का check-in पूरा करें!",
        "Sandeep Sir, आज का दिन productive बनाएं!",
        "Sandeep Sir, आज की streak कायम रखें!"
    )

    private val financeMessages = listOf(
        "Sandeep Sir, आज Finance में बचत करें?",
        "Sandeep Sir, आज अपनी बचत का हिसाब देखें?",
        "Sandeep Sir, आज कितना बचाया?",
        "Sandeep Sir, समझदारी से खर्च करें!",
        "Sandeep Sir, बजट बिल्कुल नियंत्रण में रखें।"
    )

    private val diaryMessages = listOf(
        "Sandeep Sir, आज मन में क्या चल रहा है?",
        "Sandeep Sir, आज कुछ खास लिखें?",
        "Sandeep Sir, आज की कोई अच्छी बात लिखें!",
        "Sandeep Sir, अपने विचार शब्दों में उतारें।",
        "Sandeep Sir, आज का खास पल सहेजें!"
    )

    private val musicMessages = listOf(
        "Sandeep Sir, आज कौन-सा गाना सुनें?",
        "Sandeep Sir, Music का आनंद लें!",
        "Sandeep Sir, आज की vibe किस धुन पर है?",
        "Sandeep Sir, थोड़ा संगीत और सुकून!",
        "Sandeep Sir, पसंदीदा धुन के साथ relax करें।"
    )

    private val aiHubMessages = listOf(
        "Sandeep Sir, आज कुछ नया सीखें?",
        "Sandeep Sir, कोई नया आइडिया आजमाएँ?",
        "Sandeep Sir, AI के साथ काम तेज़ करें!",
        "Sandeep Sir, आज क्या explore करें?",
        "Sandeep Sir, स्मार्ट सवाल से शुरुआत करें!"
    )

    private val appsMessages = listOf(
        "Sandeep Sir, अभी कौन-सा ऐप खोलना है?",
        "Sandeep Sir, जरूरी ऐप्स बस एक tap दूर!",
        "Sandeep Sir, अपना पसंदीदा ऐप खोलें।",
        "Sandeep Sir, तेज़ और साफ़ Home अनुभव!"
    )

    private val toolsMessages = listOf(
        "Sandeep Sir, आज का काम आसान बनाएं?",
        "Sandeep Sir, कौन-सा tool इस्तेमाल करें?",
        "Sandeep Sir, Quick tools तैयार हैं!",
        "Sandeep Sir, स्मार्ट टूल्स से समय बचाएं!"
    )

    private val privateSpaceMessages = listOf(
        "Sandeep Sir, आपका सुरक्षित निजी स्थान।",
        "Sandeep Sir, निजी ऐप्स सुरक्षित रखें।",
        "Sandeep Sir, Private Space पूरी तरह सुरक्षित है।"
    )

    fun messagesForSection(
        section: MainSection,
        hourOfDay: Int = 12,
        activityCategoryType: String? = null
    ): List<String> {
        val (timeGreeting, _) = timeGreetingForHour(hourOfDay)
        return when (section) {
            MainSection.HOME -> generalTimeGreetingPool(timeGreeting) + homeMessages
            MainSection.ACTIVITY -> when (activityCategoryType?.uppercase()) {
                "WORK" -> workMessages
                "GYM" -> gymMessages
                "SKINCARE" -> skincareMessages
                "SKILL" -> skillMessages
                else -> activityMessages + workMessages.take(2) + gymMessages.take(2)
            }
            MainSection.FINANCE -> financeMessages
            MainSection.DIARY -> diaryMessages
            MainSection.MUSIC -> musicMessages
            MainSection.AI_HUB -> aiHubMessages
            MainSection.APPS -> appsMessages
            MainSection.TOOLS -> toolsMessages
            MainSection.PRIVATE_SPACE -> privateSpaceMessages
        }
    }

    fun nextGreeting(
        section: MainSection,
        hourOfDay: Int,
        activityCategoryType: String? = null,
        previousPrimaryText: String? = null,
        random: Random = Random.Default
    ): GreetingStripContent {
        val (timeGreeting, emoji) = timeGreetingForHour(hourOfDay)
        val pool = messagesForSection(
            section = section,
            hourOfDay = hourOfDay,
            activityCategoryType = activityCategoryType
        )
        val candidates = pool.filter { it != previousPrimaryText }.ifEmpty { pool }
        val primary = candidates[random.nextInt(candidates.size)]
        val secondary = "$timeGreeting • ${section.label}"
        return GreetingStripContent(
            timeGreeting = timeGreeting,
            emoji = emoji,
            primaryText = primary,
            secondaryText = secondary
        )
    }
}
