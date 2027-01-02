package com.azimulkabir.actua.data.preferences

import com.azimulkabir.actua.ui.components.KeypadLayout
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.material3.ColorScheme
import com.azimulkabir.actua.data.budget.ActiveBudgetStore
import com.azimulkabir.actua.ui.theme.AccentPalette
import com.azimulkabir.actua.ui.theme.CatppuccinAccent
import com.azimulkabir.actua.ui.theme.CustomAccent
import com.azimulkabir.actua.ui.theme.CatppuccinFlavor
import com.azimulkabir.actua.ui.theme.AppFont
import com.azimulkabir.actua.ui.theme.AppLook
import com.azimulkabir.actua.ui.theme.AppTheme
import com.azimulkabir.actua.ui.theme.FullTheme
import com.azimulkabir.actua.ui.theme.HeaderArt
import com.azimulkabir.actua.ui.theme.LookChoice
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LayoutStyle
import com.azimulkabir.actua.widget.WidgetStyle

class DisplayPreferences(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("display_preferences", Context.MODE_PRIVATE)
    private val activeBudget = ActiveBudgetStore(context)

    /**
     * Stores [NEW_INSTALL_DEFAULTS] on the first run of a new install. Reading a switch still falls back to its older
     * default, so an updated app looks the same to someone who never touched it. Called at app start, before
     * anything else is stored here.
     */
    fun recordNewInstallDefaults(isFirstRun: () -> Boolean) {
        if (preferences.all.isNotEmpty() || !isFirstRun()) return
        preferences.edit().apply { NEW_INSTALL_DEFAULTS.forEach { (key, value) -> putBoolean(key, value) } }.apply()
    }

    /**
     * Before a settings backup holding [backupKeys] is restored: a switch missing from it was never set there and had
     * its older default, so this phone's new-install value makes way for that.
     */
    fun dropNewInstallDefaultsMissingFrom(backupKeys: Set<String>) {
        preferences.edit().apply { (NEW_INSTALL_DEFAULTS.keys - backupKeys).forEach { remove(it) } }.apply()
    }

    /**
     * Currency, date, number and decimal choices are kept per budget, so switching budgets doesn't carry
     * one budget's formats into another. With no open budget they are kept under the plain [key].
     */
    private fun formatKey(key: String): String {
        val budgetId = activeBudget.budgetId ?: return key
        adoptDeviceWideFormats(budgetId)
        return "$key@$budgetId"
    }

    /**
     * A display switch that syncs with the budget (docs/SETTINGS_SYNC.md), kept per budget so one budget's
     * choice never reaches another. A budget without its own value starts from the older device-wide one.
     */
    private fun syncedSwitch(key: String, default: Boolean): Boolean =
        preferences.getBoolean(syncedSwitchKey(key), preferences.getBoolean(key, default))

    private fun syncedSwitchKey(key: String): String = activeBudget.budgetId?.let { "$key@$it" } ?: key

    /** Choices saved before they were per budget go to the budget that is open, once. */
    private fun adoptDeviceWideFormats(budgetId: String) {
        val saved = preferences.all
        val old = FORMAT_KEYS.filter { it in saved }
        val oldHideDecimals = saved[HIDE_DECIMAL_PLACES] as? Boolean
        if (old.isEmpty() && oldHideDecimals == null) return
        preferences.edit().apply {
            old.forEach { key ->
                when (val value = saved[key]) {
                    is String -> putString("$key@$budgetId", value)
                    is Boolean -> putBoolean("$key@$budgetId", value)
                }
                remove(key)
            }
            if (oldHideDecimals != null) {
                if (DECIMAL_PLACES_MODE !in saved) {
                    val mode = if (oldHideDecimals) EffectiveDisplayFormats.HIDE else EffectiveDisplayFormats.SHOW
                    putString("$DECIMAL_PLACES_MODE@$budgetId", mode)
                }
                remove(HIDE_DECIMAL_PLACES)
            }
        }.apply()
    }

    /**
     * Same as budget (the budget's synced `hideFraction`), Show or Hide. A device that chose the old
     * on/off "Hide decimal places" keeps that choice; one that never chose follows the budget.
     */
    var decimalPlacesMode: String
        get() = preferences.getString(formatKey(DECIMAL_PLACES_MODE), null) ?: when {
            !preferences.contains(HIDE_DECIMAL_PLACES) -> EffectiveDisplayFormats.FOLLOW_BUDGET
            preferences.getBoolean(HIDE_DECIMAL_PLACES, false) -> EffectiveDisplayFormats.HIDE
            else -> EffectiveDisplayFormats.SHOW
        }
        set(value) { preferences.edit().putString(formatKey(DECIMAL_PLACES_MODE), value).apply() }

    /** A currency code, "" for none, or Same as budget (the budget's synced `defaultCurrencyCode`). */
    var currencyCode: String
        get() = preferences.getString(formatKey(CURRENCY_CODE), EffectiveDisplayFormats.FOLLOW_BUDGET)
            ?: EffectiveDisplayFormats.FOLLOW_BUDGET
        set(value) { preferences.edit().putString(formatKey(CURRENCY_CODE), value).apply() }

    var currencySymbolOnly: Boolean
        get() = preferences.getBoolean(formatKey(CURRENCY_SYMBOL_ONLY), false)
        set(value) { preferences.edit().putBoolean(formatKey(CURRENCY_SYMBOL_ONLY), value).apply() }

    /** Before amount, After amount, or Same as budget (the budget's synced `currencySymbolPosition`). */
    var currencySymbolPosition: String
        get() = preferences.getString(formatKey(CURRENCY_SYMBOL_POSITION), EffectiveDisplayFormats.FOLLOW_BUDGET)
            ?: EffectiveDisplayFormats.FOLLOW_BUDGET
        set(value) { preferences.edit().putString(formatKey(CURRENCY_SYMBOL_POSITION), value).apply() }

    /** Space, No space, or Same as budget (the budget's synced `currencySpaceBetweenAmountAndSymbol`). */
    var currencySymbolSpacing: String
        get() = preferences.getString(formatKey(CURRENCY_SYMBOL_SPACING), EffectiveDisplayFormats.FOLLOW_BUDGET)
            ?: EffectiveDisplayFormats.FOLLOW_BUDGET
        set(value) { preferences.edit().putString(formatKey(CURRENCY_SYMBOL_SPACING), value).apply() }

    var dateFormat: String
        get() = preferences.getString(formatKey(DATE_FORMAT), EffectiveDisplayFormats.FOLLOW_BUDGET)
            ?: EffectiveDisplayFormats.FOLLOW_BUDGET
        set(value) { preferences.edit().putString(formatKey(DATE_FORMAT), value).apply() }

    var numberFormat: String
        get() = preferences.getString(formatKey(NUMBER_FORMAT), EffectiveDisplayFormats.FOLLOW_BUDGET)
            ?: EffectiveDisplayFormats.FOLLOW_BUDGET
        set(value) { preferences.edit().putString(formatKey(NUMBER_FORMAT), value).apply() }

    var showHiddenCategories: Boolean
        get() = syncedSwitch(SHOW_HIDDEN_CATEGORIES, false)
        set(value) { preferences.edit().putBoolean(syncedSwitchKey(SHOW_HIDDEN_CATEGORIES), value).apply() }

    var showSpentColumn: Boolean
        get() = preferences.getBoolean(SHOW_SPENT_COLUMN, true)
        set(value) { preferences.edit().putBoolean(SHOW_SPENT_COLUMN, value).apply() }

    var showBudgetProgressBars: Boolean
        get() = syncedSwitch(SHOW_BUDGET_PROGRESS_BARS, true)
        set(value) { preferences.edit().putBoolean(syncedSwitchKey(SHOW_BUDGET_PROGRESS_BARS), value).apply() }

    var showCategoryStatusDots: Boolean
        get() = preferences.getBoolean(SHOW_CATEGORY_STATUS_DOTS, true)
        set(value) { preferences.edit().putBoolean(SHOW_CATEGORY_STATUS_DOTS, value).apply() }

    var colorBudgetedAmounts: Boolean
        get() = preferences.getBoolean(COLOR_BUDGETED_AMOUNTS, false)
        set(value) { preferences.edit().putBoolean(COLOR_BUDGETED_AMOUNTS, value).apply() }

    var budgetView: String
        get() = preferences.getString(BUDGET_VIEW, "Table") ?: "Table"
        set(value) { preferences.edit().putString(BUDGET_VIEW, value).apply() }

    var showBudgetOverview: Boolean
        get() = preferences.getBoolean(SHOW_BUDGET_OVERVIEW, true)
        set(value) { preferences.edit().putBoolean(SHOW_BUDGET_OVERVIEW, value).apply() }

    /** Governs both the overspent-categories and uncategorized-transactions budget banners. */
    var showBudgetStatusBanners: Boolean
        get() = preferences.getBoolean(SHOW_OVERSPENT_WARNING, true)
        set(value) { preferences.edit().putBoolean(SHOW_OVERSPENT_WARNING, value).apply() }

    var showGroupTotals: Boolean
        get() = syncedSwitch(SHOW_GROUP_TOTALS, true)
        set(value) { preferences.edit().putBoolean(syncedSwitchKey(SHOW_GROUP_TOTALS), value).apply() }

    /** Off draws Budget tab balances as plain colored amounts, without their tinted pill. */
    var showBalancePills: Boolean
        get() = syncedSwitch(SHOW_BALANCE_PILLS, true)
        set(value) { preferences.edit().putBoolean(syncedSwitchKey(SHOW_BALANCE_PILLS), value).apply() }

    /** Off hides the target funding icon on Budget tab balance pills, in both the table and plan views. */
    var showGoalIcons: Boolean
        get() = syncedSwitch(SHOW_GOAL_ICONS, true)
        set(value) { preferences.edit().putBoolean(syncedSwitchKey(SHOW_GOAL_ICONS), value).apply() }

    /** On draws the Budget table view's groups flat and edge to edge, instead of as inset cards. */
    var flatBudgetTable: Boolean
        get() = preferences.getBoolean(FLAT_BUDGET_TABLE, true)
        set(value) { preferences.edit().putBoolean(FLAT_BUDGET_TABLE, value).apply() }

    var hideFullySpentCategories: Boolean
        get() = preferences.getBoolean(HIDE_FULLY_SPENT_CATEGORIES, false)
        set(value) { preferences.edit().putBoolean(HIDE_FULLY_SPENT_CATEGORIES, value).apply() }

    /** The Budget tab's display switches as one value; writing stores them together under their existing keys. */
    var budgetDisplayOptions: BudgetDisplayOptions
        get() = BudgetDisplayOptions(
            showOverview = showBudgetOverview,
            showBudgetStatusBanners = showBudgetStatusBanners,
            showCategoryFilters = showCategoryFilters,
            showSpent = showSpentColumn,
            showProgressBars = showBudgetProgressBars,
            showGroupTotals = showGroupTotals,
            showBalancePills = showBalancePills,
            showGoalIcons = showGoalIcons,
            showCategoryIcons = preferences.getBoolean(SHOW_CATEGORY_ICONS, false),
            flatTable = flatBudgetTable,
            hideFullySpent = hideFullySpentCategories,
            showHidden = showHiddenCategories,
        )
        set(value) {
            preferences.edit()
                .putBoolean(SHOW_BUDGET_OVERVIEW, value.showOverview)
                .putBoolean(SHOW_OVERSPENT_WARNING, value.showBudgetStatusBanners)
                .putBoolean(SHOW_CATEGORY_FILTERS, value.showCategoryFilters)
                .putBoolean(SHOW_SPENT_COLUMN, value.showSpent)
                .putBoolean(syncedSwitchKey(SHOW_BUDGET_PROGRESS_BARS), value.showProgressBars)
                .putBoolean(syncedSwitchKey(SHOW_GROUP_TOTALS), value.showGroupTotals)
                .putBoolean(syncedSwitchKey(SHOW_BALANCE_PILLS), value.showBalancePills)
                .putBoolean(syncedSwitchKey(SHOW_GOAL_ICONS), value.showGoalIcons)
                .putBoolean(SHOW_CATEGORY_ICONS, value.showCategoryIcons)
                .putBoolean(FLAT_BUDGET_TABLE, value.flatTable)
                .putBoolean(HIDE_FULLY_SPENT_CATEGORIES, value.hideFullySpent)
                .putBoolean(syncedSwitchKey(SHOW_HIDDEN_CATEGORIES), value.showHidden)
                .apply()
        }

    var budgetCategoryView: String
        get() = preferences.getString(BUDGET_CATEGORY_VIEW, "All") ?: "All"
        set(value) { preferences.edit().putString(BUDGET_CATEGORY_VIEW, value).apply() }

    var showCategoryFilters: Boolean
        get() = preferences.getBoolean(SHOW_CATEGORY_FILTERS, true)
        set(value) { preferences.edit().putBoolean(SHOW_CATEGORY_FILTERS, value).apply() }

    var favoritesOnly: Boolean
        get() = preferences.getBoolean(FAVORITES_ONLY, false)
        set(value) { preferences.edit().putBoolean(FAVORITES_ONLY, value).apply() }

    /** Same as budget (the budget's synced `isPrivacyEnabled`), Show or Hide; migrated like [decimalPlacesMode]. */
    var privacyMode: String
        get() = preferences.getString(PRIVACY_MODE, null) ?: when {
            !preferences.contains(HIDE_BALANCES) -> EffectiveDisplayFormats.FOLLOW_BUDGET
            preferences.getBoolean(HIDE_BALANCES, false) -> EffectiveDisplayFormats.HIDE
            else -> EffectiveDisplayFormats.SHOW
        }
        set(value) { preferences.edit().putString(PRIVACY_MODE, value).apply() }

    /** Calls [onChange] whenever [privacyMode] changes, such as from the Quick Settings tile. Returns how to stop. */
    fun observePrivacyMode(onChange: (String) -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == PRIVACY_MODE) onChange(privacyMode)
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        return { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    /** The formats to show with, given the open budget's synced [budget] preferences. */
    fun resolve(budget: BudgetDisplayFormats) = EffectiveDisplayFormats.resolve(
        currencyCode, currencySymbolOnly, currencySymbolPosition, currencySymbolSpacing,
        dateFormat, numberFormat, decimalPlacesMode, privacyMode, budget,
    )

    var appearance: String
        get() = preferences.getString(APPEARANCE, "System") ?: "System"
        set(value) { preferences.edit().putString(APPEARANCE, value).apply() }

    /**
     * App-wide Card or Flat presentation, free and device-level. It never writes
     * [flatBudgetTable]: Flat draws the Budget table edge to edge on top of the saved choice.
     */
    var layoutStyle: LayoutStyle
        get() = LayoutStyle.fromStored(preferences.getString(LAYOUT_STYLE, null))
        set(value) { preferences.edit().putString(LAYOUT_STYLE, value.stored).apply() }

    /** How large Actua is drawn on this device, on top of the phone's own font and display size. Never synced. */
    var displaySize: DisplaySize
        get() = DisplaySize.fromStored(preferences.getInt(DISPLAY_SIZE, DisplaySize.Default.percent))
        set(value) { preferences.edit().putInt(DISPLAY_SIZE, value.percent).apply() }

    /** Material 3 Expressive or the Classic design it replaces; temporary, see [DesignStyle]. */
    var designStyle: DesignStyle
        get() = DesignStyle.fromStored(preferences.getString(DESIGN_STYLE, null))
        set(value) { preferences.edit().putString(DESIGN_STYLE, value.stored).apply() }

    var useDynamicColor: Boolean
        get() = preferences.getBoolean(USE_DYNAMIC_COLOR, false)
        set(value) { preferences.edit().putBoolean(USE_DYNAMIC_COLOR, value).apply() }

    /** A supporter's accent palette (Play build); Violet, Actua's own scheme, until one is chosen. */
    var accent: AccentPalette
        get() = AccentPalette.fromName(preferences.getString(ACCENT, null))
        set(value) { preferences.edit().putString(ACCENT, value.name).apply() }

    /** The ARGB color behind the Custom accent (opaque, device-local), or null until a supporter picks one. */
    var customAccentColor: Int?
        get() = if (preferences.contains(CUSTOM_ACCENT_COLOR)) CustomAccent.opaque(preferences.getInt(CUSTOM_ACCENT_COLOR, 0)) else null
        set(value) {
            preferences.edit().apply {
                if (value == null) remove(CUSTOM_ACCENT_COLOR) else putInt(CUSTOM_ACCENT_COLOR, CustomAccent.opaque(value))
            }.apply()
        }

    /**
     * The full theme a supporter chose (Play build); Actua's own until they do. Catppuccin keeps the switch it had
     * before there were other themes, so an updated app and an older settings backup show what they did.
     */
    var appTheme: AppTheme
        get() = if (preferences.getBoolean(CATPPUCCIN_ENABLED, false)) AppTheme.Catppuccin
            else AppTheme.fromName(preferences.getString(APP_THEME, null))
        set(value) {
            preferences.edit()
                .putBoolean(CATPPUCCIN_ENABLED, value == AppTheme.Catppuccin)
                .putString(APP_THEME, value.name)
                .apply()
        }

    /** The dark flavor a Catppuccin theme uses; Mocha until another is picked. Latte is always the light one. */
    var catppuccinDarkFlavor: CatppuccinFlavor
        get() = CatppuccinFlavor.darkFromName(preferences.getString(CATPPUCCIN_DARK_FLAVOR, null))
        set(value) { preferences.edit().putString(CATPPUCCIN_DARK_FLAVOR, value.name).apply() }

    /** The Catppuccin accent; Mauve until another is picked. Names are stored, never ordinals. */
    var catppuccinAccent: CatppuccinAccent
        get() = CatppuccinAccent.entries.firstOrNull { it.name == preferences.getString(CATPPUCCIN_ACCENT, null) }
            ?: CatppuccinAccent.Mauve
        set(value) { preferences.edit().putString(CATPPUCCIN_ACCENT, value.name).apply() }

    /** Every stored color choice as one value; writing stores them together. */
    var lookChoice: LookChoice
        get() = LookChoice(appTheme, accent, customAccentColor, catppuccinDarkFlavor, catppuccinAccent, appFont, useDynamicColor)
        set(value) {
            useDynamicColor = value.materialYou
            appFont = value.font
            value.customAccent?.let { customAccentColor = it }
            accent = value.accent
            catppuccinDarkFlavor = value.catppuccinFlavor
            catppuccinAccent = value.catppuccinAccent
            appTheme = value.theme
        }

    /** The font a supporter chose; the system font until then. */
    var appFont: AppFont
        get() = AppFont.fromKey(preferences.getString(APP_FONT, null))
        set(value) { preferences.edit().putString(APP_FONT, value.key).apply() }

    /** The looks a supporter saved, as [SavedLookCodec] writes them. */
    internal var savedLooks: String?
        get() = preferences.getString(SAVED_LOOKS, null)
        set(value) { preferences.edit().putString(SAVED_LOOKS, value).apply() }

    /** The stable key of the Supporter badge design, or null for the heart. */
    var supporterBadge: String?
        get() = preferences.getString(SUPPORTER_BADGE, null)
        set(value) { preferences.edit().putString(SUPPORTER_BADGE, value).apply() }

    /** The background of Home's main card a supporter chose; plain until then. */
    var headerArt: HeaderArt
        get() = HeaderArt.fromKey(preferences.getString(HEADER_ART, null))
        set(value) { preferences.edit().putString(HEADER_ART, value.key).apply() }

    /** Calls [onChange] whenever [headerArt] changes. Returns how to stop; keep it while observing. */
    fun observeHeaderArt(onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> if (key == HEADER_ART) onChange() }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        return { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    /** The stored full theme, or null for Actua's own look. */
    fun fullTheme(): FullTheme? = appLook().theme

    /** The stored colors, whether or not the supporter status lets them show; see [AppLook.applied]. */
    fun appLook(): AppLook = lookChoice.appLook()

    /** The scheme the stored colors give for [night], before Material You. */
    fun appColorScheme(night: Boolean): ColorScheme = appLook().colorScheme(night)

    /** Calls [onChange] whenever [accent] changes, including from a supporter-status reset. Returns how to stop. */
    fun observeAccent(onChange: (AccentPalette) -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == ACCENT) onChange(accent)
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        return { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    /**
     * Calls [onChange] whenever what the app's accent is drawn from changes: the accent palette, the full
     * theme or Material You, or the font. Returns how to stop. SharedPreferences holds listeners
     * weakly, so keep the returned function for as long as the observer should live.
     */
    fun observeAccentSource(onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == ACCENT || key == CUSTOM_ACCENT_COLOR || key == USE_DYNAMIC_COLOR || key == APP_FONT || key in THEME_KEYS) onChange()
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        return { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    /** The global home-screen widget look (Play build); Default until a supporter chooses one. */
    var widgetStyle: WidgetStyle
        get() = WidgetStyle.fromName(preferences.getString(WIDGET_STYLE, null))
        set(value) { preferences.edit().putString(WIDGET_STYLE, value.name).apply() }

    /** The corner radius of every widget (supporter extra, Android 12+); the launcher's own until one is chosen. */
    var widgetCornerRadius: com.azimulkabir.actua.widget.WidgetCornerRadius
        get() = com.azimulkabir.actua.widget.WidgetCornerRadius.fromName(preferences.getString(WIDGET_CORNER_RADIUS, null))
            ?: com.azimulkabir.actua.widget.WidgetCornerRadius.System
        set(value) { preferences.edit().putString(WIDGET_CORNER_RADIUS, value.name).apply() }

    /** The background opacity of every widget in percent (supporter extra, Android 12+); fully opaque until chosen. */
    var widgetOpacity: Int
        get() = preferences.getInt(WIDGET_OPACITY, com.azimulkabir.actua.widget.WidgetLook.FULL_OPACITY)
        set(value) { preferences.edit().putInt(WIDGET_OPACITY, value).apply() }

    /** Whether a supporter wants the confetti celebrations (Play build); on until they turn it off. */
    var celebrationsEnabled: Boolean
        get() = preferences.getBoolean(CELEBRATIONS, true)
        set(value) { preferences.edit().putBoolean(CELEBRATIONS, value).apply() }

    /** Whether one kind of celebration plays, by its stable key; every kind is on until it is turned off. */
    fun celebrates(key: String): Boolean = preferences.getBoolean("$CELEBRATION_PREFIX$key", true)

    fun setCelebrates(key: String, value: Boolean) {
        preferences.edit().putBoolean("$CELEBRATION_PREFIX$key", value).apply()
    }

    /** The stable key of the chosen celebration effect, or null for confetti. */
    var celebrationEffect: String?
        get() = preferences.getString(CELEBRATION_EFFECT, null)
        set(value) { preferences.edit().putString(CELEBRATION_EFFECT, value).apply() }

    /** The latest budget month (YYYY-MM) a budget was open in, so the end of a month is noticed once. */
    fun lastSeenMonth(budgetId: String): String? = preferences.getString("$LAST_SEEN_MONTH@$budgetId", null)

    fun setLastSeenMonth(budgetId: String, month: String) {
        preferences.edit().putString("$LAST_SEEN_MONTH@$budgetId", month).apply()
    }

    /** Whether a supporter wants the greeting strip and Home card (Play build); on until they turn it off. */
    var greetingEnabled: Boolean
        get() = preferences.getBoolean(GREETING_ENABLED, true)
        set(value) { preferences.edit().putBoolean(GREETING_ENABLED, value).apply() }

    /** The optional name in the greeting, device-local; at most 24 characters, trimmed. Empty means no name. */
    var greetingNickname: String
        get() = (preferences.getString(GREETING_NICKNAME, null) ?: "").trim()
        set(value) { preferences.edit().putString(GREETING_NICKNAME, value.take(GREETING_NICKNAME_MAX)).apply() }

    /** The device-local date (yyyy-MM-dd) the start-page greeting strip last appeared, or null. */
    var greetingStripLastShown: String?
        get() = preferences.getString(GREETING_STRIP_LAST_SHOWN, null)
        set(value) { preferences.edit().putString(GREETING_STRIP_LAST_SHOWN, value).apply() }

    /** Calls [onChange] whenever the greeting toggle or nickname changes. Returns how to stop. */
    fun observeGreeting(onChange: () -> Unit): () -> Unit {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == GREETING_ENABLED || key == GREETING_NICKNAME) onChange()
        }
        preferences.registerOnSharedPreferenceChangeListener(listener)
        return { preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    var startPage: String
        get() {
            val stored = preferences.getString(START_PAGE, "Budget") ?: "Budget"
            val migrated = when (stored) {
                LEGACY_MORE_PAGE -> MANAGE_PAGE
                LEGACY_REPORTS_PAGE -> HOME_PAGE
                else -> stored
            }
            if (migrated == stored) return stored
            preferences.edit().putString(START_PAGE, migrated).apply()
            return migrated
        }
        set(value) {
            preferences.edit().putString(
                START_PAGE,
                when (value) {
                    LEGACY_MORE_PAGE -> MANAGE_PAGE
                    LEGACY_REPORTS_PAGE -> HOME_PAGE
                    else -> value
                },
            ).apply()
        }

    var defaultAccount: String?
        get() = preferences.getString(DEFAULT_ACCOUNT, null)
        set(value) { preferences.edit().apply {
            if (value == null) remove(DEFAULT_ACCOUNT) else putString(DEFAULT_ACCOUNT, value)
        }.apply() }

    var groupTransactionsByDate: Boolean
        get() = preferences.getBoolean(GROUP_TRANSACTIONS_BY_DATE, true)
        set(value) { preferences.edit().putBoolean(GROUP_TRANSACTIONS_BY_DATE, value).apply() }

    /** Stored [com.azimulkabir.actua.ui.transactions.TransactionSwipeAction] key for swiping a transaction row right. */
    var transactionSwipeRight: String
        get() = preferences.getString(TRANSACTION_SWIPE_RIGHT, "edit") ?: "edit"
        set(value) { preferences.edit().putString(TRANSACTION_SWIPE_RIGHT, value).apply() }

    /** Stored action key for swiping a transaction row left. */
    var transactionSwipeLeft: String
        get() = preferences.getString(TRANSACTION_SWIPE_LEFT, "categorize") ?: "categorize"
        set(value) { preferences.edit().putString(TRANSACTION_SWIPE_LEFT, value).apply() }

    /** Stored [com.azimulkabir.actua.ui.budget.BudgetSwipeAction] key for swiping a budget category row right. */
    var budgetSwipeRight: String
        get() = budgetSwipe(BUDGET_SWIPE_RIGHT, "move_money")
        set(value) { preferences.edit().putString(BUDGET_SWIPE_RIGHT, value).apply() }

    var budgetSwipeLeft: String
        get() = budgetSwipe(BUDGET_SWIPE_LEFT, "add_transaction")
        set(value) { preferences.edit().putString(BUDGET_SWIPE_LEFT, value).apply() }

    /** Someone who turned the single swipe setting off keeps both directions off. */
    private fun budgetSwipe(key: String, default: String): String =
        preferences.getString(key, null)
            ?: if (preferences.getString(BUDGET_CATEGORY_SWIPE, null) == "none") "none" else default

    var showAccountsMonthlySummary: Boolean
        get() = preferences.getBoolean(SHOW_ACCOUNTS_MONTHLY_SUMMARY, true)
        set(value) { preferences.edit().putBoolean(SHOW_ACCOUNTS_MONTHLY_SUMMARY, value).apply() }

    /** Whether account displays show the chosen emoji or an account type icon. */
    var showAccountTypeIcons: Boolean
        get() = preferences.getBoolean(SHOW_ACCOUNT_TYPE_ICONS, true)
        set(value) { preferences.edit().putBoolean(SHOW_ACCOUNT_TYPE_ICONS, value).apply() }

    var showAccountTypeLabels: Boolean
        get() = preferences.getBoolean(SHOW_ACCOUNT_TYPE_LABELS, true)
        set(value) { preferences.edit().putBoolean(SHOW_ACCOUNT_TYPE_LABELS, value).apply() }

    /** Whether a new transaction starts with the date of the last one added; off starts at today. */
    var keepLastTransactionDate: Boolean
        get() = preferences.getBoolean(KEEP_LAST_TRANSACTION_DATE, false)
        set(value) { preferences.edit().putBoolean(KEEP_LAST_TRANSACTION_DATE, value).apply() }

    /** Whether a pill briefly shows how a transaction change moved its category balance. */
    var showBalanceImpact: Boolean
        get() = preferences.getBoolean(SHOW_BALANCE_IMPACT, true)
        set(value) { preferences.edit().putBoolean(SHOW_BALANCE_IMPACT, value).apply() }

    /** Whether "Keep the receipt photo" starts on after a scan; it can still be turned off per transaction. */
    var keepReceiptPhotos: Boolean
        get() = preferences.getBoolean(KEEP_RECEIPT_PHOTOS, false)
        set(value) { preferences.edit().putBoolean(KEEP_RECEIPT_PHOTOS, value).apply() }

    /** Whether Add and Edit transaction leave out the − or + in front of the amount; only the Expressive design reads it. */
    var hideAmountSign: Boolean
        get() = preferences.getBoolean(HIDE_AMOUNT_SIGN, false)
        set(value) { preferences.edit().putBoolean(HIDE_AMOUNT_SIGN, value).apply() }

    var conventionalAmountEntry: Boolean
        get() = syncedSwitch(CONVENTIONAL_AMOUNT_ENTRY, false)
        set(value) { preferences.edit().putBoolean(syncedSwitchKey(CONVENTIONAL_AMOUNT_ENTRY), value).apply() }

    var useRegularBottomBar: Boolean
        get() = preferences.getBoolean(USE_REGULAR_BOTTOM_BAR, false)
        set(value) { preferences.edit().putBoolean(USE_REGULAR_BOTTOM_BAR, value).apply() }

    /** Whether the floating tab bar slides away while scrolling down; off by default. */
    var hideTabBarOnScroll: Boolean
        get() = preferences.getBoolean(HIDE_TAB_BAR_ON_SCROLL, false)
        set(value) { preferences.edit().putBoolean(HIDE_TAB_BAR_ON_SCROLL, value).apply() }

    /** Whether the floating Transaction button sits on the left; on the right by default. */
    var transactionButtonOnLeft: Boolean
        get() = preferences.getBoolean(TRANSACTION_BUTTON_ON_LEFT, false)
        set(value) { preferences.edit().putBoolean(TRANSACTION_BUTTON_ON_LEFT, value).apply() }

    /**
     * Whether the floating tab bar and Transaction button blur what scrolls under them (Android 12 and newer); on by
     * default. Off, both are opaque and nothing redraws the blur on each scroll frame.
     */
    var blurTabBar: Boolean
        get() = preferences.getBoolean(BLUR_TAB_BAR, true)
        set(value) { preferences.edit().putBoolean(BLUR_TAB_BAR, value).apply() }

    var showBottomNavigationLabels: Boolean
        get() = preferences.getBoolean(SHOW_BOTTOM_NAVIGATION_LABELS, true)
        set(value) { preferences.edit().putBoolean(SHOW_BOTTOM_NAVIGATION_LABELS, value).apply() }

    var showCurrentBalanceSummary: Boolean
        get() = preferences.getBoolean(SHOW_CURRENT_BALANCE_SUMMARY, true)
        set(value) { preferences.edit().putBoolean(SHOW_CURRENT_BALANCE_SUMMARY, value).apply() }

    var showRunningBalance: Boolean
        get() = syncedSwitch(SHOW_RUNNING_BALANCE, false)
        set(value) { preferences.edit().putBoolean(syncedSwitchKey(SHOW_RUNNING_BALANCE), value).apply() }

    var showNotes: Boolean
        get() = preferences.getBoolean(SHOW_NOTES, true)
        set(value) { preferences.edit().putBoolean(SHOW_NOTES, value).apply() }

    var hideIncomeGroupInBudget: Boolean
        get() = syncedSwitch(HIDE_INCOME_GROUP_IN_BUDGET, false)
        set(value) { preferences.edit().putBoolean(syncedSwitchKey(HIDE_INCOME_GROUP_IN_BUDGET), value).apply() }

    var showUpcomingTransactions: Boolean
        get() = preferences.getBoolean(SHOW_UPCOMING_TRANSACTIONS, true)
        set(value) { preferences.edit().putBoolean(SHOW_UPCOMING_TRANSACTIONS, value).apply() }

    /**
     * Whether the calculator keypad and pull to refresh give a tap of haptic feedback (upstream #9382); on by
     * default. The system's touch feedback setting still applies on top. Device-local, never synced.
     */
    var hapticsEnabled: Boolean
        get() = preferences.getBoolean(HAPTICS_ENABLED, true)
        set(value) { preferences.edit().putBoolean(HAPTICS_ENABLED, value).apply() }

    /** Digit layout of the amount keypad: calculator (7-8-9 on top, the default) or phone (1-2-3 on top). Device-local, never synced. */
    var keypadLayout: KeypadLayout
        get() = KeypadLayout.fromStored(preferences.getString(KEYPAD_LAYOUT, null))
        set(value) { preferences.edit().putString(KEYPAD_LAYOUT, value.stored).apply() }

    /** Upstream's device-local `reportsViewSummary`: show custom reports' total and average. Never synced. */
    var showReportSummary: Boolean
        get() = preferences.getBoolean(SHOW_REPORT_SUMMARY, false)
        set(value) { preferences.edit().putBoolean(SHOW_REPORT_SUMMARY, value).apply() }

    /** Leave transfers to and from off-budget accounts out of Income Breakdown's spending. Device-local, never synced. */
    var incomeBreakdownLeavesOutTransfers: Boolean
        get() = preferences.getBoolean(INCOME_BREAKDOWN_LEAVES_OUT_TRANSFERS, false)
        set(value) { preferences.edit().putBoolean(INCOME_BREAKDOWN_LEAVES_OUT_TRANSFERS, value).apply() }

    /** What the Reports tab shows on this device: Insights, or Actual's synced dashboards. Never synced. */
    var reportsShowInsights: Boolean
        get() = preferences.getBoolean(REPORTS_SHOW_INSIGHTS, false)
        set(value) { preferences.edit().putBoolean(REPORTS_SHOW_INSIGHTS, value).apply() }

    /**
     * The accounts Insights counts on this device: an account ID, `all`, or null for the budget accounts. Kept per
     * budget, as account IDs are. Never synced.
     */
    var insightsAccounts: String?
        get() = preferences.getString(insightsAccountsKey(), null)
        set(value) {
            preferences.edit().apply {
                if (value == null) remove(insightsAccountsKey()) else putString(insightsAccountsKey(), value)
            }.apply()
        }

    private fun insightsAccountsKey(): String = activeBudget.budgetId?.let { "$INSIGHTS_ACCOUNTS@$it" } ?: INSIGHTS_ACCOUNTS

    private companion object {
        // Legacy on/off keys, read only to migrate into the modes below.
        const val HIDE_DECIMAL_PLACES = "hide_decimal_places"
        const val DECIMAL_PLACES_MODE = "decimal_places_mode"
        const val PRIVACY_MODE = "privacy_mode"
        const val CURRENCY_CODE = "currency_code"
        const val CURRENCY_SYMBOL_ONLY = "currency_symbol_only"
        const val CURRENCY_SYMBOL_POSITION = "currency_symbol_position"
        const val CURRENCY_SYMBOL_SPACING = "currency_symbol_spacing"
        const val DATE_FORMAT = "date_format"
        const val NUMBER_FORMAT = "number_format"
        val FORMAT_KEYS = listOf(
            "decimal_places_mode", "currency_code", "currency_symbol_only", "currency_symbol_position",
            "currency_symbol_spacing", "date_format", "number_format",
        )
        const val SHOW_HIDDEN_CATEGORIES = "show_hidden_categories"
        const val SHOW_SPENT_COLUMN = "show_spent_column"
        const val SHOW_BUDGET_PROGRESS_BARS = "show_budget_progress_bars"
        const val SHOW_CATEGORY_STATUS_DOTS = "show_category_status_dots"
        const val COLOR_BUDGETED_AMOUNTS = "color_budgeted_amounts"
        const val BUDGET_VIEW = "budget_view"
        const val SHOW_BUDGET_OVERVIEW = "show_budget_overview"
        const val SHOW_OVERSPENT_WARNING = "show_overspent_warning"
        const val SHOW_GROUP_TOTALS = "show_group_totals"
        const val SHOW_BALANCE_PILLS = "show_balance_pills"
        const val SHOW_CATEGORY_ICONS = "show_category_icons"
        const val SHOW_GOAL_ICONS = "show_goal_icons"
        /** Budget switches that start differently on a new install than on an app that is updated. */
        val NEW_INSTALL_DEFAULTS = mapOf(
            SHOW_CATEGORY_STATUS_DOTS to false,
            SHOW_BALANCE_PILLS to false,
            SHOW_GOAL_ICONS to false,
            SHOW_CATEGORY_ICONS to true,
        )
        const val FLAT_BUDGET_TABLE = "flat_budget_table"
        const val HIDE_FULLY_SPENT_CATEGORIES = "hide_fully_spent_categories"
        const val BUDGET_CATEGORY_VIEW = "budget_category_view"
        const val SHOW_CATEGORY_FILTERS = "show_category_filters"
        const val FAVORITES_ONLY = "favorites_only"
        const val HIDE_BALANCES = "hide_balances"
        const val APPEARANCE = "appearance"
        const val LAYOUT_STYLE = "layout_style"
        const val DISPLAY_SIZE = "display_size"
        const val DESIGN_STYLE = "design_style"
        const val USE_DYNAMIC_COLOR = "use_dynamic_color"
        const val ACCENT = "accent"
        const val CUSTOM_ACCENT_COLOR = "custom_accent_color"
        const val CATPPUCCIN_ENABLED = "catppuccin_enabled"
        const val CATPPUCCIN_DARK_FLAVOR = "catppuccin_dark_flavor"
        const val CATPPUCCIN_ACCENT = "catppuccin_accent"
        const val APP_THEME = "app_theme"
        const val APP_FONT = "app_font"
        const val SAVED_LOOKS = "saved_looks"
        const val SUPPORTER_BADGE = "supporter_badge"
        const val HEADER_ART = "header_art"
        val THEME_KEYS = setOf(APP_THEME, CATPPUCCIN_ENABLED, CATPPUCCIN_DARK_FLAVOR, CATPPUCCIN_ACCENT)
        const val WIDGET_STYLE = "widget_style"
        const val WIDGET_CORNER_RADIUS = "widget_corner_radius"
        const val WIDGET_OPACITY = "widget_opacity"
        const val CELEBRATIONS = "celebrations"
        const val CELEBRATION_PREFIX = "celebration_on_"
        const val CELEBRATION_EFFECT = "celebration_effect"
        const val LAST_SEEN_MONTH = "celebration_last_seen_month"
        const val GREETING_ENABLED = "greeting_enabled"
        const val GREETING_NICKNAME = "greeting_nickname"
        const val GREETING_STRIP_LAST_SHOWN = "greeting_strip_last_shown"
        const val GREETING_NICKNAME_MAX = 24
        const val START_PAGE = "start_page"
        const val LEGACY_MORE_PAGE = "More"
        const val LEGACY_REPORTS_PAGE = "Reports"
        const val MANAGE_PAGE = "Manage"
        const val HOME_PAGE = "Home"
        const val DEFAULT_ACCOUNT = "default_account"
        const val GROUP_TRANSACTIONS_BY_DATE = "group_transactions_by_date"
        const val TRANSACTION_SWIPE_RIGHT = "transaction_swipe_right"
        const val TRANSACTION_SWIPE_LEFT = "transaction_swipe_left"
        const val BUDGET_CATEGORY_SWIPE = "budget_category_swipe"
        const val BUDGET_SWIPE_RIGHT = "budget_swipe_right"
        const val BUDGET_SWIPE_LEFT = "budget_swipe_left"
        const val SHOW_ACCOUNTS_MONTHLY_SUMMARY = "show_accounts_monthly_summary"
        const val SHOW_ACCOUNT_TYPE_LABELS = "show_account_type_labels"
        const val SHOW_ACCOUNT_TYPE_ICONS = "show_account_type_icons"
        const val CONVENTIONAL_AMOUNT_ENTRY = "conventional_amount_entry"
        const val HIDE_AMOUNT_SIGN = "hide_amount_sign"
        const val KEEP_LAST_TRANSACTION_DATE = "keep_last_transaction_date"
        const val SHOW_BALANCE_IMPACT = "show_balance_impact"
        const val KEEP_RECEIPT_PHOTOS = "keep_receipt_photos"
        const val SHOW_BOTTOM_NAVIGATION_LABELS = "show_bottom_navigation_labels"
        const val HIDE_TAB_BAR_ON_SCROLL = "hide_tab_bar_on_scroll"
        const val TRANSACTION_BUTTON_ON_LEFT = "transaction_button_on_left"
        const val USE_REGULAR_BOTTOM_BAR = "use_regular_bottom_bar"
        const val BLUR_TAB_BAR = "blur_tab_bar"
        const val SHOW_CURRENT_BALANCE_SUMMARY = "show_current_balance_summary"
        const val SHOW_RUNNING_BALANCE = "show_running_balance"
        const val SHOW_NOTES = "show_notes"
        const val HIDE_INCOME_GROUP_IN_BUDGET = "hide_income_group_in_budget"
        const val SHOW_UPCOMING_TRANSACTIONS = "show_upcoming_transactions"
        const val SHOW_REPORT_SUMMARY = "show_report_summary"
        const val INCOME_BREAKDOWN_LEAVES_OUT_TRANSFERS = "income_breakdown_leaves_out_transfers"
        const val REPORTS_SHOW_INSIGHTS = "reports_show_insights"
        const val INSIGHTS_ACCOUNTS = "insights_accounts"
        const val HAPTICS_ENABLED = "haptics_enabled"
        const val KEYPAD_LAYOUT = "keypad_layout"
    }
}
