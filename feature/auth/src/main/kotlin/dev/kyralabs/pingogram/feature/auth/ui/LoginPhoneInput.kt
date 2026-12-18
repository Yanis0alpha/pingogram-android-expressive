package dev.kyralabs.pingogram.feature.auth.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import dev.kyralabs.pingogram.core.ui.phone.CountryField
import dev.kyralabs.pingogram.core.ui.phone.PhoneNumberFields
import dev.kyralabs.pingogram.core.ui.text.errorText
import dev.kyralabs.pingogram.feature.auth.ui.components.loginFieldColors
import dev.kyralabs.pingogram.feature.auth.ui.components.phoneTooShortText

@Composable
internal fun LoginPhoneInput(
    state: AuthStepUiState.PhoneNumber,
    onEvent: (AuthEvent) -> Unit,
) {
    val colors = loginFieldColors()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        CountryField(
            country = state.country,
            isPickerOpen = state.countryPicker != null,
            onOpenPicker = { onEvent(AuthEvent.OpenCountryPicker) },
            shape = RoundedCornerShape(24.dp, 24.dp, 6.dp, 6.dp),
            colors = colors,
        )
        PhoneNumberFields(
            callingCode = state.callingCode,
            number = state.number,
            numberFormat = state.numberFormat,
            error = state.error?.let { errorText(it) } ?: phoneTooShortText(state),
            onCallingCodeChange = { onEvent(AuthEvent.CallingCodeChanged(it)) },
            onNumberChange = { onEvent(AuthEvent.PhoneNumberChanged(it)) },
            onDone = { onEvent(AuthEvent.SubmitPhoneNumber) },
            shape = RoundedCornerShape(6.dp, 6.dp, 20.dp, 20.dp),
            colors = colors,
        )
    }
}
