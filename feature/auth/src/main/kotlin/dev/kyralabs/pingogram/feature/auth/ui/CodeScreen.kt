package dev.kyralabs.pingogram.feature.auth.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSession
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.kyralabs.pingogram.core.domain.model.AuthCodeType
import dev.kyralabs.pingogram.core.domain.model.isNumeric
import dev.kyralabs.pingogram.core.ui.component.CountdownIndicator
import dev.kyralabs.pingogram.core.ui.component.StateCrossfade
import dev.kyralabs.pingogram.core.ui.illustration.Illustration
import dev.kyralabs.pingogram.core.ui.illustration.Illustrations
import dev.kyralabs.pingogram.core.ui.phone.loginCodeDescription
import dev.kyralabs.pingogram.core.ui.phone.loginCodeResendInText
import dev.kyralabs.pingogram.core.ui.phone.loginCodeResendText
import dev.kyralabs.pingogram.core.ui.preview.PingogramPreviews
import dev.kyralabs.pingogram.core.ui.text.bidiIsolated
import dev.kyralabs.pingogram.core.ui.text.clockText
import dev.kyralabs.pingogram.core.ui.text.durationText
import dev.kyralabs.pingogram.core.ui.text.errorText
import dev.kyralabs.pingogram.core.ui.theme.spacing
import dev.kyralabs.pingogram.core.ui.time.secondsLeft
import dev.kyralabs.pingogram.feature.auth.R
import dev.kyralabs.pingogram.feature.auth.ui.components.AuthCodeField
import dev.kyralabs.pingogram.feature.auth.ui.components.AuthPaneLayout
import dev.kyralabs.pingogram.feature.auth.ui.components.AuthTextButton
import dev.kyralabs.pingogram.feature.auth.ui.components.LocalAuthFloodWait
import dev.kyralabs.pingogram.feature.auth.ui.preview.AuthPreviewData
import dev.kyralabs.pingogram.feature.auth.ui.preview.AuthScreenPreview
import dev.kyralabs.pingogram.feature.auth.ui.preview.LANDSCAPE_PHONE
import kotlinx.coroutines.awaitCancellation
import dev.kyralabs.pingogram.core.ui.R as UiR

/**
 * FR-A3: the login code for every delivery type, with the resend countdown, "change number", and the code autofilled
 * or pasted (it submits itself once complete).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CodeScreen(
    state: AuthStepUiState.Code,
    canSubmit: Boolean,
    pendingAction: AuthAction?,
    onEvent: (AuthEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isHelpOpen by rememberSaveable { mutableStateOf(false) }
    val numeric = state.type.isNumeric
    val submit = { onEvent(AuthEvent.SubmitCode) }
    AuthPaneLayout(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        centerVertically = true,
        header = {
            Illustration(Illustrations.s10b, Modifier.widthIn(max = 152.dp))
            Text(
                loginCodeDescription(state.type, state.phoneNumber.bidiIsolated()).bidiIsolated(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AuthTextButton(
                text = stringResource(R.string.auth_change_number),
                onClick = { onEvent(AuthEvent.ChangePhoneNumber) },
            )
        },
        actions = {
            LoginActions(
                alternative = stringResource(R.string.auth_code_help),
                onAlternative = { isHelpOpen = true },
                nextEnabled = canSubmit && state.code.isNotBlank() &&
                    state.codeLength.let { it == null || state.code.length >= it },
                nextPending = pendingAction == AuthAction.SubmitCode,
                submit = submit,
            )
        },
    ) {
        val enabled = !LocalAuthFloodWait.current && pendingAction == null
        val field = @Composable {
            AuthCodeField(
                value = state.code,
                onValueChange = { onEvent(AuthEvent.CodeChanged(it)) },
                label = stringResource(UiR.string.login_code_label),
                error = state.error?.let { errorText(it) },
                onDone = submit,
                isNumeric = state.type.isNumeric,
                contentType = ContentType.SmsOtpCode,
                rounded = true,
                // Nothing to type while Telegram asks to wait (board 23e).
                enabled = enabled,
            )
        }
        if (numeric) {
            // Keep autofill, paste and hardware input without starting the software keyboard.
            InterceptPlatformTextInput(NoCodeIme, field)
            LoginKeypad(enabled) { key ->
                val code = if (key == '<') state.code.dropLast(1) else state.code + key
                onEvent(AuthEvent.CodeChanged(code))
            }
        } else {
            field()
        }
        if (state.type is AuthCodeType.Fragment) {
            AuthTextButton(
                text = stringResource(R.string.auth_code_open_fragment),
                onClick = { onEvent(AuthEvent.OpenFragment) },
            )
        }
        ResendCode(state = state, canSubmit = canSubmit, pendingAction = pendingAction, onEvent = onEvent)
    }
    if (isHelpOpen) CodeHelpDialog(state, canSubmit, onEvent, onDismiss = { isHelpOpen = false })
}

private object NoCodeIme : PlatformTextInputInterceptor {
    override suspend fun interceptStartInputMethod(
        request: PlatformTextInputMethodRequest,
        nextHandler: PlatformTextInputSession,
    ): Nothing = awaitCancellation()
}

/**
 * "Didn't get the code?" (board 23): an [AlertDialog] that names the number the code went to and says codes can take
 * a minute; "Change number", and while a new code can be asked for another way, that way ("Send the code by SMS"),
 * otherwise "OK".
 */
