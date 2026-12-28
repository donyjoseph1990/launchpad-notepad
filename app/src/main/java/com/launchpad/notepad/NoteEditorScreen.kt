package com.launchpad.notepad

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.UUID

@Composable
fun NoteEditorScreen(initial: LpNote?, user: LaunchpadUser, cloudOn: Boolean, p: LpPalette, onProfile: () -> Unit, onSave: (LpNote) -> Unit, onDelete: (String) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current; val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    val id = remember(initial?.id) { initial?.id ?: UUID.randomUUID().toString() }
    var saved by remember(id) { mutableStateOf(initial != null) }
    var touched by remember(id) { mutableStateOf(false) }
    var title by remember(id) { mutableStateOf(initial?.title ?: "") }
    var body by remember(id) { mutableStateOf(initial?.body ?: "") }
    var shared by remember(id) { mutableStateOf(initial?.shared ?: false) }
    var bold by remember(id) { mutableStateOf(initial?.isBold ?: false) }
    var italic by remember(id) { mutableStateOf(initial?.isItalic ?: false) }
    var underline by remember(id) { mutableStateOf(initial?.isUnderline ?: false) }
    var sizeSp by remember(id) { mutableIntStateOf(initial?.fontSizeSp ?: 15) }
    var fontKey by remember(id) { mutableStateOf(initial?.fontKey ?: "sans") }
    var hint by remember { mutableStateOf("Saved automatically · empty notes are not saved") }
    fun build() = LpNote(id, title.trim(), body, shared, System.currentTimeMillis(), bold, italic, underline, sizeSp, fontKey)
    val flush: () -> Unit = {
        if (title.isBlank() && body.isBlank()) { if (saved) onDelete(id) }
        else if (touched || !saved) { onSave(build()); saved = true }
        onBack()
    }
    BackHandler { flush() }
    LaunchedEffect(title, body, shared, bold, italic, underline, sizeSp, fontKey) {
        if (!touched) return@LaunchedEffect
        if (title.isBlank() && body.isBlank()) { hint = "Saved automatically · empty notes are not saved"; return@LaunchedEffect }
        delay(300); onSave(build()); saved = true
        val words = body.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        hint = "Saved · $words words · ${sizeSp}sp"
    }
    Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.size(34.dp).clip(CircleShape).background(p.card).border(1.dp, p.border, CircleShape).clickable(onClick = flush), contentAlignment = Alignment.Center) { Text("<", color = p.txt, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
                Column(Modifier.weight(1f)) {
                    Text("Note", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = p.txt, maxLines = 1)
                    Text(if (shared) "Shared via sync code" else "Only on this phone", fontSize = 11.sp, color = p.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Box(Modifier.size(36.dp).clip(CircleShape).background(p.accent).clickable(onClick = onProfile), contentAlignment = Alignment.Center) { Text(AuthStore.getInitials(user.name), color = onAcc, fontWeight = FontWeight.Bold, fontSize = 12.sp) }
        }
        Text(if (cloudOn) "● Live sync on · encrypted" else "● Local vault · encrypted ready", fontSize = 11.sp, color = if (cloudOn) p.ok else p.sub)
        Surface(shape = RoundedCornerShape(18.dp), color = p.card, modifier = Modifier.fillMaxWidth().weight(1f).border(1.dp, p.border, RoundedCornerShape(18.dp))) {
            Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicTextField(title, { title = it; touched = true }, singleLine = true, cursorBrush = SolidColor(p.accent), textStyle = TextStyle(color = p.txt, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = lpFontFamily(fontKey)), modifier = Modifier.fillMaxWidth(), decorationBox = { inner -> Box { if (title.isEmpty()) Text("Title", color = p.sub, fontSize = 18.sp, fontWeight = FontWeight.Bold); inner() } })
                HorizontalDivider(color = p.border)
                NoteFormatBar(bold, italic, underline, fontKey, p, { bold = !bold; touched = true }, { italic = !italic; touched = true }, { underline = !underline; touched = true }, { sizeSp = (sizeSp - 2).coerceAtLeast(12); touched = true }, { sizeSp = (sizeSp + 2).coerceAtMost(28); touched = true }, { fontKey = nextFontKey(fontKey); touched = true })
                BasicTextField(body, { body = it; touched = true }, cursorBrush = SolidColor(p.accent), textStyle = TextStyle(color = p.txt, fontSize = sizeSp.sp, fontFamily = lpFontFamily(fontKey), fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, textDecoration = if (underline) TextDecoration.Underline else TextDecoration.None), modifier = Modifier.fillMaxWidth().weight(1f), decorationBox = { inner -> Box(Modifier.fillMaxSize()) { if (body.isEmpty()) Text("Write your note...", color = p.sub, fontSize = sizeSp.sp, fontFamily = lpFontFamily(fontKey)); inner() } })
            }
        }
        Text(hint, fontSize = 10.sp, color = p.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
        NoteShareBar(shared, user.syncCode, p, { shared = it; touched = true }, {
            val plain = "$title\n---\n$body"
            if (title.isBlank() && body.isBlank()) Toast.makeText(ctx, "Note is empty", Toast.LENGTH_SHORT).show()
            else {
                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("Encrypted Note", CryptoHelper.encrypt(plain, user.syncCode)))
                Toast.makeText(ctx, "Encrypted note copied", Toast.LENGTH_SHORT).show()
            }
        }, if (saved) { { onDelete(id); onBack() } } else null)
    }
}
