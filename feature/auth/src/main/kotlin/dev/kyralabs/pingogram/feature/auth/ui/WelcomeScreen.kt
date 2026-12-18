package dev.kyralabs.pingogram.feature.auth.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.kyralabs.pingogram.core.ui.component.StateCrossfade
import dev.kyralabs.pingogram.core.ui.preview.PingogramPreviews
import dev.kyralabs.pingogram.core.ui.theme.rememberMorphShape
import dev.kyralabs.pingogram.core.ui.theme.sizes
import dev.kyralabs.pingogram.core.ui.theme.spacing
import dev.kyralabs.pingogram.core.ui.transition.isReducedMotion
import dev.kyralabs.pingogram.feature.auth.R
import dev.kyralabs.pingogram.feature.auth.ui.components.AppLanguageButton
import dev.kyralabs.pingogram.feature.auth.ui.components.AuthPaneLayout
import dev.kyralabs.pingogram.feature.auth.ui.components.AuthPrimaryButton
import dev.kyralabs.pingogram.feature.auth.ui.components.AuthTextButton
import dev.kyralabs.pingogram.feature.auth.ui.components.isAppLanguageListAvailable
import dev.kyralabs.pingogram.feature.auth.ui.components.isCompactWidthWindow
import dev.kyralabs.pingogram.feature.auth.ui.preview.AuthPreviewData
import dev.kyralabs.pingogram.feature.auth.ui.preview.AuthScreenPreview
import kotlinx.coroutines.delay

private val greetings = listOf("Hello", "Bonjour", "Azul", "مرحبا", "Hola", "Ciao", "Hallo", "こんにちは")

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WelcomeGreeting(onHold: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0].language
    val first = when (locale) {
        "fr" -> 1
        "kab", "tzm" -> 2
        "ar" -> 3
        "es" -> 4
        "it" -> 5
        "de" -> 6
        "ja" -> 7
        else -> 0
    }
    var index by remember(first) { mutableIntStateOf(first) }
    val animate = !isReducedMotion() && !LocalInspectionMode.current
    LaunchedEffect(first, animate) {
        if (animate) {
            while (true) {
                delay(2800L)
                index = (index + 1) % greetings.size
            }
        } else {
            index = first
        }
    }
    val shape = rememberMorphShape(MaterialShapes.Cookie9Sided, MaterialShapes.Flower, index % 2 == 1)
    Box(
        modifier = Modifier.size(172.dp).background(MaterialTheme.colorScheme.secondaryContainer, shape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.widthIn(max = 132.dp)) { WelcomeHero(onHold = onHold) }
    }
    // Keep the accessible heading stable while the decorative greetings rotate.
    Box(Modifier.fillMaxWidth().clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        StateCrossfade(greetings[index], label = "WelcomeGreeting") { greeting ->
            Text(
                greeting,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun WelcomeScreen(
    onEvent: (AuthEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    AuthPaneLayout(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        centerVertically = true,
        header = {
            WelcomeGreeting(onHold = { onEvent(AuthEvent.ShowDemoDialog) })
            Wordmark()
        },
        actions = { WelcomeActions(onEvent = onEvent) },
    ) {
        Text(
            text = stringResource(R.string.auth_welcome_tagline),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.auth_welcome_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Pingogram's wordmark (`art/logo_full_mono.svg`) as the screen's heading, "Pingogram" for screen readers, in
 * `onSurface`: one color from the theme, like the mark (`docs/DESIGN_SYSTEM.md` §8). Less than half the width, at
 * most as wide as the logo's illustration lets it.
 */
@Composable
private fun Wordmark() {
    val title = stringResource(R.string.auth_welcome_title)
    Icon(
        painter = painterResource(R.drawable.pingogram_wordmark),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurface,
        modifier =
            Modifier
                .widthIn(max = MaterialTheme.sizes.welcomeIllustrationMaxSize * WORDMARK_WIDTH_FRACTION)
                .fillMaxWidth(WORDMARK_WIDTH_FRACTION)
                .aspectRatio(WORDMARK_ASPECT_RATIO)
                .semantics {
                    heading()
                    contentDescription = title
                },
    )
}

/**
 * "Start messaging", the hero moment's medium button (`docs/DESIGN_SYSTEM.md` §6): as wide as the column on compact
 * windows, as wide as its label on wider ones. Then Telegram's terms of service and privacy policy, which continuing
 * accepts, and Pingogram's own privacy policy, each a button of its own.
 */
@Composable
private fun ColumnScope.WelcomeActions(onEvent: (AuthEvent) -> Unit) {
    if (isAppLanguageListAvailable) {
        AppLanguageButton(
            onClick = { onEvent(AuthEvent.OpenAppLanguages) },
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        )
    }
    AuthPrimaryButton(
        text = stringResource(R.string.auth_start_messaging),
        onClick = { onEvent(AuthEvent.StartMessaging) },
        enabled = true,
        inProgress = false,
        modifier = if (isCompactWidthWindow()) Modifier.fillMaxWidth() else Modifier,
        hero = true,
        trailingIcon = R.drawable.ic_arrow_forward,
    )
    Text(
        text = stringResource(R.string.auth_welcome_agreement),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.small, Alignment.CenterHorizontally),
    ) {
        AuthTextButton(
            text = stringResource(R.string.auth_terms_of_service),
            onClick = { onEvent(AuthEvent.OpenTermsOfService) },
        )
        AuthTextButton(
            text = stringResource(R.string.auth_privacy_policy),
            onClick = { onEvent(AuthEvent.OpenTelegramPrivacyPolicy) },
        )
        AuthTextButton(
            text = stringResource(R.string.auth_pingogram_privacy_policy),
            onClick = { onEvent(AuthEvent.OpenPingogramPrivacyPolicy) },
        )
    }
}

private const val WORDMARK_WIDTH_FRACTION = 0.42f

/** The wordmark's width over its height (`pingogram_wordmark`'s viewport, 456 by 77). */
private const val WORDMARK_ASPECT_RATIO = 456f / 77f

@PingogramPreviews
@Composable
private fun WelcomeScreenPreview() {
    AuthScreenPreview(AuthPreviewData.welcome)
}

@PingogramPreviews
@Composable
private fun LoadingScreenPreview() {
    AuthScreenPreview(AuthPreviewData.loading)
}

@PingogramPreviews
@Composable
private fun LoggingOutScreenPreview() {
    AuthScreenPreview(AuthPreviewData.loggingOut)
}
