package dev.kyralabs.pingogram.feature.chat.ui.attach

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performClick
import dev.kyralabs.pingogram.core.ui.theme.PingogramTheme
import dev.kyralabs.pingogram.feature.chat.ui.ComponentActivityRegistration
import dev.kyralabs.pingogram.feature.chat.ui.EXPANDED
import dev.kyralabs.pingogram.feature.chat.ui.FONT_SCALE_200
import dev.kyralabs.pingogram.feature.chat.ui.NARROW
import kotlinx.collections.immutable.toImmutableList
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = NARROW)
class AttachOptionsTest {
    @get:Rule(order = 0)
    val componentActivity = ComponentActivityRegistration()

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val picked = mutableListOf<AttachOption>()

    @Test
    @Config(fontScale = FONT_SCALE_200)
    fun `scroll to the last attachment and pick it at large font scale`() {
        setOptions()
        composeRule.onNodeWithContentDescription(string(AttachOption.Gallery.label)).assertIsDisplayed()
        composeRule.onNodeWithTag("attachmentCarousel").performScrollToIndex(AttachOption.entries.lastIndex)
        composeRule.onNodeWithContentDescription(string(AttachOption.Checklist.label)).assertIsDisplayed().performClick()
        assertEquals(listOf(AttachOption.Checklist), picked)
    }

    @Test
    @Config(qualifiers = EXPANDED)
    fun `wide carousel exposes multiple actions`() {
        setOptions()
        composeRule.onNodeWithContentDescription(string(AttachOption.Gallery.label)).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(string(AttachOption.Camera.label)).assertIsDisplayed().performClick()
        assertEquals(listOf(AttachOption.Camera), picked)
    }

    private fun setOptions() {
        composeRule.setContent {
            PingogramTheme(dynamicColor = false) {
                AttachOptions(
                    options = AttachOption.entries.toImmutableList(),
                    onPick = { picked += it },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        composeRule.waitForIdle()
    }

    private fun string(
        @StringRes id: Int,
    ): String = RuntimeEnvironment.getApplication().getString(id)
}
