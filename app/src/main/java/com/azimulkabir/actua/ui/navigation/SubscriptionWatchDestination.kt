package com.azimulkabir.actua.ui.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.ActuaRepository
import com.azimulkabir.actua.data.subscriptions.Subscription
import com.azimulkabir.actua.data.subscriptions.SubscriptionPreferences
import com.azimulkabir.actua.ui.subscriptions.SubscriptionWatchScreen

/** Subscription watch (#2471). The payments are read when the page opens, off the main thread. */
@Composable
internal fun SubscriptionWatchDestination(
    repository: ActuaRepository,
    dataVersion: Int,
    hideDecimalPlaces: Boolean,
    onBack: () -> Unit,
    onMutate: (labelRes: Int, onChanged: () -> Unit, action: () -> Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val preferences = remember(context) { SubscriptionPreferences(context) }
    val budgetId = repository.activeMetadata?.id.orEmpty()
    var notify by remember { mutableStateOf(preferences.notify) }
    var hiddenPayees by remember(budgetId) { mutableStateOf(preferences.hiddenPayees(budgetId)) }
    val subscriptions = rememberLoaded<List<Subscription>?>(repository, dataVersion, initial = null) { repository.subscriptions() }
    fun changeNotify(enabled: Boolean) {
        if (enabled != notify) preferences.forgetReported()
        preferences.notify = enabled
        notify = enabled
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission(), ::changeNotify)
    SubscriptionWatchScreen(
        subscriptions = subscriptions,
        hiddenPayees = hiddenPayees,
        hideDecimalPlaces = hideDecimalPlaces,
        notify = notify,
        onNotifyChange = { enabled ->
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) permission.launch(Manifest.permission.POST_NOTIFICATIONS) else changeNotify(enabled)
        },
        onHiddenChange = { payeeId, hidden ->
            preferences.setHidden(budgetId, payeeId, hidden)
            hiddenPayees = preferences.hiddenPayees(budgetId)
        },
        onCreateSchedule = { subscription ->
            onMutate(R.string.navigation_creating_schedule, {}) { repository.createSubscriptionSchedule(subscription) }
        },
        onBack = onBack,
        modifier = modifier,
    )
}
