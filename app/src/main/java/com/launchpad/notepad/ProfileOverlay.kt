package com.launchpad.notepad

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun ChipBtn(label: String, sel: Boolean, p: LpPalette, modifier: Modifier, onClick: () -> Unit) {
    val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(if (sel) p.accent else p.card).border(1.dp, if (sel) p.accent else p.border, RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        Text(label, fontSize = 11.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, color = if (sel) onAcc else p.txt)
    }
}

@Composable
fun ProfileOverlay(
    user: LaunchpadUser, currentTheme: LaunchpadTheme, bs: BubbleSettings, p: LpPalette,
    onSelectTheme: (LaunchpadTheme) -> Unit, onBubbleCfg: (BubbleSettings) -> Unit,
    onCheckUpdate: () -> Unit, onLogout: () -> Unit, onClose: () -> Unit
) {
    val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onClose() }, contentAlignment = Alignment.Center) {
        Surface(shape = RoundedCornerShape(20.dp), color = p.bg, modifier = Modifier.fillMaxWidth().padding(14.dp).border(1.dp, p.border, RoundedCornerShape(20.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(user.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.txt)
                Text("${user.phone} · ${user.email}", fontSize = 11.sp, color = p.sub)
                Text("Sync: ${user.syncCode} · v${BuildConfig.VERSION_NAME}", fontSize = 11.sp, color = p.accent, fontWeight = FontWeight.SemiBold)
                HorizontalDivider(color = p.border)
                Text("Bubble Settings", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.txt)
                Text("Size", fontSize = 11.sp, color = p.sub)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(42 to "Small", 52 to "Medium", 62 to "Large").forEach { (sz, lbl) -> ChipBtn(lbl, bs.sizeDp == sz, p, Modifier.weight(1f)) { onBubbleCfg(bs.copy(sizeDp = sz)) } }
                }
                Text("Opacity", fontSize = 11.sp, color = p.sub)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(50 to "50%", 75 to "75%", 100 to "100%").forEach { (al, lbl) -> ChipBtn(lbl, bs.opacityPct == al, p, Modifier.weight(1f)) { onBubbleCfg(bs.copy(opacityPct = al)) } }
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Text("Snap bubble to side edge", fontSize = 12.sp, color = p.txt)
                    Switch(bs.snapEdge, { onBubbleCfg(bs.copy(snapEdge = it)) }, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = p.accent))
                }
                HorizontalDivider(color = p.border)
                Text("Themes (5 Themes)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.txt)
                LaunchpadTheme.entries.forEach { t ->
                    val sel = t == currentTheme
                    Row(Modifier.fillMaxWidth().background(if (sel) p.hero else Color.Transparent, RoundedCornerShape(10.dp)).clickable { onSelectTheme(t) }.padding(horizontal = 10.dp, vertical = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Text(t.label, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, color = p.txt)
                        if (sel) Text("✓", color = p.accent, fontWeight = FontWeight.Bold)
                    }
                }
                HorizontalDivider(color = p.border)
                Surface(shape = RoundedCornerShape(12.dp), color = p.card, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Creator Info", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.accent)
                        Text("Doney · Launchpad v${BuildConfig.VERSION_NAME}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = p.txt)
                        Text("Floating 1.5 cm notepad · Offline-first + encrypted sync", fontSize = 10.sp, color = p.sub)
                        Text("github.com/donyjoseph1990/launchpad-notepad", fontSize = 10.sp, color = p.sub)
                    }
                }
                Button({ onClose(); onCheckUpdate() }, colors = ButtonDefaults.buttonColors(containerColor = p.accent), modifier = Modifier.fillMaxWidth()) { Text("Check for Updates", color = onAcc, fontSize = 12.sp) }
                OutlinedButton(onLogout, modifier = Modifier.fillMaxWidth()) { Text("Logout", color = p.err, fontSize = 12.sp) }
                TextButton(onClose, modifier = Modifier.align(Alignment.End)) { Text("Close", color = p.sub) }
            }
        }
    }
}
