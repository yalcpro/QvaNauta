package qvanauta.cu.data

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** Cuentas Nauta guardadas, cifradas con una clave del Android Keystore. */
class AccountStore(context: Context) {

    private val prefs = EncryptedSharedPreferences.create(
        context.applicationContext,
        "qvanauta_accounts",
        MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun all(): List<Account> {
        val arr = JSONArray(prefs.getString(KEY, "[]"))
        return (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Account(o.getString("id"), o.getString("alias"), o.getString("username"), o.getString("password"))
        }
    }

    fun get(id: String): Account? = all().firstOrNull { it.id == id }

    fun save(account: Account) {
        val list = all().toMutableList()
        val i = list.indexOfFirst { it.id == account.id }
        if (i >= 0) list[i] = account else list.add(account)
        write(list)
    }

    fun delete(id: String) = write(all().filter { it.id != id })

    fun newId(): String = UUID.randomUUID().toString()

    private fun write(list: List<Account>) {
        val arr = JSONArray()
        list.forEach {
            arr.put(
                JSONObject()
                    .put("id", it.id)
                    .put("alias", it.alias)
                    .put("username", it.username)
                    .put("password", it.password)
            )
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    private companion object {
        const val KEY = "list"
    }
}
