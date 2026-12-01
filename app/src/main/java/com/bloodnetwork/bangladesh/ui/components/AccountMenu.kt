package com.bloodnetwork.bangladesh.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bloodnetwork.bangladesh.data.prefs.AppLanguage
import com.bloodnetwork.bangladesh.data.prefs.ThemeMode
import com.bloodnetwork.bangladesh.ui.LocalLanguageStore
import com.bloodnetwork.bangladesh.ui.LocalThemeStore
import com.bloodnetwork.bangladesh.ui.i18n.tr

/**
 * Dashboard "more" menu: language, theme and sign out in one place. These used to be four separate
 * icons crammed into the top bar, where a stray tap on the logout icon signed the user out instantly.
 * Sign out now asks for confirmation.
 */
@Composable
fun AccountOverflowMenu(onLogout: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }
    val languageStore = LocalLanguageStore.current
    val themeStore = LocalThemeStore.current

    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = tr("More options", "আরও বিকল্প"))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (languageStore != null) {
                val language by languageStore.language.collectAsStateWithLifecycle()
                DropdownMenuItem(
                    text = { Text(if (language == AppLanguage.Bangla) "Switch to English" else "বাংলায় দেখুন") },
                    leadingIcon = { Icon(Icons.Filled.Translate, contentDescription = null) },
                    onClick = { expanded = false; languageStore.toggle() },
                )
            }
            if (themeStore != null) {
                val mode by themeStore.mode.collectAsStateWithLifecycle()
                val dark = mode == ThemeMode.Dark
                DropdownMenuItem(
                    text = { Text(if (dark) tr("Light mode", "লাইট মোড") else tr("Dark mode", "ডার্ক মোড")) },
                    leadingIcon = { Icon(if (dark) Icons.Filled.LightMode else Icons.Filled.DarkMode, contentDescription = null) },
                    onClick = { expanded = false; themeStore.toggle() },
                )
            }
            // Someone who said "Not now" to the alerts explainer can still turn alerts on later.
            val context = androidx.compose.ui.platform.LocalContext.current
            val notificationsOn = androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
            if (!notificationsOn) {
                DropdownMenuItem(
                    text = { Text(tr("Turn on notifications", "নোটিফিকেশন চালু করুন")) },
                    leadingIcon = { Icon(Icons.Filled.NotificationsActive, contentDescription = null) },
                    onClick = {
                        expanded = false
                        val intent = android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)
                            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                    },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(tr("Log out", "লগ আউট"), color = MaterialTheme.colorScheme.error) },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                onClick = { expanded = false; confirmLogout = true },
            )
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text(tr("Log out?", "লগ আউট করবেন?")) },
            text = {
                Text(
                    tr(
                        "You'll stop getting match alerts on this phone until you log in again.",
                        "আবার লগ ইন না করা পর্যন্ত এই ফোনে ম্যাচ অ্যালার্ট পাবেন না।",
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = { confirmLogout = false; onLogout() }) {
                    Text(tr("Log out", "লগ আউট"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text(tr("Cancel", "বাতিল")) }
            },
        )
    }
}
