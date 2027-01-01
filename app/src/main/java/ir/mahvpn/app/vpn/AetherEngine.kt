package ir.mahvpn.app.vpn

import android.content.Context
import ir.mahvpn.app.model.AetherConfig
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Runs the Aether core binary (shipped in the APK as libaether.so so the
 * installer extracts it with execute permission) as a child process.
 * The core exposes a loopback SOCKS5 proxy; MahVPN's Xray outbound
 * dials it, so TUN traffic exits through the Aether tunnel.
 *
 * The app process is excluded from its own TUN, so the core's sockets
 * go direct and never loop into the tunnel.
 */
class AetherEngine(private val context: Context) {

    @Volatile
    private var process: Process? = null

    val isRunning: Boolean
        get() = process?.let { runCatching { it.exitValue() }.isFailure } ?: false

    fun binaryFile(): File =
        File(context.applicationInfo.nativeLibraryDir, "libaether.so")

    fun isAvailable(): Boolean = binaryFile().exists()

    /**
     * Start the core for [config] listening on [socksPort].
     * Returns once the SOCKS listener answers, or throws with the
     * core's last log lines when it dies or never comes up.
     */
    fun start(config: AetherConfig, socksPort: Int, onLog: (String) -> Unit) {
        stop()
        val binary = binaryFile()
        check(binary.exists()) { "هسته Aether در این نسخه موجود نیست" }
        val workDir = File(context.filesDir, "aether").apply { mkdirs() }
        val identity = File(workDir, "aether.toml")
        val args = listOf(binary.absolutePath) + config.coreArgs(
            socksPort = socksPort,
            identityPath = identity.absolutePath,
            nativeLibDir = context.applicationInfo.nativeLibraryDir
        )
        val builder = ProcessBuilder(args)
            .directory(workDir)
            .redirectErrorStream(true)
        builder.environment()["HOME"] = workDir.absolutePath
        builder.environment()["TMPDIR"] = context.cacheDir.absolutePath
        val proc = builder.start()
        process = proc

        val tail = ArrayDeque<String>()
        val reader = Thread {
            runCatching {
                proc.inputStream.bufferedReader().forEachLine { line ->
                    synchronized(tail) {
                        tail.addLast(line)
                        while (tail.size > 12) tail.removeFirst()
                    }
                    onLog(line)
                }
            }
        }
        reader.isDaemon = true
        reader.start()

        val deadline = System.currentTimeMillis() + START_TIMEOUT_MS
        while (System.currentTimeMillis() < deadline) {
            if (!isRunning) {
                val detail = synchronized(tail) { tail.joinToString("\n") }
                error("هسته Aether متوقف شد.\n$detail")
            }
            if (socksAnswers(socksPort)) return
            Thread.sleep(400)
        }
        val detail = synchronized(tail) { tail.joinToString("\n") }
        stop()
        error("اتصال Aether در زمان مقرر برقرار نشد.\n$detail")
    }

    fun stop() {
        val proc = process ?: return
        process = null
        runCatching { proc.destroy() }
        runCatching {
            if (!proc.waitFor(2, java.util.concurrent.TimeUnit.SECONDS)) {
                proc.destroyForcibly()
            }
        }
    }

    /** SOCKS5 greeting probe: the listener must answer 0x05 0x00. */
    private fun socksAnswers(port: Int): Boolean = runCatching {
        Socket().use { socket ->
            socket.connect(InetSocketAddress("127.0.0.1", port), 800)
            socket.soTimeout = 800
            socket.getOutputStream().write(byteArrayOf(0x05, 0x01, 0x00))
            socket.getOutputStream().flush()
            val buf = ByteArray(2)
            val read = socket.getInputStream().read(buf)
            read == 2 && buf[0] == 0x05.toByte()
        }
    }.getOrDefault(false)

    companion object {
        const val SOCKS_PORT = 1819
        private const val START_TIMEOUT_MS = 120_000L
    }
}
