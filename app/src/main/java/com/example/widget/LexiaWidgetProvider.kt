package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

class LexiaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId, DEFAULT_HEADLINE)
        }
    }

    companion object {
        const val EXTRA_WIDGET_ACTION = "extra_lexia_widget_action"
        const val ACTION_OPEN_VOICE = "open_voice"
        const val ACTION_OPEN_CHAT = "open_chat"
        private const val DEFAULT_HEADLINE =
            "Listo en modo Offline + E2E. Toca 'Dictar Voz' para agendar un plazo o 'Chat IA PY'."

        fun updateAllWidgets(context: Context, headlineText: String) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, LexiaWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateWidget(context, manager, id, headlineText)
            }
        }

        private fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            headline: String
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_lexia_summary)
            views.setTextViewText(R.id.widget_headline, headline)

            val voiceIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_WIDGET_ACTION, ACTION_OPEN_VOICE)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val voicePending = PendingIntent.getActivity(
                context,
                101,
                voiceIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_voice, voicePending)

            val chatIntent = Intent(context, MainActivity::class.java).apply {
                putExtra(EXTRA_WIDGET_ACTION, ACTION_OPEN_CHAT)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val chatPending = PendingIntent.getActivity(
                context,
                102,
                chatIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_btn_chat, chatPending)
            views.setOnClickPendingIntent(R.id.widget_root, chatPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
