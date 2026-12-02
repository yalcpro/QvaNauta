package qvanauta.cu.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import qvanauta.cu.R
import qvanauta.cu.data.AccountStore
import qvanauta.cu.data.Prefs

/** Se abre al colocar el widget para elegir qué cuenta muestra su tarjeta. */
class WidgetConfigActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setResult(Activity.RESULT_CANCELED)

        val widgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID
        )
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val accounts = try {
            AccountStore(this).all()
        } catch (_: Exception) {
            emptyList()
        }
        if (accounts.isEmpty()) {
            Toast.makeText(this, R.string.widget_config_no_accounts, Toast.LENGTH_LONG).show()
            finish()
            return
        }

        AlertDialog.Builder(this)
            .setTitle(R.string.widget_config_title)
            .setItems(accounts.map { "${it.alias} · ${it.username}" }.toTypedArray()) { _, i ->
                Prefs.setWidgetAccount(this, widgetId, accounts[i].id)
                AccountsWidgetProvider.update(this, AppWidgetManager.getInstance(this), widgetId)
                setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                finish()
            }
            .setOnCancelListener { finish() }
            .show()
    }
}
