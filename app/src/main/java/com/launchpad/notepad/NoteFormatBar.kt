package com.launchpad.notepad

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

fun lpFontFamily(key: String) = when (key) { "serif" -> FontFamily.Serif; "mono" -> FontFamily.Monospace; else -> FontFamily.SansSerif }
fun nextFontKey(key: String) = when (key) { "sans" -> "serif"; "serif" -> "mono"; else -> "sans" }
fun fontShortLabel(key: String) = when (key) { "serif" -> "Serif"; "mono" -> "Mono"; else -> "Font" }

@Composable
private fun FmtChip(lbl: String, active: Boolean, p: LpPalette, modifier: Modifier, w: FontWeight = FontWeight.Medium, st: FontStyle = FontStyle.Normal, dec: TextDecoration = TextDecoration.None, onClick: () -> Unit) {
    val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    Box(
        modifier.height(34.dp).clip(RoundedCornerShape(10.dp))
            .background(if (active) p.accent else p.bg)
            .border(1.dp, if (active) p.accent else p.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Text(lbl, fontSize = 12.sp, fontWeight = w, fontStyle = st, textDecoration = dec, color = if (active) onAcc else p.txt, maxLines = 1) }
}

@Composable
fun NoteFormatBar(bold: Boolean, italic: Boolean, underline: Boolean, fontKey: String, p: LpPalette, onBold: () -> Unit, onItalic: () -> Unit, onUnderline: () -> Unit, onSmaller: () -> Unit, onLarger: () -> Unit, onFont: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        FmtChip("B", bold, p, Modifier.weight(1f), w = FontWeight.Bold, onClick = onBold)
        FmtChip("I", italic, p, Modifier.weight(1f), st = FontStyle.Italic, onClick = onItalic)
        FmtChip("U", underline, p, Modifier.weight(1f), dec = TextDecoration.Underline, onClick = onUnderline)
        FmtChip("A-", false, p, Modifier.weight(1f), onClick = onSmaller)
        FmtChip("A+", false, p, Modifier.weight(1f), onClick = onLarger)
        FmtChip(fontShortLabel(fontKey), fontKey != "sans", p, Modifier.weight(1.25f), onClick = onFont)
    }
}

@Composable
fun NoteShareBar(shared: Boolean, syncCode: String, p: LpPalette, onToggle: (Boolean) -> Unit, onCopyEncrypted: () -> Unit, onDelete: (() -> Unit)?) {
    Surface(shape = RoundedCornerShape(16.dp), color = if (shared) p.hero else p.card, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Share this note", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = p.txt)
                    Text("Sync encrypted with code · $syncCode", fontSize = 11.sp, color = p.sub, maxLines = 1)
                }
                Switch(checked = shared, onCheckedChange = onToggle, colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = p.accent))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onCopyEncrypted, Modifier.weight(1f), contentPadding = PaddingValues(vertical = 4.dp)) { Text("Copy Encrypted", fontSize = 11.sp, color = p.txt) }
                if (onDelete != null) OutlinedButton(onDelete, Modifier.weight(1f), contentPadding = PaddingValues(vertical = 4.dp)) { Text("Delete", fontSize = 11.sp, color = p.err) }
            }
        }
    }
}
