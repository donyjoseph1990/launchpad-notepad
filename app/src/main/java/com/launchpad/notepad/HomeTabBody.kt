package com.launchpad.notepad

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HomeTabBody(
    tab: LpTab, notes: List<LpNote>, todos: List<LpTodo>, syncCode: String, p: LpPalette,
    onAddNote: (String) -> Unit, onToggleShare: (String) -> Unit,
    onAddTodo: (String) -> Unit, onToggleTodo: (String) -> Unit
) {
    val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    var draft by remember(tab) { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (tab == LpTab.NOTES || tab == LpTab.TODOS) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(draft, { draft = it }, placeholder = { Text(if (tab == LpTab.NOTES) "Quick note title..." else "Do something new...", fontSize = 12.sp) }, singleLine = true, modifier = Modifier.weight(1f))
                Button({
                    val t = draft.trim()
                    if (t.isNotEmpty()) { if (tab == LpTab.NOTES) onAddNote(t) else onAddTodo(t); draft = "" }
                }, colors = ButtonDefaults.buttonColors(containerColor = p.accent)) { Text("+ Add", color = onAcc, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
            }
        }
        when (tab) {
            LpTab.NOTES -> if (notes.isEmpty()) EmptyTabCard("No notes yet", "Add a quick note above. Rich editor (B/I/U/Font) Phase 4-il varum.", p)
                else notes.forEach { n -> Surface(shape = RoundedCornerShape(14.dp), color = p.card, modifier = Modifier.fillMaxWidth().clickable { onToggleShare(n.id) }) {
                    Row(Modifier.padding(12.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(n.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (n.body.isNotBlank()) Text(n.body, fontSize = 12.sp, color = p.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Text(if (n.shared) "● Shared" else "Share", fontSize = 11.sp, color = if (n.shared) p.ok else p.accent, fontWeight = FontWeight.SemiBold)
                    }
                } }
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
                if (shared.isEmpty()) EmptyTabCard("No shared notes", "Notes tab-il oru note tap cheythu Share ON cheyyuka.", p)
                else shared.forEach { n -> Surface(shape = RoundedCornerShape(14.dp), color = p.hero, modifier = Modifier.fillMaxWidth().clickable { onToggleShare(n.id) }) {
                    Column(Modifier.padding(12.dp)) {
                        Text(n.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = p.txt)
                        Text("Tap to move back to Private", fontSize = 11.sp, color = p.sub)
                    }
                } }
            }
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
