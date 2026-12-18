package dev.kyralabs.pingogram.feature.chat.ui.attach

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.CarouselDefaults
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.kyralabs.pingogram.core.ui.component.PingogramBottomSheet
import dev.kyralabs.pingogram.core.ui.preview.PingogramPreview
import dev.kyralabs.pingogram.core.ui.preview.PingogramPreviews
import dev.kyralabs.pingogram.core.ui.theme.spacing
import dev.kyralabs.pingogram.feature.chat.R
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import dev.kyralabs.pingogram.core.ui.R as UiR

/**
 * The composer's attach menu (`REQUIREMENTS.md` FR-C5; `docs/DESIGN_SYSTEM.md` §6 "Attach menu"): a
 * [PingogramBottomSheet] with the [options] in a free-scrolling carousel ([AttachOptions]).
 *
 * Choosing one hides the sheet on its spring, then [onPick] gets it. Dragging the sheet down, tapping the
 * scrim and the back gesture (Material's predictive back) dismiss it ([onDismiss]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AttachMenuSheet(
    options: ImmutableList<AttachOption>,
    onPick: (AttachOption) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState =
        rememberBottomSheetState(SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
    val scope = rememberCoroutineScope()
    val currentOnPick by rememberUpdatedState(onPick)
    val choose: (AttachOption) -> Unit =
        remember(sheetState, scope) {
            { option -> scope.launch { sheetState.hide() }.invokeOnCompletion { currentOnPick(option) } }
        }
    PingogramBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        AttachOptions(
            options = options,
            onPick = choose,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(bottom = MaterialTheme.spacing.extraLarge),
        )
    }
}

/** Only the actions permitted in this conversation, in their original order. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AttachOptions(
    options: ImmutableList<AttachOption>,
    onPick: (AttachOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val state = rememberCarouselState { options.size }
    HorizontalMultiBrowseCarousel(
        state = state,
        modifier = modifier.height(184.dp).testTag("attachmentCarousel"),
        preferredItemWidth = 280.dp,
        itemSpacing = 8.dp,
        contentPadding = PaddingValues(horizontal = 16.dp),
        flingBehavior = CarouselDefaults.noSnapFlingBehavior(),
    ) { index ->
        val option = options[index]
        val label = stringResource(option.label)
        val shape = RoundedCornerShape(28.dp)
        val background = when (option.ordinal % 3) {
            0 -> scheme.primaryContainer
            1 -> scheme.secondaryContainer
            else -> scheme.tertiaryContainer
        }
        Surface(
            modifier = Modifier.fillMaxSize().maskClip(shape).semantics { contentDescription = label },
            shape = shape,
            color = background,
            onClick = { onPick(option) },
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                Icon(painterResource(option.icon), contentDescription = null, modifier = Modifier.size(48.dp))
                Text(
                    text = label,
                    modifier = Modifier.clearAndSetSemantics {},
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 2,
                    autoSize = TextAutoSize.StepBased(maxFontSize = MaterialTheme.typography.titleLarge.fontSize),
                )
            }
        }
    }
}

internal val AttachOption.label: Int
    @StringRes get() =
        when (this) {
            AttachOption.Gallery -> R.string.attach_gallery
            AttachOption.Camera -> R.string.attach_camera
            AttachOption.File -> R.string.attach_file
            AttachOption.Location -> R.string.attach_location
            AttachOption.Contact -> R.string.attach_contact
            AttachOption.Poll -> R.string.attach_poll
            AttachOption.Checklist -> R.string.attach_checklist
        }

private val AttachOption.icon: Int
    @DrawableRes get() =
        when (this) {
            AttachOption.Gallery -> UiR.drawable.ic_photo_library_filled
            AttachOption.Camera -> UiR.drawable.ic_photo_camera_filled
            AttachOption.File -> UiR.drawable.ic_description_filled
            AttachOption.Location -> UiR.drawable.ic_location_on_filled
            AttachOption.Contact -> UiR.drawable.ic_person_filled
            AttachOption.Poll -> UiR.drawable.ic_poll_filled
            AttachOption.Checklist -> UiR.drawable.ic_checklist
        }

@PingogramPreviews
@Preview(name = "Narrow", widthDp = NARROW_PREVIEW_WIDTH)
@Preview(name = "Narrow, font scale 200%", widthDp = NARROW_PREVIEW_WIDTH, fontScale = 2f)
@Preview(name = "Expanded", widthDp = EXPANDED_PREVIEW_WIDTH)
@Composable
private fun AttachOptionsPreview() {
    PingogramPreview {
        AttachOptions(
            options = AttachOption.entries.toImmutableList(),
            onPick = {},
            modifier = Modifier.fillMaxWidth().padding(MaterialTheme.spacing.large),
        )
    }
}

private const val NARROW_PREVIEW_WIDTH = 320
private const val EXPANDED_PREVIEW_WIDTH = 840
