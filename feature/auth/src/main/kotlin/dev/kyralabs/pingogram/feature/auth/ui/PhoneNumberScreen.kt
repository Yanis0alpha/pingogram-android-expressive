package dev.kyralabs.pingogram.feature.auth.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ButtonShapes
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import dev.kyralabs.pingogram.core.ui.illustration.Illustration
import dev.kyralabs.pingogram.core.ui.illustration.Illustrations
import dev.kyralabs.pingogram.core.ui.phone.CountryField
import dev.kyralabs.pingogram.core.ui.phone.CountryPickerSheet
import dev.kyralabs.pingogram.core.ui.phone.CountryPickerUiState
import dev.kyralabs.pingogram.core.ui.phone.PhoneNumberFields
import dev.kyralabs.pingogram.core.ui.preview.PingogramPreviews
import dev.kyralabs.pingogram.core.ui.preview.PingogramVariantPreviews
import dev.kyralabs.pingogram.core.ui.text.errorText
import dev.kyralabs.pingogram.feature.auth.R
import dev.kyralabs.pingogram.feature.auth.ui.components.AuthPaneLayout
import dev.kyralabs.pingogram.feature.auth.ui.components.AuthPrimaryButton
import dev.kyralabs.pingogram.feature.auth.ui.components.AuthStepLayout
import dev.kyralabs.pingogram.feature.auth.ui.components.AuthTextButton
import dev.kyralabs.pingogram.feature.auth.ui.components.PasskeySignInOption
import dev.kyralabs.pingogram.feature.auth.ui.components.phoneTooShortText
import dev.kyralabs.pingogram.feature.auth.ui.preview.AuthPreviewData
import dev.kyralabs.pingogram.feature.auth.ui.preview.AuthScreenPreview
import dev.kyralabs.pingogram.feature.auth.ui.preview.LANDSCAPE_PHONE

