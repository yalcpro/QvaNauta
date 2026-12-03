package qvanauta.cu.data

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Ajustes de la app y estado de la sesión activa. */
object Prefs {

    private fun sp(c: Context) =
        c.applicationContext.getSharedPreferences("qvanauta_settings", Context.MODE_PRIVATE)

    // ---- Ajustes del botón flotante ----
    /** Tiempo transcurrido en el botón flotante. Activado por defecto. */
    fun floatingTimer(c: Context) = sp(c).getBoolean("floating_timer", true)
    fun setFloatingTimer(c: Context, v: Boolean) = sp(c).edit().putBoolean("floating_timer", v).apply()

    /** Tiempo restante en el botón flotante, independiente del transcurrido. Activado por defecto. */
    fun floatingRemaining(c: Context) = sp(c).getBoolean("floating_remaining", true)
    fun setFloatingRemaining(c: Context, v: Boolean) = sp(c).edit().putBoolean("floating_remaining", v).apply()

    /** Botón "Salir" dentro del botón flotante. Apagado por defecto. */
    fun floatingLogout(c: Context) = sp(c).getBoolean("floating_logout", false)
    fun setFloatingLogout(c: Context, v: Boolean) = sp(c).edit().putBoolean("floating_logout", v).apply()

    /** Medidor de velocidad (KB/s o MB/s). Apagado por defecto. */
    fun floatingSpeed(c: Context) = sp(c).getBoolean("floating_speed", false)
    fun setFloatingSpeed(c: Context, v: Boolean) = sp(c).edit().putBoolean("floating_speed", v).apply()

    fun overlayX(c: Context) = sp(c).getInt("overlay_x", 24)
    fun overlayY(c: Context) = sp(c).getInt("overlay_y", 240)
    fun setOverlayPos(c: Context, x: Int, y: Int) = sp(c).edit().putInt("overlay_x", x).putInt("overlay_y", y).apply()

    // ---- Widget: cuenta asignada a cada widget colocado ----
    fun widgetAccount(c: Context, widgetId: Int): String? = sp(c).getString("widget_$widgetId", null)
    fun setWidgetAccount(c: Context, widgetId: Int, accountId: String) =
        sp(c).edit().putString("widget_$widgetId", accountId).apply()
    fun removeWidget(c: Context, widgetId: Int) = sp(c).edit().remove("widget_$widgetId").apply()

    // ---- Sesión activa ----
    fun saveSession(c: Context, s: Session) = sp(c).edit()
        .putString("s_account", s.accountId)
        .putString("s_user", s.username)
        .putString("s_csrf", s.csrf)
        .putString("s_ip", s.wlanuserip)
        .putString("s_uuid", s.uuid)
        .putLong("s_start", s.startMillis)
        .putLong("s_rem_secs", s.remainingSecs)
        .putLong("s_rem_at", s.remainingAt)
        .apply()

    /** Actualiza el tiempo restante solo si todavía hay una sesión guardada. */
    fun saveRemaining(c: Context, secs: Long, at: Long) {
        val p = sp(c)
        if (p.getString("s_uuid", null) == null) return
        p.edit().putLong("s_rem_secs", secs).putLong("s_rem_at", at).apply()
    }

    fun loadSession(c: Context): Session? {
        val p = sp(c)
        val uuid = p.getString("s_uuid", null) ?: return null
        return Session(
            accountId = p.getString("s_account", "") ?: "",
            username = p.getString("s_user", "") ?: "",
            csrf = p.getString("s_csrf", "") ?: "",
            wlanuserip = p.getString("s_ip", "") ?: "",
            uuid = uuid,
            startMillis = p.getLong("s_start", System.currentTimeMillis()),
            remainingSecs = p.getLong("s_rem_secs", -1L),
            remainingAt = p.getLong("s_rem_at", 0L)
        )
    }

    fun clearSession(c: Context) = sp(c).edit()
        .remove("s_account").remove("s_user").remove("s_csrf")
        .remove("s_ip").remove("s_uuid").remove("s_start")
        .remove("s_rem_secs").remove("s_rem_at")
        .apply()

    // ---- Permiso de superposición (para el botón flotante) ----
    fun canDrawOverlay(c: Context) = Settings.canDrawOverlays(c)

    fun anyFloatingEnabled(c: Context) =
        floatingTimer(c) || floatingRemaining(c) || floatingLogout(c) || floatingSpeed(c)

    fun needsOverlayPermission(c: Context) = anyFloatingEnabled(c) && !canDrawOverlay(c)

    fun requestOverlayPermission(a: Activity) {
        a.startActivity(
            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${a.packageName}"))
        )
    }
}
