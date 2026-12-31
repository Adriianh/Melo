@file:Suppress("FunctionNaming", "ktlint:standard:function-naming")

package com.github.adriianh.melo.ui.components.controls

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.a11y_account
import com.github.adriianh.melo.resources.a11y_account_update_available
import com.github.adriianh.melo.resources.a11y_clear_search
import com.github.adriianh.melo.resources.a11y_search
import com.github.adriianh.melo.resources.search_placeholder_home
import com.github.adriianh.melo.shortcuts.trackTextInputFocus
import com.github.adriianh.melo.ui.settings.LocalHasAvailableUpdate
import com.github.adriianh.melo.ui.settings.SettingsEntryUpdateBadge
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@Composable
fun MeloSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit = {},
    onClear: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    showAccountButton: Boolean = true,
    onFocusChanged: (Boolean) -> Unit = {},
    onDismissFocus: () -> Unit = {},
    focusRequester: FocusRequester? = null,
    placeholderText: String = stringResource(Res.string.search_placeholder_home),
    trailingAction: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = {
                Text(
                    text = placeholderText,
                    style = MeloType.body,
                    color = MeloColors.textMuted,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = stringResource(Res.string.a11y_search),
                    tint = MeloColors.textMuted,
                    modifier = Modifier.size(20.dp),
                )
            },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = onClear) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = stringResource(Res.string.a11y_clear_search),
                                tint = MeloColors.textMuted,
                            )
                        }
                    }
                    if (showAccountButton) {
                        val hasAvailableUpdate = LocalHasAvailableUpdate.current
                        IconButton(onClick = onOpenSettings) {
                            SettingsEntryUpdateBadge(showDot = hasAvailableUpdate, dotSize = 8.dp) {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription =
                                        if (hasAvailableUpdate) {
                                            stringResource(Res.string.a11y_account_update_available)
                                        } else {
                                            stringResource(Res.string.a11y_account)
                                        },
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }
                }
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { onSearch(query) }),
            colors =
                TextFieldDefaults.colors(
                    focusedContainerColor = MeloColors.pillElevatedSurface,
                    unfocusedContainerColor = MeloColors.pillSurface,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    focusedTextColor = MeloColors.textPrimary,
                    unfocusedTextColor = MeloColors.textPrimary,
                    cursorColor = MaterialTheme.colorScheme.primary,
                ),
            shape = RoundedCornerShape(24.dp),
            modifier =
                Modifier
                    .weight(1f)
                    .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                    .border(MeloColors.surfaceBorderWidth, MeloColors.pillBorder, RoundedCornerShape(24.dp))
                    .trackTextInputFocus()
                    .onFocusChanged { onFocusChanged(it.isFocused) }
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.key == Key.Escape && keyEvent.type == KeyEventType.KeyDown) {
                            onDismissFocus()
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            true
                        } else {
                            false
                        }
                    }.onKeyEvent { keyEvent ->
                        if (keyEvent.key == Key.Enter && keyEvent.type == KeyEventType.KeyUp) {
                            onSearch(query)
                            true
                        } else {
                            false
                        }
                    },
        )
        trailingAction?.invoke()
    }
}
