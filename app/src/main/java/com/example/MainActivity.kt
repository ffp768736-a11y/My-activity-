package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.data.remote.authStateFlow
import com.example.core.data.remote.safeFirebaseAuthOrNull
import com.example.core.feedback.FeedbackManager
import com.example.core.feedback.LocalFeedbackManager
import com.example.core.firebase.configureAppCheck
import com.example.core.widgets.LocalWidgetHostManager
import com.example.core.widgets.UniversalWidgetHostManager
import com.example.features.shell.PersonalOsAppShell
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update

class MainActivity : ComponentActivity() {
    private val homeIntentTrigger = MutableStateFlow(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before setContent, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val homePressCount by homeIntentTrigger.collectAsStateWithLifecycle()
            AppRoot(homePressCount = homePressCount)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeIntentTrigger.update { it + 1 }
        }
    }
}

@Composable
fun AppRoot(homePressCount: Int = 0) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val feedbackManager = remember(context) {
        FeedbackManager(context.applicationContext) { view }
    }
    val widgetHostManager = remember(context) {
        UniversalWidgetHostManager(context.applicationContext)
    }

    DisposableEffect(lifecycleOwner, widgetHostManager) {
        widgetHostManager.startListening()
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> widgetHostManager.startListening()
                Lifecycle.Event.ON_STOP -> widgetHostManager.stopListening()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            widgetHostManager.stopListening()
        }
    }

    val firebaseAuth = remember { safeFirebaseAuthOrNull() }
    val currentUserFlow = remember(firebaseAuth) { firebaseAuth?.authStateFlow() ?: flowOf(null) }
    val currentUser by currentUserFlow
        .collectAsStateWithLifecycle(initialValue = firebaseAuth?.currentUser)

    CompositionLocalProvider(
        LocalFeedbackManager provides feedbackManager,
        LocalWidgetHostManager provides widgetHostManager
    ) {
        val user = currentUser
        val effectiveUserId = user?.uid ?: "local_default"
        val effectiveName = user?.displayName?.takeIf { it.isNotBlank() } ?: "Sandeep Sir"

        key(effectiveUserId) {
            PersonalOsAppShell(
                currentUserId = effectiveUserId,
                displayName = effectiveName,
                email = user?.email,
                isSignedIn = user != null,
                homePressCount = homePressCount,
                onSignedOut = {}
            )
        }
    }
}
