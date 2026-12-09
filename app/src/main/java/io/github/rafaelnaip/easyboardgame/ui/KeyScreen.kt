package io.github.rafaelnaip.easyboardgame.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedSecureTextField
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.rafaelnaip.easyboardgame.R

/** "…WXYZ": only the end of a saved key is ever shown. */
fun maskKey(key: String): String = "…" + if (key.length >= 4) key.takeLast(4) else ""

/**
 * The Anthropic key (BYOK): paste and save, or see the saved one (masked) and forget it.
 * [onSave] answers false when the format is wrong, and the screen says so.
 */
@Composable
fun KeyScreen(
    savedKey: String?,
    onSave: (String) -> Boolean,
    onForget: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val back = stringResource(R.string.chat_back)
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = back }) { Text("←") }
            Text(stringResource(R.string.key_title), style = MaterialTheme.typography.titleMedium)
        }
        Text(stringResource(R.string.key_explanation), color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (savedKey != null) {
            Text(stringResource(R.string.key_saved, maskKey(savedKey)))
            OutlinedButton(onClick = onForget) { Text(stringResource(R.string.key_forget)) }
        }
        val input = rememberTextFieldState()
        var invalid by remember { mutableStateOf(false) }
        // Secure field: masked on screen, no copy, never learned by the keyboard.
        OutlinedSecureTextField(
            state = input,
            label = { Text(stringResource(R.string.key_label)) },
            isError = invalid,
            supportingText = if (invalid) {
                { Text(stringResource(R.string.key_invalid)) }
            } else {
                null
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Button(onClick = {
            if (onSave(input.text.toString())) {
                input.clearText()
                invalid = false
            } else {
                invalid = true
            }
        }) { Text(stringResource(R.string.key_save)) }
    }
}
