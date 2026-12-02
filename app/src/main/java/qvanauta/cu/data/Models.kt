package qvanauta.cu.data

data class Account(
    val id: String,
    val alias: String,
    val username: String,
    val password: String
)

/**
 * Sesión abierta en el portal cautivo. Se guarda para poder cerrarla aunque la app se reinicie.
 * [remainingSecs] es el tiempo restante que informó el portal en [remainingAt] (-1 = desconocido).
 */
data class Session(
    val accountId: String,
    val username: String,
    val csrf: String,
    val wlanuserip: String,
    val uuid: String,
    val startMillis: Long,
    val remainingSecs: Long = -1L,
    val remainingAt: Long = 0L
) {
    /** Segundos restantes ahora mismo, o null si el portal no los informó. */
    fun remainingNow(now: Long = System.currentTimeMillis()): Long? {
        if (remainingSecs < 0) return null
        return (remainingSecs - (now - remainingAt) / 1000).coerceAtLeast(0)
    }
}

fun formatElapsed(ms: Long): String = formatSeconds((ms / 1000).coerceAtLeast(0))

fun formatSeconds(total: Long): String {
    val t = total.coerceAtLeast(0)
    return String.format("%02d:%02d:%02d", t / 3600, (t % 3600) / 60, t % 60)
}

/** Velocidad en KB/s, o MB/s a partir de 1024 KB/s. */
fun formatSpeed(bytesPerSec: Double): String {
    val kb = bytesPerSec.coerceAtLeast(0.0) / 1024.0
    return if (kb >= 1024) String.format("%.1f MB/s", kb / 1024.0) else String.format("%.0f KB/s", kb)
}
