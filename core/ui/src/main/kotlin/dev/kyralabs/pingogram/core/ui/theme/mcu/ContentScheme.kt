/*
 * Copyright 2023 Google LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * Ported to Kotlin by the Pingogram authors from material-color-utilities 0.4.0
 * (https://github.com/material-foundation/material-color-utilities): scheme/scheme_content and the
 * part of dynamiccolor/dynamic_scheme that picks its palettes in the 2021 color spec.
 */

package dev.kyralabs.pingogram.core.ui.theme.mcu

import dev.kyralabs.pingogram.core.domain.model.PaletteStyle
import kotlin.math.max

/**
 * A scheme that keeps the source color, as upstream's SchemeContent: its palettes are [sourceColorHct]'s hue and
 * chroma, its tertiary an analogous color of the same temperature step, so the colors stay close to an image's.
 * [contrastLevel] is 0 (standard), 0.5 (medium) or 1 (high). With [fidelity] (upstream's SchemeContent) the primary
 * container is the source color itself, adjusted for light or dark ([isDark]); without it the containers take the
 * standard tones, 30 in dark and 90 in light, as upstream's non-fidelity variants do. Its roles' colors come from
 * `MaterialDynamicColors`.
 */
internal class ContentScheme(
    val sourceColorHct: Hct,
    val isDark: Boolean,
    val contrastLevel: Double,
    val fidelity: Boolean = true,
    style: PaletteStyle? = null,
) {
    private val hue = sourceColorHct.hue
    private val chroma = sourceColorHct.chroma
    private fun tone(c: Double, offset: Double = 0.0) = TonalPalette.fromHueAndChroma((hue + offset) % 360.0, c)

    // Material 2021 palette chromas and hue rotations. Null preserves wallpaper SchemeContent.
    private val band = when (style) {
        PaletteStyle.Expressive -> listOf(21, 51, 121, 151, 191, 271, 321, 360)
        else -> listOf(41, 61, 101, 131, 181, 251, 301, 360)
    }.indexOfFirst { hue < it }.coerceAtLeast(0)
    val primaryPalette = when (style) {
        PaletteStyle.Tonal -> tone(36.0)
        PaletteStyle.Vibrant -> tone(200.0)
        PaletteStyle.Expressive -> tone(40.0, 240.0)
        PaletteStyle.Neutral -> tone(12.0)
        PaletteStyle.Monochrome -> tone(0.0)
        else -> tone(chroma)
    }
    val secondaryPalette = when (style) {
        PaletteStyle.Tonal -> tone(16.0)
        PaletteStyle.Vibrant -> tone(24.0, listOf(18.0, 15.0, 10.0, 12.0, 15.0, 18.0, 15.0, 12.0)[band])
        PaletteStyle.Expressive -> tone(24.0, listOf(45.0, 95.0, 45.0, 20.0, 45.0, 90.0, 45.0, 45.0)[band])
        PaletteStyle.Neutral -> tone(8.0)
        PaletteStyle.Monochrome -> tone(0.0)
        else -> tone(max(chroma - 32.0, chroma * 0.5))
    }
    val tertiaryPalette = when (style) {
        PaletteStyle.Tonal -> tone(24.0, 60.0)
        PaletteStyle.Vibrant -> tone(32.0, listOf(35.0, 30.0, 20.0, 25.0, 30.0, 35.0, 30.0, 25.0)[band])
        PaletteStyle.Expressive -> tone(32.0, listOf(120.0, 120.0, 20.0, 45.0, 20.0, 15.0, 20.0, 120.0)[band])
        PaletteStyle.Neutral -> tone(16.0)
        PaletteStyle.Monochrome -> tone(0.0)
        else -> TonalPalette.fromHct(DislikeAnalyzer.fixIfDisliked(TemperatureCache(sourceColorHct).analogous(3, 6)[2]))
    }
    private val neutral = when (style) {
        PaletteStyle.Tonal -> 6.0
        PaletteStyle.Vibrant -> 10.0
        PaletteStyle.Expressive -> 8.0
        PaletteStyle.Neutral -> 2.0
        PaletteStyle.Monochrome -> 0.0
        else -> chroma / 8.0
    }
    private val shift = if (style == PaletteStyle.Expressive) 15.0 else 0.0
    val neutralPalette = tone(neutral, shift)
    val neutralVariantPalette = tone(when (style) {
        PaletteStyle.Neutral, PaletteStyle.Monochrome -> neutral
        PaletteStyle.Tonal, PaletteStyle.Vibrant -> neutral + 2.0
        else -> neutral + 4.0
    }, shift)

    val errorPalette: TonalPalette = TonalPalette.fromHueAndChroma(25.0, 84.0)
}
