package qvanauta.cu.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import qvanauta.cu.service.SessionService

/** Recibe los toques de los widgets y los pasa al servicio, que hace el trabajo de red. */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            SessionService.ACTION_LOGIN -> {
                val id = intent.getStringExtra(SessionService.EXTRA_ACCOUNT_ID) ?: return
                SessionService.start(context, SessionService.ACTION_LOGIN, id)
            }
            SessionService.ACTION_REFRESH ->
                SessionService.start(context, SessionService.ACTION_REFRESH)
        }
    }
}
