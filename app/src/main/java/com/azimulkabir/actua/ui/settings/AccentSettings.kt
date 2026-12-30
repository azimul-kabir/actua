package com.azimulkabir.actua.ui.settings

import com.azimulkabir.actua.ui.theme.layoutAwareShape
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import com.azimulkabir.actua.ui.components.ActuaTextField as OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import com.azimulkabir.actua.ui.components.ActuaGroupLabel
import com.azimulkabir.actua.ui.components.ActuaTextButton
import com.azimulkabir.actua.ui.theme.LookChoice
import com.azimulkabir.actua.ui.theme.LookTrial
import com.azimulkabir.actua.ui.theme.LookTrials
import com.azimulkabir.actua.ui.theme.CatppuccinAccent
import com.azimulkabir.actua.ui.theme.CatppuccinFlavor
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.ui.theme.AccentPalette
import com.azimulkabir.actua.ui.theme.AppFont
import com.azimulkabir.actua.ui.theme.AppTheme
import com.azimulkabir.actua.ui.theme.CatppuccinTheme
import com.azimulkabir.actua.ui.theme.PaletteTheme
import com.azimulkabir.actua.ui.theme.PureBlackTheme
import com.azimulkabir.actua.ui.theme.CustomAccent
import com.azimulkabir.actua.ui.theme.Spacing

@StringRes
internal fun accentLabelRes(accent: AccentPalette): Int = when (accent) {
    AccentPalette.Violet -> R.string.settings_accent_violet
    AccentPalette.Teal -> R.string.settings_accent_teal
    AccentPalette.Amber -> R.string.settings_accent_amber
    AccentPalette.Rose -> R.string.settings_accent_rose
    AccentPalette.Forest -> R.string.settings_accent_forest
    AccentPalette.Ocean -> R.string.settings_accent_ocean
    AccentPalette.Mono -> R.string.settings_accent_mono
    AccentPalette.Custom -> R.string.settings_accent_custom
}

/** What the Accent color page offers: the device's Material You colors, or one of the palettes. */
private sealed interface AccentChoice {
    data object MaterialYou : AccentChoice
    data class Palette(val accent: AccentPalette) : AccentChoice
}

/**
 * The Accent color page (Settings → Display, and Settings → Supporter extras). Material You (Android 12+) and
 * Violet, Actua's own colors, are free for everyone; the other palettes and every full theme are Supporter extras,
 * and a non-supporter who taps one is sent to the Support page. Choosing a palette turns Material You
 * off, and a pick applies right away because the app theme follows these settings.
 */
