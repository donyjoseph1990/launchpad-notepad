package com.launchpad.notepad

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeTabBody(
    tab: LpTab, notes: List<LpNote>, todos: List<LpTodo>, syncCode: String, p: LpPalette,
    onNewNote: () -> Unit, onAddNote: (String) -> Unit, onOpenNote: (LpNote) -> Unit,
    onToggleShare: (String) -> Unit, onAddTodo: (String) -> Unit, onToggleTodo: (String) -> Unit
) {
    val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    var draft by remember(tab) { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (tab == LpTab.NOTES || tab == LpTab.TODOS) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(draft, { draft = it }, placeholder = { Text(if (tab == LpTab.NOTES) "Note title (or tap + New)" else "Do something new...", fontSize = 12.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                Button({
                    val t = draft.trim()
                    if (tab == LpTab.NOTES) { if (t.isEmpty()) onNewNote() else { onAddNote(t); draft = "" } }
                    else if (t.isNotEmpty()) { onAddTodo(t); draft = "" }
                }, colors = ButtonDefaults.buttonColors(containerColor = p.accent)) {
                    Text(if (tab == LpTab.NOTES && draft.isBlank()) "+ New" else "+ Add", color = onAcc, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        when (tab) {
            LpTab.NOTES -> if (notes.isEmpty()) EmptyTabCard("No notes yet", "Tap + New above to open the Note Editor (B / I / U / Font).", p)
                else notes.forEach { n -> NoteListCard(n, p.card, p, { onOpenNote(n) }, { onToggleShare(n.id) }) }
            LpTab.TODOS -> {
                val open = todos.filter { !it.done }; val done = todos.filter { it.done }
                Text("${open.size} remaining · done items sink to the bottom", fontSize = 11.sp, color = p.sub)
                if (todos.isEmpty()) EmptyTabCard("Nothing here yet", "Add an item above. Paste-split & reminders Phase 5-il varum.", p) else {
                    open.forEach { t -> TodoRowCard(t, p) { onToggleTodo(t.id) } }
                    if (done.isNotEmpty()) {
                        Text("COMPLETED · ${done.size}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.sub)
                        done.forEach { t -> TodoRowCard(t, p) { onToggleTodo(t.id) } }
                    }
                }
            }
            LpTab.SHARED -> {
                val shared = notes.filter { it.shared }
                Text("Encrypted sync code: $syncCode", fontSize = 11.sp, color = p.accent, fontWeight = FontWeight.SemiBold)
                if (shared.isEmpty()) EmptyTabCard("No shared notes", "Note Editor-il 'Share this note' ON cheyyuka.", p)
                else shared.forEach { n -> NoteListCard(n, p.hero, p, { onOpenNote(n) }, { onToggleShare(n.id) }) }
            }
        }
    }
}

@Composable
private fun NoteListCard(n: LpNote, bg: Color, p: LpPalette, onOpen: () -> Unit, onToggleShare: () -> Unit) {
    val heading = n.title.ifBlank { n.body.lineSequence().firstOrNull()?.take(40) ?: "Untitled" }
    val preview = n.body.replace("\n", " ").trim()
    Surface(shape = RoundedCornerShape(14.dp), color = bg, modifier = Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Row(Modifier.padding(12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(heading, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (n.title.isNotBlank() && preview.isNotBlank()) Text(preview, fontSize = 12.sp, color = p.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Text(if (n.shared) "● Shared" else "Share", fontSize = 11.sp, color = if (n.shared) p.ok else p.accent, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(onClick = onToggleShare).padding(horizontal = 6.dp, vertical = 4.dp))
        }
    }
}

@Composable
private fun TodoRowCard(t: LpTodo, p: LpPalette, onClick: () -> Unit) {
    Surface(shape = RoundedCornerShape(14.dp), color = p.card, modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(if (t.done) "✓" else "○", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (t.done) p.ok else p.accent)
            Text(t.text, fontSize = 14.sp, color = if (t.done) p.sub else p.txt, textDecoration = if (t.done) TextDecoration.LineThrough else TextDecoration.None, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun EmptyTabCard(title: String, desc: String, p: LpPalette) {
    Surface(shape = RoundedCornerShape(16.dp), color = p.card, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = p.txt)
            Text(desc, fontSize = 12.sp, color = p.sub)
        }
    }
}
