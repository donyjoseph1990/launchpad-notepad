package com.launchpad.notepad

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
    user: LaunchpadUser, bgCard: Color, borderCol: Color, accent: Color,
    errCol: Color, txt: Color, sub: Color,
    onCheckUpdate: () -> Unit, onLogout: () -> Unit, onClose: () -> Unit
) {
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f))
            .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onClose() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp), color = bgCard,
            modifier = Modifier.fillMaxWidth().padding(18.dp)
                .border(1.dp, borderCol, RoundedCornerShape(20.dp))
                .clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(user.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = txt)
                Text("Mobile: ${user.phone}", fontSize = 12.sp, color = sub)
                Text("Email: ${user.email}", fontSize = 12.sp, color = sub)
                Text("Sync Code: ${user.syncCode}", fontSize = 12.sp, color = accent, fontWeight = FontWeight.SemiBold)
                Text("Version: v${BuildConfig.VERSION_NAME}", fontSize = 12.sp, color = sub)
                Spacer(Modifier.height(4.dp))
                Button({ onClose(); onCheckUpdate() }, colors = ButtonDefaults.buttonColors(containerColor = accent), modifier = Modifier.fillMaxWidth()) {
                    Text("Check for Updates", color = Color.White, fontSize = 12.sp)
                }
                OutlinedButton(onLogout, modifier = Modifier.fillMaxWidth()) { Text("Logout", color = errCol, fontSize = 12.sp) }
                TextButton(onClose, modifier = Modifier.align(Alignment.End)) { Text("Close", color = sub) }
            }
        }
    }
}
