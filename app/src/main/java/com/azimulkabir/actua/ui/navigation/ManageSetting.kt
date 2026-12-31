package com.azimulkabir.actua.ui.navigation

import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.preferences.SupporterPerks
import com.azimulkabir.actua.review.appReviewAvailable
import com.azimulkabir.actua.ui.settings.SettingsPage
import com.azimulkabir.actua.ui.theme.isExpressive

/** What a [ManageSetting] needs before its page shows it. */
internal enum class SettingNeeds { Nothing, OpenBudget, DynamicColor, TabBarBlur, Supporter, PlayReview, NewDesign }

/**
 * The single settings that Manage search and Global Search find, each on the [page] of Manage that has it. A null
 * [page] is Manage itself. [settings] or [detail] is the setting's own page, when it has one.
 *
 * A setting that only shows once another one on its page is on is listed all the same: the page says what to turn on.
 */
internal enum class ManageSetting(
    val page: ManagePage?,
    @param:StringRes val title: Int,
    @param:StringRes val description: Int? = null,
    val settings: SettingsPage? = null,
    val detail: DetailDestination? = null,
    val needs: SettingNeeds = SettingNeeds.Nothing,
) {
    Haptics(null, R.string.settings_haptics, R.string.settings_haptics_description),

    CustomHeaders(ManagePage.Connection, R.string.custom_http_headers, R.string.custom_headers_description),
    ClientCertificate(ManagePage.Connection, R.string.client_certificate),
    ServerUrl(ManagePage.Connection, R.string.server_url),
    Backups(ManagePage.Connection, R.string.backups_title, R.string.private_backups_description),
    DriveBackup(ManagePage.Connection, R.string.drive_backup_section),
    WebDavBackup(ManagePage.Connection, R.string.webdav_backup_section),
    SettingsBackup(ManagePage.Connection, R.string.settings_backup_section, R.string.settings_backup_description),

    SyncBanksOnOpen(ManagePage.BankSync, R.string.fs_bank_sync_on_open, R.string.fs_bank_sync_on_open_desc),
    SimpleFin(ManagePage.BankSync, R.string.fs_provider_simplefin),
    GoCardless(ManagePage.BankSync, R.string.fs_provider_gocardless),
    EnableBanking(ManagePage.BankSync, R.string.fs_provider_enable_banking),
    PluggyAi(ManagePage.BankSync, R.string.fs_provider_pluggyai),
    Akahu(ManagePage.BankSync, R.string.fs_provider_akahu),

    CreditCards(ManagePage.CreditCardsLoans, R.string.settings_credit_cards, R.string.settings_credit_cards_description, detail = DetailDestination.CreditCards),
    Loans(ManagePage.CreditCardsLoans, R.string.settings_loans, R.string.settings_loans_description, detail = DetailDestination.Loans),

    AiProvider(ManagePage.Assistant, R.string.receipt_ai_provider),
    AiModel(ManagePage.Assistant, R.string.receipt_ai_model),
    AiKey(ManagePage.Assistant, R.string.receipt_ai_key),
    AiBaseUrl(ManagePage.Assistant, R.string.receipt_ai_base_url),
    AiTextOnly(ManagePage.Assistant, R.string.receipt_ai_text_only, R.string.receipt_ai_text_only_hint),

    CaptureNotifications(ManagePage.Import, R.string.capture_bank_notifications),
    NotifyCaptures(ManagePage.Import, R.string.notify_about_captures, R.string.notify_captures_caption),
    NotificationApps(ManagePage.Import, R.string.notification_apps),
    LeavePayeeEmpty(ManagePage.Import, R.string.leave_unknown_payee_empty, R.string.leave_unknown_payee_empty_caption),
    LeaveNotesEmpty(ManagePage.Import, R.string.leave_notes_empty, R.string.leave_notes_empty_caption),
    KeywordsInsideWords(ManagePage.Import, R.string.capture_pattern_substring_keywords, R.string.capture_pattern_substring_caption),
    DebitKeywords(ManagePage.Import, R.string.debit_keywords),
    CreditKeywords(ManagePage.Import, R.string.credit_keywords),
    CapturePatterns(ManagePage.Import, R.string.capture_patterns_title),
    AutomationApps(ManagePage.Import, R.string.accept_from_automation_apps),

    NewDesign(ManagePage.Appearance, R.string.settings_new_design, R.string.settings_new_design_description),
    LayoutStyle(ManagePage.Appearance, R.string.settings_layout_style, R.string.settings_layout_style_description),
    DisplaySize(ManagePage.Appearance, R.string.settings_display_size, R.string.settings_display_size_description),
    ThemeMode(ManagePage.Appearance, R.string.settings_theme_mode),
    MaterialYou(ManagePage.Appearance, R.string.settings_material_you_colors, R.string.settings_material_you_colors_description, needs = SettingNeeds.DynamicColor),
    AccentColor(ManagePage.Appearance, R.string.settings_accent_color, settings = SettingsPage.AccentPicker),
    Font(ManagePage.Appearance, R.string.settings_font, settings = SettingsPage.FontPicker),
    Keypad(ManagePage.Appearance, R.string.settings_keypad_layout),
    ReportsTab(ManagePage.Appearance, R.string.insights_settings_reports_tab),
    StartPage(ManagePage.Appearance, R.string.settings_start_page),
    TabLabels(ManagePage.Appearance, R.string.settings_bottom_navigation_labels),
    TabBarStyle(ManagePage.Appearance, R.string.settings_bottom_bar_style),
    HideTabBar(ManagePage.Appearance, R.string.settings_hide_tab_bar_on_scroll, R.string.settings_hide_tab_bar_on_scroll_description),
    BlurTabBar(ManagePage.Appearance, R.string.settings_blur_tab_bar, R.string.settings_blur_tab_bar_description, needs = SettingNeeds.TabBarBlur),
    TransactionButton(ManagePage.Appearance, R.string.settings_transaction_button_position),
    CustomizeTabBar(ManagePage.Appearance, R.string.settings_tab_bar, R.string.settings_tab_bar_description, detail = DetailDestination.CustomizeTabBar),
    ColorBalances(ManagePage.Appearance, R.string.settings_color_balances, R.string.settings_color_balances_description),
    Notes(ManagePage.Appearance, R.string.settings_notes, R.string.settings_notes_description),
    AppIcon(ManagePage.Appearance, R.string.settings_app_icon, R.string.settings_app_icon_description, SettingsPage.AppIconPicker),
    WidgetStyle(ManagePage.Appearance, R.string.settings_widget_style, settings = SettingsPage.WidgetStylePicker),
    SavedLooks(ManagePage.Appearance, R.string.saved_looks, settings = SettingsPage.SavedLooks),
    HomeCard(ManagePage.Appearance, R.string.settings_home_card, settings = SettingsPage.HomeCardPicker),
    BadgeDesign(ManagePage.Appearance, R.string.settings_badge_design, settings = SettingsPage.Support),
    Greeting(ManagePage.Appearance, R.string.settings_greeting, R.string.settings_greeting_description),
    Nickname(ManagePage.Appearance, R.string.settings_greeting_nickname, R.string.settings_greeting_nickname_description),
    Celebrations(ManagePage.Appearance, R.string.settings_celebrations, R.string.settings_celebrations_summary),
    CelebrationEffect(ManagePage.Appearance, R.string.settings_celebration_effect, R.string.settings_celebration_effect_description, needs = SettingNeeds.Supporter),
    CelebrateReady(ManagePage.Appearance, R.string.settings_celebration_ready, R.string.settings_celebration_ready_description, needs = SettingNeeds.Supporter),
    CelebrateReconciled(ManagePage.Appearance, R.string.settings_celebration_reconciled, R.string.settings_celebration_reconciled_description, needs = SettingNeeds.Supporter),
    CelebrateGoal(ManagePage.Appearance, R.string.settings_celebration_goal, R.string.settings_celebration_goal_description, needs = SettingNeeds.Supporter),
    CelebrateDebt(ManagePage.Appearance, R.string.settings_celebration_debt, R.string.settings_celebration_debt_description, needs = SettingNeeds.Supporter),
    CelebrateMonth(ManagePage.Appearance, R.string.settings_celebration_month, R.string.settings_celebration_month_description, needs = SettingNeeds.Supporter),

    AppLanguage(ManagePage.Language, R.string.settings_language),
    Currency(ManagePage.Language, R.string.settings_currency),
    SymbolOnly(ManagePage.Language, R.string.settings_symbol_only, R.string.settings_symbol_only_description),
    SymbolPosition(ManagePage.Language, R.string.settings_symbol_position),
    SymbolSpacing(ManagePage.Language, R.string.settings_symbol_spacing),
    DateFormat(ManagePage.Language, R.string.settings_date_format),
    NumberFormat(ManagePage.Language, R.string.settings_number_format),
    DecimalPlaces(ManagePage.Language, R.string.settings_decimal_places, R.string.settings_decimal_places_hiding),

    DefaultAccount(ManagePage.Transactions, R.string.settings_default_account),
    GroupTransactions(ManagePage.Transactions, R.string.settings_group_transactions, R.string.settings_group_transactions_description),
    SwipeRight(ManagePage.Transactions, R.string.settings_swipe_right),
    SwipeLeft(ManagePage.Transactions, R.string.settings_swipe_left),
    BudgetSwipeRight(ManagePage.Transactions, R.string.settings_swipe_budget_right),
    BudgetSwipeLeft(ManagePage.Transactions, R.string.settings_swipe_budget_left),
    ConventionalAmounts(ManagePage.Transactions, R.string.settings_conventional_amount_entry, R.string.settings_conventional_amount_entry_description),
    HideAmountSign(ManagePage.Transactions, R.string.settings_hide_amount_sign, R.string.settings_hide_amount_sign_description, needs = SettingNeeds.NewDesign),
    KeepLastDate(ManagePage.Transactions, R.string.settings_keep_last_transaction_date, R.string.settings_keep_last_transaction_date_description),
    SyncTransferDate(ManagePage.Transactions, R.string.settings_sync_transfer_date, R.string.settings_sync_transfer_date_description, needs = SettingNeeds.OpenBudget),
    BalanceImpact(ManagePage.Transactions, R.string.settings_show_balance_impact, R.string.settings_show_balance_impact_description),
    AccountMonthlySummary(ManagePage.Transactions, R.string.settings_account_monthly_summary, R.string.settings_account_monthly_summary_description),
    CurrentBalanceSummary(ManagePage.Transactions, R.string.settings_current_balance_summary, R.string.settings_current_balance_summary_description),
    KeepReceiptPhotos(ManagePage.Transactions, R.string.settings_keep_receipt_photos, R.string.settings_keep_receipt_photos_description),
    ReceiptPhotoFolder(ManagePage.Transactions, R.string.receipt_folder_title),
    PaymentAccounts(ManagePage.Transactions, R.string.receipt_mappings_title, R.string.receipt_mappings_settings_description, detail = DetailDestination.ReceiptAccountMappings),

    MonthStart(ManagePage.Dates, R.string.home_summary_start_title),
    MonthStartAdjustment(ManagePage.Dates, R.string.home_summary_start_adjustment_title),
    WeekendDays(ManagePage.Dates, R.string.home_summary_weekend_title),
    BudgetFollowsMonthStart(ManagePage.Dates, R.string.budget_follows_month_start, needs = SettingNeeds.OpenBudget),
    Holidays(ManagePage.Dates, R.string.settings_holidays_row_title, settings = SettingsPage.Holidays),

    HideBalances(ManagePage.Privacy, R.string.settings_balances, R.string.settings_balances_hiding),
    AppLock(ManagePage.Privacy, R.string.settings_app_lock, R.string.settings_app_lock_description),
    AppLockTimeout(ManagePage.Privacy, R.string.settings_app_lock_timeout),
    HideWidgetAmounts(ManagePage.Privacy, R.string.settings_app_lock_hide_widget_amounts, R.string.settings_app_lock_hide_widget_amounts_description),
    HideInRecents(ManagePage.Privacy, R.string.settings_hide_in_recents, R.string.settings_hide_in_recents_description),
    RecordPayeeLocations(ManagePage.Privacy, R.string.settings_record_payee_locations),
    PayeeLocations(ManagePage.Privacy, R.string.settings_payee_locations, R.string.settings_payee_locations_description, detail = DetailDestination.PayeeLocations),

    GitHub(ManagePage.About, R.string.settings_actua_github),
    Website(ManagePage.About, R.string.settings_website),
    DeveloperWebsite(ManagePage.About, R.string.settings_developer_website),
    Faq(ManagePage.About, R.string.settings_faq, R.string.settings_faq_description),
    Discord(ManagePage.About, R.string.settings_join_discord, R.string.settings_join_discord_description),
    RateActua(ManagePage.About, R.string.settings_rate_actua, R.string.settings_rate_actua_description, needs = SettingNeeds.PlayReview),
    Contact(ManagePage.About, R.string.settings_contact),
    PrivacyPolicy(ManagePage.About, R.string.settings_privacy_policy, R.string.settings_privacy_policy_description),
    Terms(ManagePage.About, R.string.settings_terms_of_service, R.string.settings_terms_of_service_description),
    Diagnostics(ManagePage.About, R.string.settings_diagnostics, R.string.settings_diagnostics_description, SettingsPage.Diagnostics),
    ;

    /** What Global Search hands back for this setting; [ofSearchTarget] reads it. A page's target is its own name. */
    val searchTarget: String get() = SEARCH_PREFIX + name

    companion object {
        private const val SEARCH_PREFIX = "setting/"

        fun ofSearchTarget(target: String): ManageSetting? =
            if (target.startsWith(SEARCH_PREFIX)) valueOf(target.removePrefix(SEARCH_PREFIX)) else null
    }
}

/** The settings this phone, design and [budgetOpen] offer. */
@Composable
internal fun shownManageSettings(budgetOpen: Boolean = true): List<ManageSetting> {
    val context = LocalContext.current
    val expressive = isExpressive()
    return remember(context, expressive, budgetOpen) {
        val met = SettingNeeds.entries.filter { needs ->
            when (needs) {
                SettingNeeds.Nothing -> true
                SettingNeeds.OpenBudget -> budgetOpen
                SettingNeeds.DynamicColor -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                SettingNeeds.TabBarBlur -> BackdropBlurSupported && !expressive
                SettingNeeds.Supporter -> SupporterPerks(context).isSupporter
                SettingNeeds.PlayReview -> appReviewAvailable(context)
                SettingNeeds.NewDesign -> expressive
            }
        }
        ManageSetting.entries.filter { it.needs in met }
    }
}
