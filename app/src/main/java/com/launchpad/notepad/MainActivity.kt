package com.launchpad.notepad

import android.Manifest
import android.content.*
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var resumeTick = mutableIntStateOf(0)
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); setContent { val t by resumeTick; LaunchpadShell(t) { finish() } } }
    override fun onResume() { super.onResume(); resumeTick.intValue++ }
}

@Composable
private fun LaunchpadShell(resumeTick: Int, onDismiss: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val dm = ctx.resources.displayMetrics; val den = LocalDensity.current
    val mH = with(den) { ((15f / 25.4f) * dm.xdpi).toDp() }; val mV = with(den) { ((15f / 25.4f) * dm.ydpi).toDp() }
    var theme by remember { mutableStateOf(ThemeStore.load(ctx)) }; var bs by remember { mutableStateOf(BubblePrefs.load(ctx)) }
    val p = ThemeStore.palette(theme); val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    val scheme = if (p.isDark) darkColorScheme(primary = p.accent, background = p.bg, surface = p.card, onBackground = p.txt, onSurface = p.txt) else lightColorScheme(primary = p.accent, background = p.bg, surface = p.card, onBackground = p.txt, onSurface = p.txt)
    val hasOverlay = remember(resumeTick) { Settings.canDrawOverlays(ctx) }; val canInstall = remember(resumeTick) { AutoUpdater.canInstallPackages(ctx) }
    var bubbleOn by remember(resumeTick) { mutableStateOf(ctx.getSharedPreferences(LaunchpadOverlayService.PREFS, Context.MODE_PRIVATE).getBoolean(LaunchpadOverlayService.KEY_ENABLED, false)) }
    var user by remember { mutableStateOf(AuthStore.getCurrentUser(ctx)) }; var cfg by remember { mutableStateOf(CloudSyncClient.getConfig(ctx)) }
    var tab by remember { mutableStateOf(LpTab.NOTES) }; var notes by remember { mutableStateOf(LpStore.loadNotes(ctx)) }; var todos by remember { mutableStateOf(LpStore.loadTodos(ctx)) }
    var todoTitle by remember { mutableStateOf(TodoMetaStore.getListTitle(ctx)) }; var reminderAt by remember { mutableLongStateOf(TodoMetaStore.getReminderAt(ctx)) }
    var locked by remember { mutableStateOf(QuickActionsStore.isLocked(ctx)) }; var photos by remember { mutableStateOf(QuickActionsStore.loadPhotos(ctx)) }
    LaunchedEffect(resumeTick) { reminderAt = TodoMetaStore.getReminderAt(ctx) }
    var editorOpen by remember { mutableStateOf(false) }; var activeNote by remember { mutableStateOf<LpNote?>(null) }
    var showRename by remember { mutableStateOf(false) }; var showReminder by remember { mutableStateOf(false) }; var showUnlock by remember { mutableStateOf(false) }; var editingTodo by remember { mutableStateOf<LpTodo?>(null) }
    var showProfile by remember { mutableStateOf(false) }; var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }; var checking by remember { mutableStateOf(false) }; var checkMsg by remember { mutableStateOf<String?>(null) }
    val notifPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (!ok) Toast.makeText(ctx, "Allow notifications for alerts", Toast.LENGTH_SHORT).show() }
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> if (uri != null) { if (QuickActionsStore.savePhotoFromUri(ctx, uri) != null) { photos = QuickActionsStore.loadPhotos(ctx); Toast.makeText(ctx, "Photo attached", Toast.LENGTH_SHORT).show() } else Toast.makeText(ctx, "Could not attach photo", Toast.LENGTH_SHORT).show() } }
    LaunchedEffect(Unit) { AutoUpdater.checkForUpdate()?.let { updateInfo = it } }
    val doCheck: () -> Unit = { if (!checking) { checking = true; checkMsg = null; scope.launch { val r = AutoUpdater.checkForUpdate(); checking = false; if (r != null) updateInfo = r else checkMsg = "Latest (v${BuildConfig.VERSION_NAME})" } } }
    val upsertNote: (LpNote) -> Unit = { s -> val next = (listOf(s) + notes.filterNot { it.id == s.id }).sortedByDescending { it.updatedAt }; notes = next; LpStore.saveNotes(ctx, next) }
    val deleteNote: (String) -> Unit = { id -> val next = notes.filterNot { it.id == id }; notes = next; LpStore.saveNotes(ctx, next) }
    val openReminder: () -> Unit = { if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) notifPerm.launch(Manifest.permission.POST_NOTIFICATIONS); showReminder = true }
    val onCopyTodos: () -> Unit = { if (locked) showUnlock = true else if (todos.isEmpty()) Toast.makeText(ctx, "List is empty", Toast.LENGTH_SHORT).show() else { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(todoTitle, QuickActionsStore.formatTodoText(todoTitle, todos))); Toast.makeText(ctx, "To-Do list copied", Toast.LENGTH_SHORT).show() } }
    val onShareTodos: () -> Unit = { if (locked) showUnlock = true else if (todos.isEmpty()) Toast.makeText(ctx, "List is empty", Toast.LENGTH_SHORT).show() else ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, QuickActionsStore.formatTodoText(todoTitle, todos)), "Share $todoTitle")) }
    val onLockClick: () -> Unit = { if (locked) showUnlock = true else { locked = true; QuickActionsStore.setLocked(ctx, true); Toast.makeText(ctx, "To-Do list locked", Toast.LENGTH_SHORT).show() } }
    MaterialTheme(colorScheme = scheme) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onDismiss() }) {
            Surface(Modifier.fillMaxSize().padding(horizontal = mH, vertical = mV).imePadding().border(1.dp, p.border, RoundedCornerShape(24.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}, shape = RoundedCornerShape(24.dp), color = p.bg, tonalElevation = 8.dp) {
                Box(Modifier.fillMaxSize()) {
                    val u = user
                    if (u != null && editorOpen) NoteEditorScreen(activeNote, u, cfg.enabled, p, { showProfile = true }, upsertNote, deleteNote) { editorOpen = false; activeNote = null }
                    else Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("Launchpad", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = p.txt, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("v${BuildConfig.VERSION_NAME} · ${if (cfg.enabled) "● Cloud sync" else "● Local vault"}", fontSize = 11.sp, color = if (cfg.enabled) p.ok else p.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Box(Modifier.size(38.dp).clip(CircleShape).background(p.accent).clickable { if (u != null) showProfile = true }, contentAlignment = Alignment.Center) { Text(u?.let { AuthStore.getInitials(it.name) } ?: "LP", color = onAcc, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
                        }
                        updateInfo?.let { UpdateBanner(it, canInstall, p.hero, p.accent, p.ok, p.err, p.txt, p.sub) { updateInfo = null } }
                        if (u == null) Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { AuthPanel(p.card, p.accent, p.err, p.txt, p.sub) { user = it } } else {
                            TabHeader(tab, mapOf(LpTab.NOTES to notes.size, LpTab.TODOS to todos.count { !it.done }, LpTab.SHARED to notes.count { it.shared }), p) { tab = it }
                            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                HomeTabBody(tab, notes, todos, todoTitle, reminderAt, locked, photos, u.syncCode, p,
                                    onNewNote = { activeNote = null; editorOpen = true }, onAddNote = { t -> val c = LpNote(title = t, body = ""); upsertNote(c); activeNote = c; editorOpen = true },
                                    onOpenNote = { n -> activeNote = n; editorOpen = true }, onToggleShare = { id -> val next = notes.map { if (it.id == id) it.copy(shared = !it.shared, updatedAt = System.currentTimeMillis()) else it }; notes = next; LpStore.saveNotes(ctx, next) },
                                    onAddTodos = { list -> val next = list.map { LpTodo(text = it) } + todos; todos = next; LpStore.saveTodos(ctx, next) },
                                    onToggleTodo = { id -> val next = todos.map { if (it.id == id) it.copy(done = !it.done, updatedAt = System.currentTimeMillis()) else it }; todos = next; LpStore.saveTodos(ctx, next) },
                                    onEditTodo = { editingTodo = it }, onOpenReminder = openReminder, onOpenRename = { showRename = true },
                                    onPhoto = { if (locked) showUnlock = true else photoPicker.launch("image/*") }, onCopy = onCopyTodos, onShare = onShareTodos, onLockClick = onLockClick,
                                    onRemovePhoto = { path -> QuickActionsStore.deletePhoto(ctx, path); photos = QuickActionsStore.loadPhotos(ctx) })
                                BubbleCard(hasOverlay, bubbleOn, p.card, p.accent, p.txt, p.sub) { bubbleOn = it }
                                SyncCard(u, cfg, p.card, p.accent, p.ok, p.txt, p.sub, p.border, checking, checkMsg, { cfg = it }, doCheck)
                            }
                        }
                        OutlinedButton(onDismiss, Modifier.fillMaxWidth()) { Text("Close Panel", color = p.txt) }
                    }
                    if (showProfile && u != null) ProfileOverlay(u, theme, bs, p, { t -> theme = t; ThemeStore.save(ctx, t) }, { next -> bs = next; BubblePrefs.save(ctx, next); if (bubbleOn && hasOverlay) ctx.startForegroundService(Intent(ctx, LaunchpadOverlayService::class.java).setAction(LaunchpadOverlayService.ACTION_REFRESH)) }, doCheck, { AuthStore.logout(ctx); user = null; editorOpen = false; activeNote = null; showProfile = false; showUnlock = false }) { showProfile = false }
                }
            }
        }
        if (showRename) RenameListDialog(todoTitle, p, { t -> todoTitle = t; TodoMetaStore.saveListTitle(ctx, t); if (reminderAt > System.currentTimeMillis()) TodoReminderReceiver.schedule(ctx, t, reminderAt); showRename = false }) { showRename = false }
        if (showReminder) ReminderDialog(reminderAt, p, { ms -> TodoReminderReceiver.schedule(ctx, todoTitle, ms); reminderAt = ms; showReminder = false; Toast.makeText(ctx, "Reminder set", Toast.LENGTH_SHORT).show() }, { TodoReminderReceiver.cancel(ctx); reminderAt = 0L; showReminder = false }) { showReminder = false }
        if (showUnlock && user != null) PinUnlockDialog(user!!, p, { locked = false; QuickActionsStore.setLocked(ctx, false); showUnlock = false }) { showUnlock = false }
        editingTodo?.let { ed -> EditTodoDialog(ed, p, { txtVal -> val next = todos.map { if (it.id == ed.id) it.copy(text = txtVal, updatedAt = System.currentTimeMillis()) else it }; todos = next; LpStore.saveTodos(ctx, next); editingTodo = null }, { val next = todos.filterNot { it.id == ed.id }; todos = next; LpStore.saveTodos(ctx, next); editingTodo = null }) { editingTodo = null } }
    }
}
