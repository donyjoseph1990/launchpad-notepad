package com.launchpad.notepad

import android.content.Context
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var resumeTick = mutableIntStateOf(0)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { val tick by resumeTick; LaunchpadShell(tick) { finish() } }
    }
    override fun onResume() { super.onResume(); resumeTick.intValue++ }
}

@Composable
private fun LaunchpadShell(resumeTick: Int, onDismiss: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val dm = ctx.resources.displayMetrics; val den = LocalDensity.current
    val mH = with(den) { ((15f / 25.4f) * dm.xdpi).toDp() }
    val mV = with(den) { ((15f / 25.4f) * dm.ydpi).toDp() }
    val hasOverlay = remember(resumeTick) { Settings.canDrawOverlays(ctx) }
    val canInstall = remember(resumeTick) { AutoUpdater.canInstallPackages(ctx) }
    var bubbleOn by remember(resumeTick) { mutableStateOf(ctx.getSharedPreferences(LaunchpadOverlayService.PREFS, Context.MODE_PRIVATE).getBoolean(LaunchpadOverlayService.KEY_ENABLED, false)) }
    var user by remember { mutableStateOf(AuthStore.getCurrentUser(ctx)) }
    var cfg by remember { mutableStateOf(CloudSyncClient.getConfig(ctx)) }
    var showProfile by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var checking by remember { mutableStateOf(false) }
    var checkMsg by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { AutoUpdater.checkForUpdate()?.let { updateInfo = it } }

    val bg = Color(0xFFF7F3E8); val card = Color(0xFFECE7D9); val hero = Color(0xFFF1E3CF)
    val accent = Color(0xFFD4942A); val okCol = Color(0xFF2E7D52); val errCol = Color(0xFFB33939)
    val txt = Color(0xFF1F1D18); val sub = Color(0xFF6B6559); val borderCol = Color(0xFFD5CEBE)
    val doCheck: () -> Unit = { if (!checking) { checking = true; checkMsg = null; scope.launch {
        val r = AutoUpdater.checkForUpdate(); checking = false
        if (r != null) updateInfo = r else checkMsg = "Latest version (v${BuildConfig.VERSION_NAME})"
    } } }

    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onDismiss() }) {
        Surface(Modifier.fillMaxSize().padding(horizontal = mH, vertical = mV).imePadding().border(1.dp, borderCol, RoundedCornerShape(24.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}, shape = RoundedCornerShape(24.dp), color = bg, tonalElevation = 8.dp) {
            Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Launchpad", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("v${BuildConfig.VERSION_NAME} · ${if (cfg.enabled) "● Cloud sync" else "● Local vault"}", fontSize = 11.sp, color = if (cfg.enabled) okCol else sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.width(8.dp))
                        Box(Modifier.size(38.dp).clip(CircleShape).background(accent).clickable { if (user != null) showProfile = true }, contentAlignment = Alignment.Center) {
                            Text(user?.let { AuthStore.getInitials(it.name) } ?: "LP", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                    updateInfo?.let { UpdateBanner(it, canInstall, hero, accent, okCol, errCol, txt, sub) { updateInfo = null } }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val u = user
                        if (u == null) AuthPanel(card, accent, errCol, txt, sub) { user = it } else {
                            BubbleCard(hasOverlay, bubbleOn, card, accent, txt, sub) { bubbleOn = it }
                            SyncCard(u, cfg, card, accent, okCol, txt, sub, borderCol, checking, checkMsg, { cfg = it }, doCheck)
                            Surface(shape = RoundedCornerShape(16.dp), color = card, modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Phase 2 Ready · ${u.name}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = accent)
                                    Text("Phase 3–6 updates app open aakumbol auto-update aayi varum.", fontSize = 12.sp, color = sub)
                                }
                            }
                        }
                    }
                    OutlinedButton(onDismiss, Modifier.fillMaxWidth()) { Text("Close Panel", color = txt) }
                }
                val pu = user
                if (showProfile && pu != null) ProfileOverlay(pu, bg, borderCol, accent, errCol, txt, sub, doCheck, { AuthStore.logout(ctx); user = null; showProfile = false }) { showProfile = false }
            }
        }
    }
}