@Composable
private fun CodeHelpDialog(
    state: AuthStepUiState.Code,
    canSubmit: Boolean,
    onEvent: (AuthEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    val nextType = state.nextType?.takeIf { state.canResend && canSubmit }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.auth_code_help)) },
        text = { Text(stringResource(R.string.auth_code_help_text, state.phoneNumber.bidiIsolated())) },
        dismissButton = {
            AuthTextButton(
                text = stringResource(R.string.auth_change_number),
                onClick = {
                    onDismiss()
                    onEvent(AuthEvent.ChangePhoneNumber)
                },
            )
        },
        confirmButton = {
            AuthTextButton(
                text = if (nextType != null) loginCodeResendText(nextType) else stringResource(R.string.auth_ok),
                onClick = {
                    onDismiss()
                    if (nextType != null) onEvent(AuthEvent.ResendCode)
                },
            )
        },
    )
}

/**
 * The resend countdown ("Resend code by SMS in 0:42"), its progress running down beside it ([CountdownIndicator]),
 * then the button for a new code by [AuthStepUiState.Code.nextType]. Screen readers hear the countdown when they reach
 * it, and the button once it replaces it (board 23d: the countdown is announced only at 0): the live region is set only
 * once the button shows.
 */
@Composable
private fun ResendCode(
    state: AuthStepUiState.Code,
    canSubmit: Boolean,
    pendingAction: AuthAction?,
    onEvent: (AuthEvent) -> Unit,
) {
    val nextType = state.nextType ?: return
    // The countdown and the button cross-fade as the wait ends (docs/DESIGN_SYSTEM.md §5).
    StateCrossfade(
        targetState = state.canResend,
        modifier = Modifier.semantics { if (state.canResend) liveRegion = LiveRegionMode.Polite },
        label = "ResendCode",
    ) { canResend ->
        if (canResend) {
            AuthTextButton(
                text = loginCodeResendText(nextType),
                onClick = { onEvent(AuthEvent.ResendCode) },
                enabled = canSubmit,
                inProgress = pendingAction == AuthAction.ResendCode,
            )
        } else {
            val announcement = loginCodeResendInText(nextType, durationText(state.resendInSeconds))
            Row(
                horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.medium),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CountdownIndicator(secondsLeft = state.resendInSeconds, totalSeconds = state.resendTotalSeconds)
                val clock = clockText(state.resendInSeconds)
                Text(
                    text = withTabularClock(loginCodeResendInText(nextType, clock), clock),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = announcement },
                )
            }
        }
    }
}

// Also two panes on a phone in landscape (`docs/DESIGN_SYSTEM.md` §7).
@PingogramPreviews
@Preview(name = "Landscape", device = LANDSCAPE_PHONE)
@Composable
private fun CodeScreenPreview() {
    AuthScreenPreview(AuthPreviewData.code)
}

@PingogramPreviews
@Composable
private fun CodeScreenResendPreview() {
    AuthScreenPreview(AuthPreviewData.codeResend)
}

@PingogramPreviews
@Composable
private fun CodeScreenErrorPreview() {
    AuthScreenPreview(AuthPreviewData.codeError)
}

@PingogramPreviews
@Composable
private fun CodeScreenFragmentPreview() {
    AuthScreenPreview(AuthPreviewData.codeFragment)
}

@PingogramPreviews
@Composable
private fun CodeScreenPhrasePreview() {
    AuthScreenPreview(AuthPreviewData.codePhrase)
}

/**
 * [text] with its [clock] part in tabular figures, so a countdown keeps its width as it counts
 * (`docs/DESIGN_SYSTEM.md` §3.2); the rest of the sentence keeps the font's own spacing.
 */
internal fun withTabularClock(
    text: String,
    clock: String,
): AnnotatedString =
    buildAnnotatedString {
        append(text)
        val start = text.indexOf(clock)
        if (start >= 0) addStyle(SpanStyle(fontFeatureSettings = "tnum"), start, start + clock.length)
    }
