package com.launchpad.notepad

import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ProfileOverlay(
    user: LaunchpadUser, currentTheme: LaunchpadTheme, p: LpPalette,
    onSelectTheme: (LaunchpadTheme) -> Unit, onCheckUpdate: () -> Unit,
    onLogout: () -> Unit, onClose: () -> Unit
) {
    val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.4f))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onClose() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp), color = p.bg,
            modifier = Modifier.fillMaxWidth().padding(14.dp)
                .border(1.dp, p.border, RoundedCornerShape(20.dp))
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(user.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.txt)
                Text("${user.phone} · ${user.email}", fontSize = 11.sp, color = p.sub)
                Text("Sync: ${user.syncCode} · v${BuildConfig.VERSION_NAME}", fontSize = 11.sp, color = p.accent, fontWeight = FontWeight.SemiBold)
                HorizontalDivider(color = p.border)
                Text("Themes (5 Themes)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.txt)
                LaunchpadTheme.entries.forEach { t ->
                    val sel = t == currentTheme
                    Row(
                        Modifier.fillMaxWidth().background(if (sel) p.hero else Color.Transparent, RoundedCornerShape(10.dp))
                            .clickable { onSelectTheme(t) }.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(t.label, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal, color = p.txt)
                        if (sel) Text("✓", color = p.accent, fontWeight = FontWeight.Bold)
                    }
                }
                HorizontalDivider(color = p.border)
                Button({ onClose(); onCheckUpdate() }, colors = ButtonDefaults.buttonColors(containerColor = p.accent), modifier = Modifier.fillMaxWidth()) {
                    Text("Check for Updates", color = onAcc, fontSize = 12.sp)
                }
                OutlinedButton(onLogout, modifier = Modifier.fillMaxWidth()) { Text("Logout", color = p.err, fontSize = 12.sp) }
                TextButton(onClose, modifier = Modifier.align(Alignment.End)) { Text("Close", color = p.sub) }
            }
        }
    }
}
