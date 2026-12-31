package com.azimulkabir.actua.ui.receipts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.azimulkabir.actua.data.notifications.ReceiptReminderScheduler

/** Whether Actua may send notifications, read again on coming back from the system settings. */
@Composable
internal fun rememberRemindersOn(): MutableState<Boolean> {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val on = remember { mutableStateOf(ReceiptReminderScheduler.notificationsOn(context)) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) on.value = ReceiptReminderScheduler.notificationsOn(context)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return on
}
