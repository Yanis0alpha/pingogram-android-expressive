package dev.kyralabs.pingogram.feature.auth.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.kyralabs.pingogram.core.ui.phone.CountryField
import dev.kyralabs.pingogram.core.ui.phone.formatNationalNumber
import dev.kyralabs.pingogram.core.ui.text.errorText
import dev.kyralabs.pingogram.core.ui.theme.rememberMorphShape
import dev.kyralabs.pingogram.feature.auth.R
import dev.kyralabs.pingogram.feature.auth.ui.components.phoneTooShortText
import dev.kyralabs.pingogram.core.ui.R as UiR

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LoginPhoneInput(
    state: AuthStepUiState.PhoneNumber,
    enabled: Boolean,
    onEvent: (AuthEvent) -> Unit,
) {
    var editingCode by rememberSaveable { mutableStateOf(state.callingCode.isEmpty()) }
    val scheme = MaterialTheme.colorScheme
    val gap = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
    Column(verticalArrangement = gap) {
        CountryField(
            country = state.country,
            isPickerOpen = state.countryPicker != null,
            onOpenPicker = {
                editingCode = false
                onEvent(AuthEvent.OpenCountryPicker)
            },
            shape = RoundedCornerShape(24.dp, 24.dp, 6.dp, 6.dp),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = scheme.surfaceContainerHigh,
                unfocusedContainerColor = scheme.surfaceContainerHigh,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
            ),
        )
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = gap) {
                PhoneSegment(
                    label = stringResource(UiR.string.phone_calling_code),
                    value = "+${state.callingCode}",
                    selected = editingCode,
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    code = true,
                    onClick = { editingCode = true },
                )
                PhoneSegment(
                    label = stringResource(UiR.string.phone_number),
                    value = formatNationalNumber(state.number, state.numberFormat).text,
                    selected = !editingCode,
                    modifier = Modifier.weight(2.5f).fillMaxHeight(),
                    code = false,
                    onClick = { editingCode = false },
                )
            }
        }
        val warning = state.error?.let { errorText(it) } ?: phoneTooShortText(state)
        if (warning != null) {
            Text(
                warning,
                color = scheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
    LoginKeypad(enabled, editingCode) { key ->
        val value = if (editingCode) state.callingCode else state.number
        when {
            key == '+' -> editingCode = !editingCode
            key == '<' && value.isEmpty() -> editingCode = true
            else -> {
                val updated = if (key == '<') value.dropLast(1) else value + key
                if (editingCode) {
                    onEvent(AuthEvent.CallingCodeChanged(updated))
                } else {
                    onEvent(AuthEvent.PhoneNumberChanged(updated))
                }
            }
        }
    }
}

@Composable
private fun PhoneSegment(
    label: String,
    value: String,
    selected: Boolean,
    modifier: Modifier,
    code: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = if (code) RoundedCornerShape(6.dp, 6.dp, 6.dp, 24.dp) else RoundedCornerShape(6.dp, 6.dp, 24.dp, 6.dp),
        color = if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh,
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
internal fun LoginKeypad(
    enabled: Boolean,
    editingCode: Boolean? = null,
    onKey: (Char) -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = Modifier.widthIn(max = 312.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (keys in listOf("123", "456", "789", "+0<")) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    for (key in keys) {
                        if (key == '+' && editingCode == null) {
                            Spacer(Modifier.size(56.dp))
                        } else {
                            PhoneKey(key, enabled, editingCode == true) { onKey(key) }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val keyShapes by lazy {
    listOf(
        MaterialShapes.Flower,
        MaterialShapes.Cookie6Sided,
        MaterialShapes.Clover4Leaf,
        MaterialShapes.VerySunny,
        MaterialShapes.Puffy,
        MaterialShapes.Cookie9Sided,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PhoneKey(
    key: Char,
    enabled: Boolean,
    editingCode: Boolean,
    onClick: () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    var target by remember { mutableStateOf(keyShapes.random()) }
    LaunchedEffect(pressed) {
        if (pressed) target = keyShapes.filterNot { it === target }.random()
    }
    val shape = rememberMorphShape(
        start = MaterialShapes.Circle,
        end = target,
        morphed = pressed,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
    )
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactions,
        modifier = Modifier.size(56.dp),
        shape = shape,
        color = if (pressed) colors.primary else colors.secondaryContainer,
        contentColor = if (pressed) colors.onPrimary else colors.onSecondaryContainer,
    ) {
        Box(contentAlignment = Alignment.Center) {
            when {
                key == '<' -> Icon(
                    painterResource(UiR.drawable.ic_backspace),
                    stringResource(R.string.auth_delete_digit),
                )
                key == '+' && editingCode -> Icon(
                    painterResource(UiR.drawable.ic_arrow_forward),
                    stringResource(UiR.string.phone_number),
                )
                else -> Text(key.toString(), style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}
