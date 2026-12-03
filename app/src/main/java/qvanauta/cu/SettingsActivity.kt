package qvanauta.cu

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch
import qvanauta.cu.data.Prefs

class SettingsActivity : AppCompatActivity() {

    private lateinit var permissionRow: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        permissionRow = findViewById(R.id.row_permission)
        findViewById<View>(R.id.btn_back).setOnClickListener { finish() }
        findViewById<View>(R.id.btn_permission).setOnClickListener { Prefs.requestOverlayPermission(this) }

        bind(R.id.sw_timer, Prefs.floatingTimer(this)) { Prefs.setFloatingTimer(this, it) }
        bind(R.id.sw_remaining, Prefs.floatingRemaining(this)) { Prefs.setFloatingRemaining(this, it) }
        bind(R.id.sw_logout, Prefs.floatingLogout(this)) { Prefs.setFloatingLogout(this, it) }
        bind(R.id.sw_speed, Prefs.floatingSpeed(this)) { Prefs.setFloatingSpeed(this, it) }
    }

    /** Enlaza un interruptor con su ajuste; al activarlo pide el permiso de superposición si falta. */
    private fun bind(id: Int, initial: Boolean, save: (Boolean) -> Unit) {
        val sw = findViewById<MaterialSwitch>(id)
        sw.isChecked = initial
        sw.setOnCheckedChangeListener { _, on ->
            save(on)
            if (on && !Prefs.canDrawOverlay(this)) Prefs.requestOverlayPermission(this)
        }
    }

    override fun onResume() {
        super.onResume()
        permissionRow.visibility = if (Prefs.canDrawOverlay(this)) View.GONE else View.VISIBLE
    }
}
