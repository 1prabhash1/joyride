package dev.skydroid

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.widget.RemoteViews

class StartWidget : AppWidgetProvider() {
    companion object {
        // Absent until a session completes, true until the next visit, then false for good.
        private const val OFFER = "widget_offer"

        internal fun sessionCompleted(context: Context) {
            val setup = context.getSharedPreferences("setup", Context.MODE_PRIVATE)
            if (!setup.contains(OFFER)) setup.edit().putBoolean(OFFER, true).apply()
        }

        internal fun takeOffer(context: Context, setup: SharedPreferences): Boolean {
            if (!setup.getBoolean(OFFER, false)) return false
            setup.edit().putBoolean(OFFER, false).apply()
            val manager = AppWidgetManager.getInstance(context)
            return manager.isRequestPinAppWidgetSupported &&
                manager.getAppWidgetIds(ComponentName(context, StartWidget::class.java)).isEmpty()
        }

        internal fun requestPin(context: Context, setup: SharedPreferences): Boolean {
            setup.edit().putBoolean(OFFER, false).apply()
            val manager = AppWidgetManager.getInstance(context)
            return manager.isRequestPinAppWidgetSupported &&
                manager.requestPinAppWidget(ComponentName(context, StartWidget::class.java), null, null)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        manager.updateAppWidget(ids, views(context))
    }

    internal fun views(context: Context): RemoteViews {
        val start = Intent().setClassName(context, "${context.packageName}.WidgetStart")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val tap = PendingIntent.getActivity(context, 0, start, PendingIntent.FLAG_IMMUTABLE)
        return RemoteViews(context.packageName, R.layout.start_widget).apply {
            setOnClickPendingIntent(R.id.widget_start, tap)
        }
    }
}
