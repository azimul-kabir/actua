package com.azimulkabir.actua.data.preferences

import android.content.Context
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
import com.azimulkabir.actua.widget.WidgetStyles
import com.azimulkabir.actua.widget.WidgetUpdater
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.util.UUID

/** Everything a saved look sets: colors and font, the app icon, how all widgets look and Home's main card. */
data class LookParts(
    val choice: LookChoice = LookChoice(),
    val appIcon: AppIcon = AppIcon.Default,
    val widget: WidgetLook = WidgetLook.Default,
    val headerArt: HeaderArt = HeaderArt.Plain,
) {
    /** These parts where only the ones that need Android 12 go back to their default when [android12] is false. */
    fun availableOn(android12: Boolean): LookParts = if (android12) this else copy(
        choice = choice.copy(materialYou = false),
        widget = if (widget.style.needsAndroid12) widget.copy(style = WidgetStyle.Default) else widget,
    )

    /** Whether [other] looks the same. A color kept for an accent or theme that isn't on makes no difference. */
    fun looksLike(other: LookParts): Boolean = comparable() == other.comparable()

    private fun comparable() = copy(
        choice = choice.copy(
            customAccent = choice.customAccent.takeIf { choice.accent == AccentPalette.Custom },
            catppuccinFlavor = if (choice.theme == AppTheme.Catppuccin) choice.catppuccinFlavor else CatppuccinFlavor.Mocha,
            catppuccinAccent = if (choice.theme == AppTheme.Catppuccin) choice.catppuccinAccent else CatppuccinAccent.Mauve,
        ),
    )
}

data class SavedLook(val id: String, val name: String, val parts: LookParts)

/** Saved looks as the text they are stored as. Names are stored, never ordinals, so entries can be added or moved. */
internal object SavedLookCodec {
    fun encode(looks: List<SavedLook>): String = JSONArray().apply {
        looks.forEach { look ->
            val (choice, icon, widget, art) = look.parts
            put(
                JSONObject().put("id", look.id).put("name", look.name)
                    .put("theme", choice.theme.name).put("accent", choice.accent.name)
                    .putOpt("customAccent", choice.customAccent)
                    .put("catppuccinFlavor", choice.catppuccinFlavor.name).put("catppuccinAccent", choice.catppuccinAccent.name)
                    .put("font", choice.font.key).put("materialYou", choice.materialYou)
                    .put("appIcon", icon.name)
                    .put("widgetStyle", widget.style.name).put("widgetRadius", widget.radius.name).put("widgetOpacity", widget.opacity)
                    .put("homeCard", art.key),
            )
        }
    }.toString()

    /** A part this version doesn't know, such as a theme from a newer Actua, becomes the default for that part only. */
    fun decode(text: String?): List<SavedLook> {
        val array = try {
            JSONArray(text ?: return emptyList())
        } catch (_: JSONException) {
            return emptyList()
        }
        return (0 until array.length()).mapNotNull { array.optJSONObject(it) }.mapNotNull { json ->
            val id = json.optString("id").ifEmpty { return@mapNotNull null }
            fun text(key: String): String? = json.optString(key).ifEmpty { null }
            SavedLook(
                id, json.optString("name"),
                LookParts(
                    LookChoice(
                        theme = AppTheme.fromName(text("theme")),
                        accent = AccentPalette.fromName(text("accent")),
                        customAccent = if (json.has("customAccent")) json.optInt("customAccent") else null,
                        catppuccinFlavor = CatppuccinFlavor.darkFromName(text("catppuccinFlavor")),
                        catppuccinAccent = CatppuccinAccent.entries.firstOrNull { it.name == text("catppuccinAccent") } ?: CatppuccinAccent.Mauve,
                        font = AppFont.fromKey(text("font")),
                        materialYou = json.optBoolean("materialYou"),
                    ),
                    AppIcon.entries.firstOrNull { it.name == text("appIcon") } ?: AppIcon.Default,
                    WidgetLook(
                        WidgetStyle.fromName(text("widgetStyle")),
                        WidgetCornerRadius.fromName(text("widgetRadius")) ?: WidgetCornerRadius.System,
                        json.optInt("widgetOpacity", WidgetLook.FULL_OPACITY).coerceIn(WidgetLook.LOWEST_OPACITY, WidgetLook.FULL_OPACITY),
                    ),
                    HeaderArt.fromKey(text("homeCard")),
                ),
            )
        }
    }
}

/**
 * The looks a supporter saved, on this device only and part of the settings backup. They are kept when support lapses,
 * but [apply] then does nothing. Editing or deleting a look never changes what is on now.
 */
class SavedLooks(private val context: Context) {
    private val preferences = DisplayPreferences(context)
    private val appIcons = AppIcons(context)

    fun all(): List<SavedLook> = SavedLookCodec.decode(preferences.savedLooks)

    /** What is chosen now, as a look would store it. */
    fun current(): LookParts = LookParts(
        preferences.lookChoice, appIcons.current(),
        WidgetLook(preferences.widgetStyle, preferences.widgetCornerRadius, preferences.widgetOpacity),
        preferences.headerArt,
    )

    fun save(name: String) = store(all() + SavedLook(UUID.randomUUID().toString(), clean(name), current()))

    fun rename(id: String, name: String) = edit(id) { it.copy(name = clean(name)) }

    /** Gives a look what is chosen now, keeping its name. */
    fun replaceWithCurrent(id: String) = current().let { parts -> edit(id) { it.copy(parts = parts) } }

    fun delete(id: String) = store(all().filter { it.id != id })

    /** Puts [look] on: the app and widgets change now, the launcher icon when the app is left, as when choosing one. */
    fun apply(look: SavedLook) {
        if (!SupporterPerks(context).isSupporter) return
        val parts = look.parts.availableOn(android12 = WidgetStyles.accentTintedAvailable())
        preferences.lookChoice = parts.choice
        preferences.widgetStyle = parts.widget.style
        preferences.widgetCornerRadius = parts.widget.radius
        preferences.widgetOpacity = parts.widget.opacity
        preferences.headerArt = parts.headerArt
        appIcons.choose(parts.appIcon)
        WidgetUpdater.requestAll(context)
    }

    private fun edit(id: String, change: (SavedLook) -> SavedLook) = store(all().map { if (it.id == id) change(it) else it })

    private fun store(looks: List<SavedLook>) {
        preferences.savedLooks = SavedLookCodec.encode(looks)
    }

    private fun clean(name: String) = name.trim().take(MAX_NAME_LENGTH)

    companion object {
        const val MAX_NAME_LENGTH = 40
    }
}
