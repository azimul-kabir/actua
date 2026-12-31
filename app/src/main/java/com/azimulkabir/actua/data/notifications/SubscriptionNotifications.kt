package com.azimulkabir.actua.data.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.azimulkabir.actua.MainActivity
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.ActuaRepository
import com.azimulkabir.actua.data.preferences.DisplayPreferences
import com.azimulkabir.actua.data.preferences.withAppLanguage
import com.azimulkabir.actua.data.subscriptions.Subscription
import com.azimulkabir.actua.data.subscriptions.SubscriptionPreferences
import com.azimulkabir.actua.ui.components.CurrencyDisplay
import com.azimulkabir.actua.ui.components.applyDisplayFormats
import com.azimulkabir.actua.ui.components.formatMoneyCents
import com.azimulkabir.actua.ui.subscriptions.label

/** Optional notifications about price rises and new repeating charges (#2471), off by default. */
object SubscriptionNotifications {
    /** Opens Subscription watch. */
    const val ACTION_OPEN = "com.azimulkabir.actua.action.OPEN_SUBSCRIPTIONS"
    private const val CHANNEL_ID = "subscription-changes"

    /**
     * What to notify about: changes not in [reported], from payees the user still counts as subscriptions.
     * Nothing on the first look ([reported] is null), which only takes note of what is already there.
     */
    internal fun unreported(
        subscriptions: List<Subscription>, reported: Set<String>?, hiddenPayees: Set<String>,
    ): List<Subscription> = if (reported == null) emptyList() else subscriptions.filter { subscription ->
        subscription.payeeId !in hiddenPayees && subscription.changeKeys.any { it !in reported }
    }

    /** Looks for changes in the open budget. Called off the main thread after syncs and local edits. */
    fun refresh(context: Context) {
        val app = context.applicationContext
        val preferences = SubscriptionPreferences(app)
        if (!preferences.notify || !allowed(app)) return
        val repository = ActuaRepository(app)
        try {
            val budgetId = repository.activeMetadata?.id ?: return
            val subscriptions = repository.subscriptions()
            val reported = preferences.reported(budgetId)
            val keys = subscriptions.flatMap { it.changeKeys }.toSet()
            if (reported != null && reported.containsAll(keys)) return
            val changed = unreported(subscriptions, reported, preferences.hiddenPayees(budgetId))
            // Written first: a change is never sent twice, even if posting fails.
            preferences.setReported(budgetId, reported.orEmpty() + keys)
            if (changed.isEmpty()) return
            CurrencyDisplay.decimalPlaces = repository.budgetDecimalPlaces()
            val display = DisplayPreferences(app).resolve(repository.budgetDisplayFormats())
            applyDisplayFormats(display)
            changed.forEach { post(app.withAppLanguage(), it, display.hideBalances, display.hideDecimals) }
        } finally {
            repository.close()
        }
    }

    private fun allowed(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** The title and text; [hideBalances] keeps every amount out of them. */
    internal fun texts(context: Context, subscription: Subscription, hideBalances: Boolean, hideDecimals: Boolean): Pair<String, String> {
        fun money(cents: Long) = formatMoneyCents(cents, hideDecimals, respectBalanceVisibility = false)
        val rise = subscription.rise
        val title = context.getString(
            if (rise != null) R.string.subscription_notification_rise else R.string.subscription_notification_new, subscription.payeeName,
        )
        val body = when {
            hideBalances -> context.getString(R.string.subscription_notification_open)
            rise != null -> context.getString(
                R.string.subscription_rise, money(rise.fromCents), money(rise.toCents), money(rise.yearlyCents),
            )
            else -> "${money(subscription.usualCents)} · ${context.getString(subscription.cadence.label)}"
        }
        return title to body
    }

    private fun post(context: Context, subscription: Subscription, hideBalances: Boolean, hideDecimals: Boolean) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, context.getString(R.string.subscription_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val (title, body) = texts(context, subscription, hideBalances, hideDecimals)
        val id = "subscription:${subscription.payeeId}".hashCode()
        val open = Intent(context, MainActivity::class.java).setAction(ACTION_OPEN)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        // A lock screen that hides sensitive content shows no payee or amount.
        val publicVersion = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_actua)
            .setContentTitle(context.getString(R.string.subscription_channel))
            .build()
        NotificationManagerCompat.from(context).notify(
            id,
            NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_actua)
                .setLargeIcon(context.notificationLargeIcon())
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPublicVersion(publicVersion)
                .setContentIntent(PendingIntent.getActivity(
                    context, id, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ))
                .setAutoCancel(true)
                .build(),
        )
    }
}
