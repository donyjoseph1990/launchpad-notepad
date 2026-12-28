package com.launchpad.notepad

import androidx.compose.foundation.border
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
import java.io.File

@Composable
fun UpdateBanner(
    info: UpdateInfo, canInstall: Boolean, heroBg: Color, accent: Color,
    okCol: Color, errCol: Color, txt: Color, sub: Color, onClose: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var state by remember { mutableStateOf(UpdateState()) }
    var err by remember { mutableStateOf<String?>(null) }
    var apk by remember(info.versionName) { mutableStateOf<File?>(null) }

    Surface(shape = RoundedCornerShape(16.dp), color = heroBg, modifier = Modifier.fillMaxWidth().border(1.dp, accent, RoundedCornerShape(16.dp))) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Puthiya Update Ready (${info.versionName})", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = txt)
            if (info.sizeLabel.isNotBlank()) Text("Size: ${info.sizeLabel} · Data safe aayi update aakum", fontSize = 11.sp, color = sub)
            if (!busy) err?.let { Text(it, fontSize = 11.sp, color = errCol) }
            val saved = apk
            when {
                busy -> {
                    LinearProgressIndicator(progress = { state.progress / 100f }, modifier = Modifier.fillMaxWidth(), color = accent)
                    Text(state.statusText, fontSize = 11.sp, color = txt)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton({ AutoUpdater.cancelActive(ctx); busy = false; err = "Cancelled" }, Modifier.weight(1f)) { Text("Cancel", fontSize = 12.sp, color = txt) }
                        OutlinedButton({ AutoUpdater.openInBrowser(ctx, info.apkUrl) }, Modifier.weight(1f)) { Text("Browser", fontSize = 12.sp, color = accent) }
                    }
                }
                saved != null && saved.exists() && !canInstall -> {
                    Text("Allow 'Install unknown apps' to finish update.", fontSize = 11.sp, color = errCol)
                    Button({ AutoUpdater.openInstallPermissionSettings(ctx) }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = accent)) { Text("Allow Unknown Apps", fontSize = 12.sp, color = Color.White) }
                }
                saved != null && saved.exists() -> Button({
                    when (val r = AutoUpdater.launchInstaller(ctx, saved)) {
                        is UpdateOutcome.InstallerLaunched -> { apk = null; onClose() }
                        is UpdateOutcome.Failed -> err = r.message
                        is UpdateOutcome.PermissionRequired -> Unit
                    }
                }, Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = okCol)) { Text("Install Downloaded APK", fontSize = 12.sp, color = Color.White) }
                else -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button({
                            busy = true; err = null
                            scope.launch {
                                when (val r = AutoUpdater.downloadAndInstall(ctx, info.apkUrl) { state = it }) {
                                    is UpdateOutcome.InstallerLaunched -> { busy = false; onClose() }
                                    is UpdateOutcome.PermissionRequired -> { busy = false; apk = r.apkFile }
                                    is UpdateOutcome.Failed -> { busy = false; err = r.message }
                                }
                            }
                        }, Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = accent)) { Text("Update Now", fontSize = 12.sp, color = Color.White) }
                        OutlinedButton({ AutoUpdater.openInBrowser(ctx, info.apkUrl) }, Modifier.weight(1f)) { Text("Browser", fontSize = 12.sp, color = txt) }
                    }
                    TextButton({ onClose() }, Modifier.align(Alignment.End)) { Text("Later", fontSize = 12.sp, color = sub) }
                }
            }
        }
    }
}
