package com.bloodnetwork.bangladesh

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.bloodnetwork.bangladesh.notifications.NotificationRouting
import com.bloodnetwork.bangladesh.notifications.PushMessagingService
import com.bloodnetwork.bangladesh.ui.AppRoot
import com.bloodnetwork.bangladesh.ui.LocalLanguageStore
import com.bloodnetwork.bangladesh.ui.LocalThemeStore
import com.bloodnetwork.bangladesh.ui.i18n.LocalAppLanguage
import com.bloodnetwork.bangladesh.ui.navigation.Routes
import com.bloodnetwork.bangladesh.ui.theme.BloodNetworkTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val container by lazy { (application as BloodNetworkApp).container }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /** Screen requested by a tapped push notification; consumed (reset to null) once navigated to. */
    private val pendingDeepLink = MutableStateFlow<String?>(null)

    /**
     * Only ever derives a route from the notification's type + id, never from a route string in
     * the intent: this activity is exported, so any app can send it an intent.
     */
    private fun deepLinkFrom(intent: Intent?): String? =
        if (intent?.action == PushMessagingService.ACTION_OPEN_NOTIFICATIONS) {
            NotificationRouting.routeFor(
                intent.getStringExtra(PushMessagingService.EXTRA_TYPE),
                intent.getStringExtra(PushMessagingService.EXTRA_RELATED_ID),
            )
        } else {
            null
        }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // The app was already running when the notification was tapped: without this the tap
        // only brought the app forward and never opened the target screen.
        setIntent(intent)
        deepLinkFrom(intent)?.let { pendingDeepLink.value = it }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // Not restored from a saved state: a recreated activity (rotation) must not replay the link.
        if (savedInstanceState == null) pendingDeepLink.value = deepLinkFrom(intent)

        checkForAppUpdate()

        setContent {
            val deepLink by pendingDeepLink.collectAsStateWithLifecycle()
            val themeMode by container.themeStore.mode.collectAsStateWithLifecycle()
            val appLanguage by container.languageStore.language.collectAsStateWithLifecycle()
            CompositionLocalProvider(
                LocalThemeStore provides container.themeStore,
                LocalLanguageStore provides container.languageStore,
                LocalAppLanguage provides appLanguage,
            ) {
                BloodNetworkTheme(themeMode = themeMode) {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        AppRoot(
                            repository = container.repository,
                            initialDeepLink = deepLink,
                            onDeepLinkConsumed = { pendingDeepLink.value = null },
                        )
                        NotificationPermissionExplainer()
                        UpdateReadyPrompt()
                    }
                }
            }
        }
    }

    /**
     * Explains why match alerts matter before the system prompt appears, and only once per install.
     * The app used to fire the bare system prompt on every launch until the user allowed it or
     * Android stopped showing it, which felt pushy and wasted the prompt before the user knew why.
     * Asked only after sign-in, when the user has a reason to want alerts.
     */
    @androidx.compose.runtime.Composable
    private fun NotificationPermissionExplainer() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val signedIn by container.tokenStore.isLoggedIn.collectAsStateWithLifecycle(initialValue = false)
        val prefs = androidx.compose.runtime.remember { getSharedPreferences(PROMPT_PREFS, MODE_PRIVATE) }
        var show by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

        LaunchedEffect(signedIn) {
            val granted = ContextCompat.checkSelfPermission(this@MainActivity, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            show = signedIn && !granted && !prefs.getBoolean(KEY_NOTIF_EXPLAINED, false)
        }
        if (!show) return

        fun finish(askSystem: Boolean) {
            prefs.edit().putBoolean(KEY_NOTIF_EXPLAINED, true).apply()
            show = false
            if (askSystem) notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        androidx.compose.material3.AlertDialog(
            onDismissRequest = { finish(askSystem = false) },
            icon = { androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.Notifications, contentDescription = null) },
            title = { androidx.compose.material3.Text(com.bloodnetwork.bangladesh.ui.i18n.tr("Get alerts when blood is needed", "রক্তের প্রয়োজনে অ্যালার্ট পান")) },
            text = {
                androidx.compose.material3.Text(
                    com.bloodnetwork.bangladesh.ui.i18n.tr(
                        "Turn on notifications to hear right away when a request matches your blood group, or when a donor answers your request. You can change this any time in Android settings.",
                        "আপনার রক্তের গ্রুপের সাথে কোনো অনুরোধ মিললে, বা কোনো দাতা আপনার অনুরোধে সাড়া দিলে সঙ্গে সঙ্গে জানতে নোটিফিকেশন চালু করুন। পরে যেকোনো সময় অ্যান্ড্রয়েড সেটিংসে বদলাতে পারবেন।",
                    ),
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { finish(askSystem = true) }) {
                    androidx.compose.material3.Text(com.bloodnetwork.bangladesh.ui.i18n.tr("Turn on", "চালু করুন"))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { finish(askSystem = false) }) {
                    androidx.compose.material3.Text(com.bloodnetwork.bangladesh.ui.i18n.tr("Not now", "এখন নয়"))
                }
            },
        )
    }

    // ---------------------------------------------------------------- Play in-app updates

    private val updateDownloaded = MutableStateFlow(false)
    private val appUpdateManager by lazy { com.google.android.play.core.appupdate.AppUpdateManagerFactory.create(this) }
    private val updateLauncher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { }
    private val installListener = com.google.android.play.core.install.InstallStateUpdatedListener { state ->
        if (state.installStatus() == com.google.android.play.core.install.model.InstallStatus.DOWNLOADED) updateDownloaded.value = true
    }

    /**
     * Asks Google Play whether a newer version exists and, if so, downloads it in the background
     * (a "flexible" update, so the user is never blocked). Only works for Play-installed builds;
     * for sideloaded/debug builds Play simply reports nothing.
     */
    private fun checkForAppUpdate() {
        runCatching {
            appUpdateManager.registerListener(installListener)
            appUpdateManager.appUpdateInfo.addOnSuccessListener { info ->
                val flexible = com.google.android.play.core.install.model.AppUpdateType.FLEXIBLE
                when {
                    info.installStatus() == com.google.android.play.core.install.model.InstallStatus.DOWNLOADED -> updateDownloaded.value = true
                    info.updateAvailability() == com.google.android.play.core.install.model.UpdateAvailability.UPDATE_AVAILABLE &&
                        info.isUpdateTypeAllowed(flexible) -> runCatching {
                        appUpdateManager.startUpdateFlowForResult(
                            info, updateLauncher,
                            com.google.android.play.core.appupdate.AppUpdateOptions.defaultOptions(flexible),
                        )
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        runCatching { appUpdateManager.unregisterListener(installListener) }
        super.onDestroy()
    }

    @androidx.compose.runtime.Composable
    private fun UpdateReadyPrompt() {
        val ready by updateDownloaded.collectAsStateWithLifecycle()
        if (!ready) return
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { updateDownloaded.value = false },
            title = { androidx.compose.material3.Text(com.bloodnetwork.bangladesh.ui.i18n.tr("Update ready", "আপডেট প্রস্তুত")) },
            text = {
                androidx.compose.material3.Text(
                    com.bloodnetwork.bangladesh.ui.i18n.tr(
                        "A new version of Blood Network BD has been downloaded. Restart the app to use it.",
                        "ব্লাড নেটওয়ার্ক বিডির নতুন সংস্করণ ডাউনলোড হয়েছে। ব্যবহার করতে অ্যাপটি আবার চালু করুন।",
                    ),
                )
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = { appUpdateManager.completeUpdate() }) {
                    androidx.compose.material3.Text(com.bloodnetwork.bangladesh.ui.i18n.tr("Restart", "আবার চালু করুন"))
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { updateDownloaded.value = false }) {
                    androidx.compose.material3.Text(com.bloodnetwork.bangladesh.ui.i18n.tr("Later", "পরে"))
                }
            },
        )
    }

    private companion object {
        const val PROMPT_PREFS = "ui_prompts"
        const val KEY_NOTIF_EXPLAINED = "notification_explainer_shown"
    }

    override fun onStart() {
        super.onStart()
        // This client has no built-in automatic reconnect, so re-poke on every foreground —
        // a harmless no-op if already connected, a fresh connection attempt otherwise (e.g.
        // after the app sat backgrounded long enough for Android to kill the socket).
        if (container.tokenStore.isLoggedInSync()) {
            container.notificationSocket.start()
            // Same self-heal as the socket above: re-upsert the FCM token on every
            // foreground so a registration that silently failed at cold start (e.g. a
            // transient DNS blip before the network stack is ready) or a backend token
            // that got dropped isn't stuck until the next logout/login.
            lifecycleScope.launch { container.repository.registerFcmIfNeeded() }
        }
    }
}