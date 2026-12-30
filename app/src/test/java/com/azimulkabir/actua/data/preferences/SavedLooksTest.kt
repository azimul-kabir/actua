package com.azimulkabir.actua.data.preferences

import android.app.Application
import android.content.Context
import com.azimulkabir.actua.data.settingsbackup.SettingsBackupCodec
import com.azimulkabir.actua.data.settingsbackup.SettingsSnapshot
import com.azimulkabir.actua.ui.theme.AccentPalette
import com.azimulkabir.actua.ui.theme.AppFont
import com.azimulkabir.actua.ui.theme.AppTheme
import com.azimulkabir.actua.ui.theme.CatppuccinAccent
import com.azimulkabir.actua.ui.theme.CatppuccinFlavor
import com.azimulkabir.actua.ui.theme.HeaderArt
import com.azimulkabir.actua.ui.theme.LookChoice
import com.azimulkabir.actua.widget.WidgetCornerRadius
import com.azimulkabir.actua.widget.WidgetLook
import com.azimulkabir.actua.widget.WidgetStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class SavedLooksTest {
    private val context: Context get() = RuntimeEnvironment.getApplication()
    private val preferences get() = DisplayPreferences(context)
    private val looks get() = SavedLooks(context)

    private val parts = LookParts(
        LookChoice(
            AppTheme.Catppuccin, AccentPalette.Custom, 0xFF123456.toInt(), CatppuccinFlavor.Frappe, CatppuccinAccent.Peach, AppFont.Serif,
        ),
        AppIcon.Winter, WidgetLook(WidgetStyle.Outline, WidgetCornerRadius.Large, 75), HeaderArt.Dots,
    )

    private fun putOn(parts: LookParts) {
        preferences.lookChoice = parts.choice
        preferences.widgetStyle = parts.widget.style
        preferences.widgetCornerRadius = parts.widget.radius
        preferences.widgetOpacity = parts.widget.opacity
        preferences.headerArt = parts.headerArt
        AppIcons(context).choose(parts.appIcon)
    }

    @Test
    fun aLookKeepsEveryPart() {
        val look = SavedLook("1", "Evening \"Peach\"", parts)
        assertEquals(listOf(look), SavedLookCodec.decode(SavedLookCodec.encode(listOf(look))))
    }

    @Test
    fun anUnknownPartIsTheDefaultForThatPartOnly() {
        val text = SavedLookCodec.encode(listOf(SavedLook("1", "Evening", parts)))
            .replace("\"Catppuccin\"", "\"Later\"").replace("\"Winter\"", "\"Later\"").replace("\"Outline\"", "\"Later\"")
        val read = SavedLookCodec.decode(text).single().parts
        assertEquals(
            parts.copy(
                choice = parts.choice.copy(theme = AppTheme.Actua), appIcon = AppIcon.Default,
                widget = parts.widget.copy(style = WidgetStyle.Default),
            ),
            read,
        )
    }

    @Test
    fun damagedTextHoldsNoLooks() {
        listOf(null, "", "{", "[1, null, {}]").forEach { assertEquals(emptyList<SavedLook>(), SavedLookCodec.decode(it)) }
    }

    @Test
    fun beforeAndroid12OnlyThePartsThatNeedItFallBack() {
        val old = parts.copy(choice = parts.choice.copy(materialYou = true)).availableOn(android12 = false)
        assertEquals(parts.copy(widget = parts.widget.copy(style = WidgetStyle.Default)), old)
        assertEquals(parts, parts.availableOn(android12 = true))
    }

    @Test
    fun aColorThatIsNotShownDoesNotMakeALookDifferent() {
        val teal = LookParts(LookChoice(accent = AccentPalette.Teal))
        assertTrue(teal.looksLike(LookParts(LookChoice(accent = AccentPalette.Teal, customAccent = 1, catppuccinAccent = CatppuccinAccent.Peach))))
        assertFalse(teal.looksLike(LookParts(LookChoice(accent = AccentPalette.Rose))))
        assertFalse(parts.looksLike(parts.copy(appIcon = AppIcon.Default)))
    }

    @Test
    fun savingApplyingRenamingUpdatingAndDeleting() {
        SupporterPerks(context).record(isSupporter = true)
        putOn(parts)
        looks.save("  Evening  ")
        val evening = looks.all().single()
        assertEquals("Evening", evening.name)
        assertEquals(parts, evening.parts)

        val day = LookParts(LookChoice(accent = AccentPalette.Teal, customAccent = parts.choice.customAccent))
        putOn(day)
        assertEquals("changing the look now leaves the saved one alone", parts, looks.all().single().parts)

        looks.apply(evening)
        assertEquals(parts, looks.current())

        looks.rename(evening.id, "Night")
        putOn(day)
        looks.replaceWithCurrent(evening.id)
        assertEquals(SavedLook(evening.id, "Night", day), looks.all().single())

        looks.delete(evening.id)
        assertEquals(emptyList<SavedLook>(), looks.all())
        assertEquals("deleting a look changes nothing that is on", day, looks.current())
    }

    @Test
    fun looksAreKeptButNotAppliedOnceSupportHasLapsed() {
        SupporterPerks(context).record(isSupporter = true)
        putOn(parts)
        looks.save("Evening")
        putOn(LookParts(LookChoice(accent = AccentPalette.Rose)))
        SupporterPerks(context).record(isSupporter = false)

        val before = looks.current()
        looks.apply(looks.all().single())
        assertEquals(before, looks.current())
        assertEquals(1, looks.all().size)
    }

    @Test
    fun looksAreInTheSettingsBackup() {
        putOn(parts)
        looks.save("Evening")
        val stored = context.getSharedPreferences("display_preferences", Context.MODE_PRIVATE).all.filterValues { it != null }
        @Suppress("UNCHECKED_CAST")
        val snapshot = SettingsSnapshot(
            createdAt = "2026-12-30T00:00:00Z", preferences = mapOf("display_preferences" to stored as Map<String, Any>),
            serverUrl = "", fallbackServerUrl = "", login = null,
        )
        val password = "correct horse".toCharArray()
        val restored = SettingsBackupCodec.decode(SettingsBackupCodec.encode(snapshot, password), password)
        val text = restored.preferences.getValue("display_preferences")["saved_looks"] as String
        assertEquals(looks.all(), SavedLookCodec.decode(text))
    }
}