@Composable
internal fun AccentSettings(
    isSupporter: Boolean,
    useDynamicColor: Boolean,
    onUseDynamicColorChange: (Boolean) -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val preferences = remember { DisplayPreferences(context) }
    var accent by remember { mutableStateOf(preferences.accent) }
    var customColor by remember { mutableStateOf(preferences.customAccentColor) }
    var theme by remember { mutableStateOf(preferences.appTheme) }
    fun setTheme(value: AppTheme) {
        theme = value
        preferences.appTheme = value
    }
    // A lapsed supporter's colors are kept but not applied, so Violet is what is marked for them.
    val trial by LookTrial.state.collectAsState()
    val trying = (trial as? LookTrials.State.Running)?.choice
    val shownAccent = trying?.accent ?: if (isSupporter) accent else AccentPalette.Violet
    val shownTheme = trying?.theme ?: if (isSupporter) theme else AppTheme.Actua
    val dynamicShown = trying?.materialYou ?: useDynamicColor
    val materialYouAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val choices = buildList<AccentChoice> {
        if (materialYouAvailable) add(AccentChoice.MaterialYou)
        AccentPalette.entries.forEach { add(AccentChoice.Palette(it)) }
    }
    Column(
        modifier.padding(horizontal = Spacing.screenHorizontal, vertical = Spacing.md),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        choices.chunked(2).forEach { rowChoices ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                rowChoices.forEach { choice ->
                    val scheme = when (choice) {
                        AccentChoice.MaterialYou ->
                            if (materialYouAvailable) materialYouScheme(context, dark) else MaterialTheme.colorScheme
                        is AccentChoice.Palette -> choice.accent.colorScheme(dark, customColor ?: CustomAccent.DEFAULT_SEED)
                    }
                    val locked = choice is AccentChoice.Palette && choice.accent != AccentPalette.Violet && !isSupporter
                    val selected = when (choice) {
                        AccentChoice.MaterialYou -> dynamicShown
                        is AccentChoice.Palette -> !dynamicShown && shownTheme.usesAccent && choice.accent == shownAccent
                    }
                    AccentTile(
                        label = stringResource(
                            when (choice) {
                                AccentChoice.MaterialYou -> R.string.settings_accent_material_you
                                is AccentChoice.Palette -> accentLabelRes(choice.accent)
                            },
                        ),
                        scheme = scheme,
                        selected = selected,
                        locked = locked,
                        modifier = Modifier.weight(1f),
                        onTry = {
                            val palette = (choice as AccentChoice.Palette).accent
                            LookTrial.start(
                                LookChoice(
                                    accent = palette, customAccent = customColor ?: CustomAccent.DEFAULT_SEED,
                                    font = trying?.font ?: AppFont.System,
                                ),
                            )
                        },
                        onClick = {
                            if (!locked) LookTrial.stop()
                            when {
                                locked -> onOpenSupport()
                                choice == AccentChoice.MaterialYou -> {
                                    setTheme(AppTheme.Actua)
                                    onUseDynamicColorChange(true)
                                }
                                choice is AccentChoice.Palette -> {
                                    accent = choice.accent
                                    preferences.accent = choice.accent
                                    if (choice.accent == AccentPalette.Custom && customColor == null) {
                                        customColor = CustomAccent.DEFAULT_SEED
                                        preferences.customAccentColor = CustomAccent.DEFAULT_SEED
                                    }
                                    // An accent turns Material You off, and a theme it doesn't color. Violet picked
                                    // while support has lapsed is a choice of Actua's own look.
                                    if (!theme.usesAccent || !isSupporter) setTheme(AppTheme.Actua)
                                    if (useDynamicColor) onUseDynamicColorChange(false)
                                }
                            }
                        },
                    )
                }
            }
        }
        Text(
            stringResource(R.string.settings_accent_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.xs),
        )
        if (shownAccent == AccentPalette.Custom && !dynamicShown && shownTheme.usesAccent) {
            CustomAccentSection(
                color = trying?.customAccent ?: customColor ?: CustomAccent.DEFAULT_SEED,
                onColorChange = {
                    if (trying != null) {
                        LookTrial.update(trying.copy(customAccent = it))
                    } else {
                        customColor = it
                        preferences.customAccentColor = it
                    }
                },
            )
        }
        ThemeSection(
            isSupporter = isSupporter,
            selected = shownTheme,
            schemeOf = { option -> themePreview(option, preferences, accent, customColor, dark) },
            onTry = { option -> LookTrial.start(LookChoice(option, shownAccent, trying?.customAccent, font = trying?.font ?: AppFont.System)) },
            onSelect = { option ->
                LookTrial.stop()
                setTheme(option)
                // Choosing a theme turns Material You off, as choosing an accent does.
                if (option != AppTheme.Actua && useDynamicColor) onUseDynamicColorChange(false)
            },
            onOpenSupport = onOpenSupport,
        )
        // A non-supporter can look at the flavors and accents too.
        if (shownTheme == AppTheme.Catppuccin || !isSupporter) {
            CatppuccinSection(
                isSupporter = isSupporter, preferences = preferences,
                trying = trying?.takeIf { it.theme == AppTheme.Catppuccin }, onOpenSupport = onOpenSupport,
            )
        }
    }
}

/** The scheme [option]'s tile shows. Pure black is always shown dark, since its light mode is the accent's own. */
private fun themePreview(
    option: AppTheme, preferences: DisplayPreferences, accent: AccentPalette, customColor: Int?, dark: Boolean,
): ColorScheme = when (option) {
    AppTheme.Actua -> accent.colorScheme(dark, customColor)
    AppTheme.PureBlack -> PureBlackTheme(accent, customColor).colorScheme(darkTheme = true)
    AppTheme.Catppuccin -> CatppuccinTheme(preferences.catppuccinDarkFlavor, preferences.catppuccinAccent).colorScheme(dark)
    AppTheme.Nord -> PaletteTheme.Nord.colorScheme(dark)
    AppTheme.Gruvbox -> PaletteTheme.Gruvbox.colorScheme(dark)
    AppTheme.Solarized -> PaletteTheme.Solarized.colorScheme(dark)
    AppTheme.RosePine -> PaletteTheme.RosePine.colorScheme(dark)
}

@Composable
internal fun appThemeLabel(theme: AppTheme): String =
    theme.displayName ?: stringResource(R.string.settings_theme_pure_black)

