package com.azimulkabir.actua

import com.azimulkabir.actua.billing.refreshSupporterPerksIfDue
import com.azimulkabir.actua.billing.supporterPerksAvailable
import com.azimulkabir.actua.data.bank.BankAuthReturn
import com.azimulkabir.actua.data.navigation.DeepLink
import com.azimulkabir.actua.data.preferences.AppIcons
import com.azimulkabir.actua.billing.registerSupporterExtras
import com.azimulkabir.actua.data.preferences.ScreenPrivacyPreferences
import com.azimulkabir.actua.data.importing.SharedStatementIntent
import com.azimulkabir.actua.ui.lock.AppLock
import com.azimulkabir.actua.data.security.AppLockPreferences
import com.azimulkabir.actua.ui.lock.AppLockGate
import com.azimulkabir.actua.data.diagnostics.DiagnosticsLog
import com.azimulkabir.actua.data.voice.SpeechInput
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.azimulkabir.actua.ui.navigation.AppNavigation
import com.azimulkabir.actua.ui.celebrations.CelebrationHost
import com.azimulkabir.actua.ui.theme.ActuaLayoutShapes
import com.azimulkabir.actua.ui.theme.DesignStyleState
import com.azimulkabir.actua.ui.theme.LayoutStyleState
import com.azimulkabir.actua.ui.theme.LocalDesignStyleState
import com.azimulkabir.actua.ui.theme.LocalLayoutStyle
import com.azimulkabir.actua.ui.theme.LocalLayoutStyleState
import com.azimulkabir.actua.ui.budget.BudgetSwipeState
import com.azimulkabir.actua.ui.budget.LocalBudgetSwipeState
import com.azimulkabir.actua.ui.theme.AppLook
import com.azimulkabir.actua.ui.theme.LookTrial
import com.azimulkabir.actua.ui.theme.LookTrials
import com.azimulkabir.actua.ui.theme.ActuaTheme
import com.azimulkabir.actua.ui.theme.CategoryStatusColorState
import com.azimulkabir.actua.ui.theme.LocalCategoryStatusColors
import com.azimulkabir.actua.data.sync.ActualSyncScheduler
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.data.preferences.withDisplaySize
import com.azimulkabir.actua.data.notifications.CapturedTransactionNotifications
import com.azimulkabir.actua.data.notifications.CreditCardDueLaunch
import com.azimulkabir.actua.data.notifications.CreditCardDueNotificationScheduler
import com.azimulkabir.actua.data.notifications.ReceiptReminderLaunch
import com.azimulkabir.actua.data.notifications.ScheduleReminderLaunch
import com.azimulkabir.actua.data.notifications.SubscriptionNotifications
import com.azimulkabir.actua.widget.WidgetActions
import com.azimulkabir.actua.widget.WidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

data class AppLaunchRequest(val action: String, val target: String?, val nonce: Long = System.nanoTime())
const val SHARED_IMPORT_ACTION = "com.azimulkabir.actua.IMPORT_SHARED_TEXT"
const val SHARED_IMPORT_FILE_ACTION = "com.azimulkabir.actua.IMPORT_SHARED_FILE"
const val SHARED_RECEIPT_IMAGE_ACTION = "com.azimulkabir.actua.SCAN_SHARED_IMAGE"
/** What the user said after "Say it"; only this activity sends it, never an outside intent. */
const val SPOKEN_TRANSACTION_ACTION = "com.azimulkabir.actua.SPOKEN_TRANSACTION"

class MainActivity : AppCompatActivity() {
    private var foregroundGeneration by mutableIntStateOf(0)
    private var launchRequest by mutableStateOf<AppLaunchRequest?>(null)