/**
 * FR-A2: country, calling code and phone number with live formatting; the country picker opens over it. QR code login
 * (FR-A6) is offered as the alternative, and where the device offers passkeys ([canUsePasskeys], Android 14 and later)
 * signing in with one (`docs/adr/0037-passkeys.md`).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PhoneNumberScreen(
    state: AuthStepUiState.PhoneNumber,
    canSubmit: Boolean,
    pendingAction: AuthAction?,
    onEvent: (AuthEvent) -> Unit,
    modifier: Modifier = Modifier,
    canUsePasskeys: Boolean = false,
) {
    val submit = { onEvent(AuthEvent.SubmitPhoneNumber) }
    val fields = @Composable {
        val shape = if (state.isChangingNumber) TextFieldDefaults.shape else MaterialTheme.shapes.large
        val colors =
            if (state.isChangingNumber) {
                TextFieldDefaults.colors()
            } else {
                val scheme = MaterialTheme.colorScheme
                TextFieldDefaults.colors(
                    unfocusedContainerColor = scheme.surfaceContainerHigh,
                    focusedContainerColor = scheme.secondaryContainer,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    errorIndicatorColor = Color.Transparent,
                )
            }
        CountryField(
            shape = shape,
            colors = colors,
            country = state.country,
            isPickerOpen = state.countryPicker != null,
            onOpenPicker = { onEvent(AuthEvent.OpenCountryPicker) },
        )
        PhoneNumberFields(
            shape = shape,
            colors = colors,
            callingCode = state.callingCode,
            number = state.number,
            numberFormat = state.numberFormat,
            error = state.error?.let { errorText(it) } ?: phoneTooShortText(state),
            onCallingCodeChange = { onEvent(AuthEvent.CallingCodeChanged(it)) },
            onNumberChange = { onEvent(AuthEvent.PhoneNumberChanged(it)) },
            onDone = submit,
        )
        // Only while TDLib waits for a phone number, which signing in with a passkey replaces.
        if (canUsePasskeys && !state.isChangingNumber) {
            PasskeySignInOption(
                enabled = canSubmit,
                inProgress = pendingAction == AuthAction.SignInWithPasskey,
                onClick = { onEvent(AuthEvent.SignInWithPasskey) },
            )
        }
    }
    val nextEnabled = canSubmit && state.callingCode.isNotEmpty() && state.number.isNotEmpty()
    val requestQr = { onEvent(AuthEvent.LogInWithQrCode) }
    if (state.isChangingNumber) {
        AuthStepLayout(
            title = stringResource(R.string.auth_phone_change_title),
            illustration = Illustrations.s10a,
            description = stringResource(R.string.auth_phone_description),
            isError = state.error != null,
            modifier = modifier,
            primaryAction = {
                AuthPrimaryButton(
                    text = stringResource(R.string.auth_next),
                    onClick = submit,
                    enabled = nextEnabled,
                    inProgress = pendingAction == AuthAction.SubmitPhoneNumber,
                )
            },
            secondaryAction = {
                AuthTextButton(
                    text = stringResource(R.string.auth_qr_login),
                    onClick = requestQr,
                    enabled = canSubmit,
                    inProgress = pendingAction == AuthAction.RequestQrCode,
                )
            },
        ) {
            fields()
        }
    } else {
        AuthPaneLayout(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            centerVertically = true,
            header = {
                Illustration(Illustrations.s10a)
                Text(
                    stringResource(R.string.auth_phone_description),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            actions = {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                ) {
                    val leading = ButtonGroupDefaults.connectedLeadingButtonShapes()
                    val trailing = ButtonGroupDefaults.connectedTrailingButtonShapes()
                    AuthPrimaryButton(
                        text = stringResource(R.string.auth_qr_login),
                        onClick = requestQr,
                        enabled = canSubmit,
                        inProgress = pendingAction == AuthAction.RequestQrCode,
                        modifier = Modifier.weight(1.6f).fillMaxHeight(),
                        shapes = ButtonShapes(leading.shape, leading.pressedShape),
                    )
                    AuthPrimaryButton(
                        text = stringResource(R.string.auth_next),
                        onClick = submit,
                        enabled = nextEnabled,
                        inProgress = pendingAction == AuthAction.SubmitPhoneNumber,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        shapes = ButtonShapes(trailing.shape, trailing.pressedShape),
                    )
                }
            },
        ) {
            fields()
        }
    }
    state.countryPicker?.let { picker -> CountryPicker(picker, onEvent) }
}

@Composable
private fun CountryPicker(
    picker: CountryPickerUiState,
    onEvent: (AuthEvent) -> Unit,
) {
    CountryPickerSheet(
        state = picker,
        onQueryChange = { onEvent(AuthEvent.CountryQueryChanged(it)) },
        onSelect = { onEvent(AuthEvent.CountrySelected(it)) },
        onDismiss = { onEvent(AuthEvent.CloseCountryPicker) },
    )
}

// Also two panes on a phone in landscape (`docs/DESIGN_SYSTEM.md` §7).
@PingogramPreviews
@PingogramVariantPreviews
@Preview(name = "Landscape", device = LANDSCAPE_PHONE)
@Composable
private fun PhoneNumberScreenPreview() {
    AuthScreenPreview(AuthPreviewData.phoneNumber)
}

@PingogramPreviews
@Composable
private fun PhoneNumberScreenPasskeyPreview() {
    AuthScreenPreview(AuthPreviewData.phoneNumber, canUsePasskeys = true)
}

@PingogramPreviews
@Composable
private fun PhoneNumberScreenSigningInWithPasskeyPreview() {
    AuthScreenPreview(
        AuthPreviewData.phoneNumber.copy(pendingAction = AuthAction.SignInWithPasskey),
        canUsePasskeys = true,
    )
}

@PingogramPreviews
@Composable
private fun PhoneNumberScreenEmptyPreview() {
    AuthScreenPreview(AuthPreviewData.phoneNumberEmpty)
}

/** A number Telegram refused, and one that looks too short for its country (board 23). */
@PingogramPreviews
@Composable
private fun PhoneNumberScreenErrorPreview(
    @PreviewParameter(PhoneNumberProblems::class) state: AuthUiState,
) {
    AuthScreenPreview(state)
}

private class PhoneNumberProblems : PreviewParameterProvider<AuthUiState> {
    override val values = sequenceOf(AuthPreviewData.phoneNumberError, AuthPreviewData.phoneNumberTooShort)
}

@PingogramPreviews
@Composable
private fun PhoneNumberScreenFloodWaitPreview() {
    AuthScreenPreview(AuthPreviewData.phoneNumberFloodWait)
}

@PingogramPreviews
@Composable
private fun PhoneNumberScreenSubmittingOfflinePreview() {
    AuthScreenPreview(AuthPreviewData.phoneNumberSubmittingOffline)
}

@PingogramPreviews
@Composable
private fun CountryPickerPreview() {
    AuthScreenPreview(AuthPreviewData.countryPicker)
}
