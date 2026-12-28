package com.launchpad.notepad

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun BubbleCard(hasPerm: Boolean, bubbleOn: Boolean, cardBg: Color, accent: Color, txt: Color, sub: Color, onToggle: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    Surface(shape = RoundedCornerShape(16.dp), color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Floating Home Icon", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = txt)
            Text("Screen-il evideyum (icon-ukalude mukalil vare) drag cheythu vekkam.", fontSize = 12.sp, color = sub)
            if (!hasPerm) {
                Button({ ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}"))) },
                    colors = ButtonDefaults.buttonColors(containerColor = accent), modifier = Modifier.fillMaxWidth()) {
                    Text("Allow 'Display over other apps'", color = Color.White, fontSize = 12.sp)
                }
            } else Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ ctx.startForegroundService(Intent(ctx, LaunchpadOverlayService::class.java)); onToggle(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = accent), modifier = Modifier.weight(1f)) {
                    Text(if (bubbleOn) "Bubble Active" else "Start Bubble", color = Color.White, fontSize = 12.sp)
                }
                OutlinedButton({
                    ctx.stopService(Intent(ctx, LaunchpadOverlayService::class.java))
                    ctx.getSharedPreferences(LaunchpadOverlayService.PREFS, Context.MODE_PRIVATE).edit().putBoolean(LaunchpadOverlayService.KEY_ENABLED, false).apply()
                    onToggle(false)
                }, modifier = Modifier.weight(1f)) { Text("Hide", color = txt, fontSize = 12.sp) }
            }
        }
    }
}

@Composable
fun SyncCard(user: LaunchpadUser, cfg: SyncConfig, cardBg: Color, accent: Color, okCol: Color, txt: Color, sub: Color, borderCol: Color, checking: Boolean, checkMsg: String?, onCfg: (SyncConfig) -> Unit, onCheck: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var draft by remember(cfg.endpointUrl) { mutableStateOf(cfg.endpointUrl) }
    var msg by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Surface(shape = RoundedCornerShape(16.dp), color = cardBg, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Encrypted Sync & Updates", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = txt)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Your Sync Code", fontSize = 11.sp, color = sub)
                    Text(user.syncCode, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = accent)
                }
                OutlinedButton({
                    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Sync Code", user.syncCode))
                    Toast.makeText(ctx, "Sync Code copied", Toast.LENGTH_SHORT).show()
                }) { Text("Copy", fontSize = 12.sp, color = txt) }
            }
            HorizontalDivider(color = borderCol)
            OutlinedTextField(draft, { draft = it }, label = { Text("Cloud Endpoint (https://...)", fontSize = 11.sp) }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(enabled = !busy, onClick = {
                    val clean = draft.trim()
                    if (clean.isEmpty()) { CloudSyncClient.saveConfig(ctx, "", false); onCfg(CloudSyncClient.getConfig(ctx)); msg = "Local-only mode." }
                    else { busy = true; msg = null; scope.launch {
                        when (val r = CloudSyncClient.testConnection(clean, user.syncCode)) {
                            is SyncTestResult.Ok -> { CloudSyncClient.saveConfig(ctx, clean, true); msg = r.message }
                            is SyncTestResult.Failed -> { CloudSyncClient.saveConfig(ctx, clean, false); msg = r.message }
                        }
                        onCfg(CloudSyncClient.getConfig(ctx)); busy = false
                    }}
                }, modifier = Modifier.weight(1f)) { Text(if (busy) "Testing..." else "Save & Test", fontSize = 12.sp, color = txt) }
                Button(enabled = !checking, onClick = onCheck, colors = ButtonDefaults.buttonColors(containerColor = accent), modifier = Modifier.weight(1f)) {
                    Text(if (checking) "Checking..." else "Check Update", fontSize = 12.sp, color = Color.White)
                }
            }
            msg?.let { Text(it, fontSize = 11.sp, color = if (cfg.enabled) okCol else sub) }
            checkMsg?.let { Text(it, fontSize = 11.sp, color = okCol) }
        }
    }
}
