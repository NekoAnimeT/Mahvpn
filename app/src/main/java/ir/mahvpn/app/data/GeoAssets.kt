package ir.mahvpn.app.data

import android.content.Context
import java.io.File

/**
 * Extracts geoip.dat / geosite.dat from the app assets (where AGP merges
 * them from the core AAR) into filesDir, where the Xray core looks for
 * them (the directory handed to initCoreEnv).
 *
 * The copy is atomic and self-healing:
 *  - data is streamed to a temp file while counting bytes, then renamed
 *    over the destination, so an interrupted copy can never leave a
 *    truncated file behind (v1.1.0's plain copy did exactly that: a
 *    half-copied geosite.dat made every config fail with "EOF");
 *  - a marker file records the verified byte count; on later launches a
 *    destination whose size does not match its marker is re-copied.
 *
 * Callers must treat a `false` result as "this geo database is not
 * usable" and drop the routing rules that reference it (see XrayConfig),
 * never let the whole config fail because of it.
 */
object GeoAssets {

    @Volatile
    var geoIpOk: Boolean = false
        private set

    @Volatile
    var geoSiteOk: Boolean = false
        private set

    /** Ensures both databases; returns (geoipOk, geositeOk). */
    fun ensure(context: Context): Pair<Boolean, Boolean> {
        geoIpOk = ensureOne(context, "geoip.dat")
        geoSiteOk = ensureOne(context, "geosite.dat")
        return geoIpOk to geoSiteOk
    }

    private fun ensureOne(context: Context, name: String): Boolean {
        val dir = context.filesDir
        val dest = File(dir, name)
        val marker = File(dir, "$name.ok")

        // Fast path: a previous verified copy is still intact.
        val recorded = runCatching { marker.readText().trim().toLong() }.getOrNull()
        if (recorded != null && recorded > MIN_SIZE &&
            dest.exists() && dest.length() == recorded
        ) {
            return true
        }

        val tmp = File(dir, "$name.tmp")
        val count = runCatching {
            context.assets.open(name).use { input ->
                tmp.outputStream().use { output ->
                    val buffer = ByteArray(256 * 1024)
                    var total = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        if (n > 0) {
                            output.write(buffer, 0, n)
                            total += n
                        }
                    }
                    output.flush()
                    total
                }
            }
        }.getOrNull() ?: return false

        if (count < MIN_SIZE) {
            tmp.delete()
            return false
        }
        if (!tmp.renameTo(dest)) {
            runCatching {
                tmp.copyTo(dest, overwrite = true)
                tmp.delete()
            }
        }
        if (!dest.exists() || dest.length() != count) return false
        runCatching { marker.writeText(count.toString()) }
        return true
    }

    /** Real databases are ~12–17 MB; anything smaller is a broken copy. */
    private const val MIN_SIZE = 1_000_000L
}
