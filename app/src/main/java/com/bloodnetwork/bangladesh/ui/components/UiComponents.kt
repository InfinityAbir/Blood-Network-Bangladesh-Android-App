package com.bloodnetwork.bangladesh.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.SelectableDates
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.input.ImeAction
import com.bloodnetwork.bangladesh.ui.i18n.tr
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

/**
 * The minimum comfortable height for a "compact" (non-fillMax) button — above Android's
 * 48dp accessibility touch-target recommendation while still reading as smaller than a
 * full-width primary action.
 */
private val CompactButtonMinHeight = 44.dp
private val FillMaxButtonMinHeight = 50.dp

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    fillMax: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.then(if (fillMax) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = if (fillMax) FillMaxButtonMinHeight else CompactButtonMinHeight)
            .bounceClick(),
        enabled = enabled && !loading,
        shape = RoundedCornerShape(8.dp),
        contentPadding = if (fillMax) ButtonDefaults.ContentPadding else PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Text(text, style = if (fillMax) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.labelMedium)
        }
    }
}

/**
 * A visually de-emphasized counterpart to [PrimaryButton] — an outlined button using the
 * theme's primary color for its border/text instead of a solid fill. Use this for secondary
 * actions (Login, Create Account, Logout, Cancel) so they don't visually compete with the
 * screen's primary call-to-action.
 */
@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    fillMax: Boolean = true,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.then(if (fillMax) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = if (fillMax) FillMaxButtonMinHeight else CompactButtonMinHeight)
            .bounceClick(),
        enabled = enabled && !loading,
        shape = RoundedCornerShape(8.dp),
        contentPadding = if (fillMax) ButtonDefaults.ContentPadding else PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary,
            )
        } else {
            Text(text, style = if (fillMax) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun ErrorText(message: String?, modifier: Modifier = Modifier) {
    if (!message.isNullOrBlank()) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.error,
            modifier = modifier.padding(vertical = 4.dp),
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LabeledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    singleLine: Boolean = true,
    maxLines: Int = if (singleLine) 1 else 3,
    isError: Boolean = false,
    isPassword: Boolean = false,
    leadingIcon: (@Composable () -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    supportingText: String? = null,
    onImeAction: (() -> Unit)? = null,
) {
    var passwordVisible by remember { mutableStateOf(false) }

    val transformation = if (isPassword && !passwordVisible) {
        androidx.compose.ui.text.input.PasswordVisualTransformation()
    } else {
        visualTransformation
    }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = if (placeholder.isNotEmpty()) { { Text(placeholder) } } else null,
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
            imeAction = imeAction,
            capitalization = capitalization,
        ),
        keyboardActions = if (onImeAction != null) {
            androidx.compose.foundation.text.KeyboardActions(onAny = { onImeAction() })
        } else {
            androidx.compose.foundation.text.KeyboardActions.Default
        },
        singleLine = singleLine,
        maxLines = maxLines,
        isError = isError,
        leadingIcon = leadingIcon,
        supportingText = supportingText?.let { { Text(it) } },
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (passwordVisible) tr("Hide password", "পাসওয়ার্ড লুকান") else tr("Show password", "পাসওয়ার্ড দেখান"),
                    )
                }
            }
        } else null,
        visualTransformation = transformation,
    )
}

