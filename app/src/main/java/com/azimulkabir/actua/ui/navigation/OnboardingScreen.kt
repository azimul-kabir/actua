package com.azimulkabir.actua.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.coerceAtLeast
import com.azimulkabir.actua.ui.components.ActuaButton as Button
import com.azimulkabir.actua.ui.components.ActuaLoading
import com.azimulkabir.actua.ui.components.ActuaTonalButton as FilledTonalButton
import androidx.compose.material3.Icon
import com.azimulkabir.actua.ui.components.ActuaIconButton as IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.budget.ActiveBudgetStore
import com.azimulkabir.actua.data.budget.BudgetFileManager
import com.azimulkabir.actua.data.budget.DemoBudgetManager
import com.azimulkabir.actua.ui.components.WelcomeBadge
import com.azimulkabir.actua.ui.settings.ConnectionScreen
import com.azimulkabir.actua.ui.theme.PillShape
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.actuaButtonShape
import com.azimulkabir.actua.ui.theme.actuaMotion
import com.azimulkabir.actua.ui.theme.isExpressive
import com.azimulkabir.actua.util.suspendRunCatching
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The steps of first-launch onboarding, in the order a new user meets them. */
internal enum class OnboardingStep { Welcome, GetStarted, Server, Restore }

/**
 * Shown in place of the main screens while no budget is open: an introduction, a choice between
 * the ways Actua can run: connect to an Actual Budget server, keep a standalone budget on this device,
 * restore or import a backup, or try the demo. Connecting continues into the server sign-in and the
 * server's budget list.
 */
@Composable
internal fun OnboardingScreen(
    onBeforeBudgetReplacement: () -> Unit,
    onBudgetInstalled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var step by rememberSaveable { mutableStateOf(OnboardingStep.Welcome) }
    OnboardingSteps(step, modifier) { shown, stepModifier -> when (shown) {
        OnboardingStep.Welcome -> OnboardingWelcome(
            onContinue = { step = OnboardingStep.GetStarted },
            modifier = stepModifier,
        )
        OnboardingStep.GetStarted -> OnboardingGetStarted(
            onConnect = { step = OnboardingStep.Server },
            onRestore = { step = OnboardingStep.Restore },
            onBeforeBudgetReplacement = onBeforeBudgetReplacement,
            onBudgetInstalled = onBudgetInstalled,
            modifier = stepModifier,
        )
        OnboardingStep.Server -> {
            BackHandler { step = OnboardingStep.GetStarted }
            ConnectionScreen(
                onBack = { step = OnboardingStep.GetStarted },
                onBeforeBudgetReplacement = onBeforeBudgetReplacement,
                onBudgetInstalled = onBudgetInstalled,
                onboarding = true,
                modifier = stepModifier,
            )
        }
        OnboardingStep.Restore -> {
            BackHandler { step = OnboardingStep.GetStarted }
            Column(modifier = stepModifier.fillMaxSize()) {
                IconButton(onClick = { step = OnboardingStep.GetStarted }) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.fs_back))
                }
                NoBudgetScreen(
                    onConnect = { step = OnboardingStep.Server },
                    onBudgetInstalled = onBudgetInstalled,
                    modifier = Modifier.weight(1f),
                    restoreOnly = true,
                )
            }
        }
    } }
}

/** In Expressive the steps slide past each other, with dots for the two introduction pages below them. */
@Composable
private fun OnboardingSteps(
    step: OnboardingStep,
    modifier: Modifier,
    content: @Composable (OnboardingStep, Modifier) -> Unit,
) {
    if (!isExpressive()) {
        content(step, modifier)
        return
    }
    val motion = actuaMotion()
    Column(modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = step,
            transitionSpec = { motion.pageChange(forward = targetState > initialState) },
            modifier = Modifier.weight(1f),
            label = "onboardingStep",
        ) { content(it, Modifier) }
        AnimatedVisibility(
            step <= OnboardingStep.GetStarted, enter = motion.expand(0, 0), exit = motion.collapse(0, 0),
        ) { PageDots(count = 2, current = step.ordinal.coerceAtMost(1)) }
    }
}

