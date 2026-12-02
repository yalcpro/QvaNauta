package qvanauta.cu.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import qvanauta.cu.MainActivity
import qvanauta.cu.R
import qvanauta.cu.data.AccountStore
import qvanauta.cu.data.Prefs
import qvanauta.cu.service.SessionService

/**
 * Widget de una sola tarjeta (3x1 o 4x1): muestra una cuenta Wi-Fi y un toque inicia sesión.
 * La cuenta de cada widget se elige al colocarlo ([WidgetConfigActivity]).
 */
class AccountsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it) }
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ids.forEach { Prefs.removeWidget(context, it) }
    }

    companion object {
        private const val COLOR_ACTIVE = 0xFF7DD3A8.toInt()
        private const val COLOR_IDLE = 0xFFA9B8C2.toInt()

        fun refresh(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, AccountsWidgetProvider::class.java))
            ids.forEach { update(context, mgr, it) }
        }

        fun update(context: Context, mgr: AppWidgetManager, widgetId: Int) {
            val rv = RemoteViews(context.packageName, R.layout.widget_account)

            val account = Prefs.widgetAccount(context, widgetId)?.let {
                try {
                    AccountStore(context).get(it)
                } catch (_: Exception) {
                    null
                }
            }
            val session = Prefs.loadSession(context)

            val openApp = PendingIntent.getActivity(
                context, widgetId, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (account == null) {
                rv.setTextViewText(R.id.widget_alias, context.getString(R.string.app_name))
                rv.setTextViewText(R.id.widget_status, context.getString(R.string.widget_missing))
                rv.setTextColor(R.id.widget_status, COLOR_IDLE)
                rv.setOnClickPendingIntent(R.id.widget_root, openApp)
            } else if (session != null && session.accountId == account.id) {
                // Esta cuenta ya está conectada: el toque abre la app.
                rv.setTextViewText(R.id.widget_alias, account.alias)
                rv.setTextViewText(R.id.widget_status, context.getString(R.string.widget_active))
                rv.setTextColor(R.id.widget_status, COLOR_ACTIVE)
                rv.setOnClickPendingIntent(R.id.widget_root, openApp)
            } else {
                rv.setTextViewText(R.id.widget_alias, account.alias)
                rv.setTextViewText(R.id.widget_status, context.getString(R.string.widget_tap))
                rv.setTextColor(R.id.widget_status, COLOR_IDLE)
                // Código de petición = id del widget: los extras no distinguen PendingIntents.
                val login = PendingIntent.getBroadcast(
                    context, widgetId,
                    Intent(context, ActionReceiver::class.java)
                        .setAction(SessionService.ACTION_LOGIN)
                        .putExtra(SessionService.EXTRA_ACCOUNT_ID, account.id),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                rv.setOnClickPendingIntent(R.id.widget_root, login)
            }

            mgr.updateAppWidget(widgetId, rv)
        }
    }
}