/** Every full theme, drawn in its own colors. All but Actua's own are Supporter extras. */
@Composable
private fun ThemeSection(
    isSupporter: Boolean,
    selected: AppTheme,
    schemeOf: (AppTheme) -> ColorScheme,
    onTry: (AppTheme) -> Unit,
    onSelect: (AppTheme) -> Unit,
    onOpenSupport: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        ActuaGroupLabel(stringResource(R.string.settings_themes))
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
            AppTheme.entries.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    row.forEach { option ->
                        val locked = !isSupporter && option != AppTheme.Actua
                        ThemeTile(
                            label = appThemeLabel(option),
                            scheme = schemeOf(option),
                            selected = option == selected,
                            locked = locked,
                            modifier = Modifier.weight(1f),
                            onTry = { onTry(option) },
                            onClick = { if (locked) onOpenSupport() else onSelect(option) },
                        )
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
        Text(
            stringResource(R.string.settings_themes_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = Spacing.xs),
        )
    }
}

/** A small page in the theme's own background, card, text and accents. */
@Composable
private fun ThemeTile(
    label: String,
    scheme: ColorScheme,
    selected: Boolean,
    locked: Boolean,
    onTry: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = layoutAwareShape(24.dp),
        color = scheme.background,
        contentColor = scheme.onBackground,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Surface(shape = layoutAwareShape(12.dp), color = scheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(vertical = Spacing.md),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Swatch(scheme.primary, Modifier.size(24.dp))
                    Swatch(scheme.secondary, Modifier.size(18.dp))
                    Swatch(scheme.tertiary, Modifier.size(18.dp))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                if (selected) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                }
                Text(label, style = MaterialTheme.typography.bodyLarge)
            }
            if (locked) {
                Text(
                    stringResource(R.string.settings_supporter_extras_marker),
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.primary,
                )
                TryLookButton(label, trying = selected, color = scheme.primary, onTry = onTry)
            }
        }
    }
}

/**
 * The Custom accent's picker: a hex field plus hue, saturation and brightness sliders. The app theme follows each
 * change right away. A color whose white text would fall below WCAG AA is darkened for the light theme, and the
 * page says so.
 */
