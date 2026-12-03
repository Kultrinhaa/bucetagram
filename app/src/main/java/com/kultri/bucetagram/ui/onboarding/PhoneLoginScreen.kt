package com.kultri.bucetagram.ui.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.kultri.bucetagram.R

@Composable
fun PhoneLoginScreen(
    dialCode: String,
    phone: String,
    onDialCodeChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
) {
    var showCountryPicker by remember { mutableStateOf(false) }
    val canContinue = phone.length >= 6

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
        PhoneInput(
            dialCode = dialCode,
            phone = phone,
            editable = true,
            onDialCodeClick = { showCountryPicker = true },
            onPhoneChange = onPhoneChange,
            onDone = { if (canContinue) onContinue() },
        )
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
