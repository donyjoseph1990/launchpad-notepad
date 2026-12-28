package com.launchpad.notepad

import android.content.Context
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var resumeTick = mutableIntStateOf(0)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { val tick by resumeTick; LaunchpadShell(tick) { finish() } }
    }
    override fun onResume() { super.onResume(); resumeTick.intValue++ }
}

@Composable
private fun LaunchpadShell(resumeTick: Int, onDismiss: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val dm = ctx.resources.displayMetrics; val den = LocalDensity.current
    val mH = with(den) { ((15f / 25.4f) * dm.xdpi).toDp() }; val mV = with(den) { ((15f / 25.4f) * dm.ydpi).toDp() }
    var theme by remember { mutableStateOf(ThemeStore.load(ctx)) }
    val p = ThemeStore.palette(theme); val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    val scheme = if (p.isDark) darkColorScheme(primary = p.accent, background = p.bg, surface = p.card, onBackground = p.txt, onSurface = p.txt)
                 else lightColorScheme(primary = p.accent, background = p.bg, surface = p.card, onBackground = p.txt, onSurface = p.txt)
    val hasOverlay = remember(resumeTick) { Settings.canDrawOverlays(ctx) }; val canInstall = remember(resumeTick) { AutoUpdater.canInstallPackages(ctx) }
    var bubbleOn by remember(resumeTick) { mutableStateOf(ctx.getSharedPreferences(LaunchpadOverlayService.PREFS, Context.MODE_PRIVATE).getBoolean(LaunchpadOverlayService.KEY_ENABLED, false)) }
    var user by remember { mutableStateOf(AuthStore.getCurrentUser(ctx)) }
    var cfg by remember { mutableStateOf(CloudSyncClient.getConfig(ctx)) }
    var tab by remember { mutableStateOf(LpTab.NOTES) }
    var notes by remember { mutableStateOf(LpStore.loadNotes(ctx)) }
    var todos by remember { mutableStateOf(LpStore.loadTodos(ctx)) }
    var editorOpen by remember { mutableStateOf(false) }; var activeNote by remember { mutableStateOf<LpNote?>(null) }
    var showProfile by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    var checking by remember { mutableStateOf(false) }; var checkMsg by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { AutoUpdater.checkForUpdate()?.let { updateInfo = it } }
    val doCheck: () -> Unit = { if (!checking) { checking = true; checkMsg = null; scope.launch { val r = AutoUpdater.checkForUpdate(); checking = false; if (r != null) updateInfo = r else checkMsg = "Latest (v${BuildConfig.VERSION_NAME})" } } }
    val upsertNote: (LpNote) -> Unit = { saved -> val next = (listOf(saved) + notes.filterNot { it.id == saved.id }).sortedByDescending { it.updatedAt }; notes = next; LpStore.saveNotes(ctx, next) }
    val deleteNote: (String) -> Unit = { id -> val next = notes.filterNot { it.id == id }; notes = next; LpStore.saveNotes(ctx, next) }
    MaterialTheme(colorScheme = scheme) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) { onDismiss() }) {
            Surface(Modifier.fillMaxSize().padding(horizontal = mH, vertical = mV).imePadding().border(1.dp, p.border, RoundedCornerShape(24.dp)).clickable(indication = null, interactionSource = remember { MutableInteractionSource() }) {}, shape = RoundedCornerShape(24.dp), color = p.bg, tonalElevation = 8.dp) {
                Box(Modifier.fillMaxSize()) {
                    val u = user
                    if (u != null && editorOpen) {
                        NoteEditorScreen(activeNote, u, cfg.enabled, p, { showProfile = true }, upsertNote, deleteNote) { editorOpen = false; activeNote = null }
                    } else Column(Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                HomeTabBody(tab, notes, todos, u.syncCode, p,
                                    onNewNote = { activeNote = null; editorOpen = true },
                                    onAddNote = { title -> val created = LpNote(title = title, body = ""); upsertNote(created); activeNote = created; editorOpen = true },
                                    onOpenNote = { n -> activeNote = n; editorOpen = true },
                                    onToggleShare = { id -> val next = notes.map { if (it.id == id) it.copy(shared = !it.shared, updatedAt = System.currentTimeMillis()) else it }; notes = next; LpStore.saveNotes(ctx, next) },
                                    onAddTodo = { text -> val next = listOf(LpTodo(text = text)) + todos; todos = next; LpStore.saveTodos(ctx, next) },
                                    onToggleTodo = { id -> val next = todos.map { if (it.id == id) it.copy(done = !it.done, updatedAt = System.currentTimeMillis()) else it }; todos = next; LpStore.saveTodos(ctx, next) }
                                )
                                BubbleCard(hasOverlay, bubbleOn, p.card, p.accent, p.txt, p.sub) { bubbleOn = it }
                                SyncCard(u, cfg, p.card, p.accent, p.ok, p.txt, p.sub, p.border, checking, checkMsg, { cfg = it }, doCheck)
                            }
                        }
                        OutlinedButton(onDismiss, Modifier.fillMaxWidth()) { Text("Close Panel", color = p.txt) }
                    }
                    if (showProfile && u != null) ProfileOverlay(u, theme, p, { t -> theme = t; ThemeStore.save(ctx, t) }, doCheck, { AuthStore.logout(ctx); user = null; editorOpen = false; activeNote = null; showProfile = false }) { showProfile = false }
                }
            }
        }
    }
}
