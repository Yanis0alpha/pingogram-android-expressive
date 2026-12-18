package dev.kyralabs.pingogram.feature.settings.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.kyralabs.pingogram.core.domain.model.Contrast
import dev.kyralabs.pingogram.core.domain.model.ManualColor
import dev.kyralabs.pingogram.core.domain.model.PaletteStyle
import dev.kyralabs.pingogram.core.domain.model.ThemePalette
import dev.kyralabs.pingogram.core.ui.theme.manualColorScheme
import dev.kyralabs.pingogram.feature.settings.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import dev.kyralabs.pingogram.core.ui.R as UiR

private val families = listOf(
    R.string.settings_color_theme_green to listOf(0x00C896, 0x009B73, 0x167447, 0x8BCF50, 0x729E83, 0x00D95F),
    R.string.settings_color_theme_blue to listOf(0x008CFF, 0x0066CC, 0x40BFFF, 0x304FFE, 0x00B8B0, 0x334B83),
    R.string.settings_color_theme_purple to listOf(0xA78BFA, 0x715BFF, 0xB438FF, 0x883DCC, 0xFF80AB, 0xE600A9),
    R.string.settings_color_theme_red to listOf(0xE40042, 0xD50032, 0xFF6859, 0x951B40, 0xFF9875, 0xFFB300),
    R.string.settings_color_theme_monochrome to listOf(0x000000, 0x36393F, 0x687780, 0xB0B9CA, 0xE4E5ED, 0xFFFFFF),
)

internal fun ManualColor.caption() = "${style.name} · #%06X".format(seed and 0xFFFFFF)

@Composable
internal fun ManualPalette(
    current: ManualColor?,
    dark: Boolean,
    contrast: Contrast,
    onSelect: (ColorThemeOption) -> Unit,
) {
    var seed by rememberSaveable(current?.seed) { mutableStateOf(current?.seed ?: 0xFF008CFF.toInt()) }
    var style by rememberSaveable(current?.style) { mutableStateOf(current?.style ?: PaletteStyle.Vibrant) }
    var family by rememberSaveable {
        mutableStateOf(families.indexOfFirst { (seed and 0xFFFFFF) in it.second }.coerceAtLeast(0))
    }
    var custom by rememberSaveable { mutableStateOf(false) }
    val draft = ManualColor(seed, style)
    val fallback = MaterialTheme.colorScheme
    // Compute only the visible preview, never an entire grid of HCT schemes on the UI thread.
    val preview by produceState(fallback, draft, dark, contrast) {
        delay(70)
        value = withContext(Dispatchers.Default) { manualColorScheme(draft, dark, contrast) }
    }
    Column(
        Modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            families.forEachIndexed { index, group ->
                FilterChip(
                    selected = !custom && family == index,
                    onClick = {
                        custom = false
                        family = index
                        seed = group.second.first() or 0xFF000000.toInt()
                        if (index == families.lastIndex) style = PaletteStyle.Neutral
                        else if (style == PaletteStyle.Monochrome || style == PaletteStyle.Neutral) style = PaletteStyle.Vibrant
                    },
                    label = { Text(stringResource(group.first)) },
                )
            }
            FilterChip(selected = custom, onClick = { custom = true }, label = { Text(stringResource(R.string.palette_custom)) })
        }
        if (custom) {
            ColorWheel(seed) { seed = it }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                families[family].second.forEach { rgb ->
                    val argb = rgb or 0xFF000000.toInt()
                    val name = "#%06X".format(rgb)
                    Surface(
                        modifier = Modifier.size(48.dp).selectable(seed == argb, role = Role.RadioButton) { seed = argb }
                            .semantics { contentDescription = name }.padding(3.dp),
                        color = Color(argb), shape = CircleShape,
                    ) {
                        if (seed == argb) {
                            Icon(painterResource(UiR.drawable.ic_check), null,
                                Modifier.padding(8.dp).background(Color.Black, CircleShape).padding(3.dp), tint = Color.White)
                        }
                    }
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PaletteStyle.entries.forEach { recipe ->
                FilterChip(selected = style == recipe, onClick = { style = recipe }, label = { Text(recipe.name) })
            }
        }
        MaterialTheme(colorScheme = preview) {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = preview.surface) { ThemePreview(draft.caption()) }
        }
        Button(onClick = { onSelect(ColorThemeOption.Palette(ThemePalette.Glacier, draft)) }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.settings_chat_wallpaper_apply))
        }
    }
}

@Composable
private fun ColorWheel(seed: Int, change: (Int) -> Unit) {
    val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(seed, it) }
    var hue by rememberSaveable { mutableStateOf(hsv[0]) }
    var saturation by rememberSaveable { mutableStateOf(hsv[1]) }
    var brightness by rememberSaveable { mutableStateOf(hsv[2]) }
    fun update() = change(Color.hsv(hue, saturation, brightness).toArgb())
    fun pick(point: Offset, width: Int) {
        val radius = width / 2f
        val delta = point - Offset(radius, radius)
        hue = ((atan2(delta.y, delta.x) * 180f / PI.toFloat()) + 360f) % 360f
        saturation = (delta.getDistance() / radius).coerceIn(0f, 1f)
        update()
    }
    Canvas(Modifier.size(180.dp)
        .pointerInput(Unit) { detectTapGestures { pick(it, size.width) } }
        .pointerInput(Unit) { detectDragGestures { event, _ -> event.consume(); pick(event.position, size.width) } }) {
        drawCircle(Brush.sweepGradient((0..6).map { Color.hsv(it * 60f, 1f, 1f) }))
        drawCircle(Brush.radialGradient(listOf(Color.White, Color.Transparent), radius = size.width / 2f))
        drawCircle(Color.Black.copy(alpha = 1f - brightness))
        val angle = hue * PI.toFloat() / 180f
        val point = center + Offset(cos(angle), sin(angle)) * (saturation * size.width / 2f)
        drawCircle(Color.Black, 9.dp.toPx(), point, style = Stroke(4.dp.toPx()))
        drawCircle(Color.White, 9.dp.toPx(), point, style = Stroke(2.dp.toPx()))
    }
    val label = stringResource(R.string.palette_brightness)
    val slider = remember { SliderState(brightness, 0, 0f..1f) }
    Slider(
        state = slider,
        onValueChange = { value ->
            slider.value = value
            brightness = value
            update()
        },
        onValueChangeFinished = {},
        modifier = Modifier.semantics { contentDescription = label },
    )
}
