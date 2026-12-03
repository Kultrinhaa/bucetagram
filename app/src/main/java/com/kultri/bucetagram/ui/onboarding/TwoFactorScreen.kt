package com.kultri.bucetagram.ui.onboarding

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.kultri.bucetagram.R

@Composable
fun TwoFactorScreen(
    password: String,
    onPasswordChange: (String) -> Unit,
    hint: String?,
    error: String?,
    onContinue: () -> Unit,
    onBack: () -> Unit,
) {
    var showRecovery by remember { mutableStateOf(false) }
    val canContinue = password.isNotBlank()

    OnboardingScaffold(
        title = stringResource(R.string.login_2fa_title),
        onBack = onBack,
        action = {
            ArrowActionButton(
                enabled = canContinue,
                onClick = onContinue,
            )
        },
    ) {
        Text(
            text = stringResource(R.string.login_2fa_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (hint != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            placeholder = { Text(text = stringResource(R.string.login_2fa_password_hint)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { if (canContinue) onContinue() }),
        )
        if (error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = error,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        TextButton(
            onClick = { showRecovery = true },
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(text = stringResource(R.string.login_2fa_forgot))
        }
    }

    if (showRecovery) {
        AlertDialog(
            onDismissRequest = { showRecovery = false },
            title = { Text(text = stringResource(R.string.login_2fa_forgot)) },
            text = { Text(text = stringResource(R.string.login_2fa_recover_email)) },
            confirmButton = {
                TextButton(onClick = { showRecovery = false }) {
                    Text(text = stringResource(R.string.action_close))
                }
            },
        )
    }
}
