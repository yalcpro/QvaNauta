package qvanauta.cu

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import qvanauta.cu.data.Account
import qvanauta.cu.data.AccountStore
import qvanauta.cu.data.Prefs
import qvanauta.cu.data.formatElapsed
import qvanauta.cu.data.formatSeconds
import qvanauta.cu.service.SessionService
import qvanauta.cu.widget.AccountsWidgetProvider

class MainActivity : AppCompatActivity() {

    private lateinit var store: AccountStore
    private lateinit var adapter: AccountAdapter
    private lateinit var tvStatus: TextView
    private lateinit var tvTimer: TextView
    private lateinit var tvRemaining: TextView
    private lateinit var tvOverlayHint: TextView
    private lateinit var btnLogout: MaterialButton
    private lateinit var btnRefresh: MaterialButton

    private val ui = Handler(Looper.getMainLooper())

    private val ticker = object : Runnable {
        override fun run() {
            renderTimer()
            ui.postDelayed(this, 1000)
        }
    }

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = render()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        store = AccountStore(this)
        tvStatus = findViewById(R.id.tv_status)
        tvTimer = findViewById(R.id.tv_timer)
        tvRemaining = findViewById(R.id.tv_remaining)
        tvOverlayHint = findViewById(R.id.tv_overlay_hint)
        btnLogout = findViewById(R.id.btn_logout)
        btnRefresh = findViewById(R.id.btn_refresh)

        adapter = AccountAdapter(onClick = ::connect, onLongClick = ::showOptions)
        findViewById<RecyclerView>(R.id.rv_accounts).apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = this@MainActivity.adapter
        }

        findViewById<View>(R.id.btn_add).setOnClickListener { showAccountDialog(null) }
        findViewById<View>(R.id.btn_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        btnLogout.setOnClickListener { SessionService.start(this, SessionService.ACTION_LOGOUT) }
        btnRefresh.setOnClickListener { SessionService.start(this, SessionService.ACTION_REFRESH) }
        tvOverlayHint.setOnClickListener { Prefs.requestOverlayPermission(this) }

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onStart() {
        super.onStart()
        ContextCompat.registerReceiver(
            this, stateReceiver, IntentFilter(SessionService.ACTION_STATE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        // Si hay sesión guardada pero el servicio murió, lo reanimamos.
        if (Prefs.loadSession(this) != null && !SessionService.running) {
            SessionService.start(this, SessionService.ACTION_RESUME)
        }
        render()
        ui.post(ticker)
    }

    override fun onStop() {
        ui.removeCallbacks(ticker)
        unregisterReceiver(stateReceiver)
        super.onStop()
    }

    // ---------------------------------------------------------------- UI

    private fun render() {
        adapter.submit(store.all())
        val s = Prefs.loadSession(this)
        if (s != null) {
            tvStatus.text = getString(R.string.connected_as, s.username)
            tvTimer.visibility = View.VISIBLE
            btnLogout.visibility = View.VISIBLE
            btnRefresh.visibility = View.VISIBLE
        } else {
            tvStatus.setText(R.string.disconnected)
            tvTimer.visibility = View.GONE
            tvRemaining.visibility = View.GONE
            btnLogout.visibility = View.GONE
            btnRefresh.visibility = View.GONE
        }
        tvOverlayHint.visibility = if (Prefs.needsOverlayPermission(this)) View.VISIBLE else View.GONE
        renderTimer()
    }

    /** Tiempo transcurrido y, si el portal lo informó, tiempo restante. */
    private fun renderTimer() {
        val s = Prefs.loadSession(this) ?: return
        val now = System.currentTimeMillis()
        tvTimer.text = getString(R.string.elapsed_fmt, formatElapsed(now - s.startMillis))
        val rem = s.remainingNow(now)
        if (rem != null) {
            tvRemaining.visibility = View.VISIBLE
            tvRemaining.text = getString(R.string.remaining_fmt, formatSeconds(rem))
        } else {
            tvRemaining.visibility = View.GONE
        }
    }

    // ---------------------------------------------------------------- acciones

    private fun connect(account: Account) {
        if (Prefs.loadSession(this) != null) {
            Toast.makeText(this, R.string.err_already_active, Toast.LENGTH_SHORT).show()
            return
        }
        tvStatus.setText(R.string.connecting)
        SessionService.start(this, SessionService.ACTION_LOGIN, account.id)
    }

    private fun showOptions(account: Account) {
        AlertDialog.Builder(this)
            .setTitle(account.alias)
            .setItems(arrayOf(getString(R.string.edit), getString(R.string.delete))) { _, which ->
                if (which == 0) showAccountDialog(account) else confirmDelete(account)
            }
            .show()
    }

    private fun confirmDelete(account: Account) {
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.confirm_delete, account.alias))
            .setPositiveButton(R.string.delete) { _, _ ->
                store.delete(account.id)
                render()
                AccountsWidgetProvider.refresh(this)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showAccountDialog(existing: Account?) {
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_account, null)
        val etAlias = view.findViewById<TextInputEditText>(R.id.et_alias)
        val etUser = view.findViewById<TextInputEditText>(R.id.et_user)
        val etPass = view.findViewById<TextInputEditText>(R.id.et_pass)
        existing?.let {
            etAlias.setText(it.alias)
            etUser.setText(it.username)
            etPass.setText(it.password)
        }
        AlertDialog.Builder(this)
            .setTitle(if (existing == null) R.string.add_account else R.string.edit)
            .setView(view)
            .setPositiveButton(R.string.save) { _, _ ->
                val user = etUser.text?.toString()?.trim().orEmpty()
                val pass = etPass.text?.toString().orEmpty()
                if (user.isEmpty() || pass.isEmpty()) {
                    Toast.makeText(this, R.string.err_fields, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                val alias = etAlias.text?.toString()?.trim().orEmpty().ifEmpty { user.substringBefore('@') }
                store.save(Account(existing?.id ?: store.newId(), alias, user, pass))
                render()
                AccountsWidgetProvider.refresh(this)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }
}
