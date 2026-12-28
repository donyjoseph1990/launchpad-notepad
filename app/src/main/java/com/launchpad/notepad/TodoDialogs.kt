package com.launchpad.notepad

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Calendar

@Composable
fun RenameListDialog(current: String, p: LpPalette, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var draft by remember(current) { mutableStateOf(current) }
    val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = p.bg,
        title = { Text("Rename List", fontWeight = FontWeight.Bold, color = p.txt) },
        text = { OutlinedTextField(draft, { draft = it }, singleLine = true, label = { Text("List name") }, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { Button({ onSave(draft.trim().ifBlank { "To-Do's" }) }, colors = ButtonDefaults.buttonColors(containerColor = p.accent)) { Text("Save", color = onAcc) } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = p.sub) } }
    )
}

@Composable
fun EditTodoDialog(item: LpTodo, p: LpPalette, onSave: (String) -> Unit, onDelete: () -> Unit, onDismiss: () -> Unit) {
    var draft by remember(item.id) { mutableStateOf(item.text) }
    val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = p.bg,
        title = { Text("Edit Item", fontWeight = FontWeight.Bold, color = p.txt) },
        text = { OutlinedTextField(draft, { draft = it }, maxLines = 3, label = { Text("Task") }, modifier = Modifier.fillMaxWidth()) },
        confirmButton = { Button({ val t = draft.trim(); if (t.isNotEmpty()) onSave(t) }, colors = ButtonDefaults.buttonColors(containerColor = p.accent)) { Text("Save", color = onAcc) } },
        dismissButton = { Row { TextButton(onDelete) { Text("Delete", color = p.err) }; TextButton(onDismiss) { Text("Cancel", color = p.sub) } } }
    )
}

@Composable
fun ReminderDialog(currentAt: Long, p: LpPalette, onPick: (Long) -> Unit, onClear: () -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val now = System.currentTimeMillis()
    val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    val tomorrow9 = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0) }.timeInMillis
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = p.bg,
        title = { Text("List Reminder", fontWeight = FontWeight.Bold, color = p.txt) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (currentAt > now) Text("Active: ${TodoMetaStore.formatReminder(currentAt)}", fontSize = 12.sp, color = p.ok, fontWeight = FontWeight.SemiBold)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton({ onPick(now + 900_000L) }, Modifier.weight(1f)) { Text("15m", fontSize = 12.sp, color = p.txt) }
                    OutlinedButton({ onPick(now + 3_600_000L) }, Modifier.weight(1f)) { Text("1 hr", fontSize = 12.sp, color = p.txt) }
                    OutlinedButton({ onPick(tomorrow9) }, Modifier.weight(1f)) { Text("9 AM+", fontSize = 12.sp, color = p.txt) }
                }
                Button({
                    val cal = Calendar.getInstance()
                    DatePickerDialog(ctx, { _, y, m, d ->
                        TimePickerDialog(ctx, { _, h, min ->
                            val picked = Calendar.getInstance().apply { set(y, m, d, h, min, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
                            if (picked <= System.currentTimeMillis()) Toast.makeText(ctx, "Pick a future time", Toast.LENGTH_SHORT).show() else onPick(picked)
                        }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
                    }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).apply { datePicker.minDate = now - 1000L }.show()
                }, colors = ButtonDefaults.buttonColors(containerColor = p.accent), modifier = Modifier.fillMaxWidth()) { Text("Pick Date & Time", color = onAcc, fontSize = 12.sp) }
            }
        },
        confirmButton = { TextButton(onDismiss) { Text("Close", color = p.sub) } },
        dismissButton = { if (currentAt > 0L) TextButton(onClear) { Text("Clear", color = p.err) } }
    )
}
