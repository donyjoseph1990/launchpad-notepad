package com.launchpad.notepad

import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun TodoTabView(
    listTitle: String, reminderAt: Long, locked: Boolean, photos: List<String>, todos: List<LpTodo>, p: LpPalette,
    onAddTodos: (List<String>) -> Unit, onToggle: (String) -> Unit, onEdit: (LpTodo) -> Unit,
    onOpenReminder: () -> Unit, onOpenRename: () -> Unit,
    onPhoto: () -> Unit, onCopy: () -> Unit, onShare: () -> Unit, onLockClick: () -> Unit, onRemovePhoto: (String) -> Unit
) {
    val ctx = LocalContext.current; val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    var draft by remember { mutableStateOf("") }
    val open = todos.filter { !it.done }; val done = todos.filter { it.done }
    val hasRem = reminderAt > System.currentTimeMillis()
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(listTitle, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (locked) "Locked · Enter your 4-digit PIN to view" else "${open.size} remaining · done items sink to the bottom", fontSize = 11.sp, color = if (locked) p.accent else p.sub)
        }
        if (locked) {
            Surface(shape = RoundedCornerShape(18.dp), color = p.hero, modifier = Modifier.fillMaxWidth().border(1.dp, p.accent, RoundedCornerShape(18.dp))) {
                Column(Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("To-Do List Locked", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = p.txt)
                    Text("Tasks and attached photos are hidden until unlocked.", fontSize = 12.sp, color = p.sub)
                    Button(onLockClick, colors = ButtonDefaults.buttonColors(containerColor = p.accent)) { Text("Unlock with PIN", color = onAcc, fontSize = 12.sp) }
                }
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val remText = if (hasRem) "● ${TodoMetaStore.formatReminder(reminderAt)}" else "Reminder"
                Surface(shape = RoundedCornerShape(18.dp), color = if (hasRem) p.hero else p.card, modifier = Modifier.weight(1f).border(1.dp, if (hasRem) p.accent else p.border, RoundedCornerShape(18.dp)).clickable(onClick = onOpenReminder)) {
                    Box(Modifier.padding(vertical = 8.dp, horizontal = 10.dp), contentAlignment = Alignment.Center) { Text(remText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = if (hasRem) p.accent else p.txt, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                Surface(shape = RoundedCornerShape(18.dp), color = p.card, modifier = Modifier.weight(1f).border(1.dp, p.border, RoundedCornerShape(18.dp)).clickable(onClick = onOpenRename)) {
                    Box(Modifier.padding(vertical = 8.dp, horizontal = 10.dp), contentAlignment = Alignment.Center) { Text("Rename", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = p.txt, maxLines = 1) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = draft, onValueChange = { v ->
                    if (v.contains('\n') || v.contains('\r')) {
                        val items = TodoMetaStore.splitPastedList(v)
                        if (items.isNotEmpty()) { onAddTodos(items); if (items.size > 1) Toast.makeText(ctx, "Added ${items.size} items", Toast.LENGTH_SHORT).show() }
                        draft = ""
                    } else draft = v
                }, placeholder = { Text("do something new", fontSize = 12.sp) }, singleLine = false, maxLines = 3, modifier = Modifier.weight(1f))
                Button({ val items = TodoMetaStore.splitPastedList(draft); if (items.isNotEmpty()) { onAddTodos(items); draft = "" } }, colors = ButtonDefaults.buttonColors(containerColor = p.accent)) { Text("+ Add", color = onAcc, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
            }
            if (todos.isEmpty()) Surface(shape = RoundedCornerShape(16.dp), color = p.card, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Nothing here yet", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = p.txt)
                    Text("Add an item above, or paste a whole list — it splits into items for you.", fontSize = 12.sp, color = p.sub)
                }
            } else {
                open.forEach { t -> TodoItemRow(t, p, { onToggle(t.id) }, { onEdit(t) }) }
                if (done.isNotEmpty()) {
                    Text("COMPLETED · ${done.size}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.sub)
                    done.forEach { t -> TodoItemRow(t, p, { onToggle(t.id) }, { onEdit(t) }) }
                }
            }
        }
        QuickActionsBar(locked, photos, p, onPhoto, onCopy, onShare, onLockClick, onRemovePhoto)
    }
}

@Composable
private fun TodoItemRow(t: LpTodo, p: LpPalette, onToggle: () -> Unit, onEdit: () -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = p.card, modifier = Modifier.fillMaxWidth().border(1.dp, p.border, RoundedCornerShape(20.dp)).clickable(onClick = onToggle)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(26.dp).clip(CircleShape).background(if (t.done) p.ok else Color.Transparent).border(2.dp, if (t.done) p.ok else p.accent, CircleShape), contentAlignment = Alignment.Center) {
                if (t.done) Text("✓", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Text(t.text, fontSize = 14.sp, color = if (t.done) p.sub else p.txt, textDecoration = if (t.done) TextDecoration.LineThrough else TextDecoration.None, modifier = Modifier.weight(1f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            Surface(shape = RoundedCornerShape(14.dp), color = p.bg, modifier = Modifier.border(1.dp, p.border, RoundedCornerShape(14.dp)).clickable(onClick = onEdit)) {
                Text("Edit", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = p.txt, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
            }
        }
    }
}
