package dev.kyralabs.pingogram.feature.auth.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import dev.kyralabs.pingogram.core.ui.illustration.Illustration
import dev.kyralabs.pingogram.core.ui.illustration.IllustrationScene
import dev.kyralabs.pingogram.core.ui.theme.rememberMorphShape
import dev.kyralabs.pingogram.core.ui.transition.isReducedMotion
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LoginIllustration(scene: IllustrationScene) {
    var flower by remember { mutableStateOf(false) }
    val animate = !isReducedMotion() && !LocalInspectionMode.current
    LaunchedEffect(animate) {
        while (animate) {
            delay(2800L)
            flower = !flower
        }
    }
    val shape = rememberMorphShape(MaterialShapes.Cookie9Sided, MaterialShapes.Flower, flower)
    Box(
        modifier = Modifier.size(160.dp).background(MaterialTheme.colorScheme.tertiaryContainer, shape),
        contentAlignment = Alignment.Center,
    ) {
        Illustration(scene, Modifier.widthIn(max = 140.dp))
    }
}