@Composable
fun BloodGroupChips(
    options: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    // When set, tapping the selected group again clears it (used where the group is an optional filter).
    onClear: (() -> Unit)? = null,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { label ->
                    val isSelected = selected == label
                    FilterChip(
                        selected = isSelected,
                        onClick = { if (isSelected && onClear != null) onClear() else onSelect(label) },
                        label = {
                            Text(
                                label,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                            )
                        },
                        colors = appFilterChipColors(),
                        modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                    )
                }
                // Keep the last row's chips the same width as the full rows above.
                repeat(4 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

/** Selected chips use the solid brand colour so the choice is obvious at a glance (the default tint was barely visible). */
@Composable
fun appFilterChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
)

/** Centered icon + title + message (+ optional action) shown when a list or search has nothing to show. */
@Composable
fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.size(64.dp).background(MaterialTheme.colorScheme.surfaceVariant, androidx.compose.foundation.shape.CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(30.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            PrimaryButton(actionLabel, onClick = onAction, fillMax = false, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
fun LoadingBox(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun <T> RowChips(
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            FilterChip(
                selected = selected == option,
                onClick = { onSelect(option) },
                label = { Text(labelOf(option)) },
                colors = appFilterChipColors(),
            )
        }
    }
}

@Composable
fun RoleBadge(status: String, modifier: Modifier = Modifier) {
    val (text, color) = when (status.lowercase()) {
        "available" -> tr("Available", "উপলব্ধ") to com.bloodnetwork.bangladesh.ui.theme.AvailableGreen
        "recentlydonated" -> tr("Recently Donated", "সম্প্রতি দান করেছেন") to com.bloodnetwork.bangladesh.ui.theme.RecentlyDonatedAmber
        "unavailable" -> tr("Unavailable", "অনুপলব্ধ") to com.bloodnetwork.bangladesh.ui.theme.UnavailableGray
        "admin" -> tr("Admin", "অ্যাডমিন") to com.bloodnetwork.bangladesh.ui.theme.BloodRed
        "donor" -> tr("Donor", "দাতা") to com.bloodnetwork.bangladesh.ui.theme.AvailableGreen
        "requester" -> tr("Requester", "অনুরোধকারী") to com.bloodnetwork.bangladesh.ui.theme.GrayMid
        else -> status to MaterialTheme.colorScheme.secondary
    }
    Text(
        text = text,
        color = androidx.compose.ui.graphics.Color.White,
        style = MaterialTheme.typography.labelMedium,
        modifier = modifier
            .background(color, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

/**
 * A location-style picker: the field opens a bottom sheet listing every option, with a search box on
 * top. Earlier versions showed suggestions inline under the field only after the user typed, so
 * tapping it looked broken, and the inline list ended up hidden behind the keyboard.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickerField(
    label: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    // Shown (and the field disabled) while there is nothing to pick yet, e.g. "Select a division first".
    emptyHint: String? = null,
) {
    var showSheet by remember { mutableStateOf(false) }
    val waitingForParent = options.isEmpty() && emptyHint != null

    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        OutlinedTextField(
            value = label,
            onValueChange = {},
            readOnly = true,
            enabled = !waitingForParent,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            supportingText = if (waitingForParent) { { Text(emptyHint!!) } } else null,
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
        )
        if (!waitingForParent) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable(onClickLabel = tr("Show options", "বিকল্প দেখান")) { showSheet = true },
            )
        }
    }

    if (showSheet) {
        val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var query by remember { mutableStateOf("") }
        val filtered = if (query.isBlank()) options else options.filter { it.contains(query.trim(), ignoreCase = true) }
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).imePadding()) {
                if (options.size > 8) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text(tr("Search…", "খুঁজুন…")) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    )
                }
                androidx.compose.foundation.lazy.LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                if (options.isEmpty()) tr("Loading…", "লোড হচ্ছে…") else tr("No match found", "কিছু পাওয়া যায়নি"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 16.dp),
                            )
                        }
                    }
                    items(filtered.size) { i ->
                        val option = filtered[i]
                        val isCurrent = option == label
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable {
                                    onSelect(option)
                                    showSheet = false
                                }
                                .padding(horizontal = 8.dp, vertical = 14.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            Text(
                                option,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isCurrent) androidx.compose.ui.text.font.FontWeight.SemiBold else null,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "YYYY-MM-DD",
    minDateMillis: Long? = null,
    // Where an empty field opens: a date of birth should open near adulthood, not on today.
    defaultYearsAgo: Int = 0,
) {
    var showDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            readOnly = true,
            trailingIcon = {
                IconButton(onClick = { showDialog = true }) {
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = tr("Pick date", "তারিখ বাছাই করুন"))
                }
            },
        )
        // readOnly text fields don't open a keyboard, so tapping anywhere in the box (not
        // just the trailing icon) should open the picker — overlay a click target on top.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { showDialog = true },
        )
    }

    if (showDialog) {
        val state = rememberDatePickerState(
            // Material's picker works in UTC midnights. Building this from the local calendar showed
            // the previous day east of UTC (Bangladesh) and silently shifted a saved date by one.
            initialSelectedDateMillis = remember(value) {
                val date = runCatching { java.time.LocalDate.parse(value) }.getOrNull()
                    ?: java.time.LocalDate.now().minusYears(defaultYearsAgo.toLong())
                date.atStartOfDay(java.time.ZoneOffset.UTC).toInstant().toEpochMilli()
            },
            selectableDates = remember(minDateMillis) {
                object : SelectableDates {
                    override fun isSelectableDate(utcTimeMillis: Long): Boolean =
                        minDateMillis == null || utcTimeMillis >= minDateMillis
                }
            },
        )
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        onValueChange(
                            java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneOffset.UTC).toLocalDate().toString(),
                        )
                    }
                    showDialog = false
                }) { Text(tr("OK", "ঠিক আছে")) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text(tr("Cancel", "বাতিল")) }
            },
        ) {
            DatePicker(state = state)
        }
    }
}
