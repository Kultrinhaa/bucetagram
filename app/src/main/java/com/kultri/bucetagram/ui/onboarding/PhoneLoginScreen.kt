package com.kultri.bucetagram.ui.onboarding

import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.material3.FilledTonalButton
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kultri.bucetagram.R

@Composable
fun PhoneLoginScreen(
    dialCode: String,
    phone: String,
    onDialCodeChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    error: String?,
    onContinue: () -> Unit,
    onQrLogin: () -> Unit = {},
    onBack: () -> Unit,
) {
    var showCountryPicker by remember { mutableStateOf(false) }
    val canContinue = phone.length >= 6
    val showInvalid = phone.isNotEmpty() && !canContinue

    OnboardingScaffold(
        title = stringResource(R.string.login_phone_title),
        onBack = onBack,
        action = {
            ArrowActionButton(
                enabled = canContinue,
                onClick = onContinue,
            )
        },
    ) {
        Text(
            text = stringResource(R.string.login_phone_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(24.dp))
        PhoneInput(
            dialCode = dialCode,
            phone = phone,
            editable = true,
            onDialCodeClick = { showCountryPicker = true },
            onPhoneChange = onPhoneChange,
            onDone = { if (canContinue) onContinue() },
        )
        if (showInvalid || error != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = error ?: stringResource(R.string.login_phone_invalid),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.login_terms),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(24.dp))
        FilledTonalButton(
            onClick = onQrLogin,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_qr_code),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.login_qr_button))
        }
    }

    if (showCountryPicker) {
        CountryPickerSheet(
            onDismiss = { showCountryPicker = false },
            onSelect = { country ->
                onDialCodeChange(country.dialCode)
                showCountryPicker = false
            },
        )
    }
}