    // Kept by the activity rather than the screen, so what was said survives the app lock coming on in between.
    private val speech = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        SpeechInput.heard(result.resultCode, result.data)?.let {
            launchRequest = AppLaunchRequest(SPOKEN_TRANSACTION_ACTION, it)
        }
    }

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.withDisplaySize())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ScreenPrivacyPreferences.apply(this)
        DiagnosticsLog.attach(this)
        if (savedInstanceState == null) DiagnosticsLog.appLaunched()
        // A recreated activity (rotation, theme change) still holds the original share intent; only
        // a fresh launch may start a file import, or the same statement would open again.
        launchRequest = intent.toLaunchRequest(allowSharedFile = savedInstanceState == null)
        // Decide before the first frame so a locked app never draws budget content, not even briefly.
        refreshAppLock()
        enableEdgeToEdge()
        applyThemeWindowBackground()
        setContent {
            var appearance by remember { mutableStateOf(DisplayPreferences(this).appearance) }
            var useDynamicColor by remember { mutableStateOf(DisplayPreferences(this).useDynamicColor) }
            val categoryStatusColorState = remember { CategoryStatusColorState(this) }
            val layoutStyleState = remember { LayoutStyleState(this) }
            val designStyleState = remember { DesignStyleState(this) }
            val budgetSwipeState = remember { BudgetSwipeState(this) }
            var ownLook by remember { mutableStateOf(AppLook.own(this)) }
            // A locked look being tried covers the user's own, Material You included, without changing it.
            val trial by LookTrial.state.collectAsState()
            val tried = (trial as? LookTrials.State.Running)?.choice
            // Follows the preferences and the supporter status, so a pick on the Settings page, or support
            // lapsing or returning, applies right away without recreating the activity.
            DisposableEffect(Unit) {
                onDispose(AppLook.observe(this@MainActivity) {
                    ownLook = AppLook.own(this@MainActivity)
                    useDynamicColor = DisplayPreferences(this@MainActivity).useDynamicColor
                })
            }
            ActuaTheme(
                appearance = appearance,
                dynamicColor = tried?.materialYou ?: useDynamicColor,
                look = tried?.appLook() ?: ownLook,
                design = designStyleState.style,
            ) {
                AppLockGate(locked = AppLock.locked, onUnlocked = AppLock::unlock) {
                    CompositionLocalProvider(
                        LocalCategoryStatusColors provides categoryStatusColorState,
                        LocalLayoutStyleState provides layoutStyleState,
                        LocalDesignStyleState provides designStyleState,
                        LocalBudgetSwipeState provides budgetSwipeState,
                        LocalLayoutStyle provides layoutStyleState.style,
                    ) {
                        ActuaLayoutShapes {
                        CelebrationHost {
                            AppNavigation(
                                modifier = Modifier.fillMaxSize(),
                                foregroundGeneration = foregroundGeneration,
                                launchRequest = launchRequest,
                                onLaunchRequestConsumed = { launchRequest = null },
                                onSayIt = ::openSpeechInput,
                                onAppearanceChange = { appearance = it },
                                onUseDynamicColorChange = { useDynamicColor = it },
                            )
                        }
                        }
                    }
                }
            }
        }
        // Both operations can initialise WorkManager, and refreshing card reminders opens the
        // selected SQLite budget. They maintain background work only, so never make the first
        // Compose frame wait for them. The app-open sync in AppNavigation refreshes reminders
        // again after it has incorporated server changes.
        registerSupporterExtras(applicationContext)
        if (savedInstanceState == null) lifecycleScope.launch { refreshSupporterPerksIfDue(applicationContext) }
        lifecycleScope.launch(Dispatchers.IO) {
            ActualSyncScheduler.schedulePeriodic(applicationContext)
            CreditCardDueNotificationScheduler.refresh(applicationContext)
        }
    }

    override fun onStart() {
        super.onStart()
        refreshAppLock()
        LookTrial.expireIfDue()
        foregroundGeneration += 1
        // Looking up widget instances crosses Binder. Keep it off the input/render thread just
        // like the per-widget database reads triggered by the resulting broadcast.
        lifecycleScope.launch(Dispatchers.IO) {
            WidgetUpdater.requestAll(applicationContext)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        launchRequest = intent.toLaunchRequest()
    }

    /** Opens the phone's speech screen; false when the phone has none. */
    private fun openSpeechInput(): Boolean {
        // A recreated activity reads its intent again, and must not start listening again.
        setIntent(Intent(this, MainActivity::class.java).setAction(Intent.ACTION_MAIN))
        return try {
            speech.launch(SpeechInput.intent(this))
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            // Some phones keep a speech screen that other apps may not open.
            false
        }
    }

    override fun onStop() {
        super.onStop()
        // A rotation or theme change stops the activity too, but the user hasn't left the app.
        if (!isChangingConfigurations) AppLock.onBackground()
        if (!isChangingConfigurations) ActualSyncScheduler.scheduleLocalBackup(this)
        // Switching the launcher icon closes the app, so a chosen icon is applied only as it leaves.
        if (!isChangingConfigurations && supporterPerksAvailable()) AppIcons(this).applyPending()
    }

    override fun onDestroy() {
        // Closing Actua ends a look trial even if the process stays around.
        if (isFinishing) LookTrial.stop()
        super.onDestroy()
    }

    private fun refreshAppLock() {
        val preferences = AppLockPreferences(this)
        AppLock.onForeground(preferences.enabled, preferences.timeout)
    }

    private fun Intent.toLaunchRequest(allowSharedFile: Boolean = true): AppLaunchRequest? = action?.takeIf {
        it.startsWith("com.azimulkabir.actua.widget.")
    }?.let { AppLaunchRequest(it, getStringExtra(WidgetActions.EXTRA_TARGET)) }
        ?: takeIf { action == CreditCardDueLaunch.ACTION }
            ?.let { AppLaunchRequest(CreditCardDueLaunch.ACTION, getStringExtra(CreditCardDueLaunch.EXTRA_ACCOUNT_ID)) }
        ?: takeIf { action == ScheduleReminderLaunch.ACTION }
            ?.let { AppLaunchRequest(ScheduleReminderLaunch.ACTION, getStringExtra(ScheduleReminderLaunch.EXTRA_SCHEDULE_ID)) }
        ?: takeIf { action == ReceiptReminderLaunch.ACTION }
            ?.let { AppLaunchRequest(ReceiptReminderLaunch.ACTION, getStringExtra(ReceiptReminderLaunch.EXTRA_TARGET)) }
        ?: action?.takeIf {
            it == CapturedTransactionNotifications.ACTION_REVIEW ||
                it == CapturedTransactionNotifications.ACTION_VIEW_TRANSACTIONS ||
                it == SubscriptionNotifications.ACTION_OPEN
        }?.let { AppLaunchRequest(it, null) }
        ?: takeIf { action == Intent.ACTION_VIEW && BankAuthReturn.isReturnLink(data) }
            ?.let { AppLaunchRequest(BankAuthReturn.ACTION, null) }
        ?: takeIf { action == Intent.ACTION_VIEW }?.dataString?.takeIf { DeepLink.parse(it) != null }
            ?.let { AppLaunchRequest(DeepLink.ACTION, it) }
        ?: takeIf { action == Intent.ACTION_SEND && type?.startsWith("text/") == true }
            ?.getStringExtra(Intent.EXTRA_TEXT)?.takeIf(String::isNotBlank)
            ?.let { AppLaunchRequest(SHARED_IMPORT_ACTION, it) }
        // Navigation offers statement import for supported shared images when AI is enabled.
        ?: takeIf { allowSharedFile && SharedStatementIntent.isImage(this) }?.let(SharedStatementIntent::fileUri)
            ?.let { AppLaunchRequest(SHARED_RECEIPT_IMAGE_ACTION, it.toString()) }
        ?: takeIf { allowSharedFile }?.let(SharedStatementIntent::fileUri)
            ?.let { AppLaunchRequest(SHARED_IMPORT_FILE_ACTION, it.toString()) }

    /**
     * The window shows behind the first frame, so with a full theme on it takes that theme's background right
     * away instead of the default one (the theme sets it again once Compose is running).
     */
    private fun applyThemeWindowBackground() {
        val theme = AppLook.applied(this).theme ?: return
        val display = DisplayPreferences(this)
        val dark = when (display.appearance) {
            "Dark" -> true
            "Light" -> false
            else -> resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK ==
                android.content.res.Configuration.UI_MODE_NIGHT_YES
        }
        window.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable(theme.colorScheme(dark).background.toArgb()),
        )
    }
}
