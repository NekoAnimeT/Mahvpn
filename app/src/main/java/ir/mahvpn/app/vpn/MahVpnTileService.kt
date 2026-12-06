package ir.mahvpn.app.vpn

import android.content.Intent
import android.net.VpnService
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.RequiresApi
import ir.mahvpn.app.MainActivity
import ir.mahvpn.app.model.ConfigStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Quick Settings tile — toggle MahVPN from the system shade without opening the app.
 */
@RequiresApi(Build.VERSION_CODES.N)
class MahVpnTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        if (MahVpnService.isServiceRunning) {
            startService(
                Intent(this, MahVpnService::class.java).apply {
                    action = MahVpnService.ACTION_DISCONNECT
                }
            )
            updateTileState()
            return
        }

        val prepare = VpnService.prepare(this)
        if (prepare != null) {
            val main = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivityAndCollapse(main)
            return
        }

        // Load last saved config and connect
        val store = ConfigStore(applicationContext)
        val (name, json) = runBlocking {
            store.savedName.first() to store.savedText.first()
        }
        if (json.isBlank()) {
            val main = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivityAndCollapse(main)
            return
        }
        val intent = MahVpnService.connectIntent(
            this,
            name.ifBlank { "MahVPN" },
            json
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        updateTileState()
    }

    private fun updateTileState() {
        qsTile?.apply {
            val on = MahVpnService.isServiceRunning
            state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = "MahVPN"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = if (on) "متصل" else "خاموش"
            }
            updateTile()
        }
    }
}
