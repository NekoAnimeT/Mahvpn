package ir.mahvpn.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.mahvpn.app.model.AetherConfig
import ir.mahvpn.app.ui.theme.Danger
import ir.mahvpn.app.ui.theme.LocalMahColors
import ir.mahvpn.app.ui.theme.Success

/**
 * Aether config builder + saved list. The whole tab fits on one
 * screen: saved configs on top (compact rows), the builder below,
 * no vertical scrolling anywhere.
 */
@Composable
fun AetherTab(
    configs: List<AetherConfig>,
    selectedId: String,
    onSelect: (AetherConfig) -> Unit,
    onSave: (AetherConfig) -> Unit,
    onDelete: (AetherConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    val m = LocalMahColors.current
    val clipboard = LocalClipboardManager.current
    var editing by remember { mutableStateOf<AetherConfig?>(null) }
    var showBuilder by remember { mutableStateOf(false) }
    var importText by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }

    Column(
        modifier.fillMaxSize().background(c.background)
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("کانفیگ‌های Aether", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = c.onBackground)
                Text("خودتان بسازید، روی همین گوشی ذخیره می‌شود", fontSize = 12.sp, color = c.onSurfaceVariant)
            }
            Button(
                onClick = { editing = null; showBuilder = true; message = null },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text("ساخت کانفیگ", fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        if (showBuilder) {
            AetherBuilderForm(
                initial = editing ?: AetherConfig(),
                onCancel = { showBuilder = false },
                onSave = { cfg ->
                    onSave(cfg)
                    showBuilder = false
                    message = "کانفیگ «${cfg.name}» ذخیره شد"
                },
                modifier = Modifier.weight(1f)
            )
        } else {
            // Saved configs (compact; the list area flexes, page never scrolls)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (configs.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(18.dp), color = c.surface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, m.line),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(18.dp)) {
                            Text("هنوز کانفیگی نساخته‌اید", fontWeight = FontWeight.Bold, color = c.onSurface, fontSize = 14.5.sp)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "با دکمه ساخت کانفیگ، پروتکل و روش اتصال را انتخاب کنید؛ یا یک لینک aether:// را پایین وارد کنید.",
                                color = c.onSurfaceVariant, fontSize = 12.5.sp
                            )
                        }
                    }
                }
                configs.take(6).forEach { cfg ->
                    val selected = cfg.id == selectedId
                    Surface(
                        shape = RoundedCornerShape(16.dp), color = c.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) c.primary else m.line
                        ),
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(cfg) }
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (selected) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = Success, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    cfg.name, color = c.onSurface, fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    cfg.summaryFa(), color = c.onSurfaceVariant,
                                    fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(cfg.toLink()))
                                    message = "لینک کانفیگ کپی شد"
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, "کپی لینک", tint = c.onSurfaceVariant, modifier = Modifier.size(17.dp))
                            }
                            IconButton(
                                onClick = { editing = cfg; showBuilder = true; message = null },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, "ویرایش", tint = c.onSurfaceVariant, modifier = Modifier.size(17.dp))
                            }
                            IconButton(
                                onClick = { onDelete(cfg) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(Icons.Rounded.DeleteOutline, "حذف", tint = Danger, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }
                if (configs.size > 6) {
                    Text(
                        "و ${configs.size - 6} کانفیگ دیگر؛ برای دیدن همه، چندتایی را حذف کنید.",
                        color = c.onSurfaceVariant, fontSize = 11.5.sp
                    )
                }
            }

            if (message != null) {
                Text(message.orEmpty(), color = Success, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
            }

            // Import by link
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    placeholder = { Text("لینک aether:// را اینجا بچسبانید", fontSize = 12.5.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val parsed = AetherConfig.parseLink(importText)
                        if (parsed == null) {
                            message = null
                            importText = importText
                        } else {
                            onSave(parsed)
                            importText = ""
                            message = "کانفیگ «${parsed.name}» وارد شد"
                        }
                    },
                    enabled = importText.isNotBlank(),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                ) { Text("وارد کردن", fontSize = 13.sp) }
            }
            if (importText.isNotBlank() && AetherConfig.parseLink(importText) == null) {
                Spacer(Modifier.height(6.dp))
                Text("این لینک aether:// معتبر نیست", color = Danger, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun AetherBuilderForm(
    initial: AetherConfig,
    onCancel: () -> Unit,
    onSave: (AetherConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.colorScheme
    var name by remember(initial.id) { mutableStateOf(initial.name) }
    var protocol by remember(initial.id) { mutableStateOf(initial.protocol) }
    var endpoint by remember(initial.id) { mutableStateOf(initial.endpoint) }
    var scan by remember(initial.id) { mutableStateOf(initial.scan) }
    var ipVersion by remember(initial.id) { mutableStateOf(initial.ipVersion) }
    var transport by remember(initial.id) { mutableStateOf(initial.transport) }
    var psiphon by remember(initial.id) { mutableStateOf(initial.psiphon) }
    var psiphonMode by remember(initial.id) { mutableStateOf(initial.psiphonMode) }
    var region by remember(initial.id) { mutableStateOf(initial.region) }
    val endpointOk = AetherConfig.endpointValid(endpoint)

    Column(modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text("نام کانفیگ", fontSize = 12.sp) },
            singleLine = true, shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        ChipRow(
            label = "پروتکل",
            options = listOf(
                "masque" to "MASQUE", "wg" to "WireGuard",
                "gool" to "Gool", "mim" to "MASQUE در MASQUE"
            ),
            selected = protocol, onSelect = { protocol = it }
        )
        if (protocol == "masque" || protocol == "mim") {
            Spacer(Modifier.height(8.dp))
            ChipRow(
                label = "انتقال",
                options = listOf("h2" to "HTTP/2", "h3" to "HTTP/3"),
                selected = transport, onSelect = { transport = it }
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = endpoint, onValueChange = { endpoint = it.trim() },
                label = { Text("نقطه اتصال (اختیاری)", fontSize = 12.sp) },
                placeholder = { Text("خالی = اسکن خودکار", fontSize = 12.sp) },
                singleLine = true, shape = RoundedCornerShape(12.dp),
                isError = !endpointOk,
                modifier = Modifier.weight(1.2f)
            )
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                ChipRow(
                    label = "اسکن",
                    options = listOf(
                        "turbo" to "سریع", "balanced" to "متعادل",
                        "thorough" to "کامل", "ironclad" to "دقیق"
                    ),
                    selected = scan, onSelect = { scan = it }
                )
            }
        }
        if (!endpointOk) {
            Text("نقطه اتصال باید به شکل آی‌پی:پورت باشد", color = Danger, fontSize = 11.5.sp)
        }
        Spacer(Modifier.height(8.dp))
        ChipRow(
            label = "نسخه آی‌پی",
            options = listOf("both" to "هر دو", "v4" to "IPv4", "v6" to "IPv6"),
            selected = ipVersion, onSelect = { ipVersion = it }
        )
        Spacer(Modifier.height(8.dp))
        ChipRow(
            label = "سایفون",
            options = listOf(
                "off" to "خاموش", "chain" to "داخل تونل",
                "reverse" to "تونل از سایفون", "only" to "فقط سایفون"
            ),
            selected = psiphon, onSelect = { psiphon = it }
        )
        if (psiphon != "off") {
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1.4f)) {
                    ChipRow(
                        label = "روش سایفون",
                        options = listOf(
                            "auto" to "خودکار", "cdn" to "CDN", "direct" to "مستقیم"
                        ),
                        selected = psiphonMode, onSelect = { psiphonMode = it }
                    )
                }
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(
                    value = region,
                    onValueChange = { region = it.trim().uppercase().take(2) },
                    label = { Text("کشور خروجی", fontSize = 12.sp) },
                    placeholder = { Text("DE", fontSize = 12.sp) },
                    singleLine = true, shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(0.7f)
                )
            }
        }

        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onCancel, shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            ) { Text("انصراف") }
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name.ifBlank { "اتصال من" },
                            protocol = protocol,
                            endpoint = endpoint.trim(),
                            scan = scan,
                            ipVersion = ipVersion,
                            transport = transport,
                            psiphon = psiphon,
                            psiphonMode = psiphonMode,
                            region = region.trim().uppercase()
                        )
                    )
                },
                enabled = endpointOk,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1.4f)
            ) { Text("ذخیره کانفیگ") }
        }
    }
}

@Composable
private fun ChipRow(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit
) {
    val c = MaterialTheme.colorScheme
    val m = LocalMahColors.current
    Column {
        Text(label, color = c.onSurfaceVariant, fontSize = 11.5.sp)
        Spacer(Modifier.height(5.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { (value, text) ->
                val active = value == selected
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp))
                        .background(if (active) c.primary else c.surface)
                        .border(1.dp, if (active) c.primary else m.line, RoundedCornerShape(10.dp))
                        .clickable { onSelect(value) }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(
                        text,
                        color = if (active) c.onPrimary else c.onSurface,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
