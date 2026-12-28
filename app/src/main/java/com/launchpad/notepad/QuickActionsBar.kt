package com.launchpad.notepad

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun QaIcon(kind: String, tint: Color) {
    Canvas(Modifier.size(18.dp)) {
        val w = size.width; val h = size.height; val st = Stroke(w * 0.1f, cap = StrokeCap.Round)
        when (kind) {
            "photo" -> { drawRoundRect(tint, Offset(w * 0.1f, h * 0.25f), Size(w * 0.8f, h * 0.58f), CornerRadius(w * 0.12f), style = st); drawCircle(tint, w * 0.15f, Offset(w * 0.5f, h * 0.55f), style = st); drawLine(tint, Offset(w * 0.35f, h * 0.18f), Offset(w * 0.65f, h * 0.18f), w * 0.1f, StrokeCap.Round) }
            "copy" -> { drawRoundRect(tint, Offset(w * 0.3f, h * 0.12f), Size(w * 0.55f, h * 0.6f), CornerRadius(w * 0.1f), style = st); drawRoundRect(tint, Offset(w * 0.15f, h * 0.28f), Size(w * 0.55f, h * 0.6f), CornerRadius(w * 0.1f), style = st) }
            "share" -> { drawLine(tint, Offset(w * 0.5f, h * 0.62f), Offset(w * 0.5f, h * 0.15f), w * 0.1f, StrokeCap.Round); drawLine(tint, Offset(w * 0.32f, h * 0.32f), Offset(w * 0.5f, h * 0.14f), w * 0.1f, StrokeCap.Round); drawLine(tint, Offset(w * 0.68f, h * 0.32f), Offset(w * 0.5f, h * 0.14f), w * 0.1f, StrokeCap.Round); drawArc(tint, 0f, 180f, false, Offset(w * 0.16f, h * 0.45f), Size(w * 0.68f, h * 0.4f), style = st) }
            else -> { drawRoundRect(tint, Offset(w * 0.2f, h * 0.46f), Size(w * 0.6f, h * 0.42f), CornerRadius(w * 0.1f), style = st); drawArc(tint, 180f, 180f, false, Offset(w * 0.3f, h * 0.14f), Size(w * 0.4f, h * 0.52f), style = st) }
        }
    }
}

@Composable
fun QuickActionsBar(locked: Boolean, photos: List<String>, p: LpPalette, onPhoto: () -> Unit, onCopy: () -> Unit, onShare: () -> Unit, onLock: () -> Unit, onRemovePhoto: (String) -> Unit) {
    var previewPath by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Triple("photo", "Photo", p.ok) to onPhoto, Triple("copy", "Copy", p.accent) to onCopy, Triple("share", "Share", p.accent) to onShare, Triple("lock", if (locked) "Unlock" else "Lock", if (locked) p.ok else p.err) to onLock).forEach { (meta, act) ->
                Surface(shape = RoundedCornerShape(16.dp), color = if (locked && meta.first == "lock") p.hero else p.card, modifier = Modifier.weight(1f).border(1.dp, if (locked && meta.first == "lock") p.ok else p.border, RoundedCornerShape(16.dp)).clickable(onClick = act)) {
                    Column(Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(meta.third.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) { QaIcon(meta.first, meta.third) }
                        Text(meta.second, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = p.txt, maxLines = 1)
                    }
                }
            }
        }
        if (!locked && photos.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            photos.forEach { path ->
                val bmp = remember(path) { QuickActionsStore.decodeThumb(path)?.asImageBitmap() }
                if (bmp != null) Box(Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, p.border, RoundedCornerShape(12.dp)).clickable { previewPath = path }) {
                    Image(bmp, "Attachment", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Box(Modifier.align(Alignment.TopEnd).padding(2.dp).size(18.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.65f)).clickable { onRemovePhoto(path) }, contentAlignment = Alignment.Center) { Text("×", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
    previewPath?.let { path ->
        val big = remember(path) { QuickActionsStore.decodeThumb(path, 960)?.asImageBitmap() }
        AlertDialog(onDismissRequest = { previewPath = null }, containerColor = p.bg,
            text = { if (big != null) Image(big, "Photo", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp).clip(RoundedCornerShape(12.dp))) },
            confirmButton = { TextButton({ previewPath = null }) { Text("Close", color = p.accent) } },
            dismissButton = { TextButton({ onRemovePhoto(path); previewPath = null }) { Text("Remove", color = p.err) } })
    }
}

@Composable
fun PinUnlockDialog(user: LaunchpadUser, p: LpPalette, onUnlocked: () -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current; val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    var pin by remember { mutableStateOf("") }; var err by remember { mutableStateOf<String?>(null) }
    AlertDialog(onDismissRequest = onDismiss, containerColor = p.bg, title = { Text("Unlock To-Do's", fontWeight = FontWeight.Bold, color = p.txt) },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(pin, { if (it.length <= 4) pin = it.filter(Char::isDigit); err = null }, label = { Text("4-Digit Launchpad PIN") }, visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), singleLine = true, modifier = Modifier.fillMaxWidth())
            err?.let { Text(it, color = p.err, fontSize = 12.sp) }
        } },
        confirmButton = { Button({ when (val r = AuthStore.login(ctx, user.phone, pin)) { is AuthResult.Success -> onUnlocked(); is AuthResult.Error -> err = r.message } }, colors = ButtonDefaults.buttonColors(containerColor = p.accent)) { Text("Unlock", color = onAcc) } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = p.sub) } })
}
