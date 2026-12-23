package com.azimulkabir.actua.ui.transactions

import androidx.activity.ComponentActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.budget.model.ActualTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class TagAutocompleteFieldTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    /** Labels are read from the resources the field renders with, so the suite tracks translations. */
    private val strings get() = compose.activity

    private val tags = listOf(
        ActualTag("t1", "school", "#800080", null, hidden = false),
        ActualTag("t2", "groceries", "#00A000", null, hidden = false),
        ActualTag("t3", "archived", "#808080", null, hidden = true),
    )

    /** #2269: the cursor fell back to black, which can't be seen on a dark theme. */
    @Test
    fun focusedNoteShowsACursorInTheAccentColorOnADarkTheme() {
        val accent = Color(0xFFFF00FF)
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme(primary = accent)) {
                // Dense enough that the thin cursor has fully covered pixels, but low enough that the row still
                // leaves room for the text on the 320px wide CI emulator.
                CompositionLocalProvider(LocalDensity provides Density(density = 2f, fontScale = 1f)) {
                    TagAutocompleteField(
                        value = "Lunch",
                        tags = tags,
                        onValueChange = {},
                        onCreateTag = { null },
                        rowIcon = Icons.AutoMirrored.Outlined.Notes,
                    )
                }
            }
        }
        val field = compose.onNode(hasSetTextAction())
        fun showsAccent(): Boolean {
            val pixels = field.captureToImage().toPixelMap()
            return (0 until pixels.height).any { y -> (0 until pixels.width).any { x -> pixels[x, y] == accent } }
        }
        assertFalse(showsAccent())

        field.performClick()

        // The cursor blinks, so wait for a frame that has it.
        compose.waitUntil(timeoutMillis = 10_000) { showsAccent() }
    }

    @Test
    fun typingHashOffersMatchingTags() {
        compose.setContent {
            MaterialTheme {
                TagAutocompleteField(value = "", tags = tags, onValueChange = {}, onCreateTag = { null })
            }
        }

        compose.onNode(hasSetTextAction()).performTextInput("#sch")

        compose.onNodeWithText("#school").assertExists()
    }

    @Test
    fun hiddenTagsAreExcludedFromSuggestions() {
        compose.setContent {
            MaterialTheme {
                TagAutocompleteField(value = "", tags = tags, onValueChange = {}, onCreateTag = { null })
            }
        }

        compose.onNode(hasSetTextAction()).performTextInput("#arch")

        compose.onNodeWithText("#archived").assertDoesNotExist()
    }

    @Test
    fun unmatchedTokenOffersCreateAction() {
        compose.setContent {
            MaterialTheme {
                TagAutocompleteField(value = "", tags = tags, onValueChange = {}, onCreateTag = { null })
            }
        }

        compose.onNode(hasSetTextAction()).performTextInput("#travel")

        compose.onNodeWithText(strings.getString(R.string.transaction_create_tag, "travel")).assertExists()
    }

    @Test
    fun tappingTrailingHashButtonOffersExistingTags() {
        compose.setContent {
            MaterialTheme {
                TagAutocompleteField(value = "", tags = tags, onValueChange = {}, onCreateTag = { null })
            }
        }

        compose.onNodeWithText("#").performClick()

        compose.onNodeWithText("#school").assertExists()
        compose.onNodeWithText("#groceries").assertExists()
        compose.onNodeWithText("#archived").assertDoesNotExist()
    }

    @Test
    fun escapedDoubleHashDoesNotOfferSuggestions() {
        compose.setContent {
            MaterialTheme {
                TagAutocompleteField(value = "", tags = tags, onValueChange = {}, onCreateTag = { null })
            }
        }

        compose.onNode(hasSetTextAction()).performTextInput("##school")

        compose.onNodeWithText("#school").assertDoesNotExist()
        compose.onNodeWithText(strings.getString(R.string.transaction_create_tag, "school")).assertDoesNotExist()
    }

    @Test
    fun underscoredTagSuggestionStaysOnOneLine() {
        val underscored = ActualTag("t4", "long_tag_name", "#0080FF", "A lengthy description", hidden = false)
        compose.setContent {
            MaterialTheme {
                TagAutocompleteField(value = "", tags = tags + underscored, onValueChange = {}, onCreateTag = { null })
            }
        }

        compose.onNode(hasSetTextAction()).performTextInput("#long")

        val height = compose.onNodeWithTag("tagSuggestion-t4", useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot.height
        assertTrue("Underscored tag suggestions must not wrap vertically", height <= with(compose.density) { 48.dp.toPx() })
    }

    @Test
    fun everyTagIsReachableByScrollingTheSuggestionRow() {
        val many = (1..12).map { ActualTag("m$it", "tag%02d".format(it), null, null, hidden = false) }
        var note = ""
        compose.setContent {
            MaterialTheme {
                TagAutocompleteField(value = note, tags = many, onValueChange = { note = it }, onCreateTag = { null })
            }
        }

        compose.onNodeWithText("#").performClick()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("#tag12"))
        compose.onNodeWithText("#tag12").assertIsDisplayed().performClick()

        compose.runOnIdle { assertEquals("#tag12 ", note) }
    }
}
