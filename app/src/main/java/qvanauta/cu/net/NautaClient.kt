package qvanauta.cu.net

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import qvanauta.cu.data.Account
import qvanauta.cu.data.Session
import java.io.IOException
import java.net.CookieHandler
import java.net.CookieManager
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class NautaException(message: String) : Exception(message)

/**
 * Cliente del portal cautivo de Nauta (login, logout y tiempo disponible).
 *
 * IMPORTANTE: los endpoints y nombres de campo están escritos de memoria según el
 * comportamiento público del portal; hay que verificarlos en una red NAUTA real.
 */
object NautaClient {

    private const val PORTAL = "https://secure.etecsa.net:8443"

    init {
        CookieHandler.setDefault(CookieManager())
    }

    /** Red Wi-Fi, para que la petición no salga por datos móviles aunque estén activos. */
    @Suppress("DEPRECATION")
    fun wifiNetwork(context: Context): Network? {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return null
        return cm.allNetworks.firstOrNull {
            cm.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        }
    }

    fun login(context: Context, account: Account): Session {
        val net = wifiNetwork(context)
        val page = request(net, "GET", "$PORTAL/", null)
        val fields = hiddenFields(page)
        val csrf = fields["CSRFHW"]
            ?: throw NautaException(
                "No se encontró el portal de Nauta. Conéctate a la red Wi-Fi NAUTA " +
                    "(o puede que ya haya una sesión abierta)."
            )

        val form = LinkedHashMap(fields)
        form["username"] = account.username
        form["password"] = account.password

        val resp = request(net, "POST", "$PORTAL/LoginServlet", form)
        val uuid = Regex("ATTRIBUTE_UUID=([A-Za-z0-9]+)").find(resp)?.groupValues?.get(1)
        if (uuid == null) {
            val msg = Regex("alert\\(\"([^\"]*)\"\\)").find(resp)?.groupValues?.get(1)
            throw NautaException(msg?.takeIf { it.isNotBlank() } ?: "No se pudo iniciar sesión")
        }
        return Session(
            accountId = account.id,
            username = account.username,
            csrf = csrf,
            wlanuserip = fields["wlanuserip"] ?: "",
            uuid = uuid,
            startMillis = System.currentTimeMillis()
        )
    }

    fun logout(context: Context, s: Session) {
        val net = wifiNetwork(context)
        val q = "CSRFHW=${enc(s.csrf)}&username=${enc(s.username)}" +
            "&ATTRIBUTE_UUID=${enc(s.uuid)}&wlanuserip=${enc(s.wlanuserip)}"
        val resp = request(net, "GET", "$PORTAL/LogoutServlet?$q", null)
        if (!resp.contains("SUCCESS", ignoreCase = true)) {
            throw NautaException("El portal no confirmó el cierre de sesión")
        }
    }

    fun remainingTime(context: Context, s: Session): String {
        val net = wifiNetwork(context)
        val form = linkedMapOf(
            "op" to "getLeftTime",
            "username" to s.username,
            "ATTRIBUTE_UUID" to s.uuid,
            "CSRFHW" to s.csrf,
            "wlanuserip" to s.wlanuserip
        )
        return request(net, "POST", "$PORTAL/EtecsaQueryServlet", form).trim()
    }

    /**
     * Tiempo restante en segundos, o null si el portal no lo informa en un formato conocido.
     * Acepta "HH:MM:SS" o un número de segundos. Formato por verificar en una red real.
     */
    fun remainingSeconds(context: Context, s: Session): Long? {
        val text = remainingTime(context, s)
        Regex("(\\d+):(\\d{1,2}):(\\d{1,2})").find(text)?.let {
            val (h, m, sec) = it.destructured
            return h.toLong() * 3600 + m.toLong() * 60 + sec.toLong()
        }
        return text.trim().toLongOrNull()?.takeIf { it >= 0 }
    }

    // ---------------------------------------------------------------- helpers

    private fun enc(v: String) = URLEncoder.encode(v, "UTF-8")

    private fun request(net: Network?, method: String, url: String, form: Map<String, String>?): String {
        val u = URL(url)
        val conn = (net?.openConnection(u) ?: u.openConnection()) as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 10_000
            conn.readTimeout = 15_000
            conn.instanceFollowRedirects = true
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) QvaNauta/1.0")
            if (form != null) {
                val body = form.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val stream = if (conn.responseCode >= 400) conn.errorStream else conn.inputStream
            return stream?.bufferedReader()?.use { it.readText() } ?: ""
        } catch (e: IOException) {
            throw NautaException("Sin conexión con el portal: ${e.message ?: e.javaClass.simpleName}")
        } finally {
            conn.disconnect()
        }
    }

    private val inputRe = Regex("<input[^>]*>", RegexOption.IGNORE_CASE)
    private val hiddenRe = Regex("type\\s*=\\s*[\"']hidden[\"']", RegexOption.IGNORE_CASE)
    private val nameRe = Regex("\\bname\\s*=\\s*[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE)
    private val valueRe = Regex("\\bvalue\\s*=\\s*[\"']([^\"']*)[\"']", RegexOption.IGNORE_CASE)

    private fun hiddenFields(html: String): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (tag in inputRe.findAll(html)) {
            val t = tag.value
            if (!hiddenRe.containsMatchIn(t)) continue
            val name = nameRe.find(t)?.groupValues?.get(1) ?: continue
            out[name] = valueRe.find(t)?.groupValues?.get(1) ?: ""
        }
        return out
    }
}
