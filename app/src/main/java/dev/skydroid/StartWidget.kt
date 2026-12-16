package dev.skydroid

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class StartWidget : AppWidgetProvider() {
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
