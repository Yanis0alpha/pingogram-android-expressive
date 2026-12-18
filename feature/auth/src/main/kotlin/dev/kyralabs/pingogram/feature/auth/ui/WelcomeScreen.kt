package dev.kyralabs.pingogram.feature.auth.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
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
import dev.kyralabs.pingogram.core.ui.transition.isReducedMotion
import dev.kyralabs.pingogram.feature.auth.R
import dev.kyralabs.pingogram.feature.auth.ui.components.AppLanguageButton
import dev.kyralabs.pingogram.feature.auth.ui.components.isAppLanguageListAvailable
import dev.kyralabs.pingogram.feature.auth.ui.preview.AuthPreviewData
import dev.kyralabs.pingogram.feature.auth.ui.preview.AuthScreenPreview
import kotlinx.coroutines.delay
import dev.kyralabs.pingogram.core.ui.R as UiR

private val greetings = listOf("Hello", "Bonjour", "Azul", "مرحبا", "Hola", "Ciao", "Hallo", "こんにちは")

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WelcomeScreen(
    onEvent: (AuthEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showLinks by rememberSaveable { mutableStateOf(false) }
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
    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        val diameter = maxHeight * 0.64f
        Box(
            Modifier.align(AbsoluteAlignment.BottomLeft)
                .absoluteOffset(x = -diameter * 0.24f, y = diameter * 0.18f)
                .requiredSize(diameter)
                .background(MaterialTheme.colorScheme.tertiaryContainer, shape),
        )
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                Box(Modifier.widthIn(max = 120.dp)) {
                    WelcomeHero(onHold = { onEvent(AuthEvent.ShowDemoDialog) })
                }
                Greeting(greetings[index])
                Wordmark()
                if (isAppLanguageListAvailable) {
                    AppLanguageButton(onClick = { onEvent(AuthEvent.OpenAppLanguages) })
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalIconButton(onClick = { showLinks = true }, modifier = Modifier.size(64.dp)) {
                    Icon(painterResource(UiR.drawable.ic_more_vert), stringResource(R.string.auth_legal_links))
                }
                Button(
                    onClick = { onEvent(AuthEvent.StartMessaging) },
                    modifier = Modifier.weight(1f, fill = false).widthIn(min = 164.dp).heightIn(min = 64.dp),
                    shapes = ButtonDefaults.shapesFor(64.dp),
                ) {
                    Text(stringResource(R.string.auth_start_messaging), style = MaterialTheme.typography.titleMedium)
                    Icon(painterResource(R.drawable.ic_arrow_forward), null, Modifier.padding(start = 12.dp))
                }
            }
        }
    }
    if (showLinks) LegalLinks(onEvent, onDismiss = { showLinks = false })
}

@Composable
private fun Greeting(greetingText: String) {
    // Keep the accessible heading stable while the decorative greetings rotate.
    Box(Modifier.fillMaxWidth().clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        StateCrossfade(greetingText, label = "WelcomeGreeting") { greeting ->
            Text(
                greeting,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
            )
        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LegalLinks(onEvent: (AuthEvent) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.auth_legal_links), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.auth_welcome_disclaimer), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.auth_welcome_agreement), style = MaterialTheme.typography.bodyMedium)
            val links = listOf(
                R.string.auth_terms_of_service to AuthEvent.OpenTermsOfService,
                R.string.auth_privacy_policy to AuthEvent.OpenTelegramPrivacyPolicy,
                R.string.auth_pingogram_privacy_policy to AuthEvent.OpenPingogramPrivacyPolicy,
            )
            for ((label, event) in links) {
                FilledTonalButton(
                    onClick = { onEvent(event) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                    shape = MaterialTheme.shapes.large,
                ) {
                    Text(stringResource(label))
                }
            }
        }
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