/** Dots of which the [current] one stretches into a bar. The pages themselves say where the user is. */
@Composable
private fun PageDots(count: Int, current: Int) {
    val motion = actuaMotion()
    // This page is drawn behind the floating tab bar, so the dots stay above it.
    val tabBar = if (LocalFloatingTabBar.current) LocalScaffoldBottomInset.current else 0.dp
    Row(
        Modifier.fillMaxWidth().padding(bottom = tabBar).padding(vertical = Spacing.lg).clearAndSetSemantics {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm, Alignment.CenterHorizontally),
    ) {
        repeat(count) { index ->
            val width by animateDpAsState(if (index == current) 28.dp else 8.dp, motion.spatial(0), label = "dotWidth")
            val color by animateColorAsState(
                if (index == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                motion.effects(0),
                label = "dotColor",
            )
            Box(Modifier.size(width.coerceAtLeast(0.dp), 8.dp).background(color, PillShape))
        }
    }
}

@Composable
private fun onboardingTitleStyle(): TextStyle =
    if (isExpressive()) MaterialTheme.typography.displaySmallEmphasized else MaterialTheme.typography.headlineMedium

/** Tall enough for a thumb. In Expressive the button also grows with the text size. */
@Composable
private fun Modifier.onboardingButtonHeight(): Modifier =
    if (isExpressive()) heightIn(min = 56.dp) else height(52.dp)

@Composable
private fun OnboardingWelcome(onContinue: () -> Unit, modifier: Modifier = Modifier) {
    OnboardingPage(modifier) {
        if (isExpressive()) WelcomeBadge(Icons.Outlined.AccountBalanceWallet, size = 176.dp)
        else Icon(
            Icons.Outlined.AccountBalanceWallet,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(72.dp),
        )
        Text(
            stringResource(R.string.onboarding_welcome_title),
            style = onboardingTitleStyle(),
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.onboarding_welcome_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(
            onClick = onContinue,
            shape = actuaButtonShape(),
            modifier = Modifier.fillMaxWidth().onboardingButtonHeight(),
        ) { Text(stringResource(R.string.onboarding_continue)) }
    }
}

@Composable
private fun OnboardingGetStarted(
    onConnect: () -> Unit,
    onRestore: () -> Unit,
    onBeforeBudgetReplacement: () -> Unit,
    onBudgetInstalled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val files = remember { BudgetFileManager(context) }
    var openingDemo by remember { mutableStateOf(false) }
    var creatingStandalone by remember { mutableStateOf(false) }
    var demoError by remember { mutableStateOf<String?>(null) }
    val demoFailed = stringResource(R.string.could_not_create_demo_budget)

    fun openDemo() {
        openingDemo = true
        demoError = null
        onBeforeBudgetReplacement()
        scope.launch {
            suspendRunCatching { withContext(Dispatchers.IO) { DemoBudgetManager.recreate(files) } }
                .onSuccess { metadata -> ActiveBudgetStore(context).budgetId = metadata.id }
                .onFailure { demoError = it.message ?: demoFailed }
            // Reopens the repository either way: it was closed before the demo budget replaced it.
            onBudgetInstalled()
            openingDemo = false
        }
    }

    OnboardingPage(modifier) {
        Text(
            stringResource(R.string.onboarding_get_started_title),
            style = onboardingTitleStyle(),
            textAlign = TextAlign.Center,
        )
        Text(
            stringResource(R.string.onboarding_get_started_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        OnboardingChoice(
            title = stringResource(R.string.onboarding_connect_server),
            description = stringResource(R.string.onboarding_connect_server_note),
            onClick = onConnect,
            enabled = !openingDemo,
            primary = true,
        )
        OnboardingChoice(
            title = stringResource(R.string.onboarding_standalone),
            description = stringResource(R.string.onboarding_standalone_note),
            onClick = { creatingStandalone = true },
            enabled = !openingDemo,
        )
        OnboardingChoice(
            title = stringResource(R.string.onboarding_restore_backup),
            description = stringResource(R.string.onboarding_restore_backup_note),
            onClick = onRestore,
            enabled = !openingDemo,
        )
        OnboardingChoice(
            title = stringResource(R.string.onboarding_try_demo),
            description = stringResource(R.string.onboarding_demo_note),
            onClick = ::openDemo,
            enabled = !openingDemo,
            busy = openingDemo,
        )
        demoError?.let { Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center) }
    }
    if (creatingStandalone) {
        CreateLocalBudgetDialog(
            onDismiss = { creatingStandalone = false },
            onCreated = { creatingStandalone = false; onBudgetInstalled() },
        )
    }
}

/** One way to start: a button with a one-line explanation of what it does underneath. */
@Composable
private fun OnboardingChoice(
    title: String,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean,
    primary: Boolean = false,
    busy: Boolean = false,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs), horizontalAlignment = Alignment.CenterHorizontally) {
        val content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
            if (busy) ActuaLoading(Modifier.padding(end = Spacing.sm).size(18.dp), strokeWidth = 2.dp)
            Text(title)
        }
        val buttonModifier = Modifier.fillMaxWidth().onboardingButtonHeight()
        if (primary) {
            Button(onClick = onClick, enabled = enabled, shape = actuaButtonShape(), modifier = buttonModifier, content = content)
        } else {
            FilledTonalButton(onClick = onClick, enabled = enabled, shape = actuaButtonShape(), modifier = buttonModifier, content = content)
        }
        Text(
            description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun OnboardingPage(modifier: Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(Spacing.lg, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { content() }
}
