package com.kazumaproject.markdownhelperkeyboard.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.privacy.EncryptedBackupCodec

@Composable
fun ExportModeChoiceDialog(
    title: String,
    plaintextLabel: String = "通常エクスポート（パスワード除外）",
    encryptedLabel: String = "暗号化エクスポート（パスワード含む）",
    onSelectPlaintext: () -> Unit,
    onSelectEncrypted: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Lock, contentDescription = null) },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "パスワード等の機密項目も含めて書き出したい場合は、パスフレーズで暗号化する方式（AES-256-GCM）を選んでください。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onSelectPlaintext,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_choice_plaintext")
                ) {
                    Text(plaintextLabel)
                }
                Button(
                    onClick = onSelectEncrypted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_choice_encrypted")
                ) {
                    Text(encryptedLabel)
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("キャンセル")
            }
        }
    )
}

@Composable
fun PassphrasePromptDialog(
    title: String,
    description: String,
    requireConfirmation: Boolean,
    confirmButtonLabel: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var passphrase by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }

    val minLen = EncryptedBackupCodec.MIN_PASSPHRASE_LENGTH
    val isValid = if (requireConfirmation) {
        passphrase.length >= minLen && passphrase == confirmation
    } else {
        passphrase.isNotEmpty()
    }
    val errorHint = when {
        requireConfirmation && passphrase.isNotEmpty() && passphrase.length < minLen ->
            "${minLen}文字以上で入力してください"
        requireConfirmation && confirmation.isNotEmpty() && passphrase != confirmation ->
            "確認用パスフレーズが一致しません"
        else -> null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Lock, contentDescription = null) },
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = passphrase,
                    onValueChange = { passphrase = it },
                    label = { Text("パスフレーズ") },
                    singleLine = true,
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { visible = !visible }) {
                            Icon(
                                imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (visible) "パスフレーズを隠す" else "パスフレーズを表示"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("passphrase_input")
                )
                if (requireConfirmation) {
                    OutlinedTextField(
                        value = confirmation,
                        onValueChange = { confirmation = it },
                        label = { Text("パスフレーズ（確認）") },
                        singleLine = true,
                        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("passphrase_confirm_input")
                    )
                }
                if (errorHint != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = errorHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(passphrase) },
                enabled = isValid,
                modifier = Modifier.testTag("passphrase_confirm_button")
            ) {
                Text(confirmButtonLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("キャンセル")
            }
        }
    )
}
