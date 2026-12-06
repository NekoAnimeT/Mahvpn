package ir.mahvpn.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.mahvpn.app.ui.components.GlassCard
import ir.mahvpn.app.ui.theme.LocalMahColors

/**
 * Routing & split-tunneling screen (v2 scaffold).
 * Full per-app list is wired from Settings excludedApps for now.
 */
@Composable
fun RoutingScreen(
    excludedCount: Int = 0,
    onOpenAppPicker: () -> Unit = {}
) {
    val c = LocalMahColors.current
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("مسیریابی هوشمند", color = c.onBg, fontSize = 20.sp, fontWeight = FontWeight.Medium)

        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("حالت هوشمند ایران", color = c.onBg, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(
                    "دامنه‌ها و آی‌پی‌های ایرانی مستقیم باز می‌شوند؛ ترافیک بین‌الملل از تونل عبور می‌کند.",
                    color = c.faint, fontSize = 12.5.sp
                )
            }
        }

        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("استثنای اپلیکیشن‌ها", color = c.onBg, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text(
                    if (excludedCount == 0) "هیچ اپی از تونل خارج نشده است"
                    else "$excludedCount اپ از مسیر VPN خارج شده‌اند",
                    color = c.faint, fontSize = 12.5.sp
                )
                Text(
                    "برای انتخاب اپ‌های بانکی و داخلی به تنظیمات → اپ‌های مستثنی بروید.",
                    color = c.muted, fontSize = 12.sp
                )
            }
        }

        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("DNS رمزنگاری‌شده", color = c.onBg, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Text("Cloudflare · Google · Quad9 — در نسخه‌های بعدی قابل انتخاب از اینجا.", color = c.faint, fontSize = 12.5.sp)
            }
        }
    }
}