@Composable
private fun CustomAccentSection(color: Int, onColorChange: (Int) -> Unit) {
    val hsv = remember(color) { CustomAccent.toHsv(color) }
    var hue by remember { mutableStateOf(hsv[0]) }
    var saturation by remember { mutableStateOf(hsv[1]) }
    var value by remember { mutableStateOf(hsv[2]) }
    var hexText by remember { mutableStateOf(CustomAccent.formatHex(color)) }
    var hexInvalid by remember { mutableStateOf(false) }
    val derived = remember(color) { CustomAccent.derive(color) }
    fun publish() {
        val next = CustomAccent.fromHsv(hue, saturation, value)
        hexText = CustomAccent.formatHex(next)
        hexInvalid = false
        onColorChange(next)
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        ActuaGroupLabel(stringResource(R.string.settings_accent_custom_title))
        Surface(
            shape = layoutAwareShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                val previewLabel = stringResource(R.string.settings_accent_custom_preview, CustomAccent.formatHex(color))
                Box(
                    Modifier.fillMaxWidth().height(48.dp).clip(layoutAwareShape(16.dp))
                        .background(Color(derived.seed))
                        .semantics { contentDescription = previewLabel },
                )
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { text ->
                        hexText = text
                        val parsed = CustomAccent.parseHex(text)
                        hexInvalid = parsed == null
                        if (parsed != null) {
                            val next = CustomAccent.toHsv(parsed)
                            hue = next[0]; saturation = next[1]; value = next[2]
                            onColorChange(parsed)
                        }
                    },
                    label = { Text(stringResource(R.string.settings_accent_custom_hex)) },
                    isError = hexInvalid,
                    supportingText = if (hexInvalid) {
                        { Text(stringResource(R.string.settings_accent_custom_hex_error)) }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                PickerSlider(stringResource(R.string.settings_accent_custom_hue), hue, 0f..360f) { hue = it; publish() }
                PickerSlider(stringResource(R.string.settings_accent_custom_saturation), saturation, 0f..1f) { saturation = it; publish() }
                PickerSlider(stringResource(R.string.settings_accent_custom_brightness), value, 0f..1f) { value = it; publish() }
                if (derived.adjusted) {
                    val adjustedTo = CustomAccent.formatHex(derived.light.primary.toArgb())
                    Text(
                        stringResource(R.string.settings_accent_custom_adjusted, adjustedTo),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Slider(
            value = value.coerceIn(range),
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.semantics { contentDescription = label },
        )
    }
}

/**
 * The Catppuccin theme's own choices: the dark flavor and one of the 14 accents, with a credit line. A non-supporter
 * sees the same choices, none selected, and is sent to the Support page when they tap one.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CatppuccinSection(
    isSupporter: Boolean,
    preferences: DisplayPreferences,
    trying: LookChoice?,
    onOpenSupport: () -> Unit,
) {
    var savedFlavor by remember { mutableStateOf(preferences.catppuccinDarkFlavor) }
    var savedAccent by remember { mutableStateOf(preferences.catppuccinAccent) }
    val darkFlavor = trying?.catppuccinFlavor ?: savedFlavor
    val accent = trying?.catppuccinAccent ?: savedAccent
    val choosable = isSupporter || trying != null
    val uriHandler = LocalUriHandler.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
        ActuaGroupLabel(stringResource(R.string.settings_catppuccin))
        Surface(
            shape = layoutAwareShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(Spacing.lg), verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(
                    stringResource(R.string.settings_catppuccin_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // A non-supporter sees the same flavors and accents, none selected; a tap opens the Support page.
                run {
                    Text(stringResource(R.string.settings_catppuccin_dark_flavor), style = MaterialTheme.typography.labelLarge)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        CatppuccinFlavor.dark.forEach { flavor ->
                            val colors = flavor.palette
                            FlavorTile(
                                label = flavor.displayName,
                                swatches = listOf(colors.base, colors.surface1, colors.accents.getValue(accent)),
                                selected = choosable && flavor == darkFlavor,
                                modifier = Modifier.weight(1f),
                            ) {
                                if (trying != null) {
                                    LookTrial.update(trying.copy(catppuccinFlavor = flavor))
                                } else if (isSupporter) {
                                    savedFlavor = flavor
                                    preferences.catppuccinDarkFlavor = flavor
                                } else {
                                    onOpenSupport()
                                }
                            }
                        }
                    }
                    Text(
                        stringResource(R.string.settings_catppuccin_accent) + ": " + accent.displayName,
                        style = MaterialTheme.typography.labelLarge,
                    )
                    val palette = (if (dark) darkFlavor else CatppuccinFlavor.Latte).palette
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        CatppuccinAccent.entries.forEach { option ->
                            AccentDot(
                                color = palette.accents.getValue(option),
                                label = option.displayName,
                                selected = choosable && option == accent,
                            ) {
                                if (trying != null) {
                                    LookTrial.update(trying.copy(catppuccinAccent = option))
                                } else if (isSupporter) {
                                    savedAccent = option
                                    preferences.catppuccinAccent = option
                                } else {
                                    onOpenSupport()
                                }
                            }
                        }
                    }
                }
                Text(
                    stringResource(R.string.settings_catppuccin_credit),
                    style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.Underline),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clip(layoutAwareShape(8.dp))
                        .clickable(role = Role.Button) { uriHandler.openUri("https://github.com/catppuccin/catppuccin") }
                        .padding(vertical = Spacing.xs),
                )
            }
        }
    }
}

@Composable
private fun FlavorTile(label: String, swatches: List<Color>, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = layoutAwareShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = Spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                swatches.forEach { Box(Modifier.size(18.dp).clip(CircleShape).background(it).border(0.5.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)) }
            }
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun AccentDot(color: Color, label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(color)
            .then(if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.Black.takeIf { color.luminance() > 0.4f } ?: Color.White, modifier = Modifier.size(20.dp))
    }
}

/** Only called when [AccentChoice.MaterialYou] is offered, which needs Android 12. */
@RequiresApi(Build.VERSION_CODES.S)
private fun materialYouScheme(context: Context, dark: Boolean): ColorScheme =
    if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

@Composable
private fun AccentTile(
    label: String,
    scheme: ColorScheme,
    selected: Boolean,
    locked: Boolean,
    onTry: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        shape = layoutAwareShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (selected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(vertical = Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                Swatch(scheme.primary, Modifier.size(40.dp))
                Swatch(scheme.secondary, Modifier.size(28.dp))
                Swatch(scheme.tertiary, Modifier.size(28.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                if (selected) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                }
                Text(label, style = MaterialTheme.typography.bodyLarge)
            }
            if (locked) {
                Text(
                    stringResource(R.string.settings_supporter_extras_marker),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                TryLookButton(label, trying = selected, color = MaterialTheme.colorScheme.primary, onTry = onTry)
            }
        }
    }
}

/** Shows the locked look called [label] across the app for a few minutes, or stops showing it. */
@Composable
internal fun TryLookButton(label: String, trying: Boolean, color: Color, onTry: () -> Unit) {
    val description = stringResource(if (trying) R.string.look_trial_stop_description else R.string.look_trial_try_description, label)
    ActuaTextButton(
        onClick = { if (trying) LookTrial.stop() else onTry() },
        modifier = Modifier.semantics { contentDescription = description },
    ) {
        Text(stringResource(if (trying) R.string.look_trial_stop else R.string.look_trial_try), color = color)
    }
}

@Composable
private fun Swatch(color: Color, modifier: Modifier) {
    Box(modifier.clip(CircleShape).background(color))
}
