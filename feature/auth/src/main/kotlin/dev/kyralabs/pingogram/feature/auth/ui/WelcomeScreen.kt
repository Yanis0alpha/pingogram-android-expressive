package dev.kyralabs.pingogram.feature.auth.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.absolutePadding
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.graphicsLayer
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
import dev.kyralabs.pingogram.core.ui.R as UiR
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
        val diameter = minOf(maxHeight * 0.768f, maxWidth * 1.32f)
        val centerX = minOf(maxWidth * 0.28f, diameter * 0.34f)
        val centerY = maxHeight - diameter * 0.36f
        Box(
            Modifier.align(AbsoluteAlignment.TopLeft)
                .absoluteOffset(x = centerX - diameter / 2, y = centerY - diameter / 2)
                .wrapContentSize(AbsoluteAlignment.TopLeft, unbounded = true)
                .size(diameter)
                .background(MaterialTheme.colorScheme.tertiaryContainer, shape),
        )
        val textWidth = minOf(maxWidth * 0.76f, diameter * 0.65f)
        val textY = minOf(centerY - diameter * 0.08f, maxHeight - 164.dp).coerceAtLeast(maxHeight * 0.45f)
        Column(
            modifier = Modifier.align(AbsoluteAlignment.CenterLeft)
                .absoluteOffset(x = 16.dp, y = textY - maxHeight / 2)
                .width(textWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Greeting(greetings[index])
            Wordmark()
        }
        val badgeSize = minOf(112.dp, maxHeight * 0.21f, maxWidth * 0.32f)
        AuthLogoBadge(
            modifier = Modifier.align(AbsoluteAlignment.TopRight).padding(20.dp).size(badgeSize),
            onHold = { onEvent(AuthEvent.ShowDemoDialog) },
        )
        if (isAppLanguageListAvailable) {
            AppLanguageButton(
                onClick = { onEvent(AuthEvent.OpenAppLanguages) },
                modifier = Modifier.align(AbsoluteAlignment.TopLeft).padding(20.dp).widthIn(max = maxWidth * 0.46f),
            )
        }
        WelcomeControls(
            animate = animate,
            onMore = { showLinks = true },
            onStart = { onEvent(AuthEvent.StartMessaging) },
            modifier = Modifier.align(AbsoluteAlignment.BottomRight).padding(16.dp),
        )
    }
    if (showLinks) LegalLinks(onEvent, onDismiss = { showLinks = false })
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WelcomeControls(
    animate: Boolean,
    onMore: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier,
) {
    val interactions = remember { MutableInteractionSource() }
    val moreInteractions = remember { MutableInteractionSource() }
    val pressed by interactions.collectIsPressedAsState()
    val morePressed by moreInteractions.collectIsPressedAsState()
    val expansion by animateFloatAsState(
        targetValue = when {
            !animate -> 0f
            pressed -> 1f
            morePressed -> -1f
            else -> 0f
        },
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "StartExpansion",
    )
    BoxWithConstraints(modifier) {
        val available = (maxWidth - 84.dp).coerceAtLeast(0.dp)
        val base = minOf(available * 0.84f, 240.dp)
        val progress = expansion.coerceIn(-1f, 1f)
        val growth = if (progress >= 0f) {
            minOf(48.dp, available - base + 20.dp) * progress
        } else {
            (base - 120.dp).coerceIn(0.dp, 40.dp) * progress
        }
        val moreWidth = 72.dp - growth * (if (progress >= 0f) 0.45f else 1f)
        Surface(
            onClick = onMore,
            interactionSource = moreInteractions,
            modifier = Modifier.align(AbsoluteAlignment.CenterLeft).width(moreWidth).height(72.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(painterResource(UiR.drawable.ic_more_vert), stringResource(R.string.auth_legal_links))
            }
        }
        Button(
            onClick = onStart,
            interactionSource = interactions,
            modifier = Modifier.absolutePadding(left = moreWidth + 12.dp)
                .width(base + growth).height(80.dp).align(AbsoluteAlignment.CenterLeft),
            shapes = ButtonDefaults.shapesFor(80.dp),
        ) {
            Text(
                stringResource(R.string.auth_start_messaging),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f, fill = false),
                autoSize = TextAutoSize.StepBased(maxFontSize = MaterialTheme.typography.titleLarge.fontSize),
                maxLines = 1,
            )
            Icon(painterResource(R.drawable.ic_arrow_forward), null, Modifier.padding(start = 12.dp))
        }
    }
}

@Composable
private fun Greeting(greetingText: String) {
    // Keep the accessible heading stable while the decorative greetings rotate.
    Box(Modifier.fillMaxWidth().clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        StateCrossfade(greetingText, label = "WelcomeGreeting") { greeting ->
            Text(
                greeting,
                style = MaterialTheme.typography.displayLarge,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(maxFontSize = MaterialTheme.typography.displayLarge.fontSize),
                color = MaterialTheme.colorScheme.onTertiaryContainer,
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
        tint = MaterialTheme.colorScheme.onTertiaryContainer,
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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                links.forEachIndexed { index, (label, event) ->
                    val top = if (index == 0) 28.dp else 6.dp
                    val bottom = if (index == links.lastIndex) 28.dp else 6.dp
                    FilledTonalButton(
                        onClick = { onEvent(event) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                        shape = RoundedCornerShape(top, top, bottom, bottom),
                    ) {
                        Text(stringResource(label))
                    }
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun AuthLogoBadge(
    modifier: Modifier = Modifier,
    onHold: (() -> Unit)? = null,
) {
    val animate = !isReducedMotion() && !LocalInspectionMode.current
    var flower by remember { mutableStateOf(false) }
    LaunchedEffect(animate) {
        while (animate) {
            delay(2800L)
            flower = !flower
        }
    }
    val shape = rememberMorphShape(MaterialShapes.Cookie9Sided, MaterialShapes.Flower, animate && flower)
    val turn = if (animate) {
        rememberInfiniteTransition(label = "LogoBadge").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing)),
            label = "LogoRotation",
        )
    } else {
        null
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().graphicsLayer { rotationZ = turn?.value ?: 0f }
                .background(MaterialTheme.colorScheme.primaryContainer, shape),
        )
        if (onHold != null) {
            WelcomeHero(onHold = onHold)
        } else {
            Icon(
                painter = painterResource(UiR.drawable.ic_pingogram),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxSize(0.56f),
            )
        }
    }
}
