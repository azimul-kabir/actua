package com.azimulkabir.actua.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.ui.components.ActuaIconButton
import com.azimulkabir.actua.ui.components.ActuaTextButton
import com.azimulkabir.actua.ui.theme.AccentPalette
import com.azimulkabir.actua.ui.theme.AppFont
import com.azimulkabir.actua.ui.theme.AppTheme
import com.azimulkabir.actua.ui.theme.LookChoice
import com.azimulkabir.actua.ui.theme.LookTrial
import com.azimulkabir.actua.ui.theme.LookTrials
import com.azimulkabir.actua.ui.theme.Spacing
import com.azimulkabir.actua.ui.theme.layoutAwareShape
import kotlinx.coroutines.delay

/** How long the message that a trial has ended stays, unless it is closed. */
private const val ENDED_MESSAGE_MILLIS = 10_000L

/** What a look is called: its theme, or its accent when it is Actua's own, or its font when only that is new. */
@Composable
internal fun lookLabel(choice: LookChoice): String =
    if (choice.font != AppFont.System && choice.theme == AppTheme.Actua && (choice.materialYou || choice.accent == AccentPalette.Violet)) {
        appFontLabel(choice.font)
    } else if (choice.theme == AppTheme.Actua) stringResource(accentLabelRes(choice.accent)) else appThemeLabel(choice.theme)

/**
 * The notice while a locked look is being tried, and the message once the time is up. It floats over the bottom of the
 * screen, so it never moves or replaces what is open, and stays out of the way while the keyboard is up. [onOpenSupport]
 * is null on a screen that leaving could lose something on, such as the transaction form.
 */
@Composable
internal fun LookTrialNotice(onOpenSupport: (() -> Unit)?, trials: LookTrials = LookTrial, modifier: Modifier = Modifier) {
    val state by trials.state.collectAsState()
    val running = state as? LookTrials.State.Running
    // Closing the notice keeps the trial; the picker can still stop it. A new trial shows it again.
    var closedFor by rememberSaveable { mutableStateOf(0L) }
    LaunchedEffect(running?.endsAt, state == LookTrials.State.Ended) {
        if (running != null) {
            delay(trials.remainingMillis)
            trials.expireIfDue()
        } else if (state == LookTrials.State.Ended) {
            delay(ENDED_MESSAGE_MILLIS)
            trials.stop()
        }
    }
    val typing = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val visible = !typing && (state == LookTrials.State.Ended || running != null && running.endsAt != closedFor)
    // What the notice says stays the same while it fades out.
    val said = remember { arrayOfNulls<LookTrials.State>(1) }
    if (visible) said[0] = state
    val shownLook = (said[0] as? LookTrials.State.Running)?.choice
    AnimatedVisibility(visible, modifier) {
        Surface(
            shape = layoutAwareShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).widthIn(max = 600.dp).fillMaxWidth(),
        ) {
            Column(Modifier.padding(start = Spacing.lg, top = Spacing.sm, end = Spacing.sm, bottom = Spacing.sm)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (shownLook != null) stringResource(R.string.look_trial_running, lookLabel(shownLook))
                        else stringResource(R.string.look_trial_ended),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                    )
                    ActuaIconButton(onClick = { if (running != null) closedFor = running.endsAt else trials.stop() }) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.settings_close))
                    }
                }
                if (shownLook != null || onOpenSupport != null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (shownLook != null) {
                            ActuaTextButton(onClick = trials::stop) { Text(stringResource(R.string.look_trial_stop)) }
                        }
                        if (onOpenSupport != null) {
                            ActuaTextButton(onClick = {
                                if (running == null) trials.stop()
                                onOpenSupport()
                            }) { Text(stringResource(R.string.settings_support_actua)) }
                        }
                    }
                }
            }
        }
    }
}
