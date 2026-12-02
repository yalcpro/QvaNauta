package qvanauta.cu.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import qvanauta.cu.service.SessionService

/** Recibe el toque del widget y pasa el inicio de sesión al servicio, que hace el trabajo de red. */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != SessionService.ACTION_LOGIN) return
        val id = intent.getStringExtra(SessionService.EXTRA_ACCOUNT_ID) ?: return
        SessionService.start(context, SessionService.ACTION_LOGIN, id)
    }
}
