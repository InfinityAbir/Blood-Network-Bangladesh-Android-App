package com.bloodnetwork.bangladesh.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bloodnetwork.bangladesh.data.prefs.AppLanguage
import com.bloodnetwork.bangladesh.ui.i18n.LocalAppLanguage
import com.bloodnetwork.bangladesh.ui.i18n.tr
import com.bloodnetwork.bangladesh.ui.util.GoogleSignIn
import com.bloodnetwork.bangladesh.ui.util.GoogleSignInResult
import kotlinx.coroutines.launch

/**
 * "Continue with Google" with an "or" divider above it. Hidden until a Google Web client ID is set
 * in strings.xml (google_web_client_id), so the app never shows a button that can't work.
 */
@Composable
fun GoogleSignInSection(enabled: Boolean, onIdToken: (String) -> Unit, onError: (String) -> Unit) {
    val context = LocalContext.current
    if (!GoogleSignIn.isAvailable(context)) return
    val scope = rememberCoroutineScope()
    val bangla = LocalAppLanguage.current == AppLanguage.Bangla

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(Modifier.weight(1f))
            Text(tr("or", "অথবা"), modifier = Modifier.padding(horizontal = 12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            HorizontalDivider(Modifier.weight(1f))
        }
        OutlinedButton(
            onClick = {
                scope.launch {
                    when (val r = GoogleSignIn.requestIdToken(context, bangla)) {
                        is GoogleSignInResult.Token -> onIdToken(r.idToken)
                        is GoogleSignInResult.Failed -> onError(r.message)
                        GoogleSignInResult.Cancelled -> Unit
                    }
                }
            },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            // Google's "G" in its brand colours, drawn as text so no image asset is needed.
            Text("G", fontWeight = FontWeight.Bold, color = Color(0xFF4285F4), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(10.dp))
            Text(tr("Continue with Google", "গুগল দিয়ে চালিয়ে যান"), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
