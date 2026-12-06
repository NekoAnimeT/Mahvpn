package ir.mahvpn.app.vpn

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService as AndroidVpnService
import ir.mahvpn.app.model.ConfigStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * After a reboot, restores the VPN session — but only when the user had
 * a session running, has auto-reconnect enabled, and VPN permission is
 * still granted. Anything else and it quietly does nothing.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val store = ConfigStore(context.applicationContext)
        val (was, auto, name, text) = runBlocking {
            listOf(
                store.wasConnected.first().toString(),
                store.autoReconnect.first().toString(),
                store.savedName.first(),
                store.savedText.first()
            )
        }
        if (was != "true" || auto != "true" || text.isBlank()) return
        if (AndroidVpnService.prepare(context) != null) return // permission gone
        runCatching {
            context.startForegroundService(
                MahVpnService.connectIntent(
                    context,
                    name.ifBlank { "MahVPN" },
                    text
                )
            )
        }
    }
}
