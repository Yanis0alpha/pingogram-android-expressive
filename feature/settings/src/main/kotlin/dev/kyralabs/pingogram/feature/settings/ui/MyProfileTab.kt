package dev.kyralabs.pingogram.feature.settings.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.kyralabs.pingogram.core.navigation.AppearanceRoute
import dev.kyralabs.pingogram.core.navigation.EditProfileRoute
import dev.kyralabs.pingogram.core.navigation.MyQrCodeRoute
import dev.kyralabs.pingogram.core.navigation.PrivacySecurityRoute
import dev.kyralabs.pingogram.core.navigation.ProfileColorRoute
import dev.kyralabs.pingogram.core.ui.component.Avatar
import dev.kyralabs.pingogram.core.ui.component.AvatarShape
import dev.kyralabs.pingogram.core.ui.component.LocalIsDemo
import dev.kyralabs.pingogram.feature.settings.R
import dev.kyralabs.pingogram.feature.settings.ui.home.PhoneNumber
import dev.kyralabs.pingogram.core.ui.R as UiR

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MyProfileTab(onOpen: (Any) -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val demo = LocalIsDemo.current
    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp).padding(top = 24.dp, bottom = 112.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        state.account?.let { account ->
            Surface(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.extraLarge,
            ) {
                Column(
                    Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Avatar(
                        photo = account.photo, name = account.name, id = account.userId,
                        size = 120.dp, shape = AvatarShape.Group,
                    )
                    Text(account.name, style = MaterialTheme.typography.headlineMedium)
                    account.username?.let { Text(stringResource(R.string.settings_account_username, it)) }
                    if (!demo && account.phoneNumber.isNotEmpty()) PhoneNumber(account.phoneNumber)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(onClick = { onOpen(EditProfileRoute) }, modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_edit_profile_button))
                        }
                        FilledTonalButton(onClick = { onOpen(MyQrCodeRoute) }) {
                            Icon(painterResource(UiR.drawable.ic_qr_code), stringResource(R.string.settings_home_qr_code))
                        }
                    }
                }
            }
        }
        Column(
            Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            val rows = listOf(
                Triple(R.string.settings_profile_color, R.string.settings_profile_color_summary, ProfileColorRoute),
                Triple(R.string.settings_appearance, R.string.settings_appearance_summary, AppearanceRoute),
                Triple(R.string.settings_privacy_security, R.string.settings_privacy_security_summary, PrivacySecurityRoute),
            )
            rows.forEachIndexed { index, (title, summary, route) ->
                SegmentedListItem(
                    onClick = { onOpen(route) },
                    shapes = ListItemDefaults.segmentedShapes(index, rows.size),
                    leadingContent = {
                        val icon = when (index) {
                            0 -> UiR.drawable.ic_person_filled
                            1 -> UiR.drawable.ic_palette
                            else -> UiR.drawable.ic_lock
                        }
                        Icon(painterResource(icon), null, tint = MaterialTheme.colorScheme.primary)
                    },
                    supportingContent = { Text(stringResource(summary)) },
                    content = { Text(stringResource(title)) },
                )
            }
        }
        if (state.canAddAccount && !demo) {
            FilledTonalButton(onClick = { viewModel.onEvent(SettingsEvent.AddAccount) }) {
                Text(stringResource(R.string.settings_add_account))
            }
        }
    }
}
