package com.kultri.bucetagram.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.kultri.bucetagram.R
import kotlinx.coroutines.delay
import java.util.Locale
import com.kultri.bucetagram.ui.components.ExpressiveTextField

@Composable
fun CodeLoginScreen(
    dialCode: String,
    phone: String,
    code: String,
    onCodeChange: (String) -> Unit,
    codeLength: Int,
    resendTimeout: Int,
    sentPhone: String,
    error: String?,
    onContinue: () -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit,
    onChangeNumber: () -> Unit = onBack,
) {
    var resendSeconds by remember(resendTimeout, sentPhone) {
        mutableIntStateOf(resendTimeout.coerceAtLeast(0))
    }
    val canContinue = code.length == codeLength

    LaunchedEffect(resendSeconds) {
        if (resendSeconds > 0) {
            delay(1000)
            resendSeconds -= 1
        }
    }

    OnboardingScaffold(
        title = stringResource(R.string.login_code_title),
        onBack = onBack,
        action = {
            ArrowActionButton(
                enabled = canContinue,
                onClick = onContinue,
            )
        },
    ) {
        Text(
            text = stringResource(R.string.login_code_sent, sentPhone.takeLast(2)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(24.dp))
        PhoneInput(
            dialCode = dialCode,
            phone = phone,
            editable = false,
            onDialCodeClick = {},
            onPhoneChange = {},
            onDone = {},
            onClick = onChangeNumber,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onChangeNumber) {
                Text(text = stringResource(R.string.login_change_number))
            }
        }
        ExpressiveTextField(
            value = code,
            onValueChange = onCodeChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            placeholder = { Text(text = stringResource(R.string.login_code_hint)) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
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
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(
                enabled = resendSeconds == 0,
                onClick = {
                    onResend()
                    resendSeconds = 60
                },
            ) {
                Text(
                    text = if (resendSeconds > 0) {
                        stringResource(
                            R.string.login_resend_in,
                            formatResendTime(resendSeconds),
                        )
                    } else {
                        stringResource(R.string.login_resend)
                    },
                )
            }
        }
    }
}

private fun formatResendTime(seconds: Int): String =
    String.format(Locale.getDefault(), "%d:%02d", seconds / 60, seconds % 60)
