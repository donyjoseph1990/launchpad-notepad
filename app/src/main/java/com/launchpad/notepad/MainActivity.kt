package com.launchpad.notepad

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {

    private var resumeTick = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val tick by resumeTick
            LaunchpadFloatingShell(
                resumeTick = tick,
                onDismiss = { finish() }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick.intValue++
    }
}

@Composable
private fun LaunchpadFloatingShell(
    resumeTick: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val dm = context.resources.displayMetrics
    val density = LocalDensity.current

    // Exact physical 1.5 cm (15 mm) margin on all 4 sides based on screen DPI
    val marginH = with(density) { ((15f / 25.4f) * dm.xdpi).toDp() }
    val marginV = with(density) { ((15f / 25.4f) * dm.ydpi).toDp() }

    val hasOverlayPerm = remember(resumeTick) { Settings.canDrawOverlays(context) }
    var bubbleOn by remember(resumeTick) {
        mutableStateOf(
            context.getSharedPreferences(LaunchpadOverlayService.PREFS, Context.MODE_PRIVATE)
                .getBoolean(LaunchpadOverlayService.KEY_ENABLED, false)
        )
    }

    // Warm Cream inspired Launchpad palette (Phase 3 adds full 5-theme picker)
    val bgCard = Color(0xFFF7F3E8)
    val cardSurface = Color(0xFFECE7D9)
    val accent = Color(0xFFD4942A)
    val textPrimary = Color(0xFF1F1D18)
    val textSecondary = Color(0xFF6B6559)
    val borderCol = Color(0xFFD5CEBE)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onDismiss() }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = marginH, vertical = marginV)
                .imePadding()
                .border(1.dp, borderCol, RoundedCornerShape(24.dp))
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { /* consume clicks inside panel */ },
            shape = RoundedCornerShape(24.dp),
            color = bgCard,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Launchpad",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = textPrimary
                        )
                        Text(
                            text = "v${BuildConfig.VERSION_NAME} · Centered 1.5 cm Floating Panel",
                            fontSize = 11.sp,
                            color = textSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "DJ",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Floating Home Icon",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = textPrimary
                        )
                        Text(
                            text = "Screen-il evideyum (app icon-ukalude mukalil vare) drag cheythu vekkam.",
                            fontSize = 12.sp,
                            color = textSecondary
                        )

                        if (!hasOverlayPerm) {
                            Button(
                                onClick = {
                                    val i = Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                    context.startActivity(i)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Allow 'Display over other apps'", color = Color.White)
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        context.startForegroundService(
                                            Intent(context, LaunchpadOverlayService::class.java)
                                        )
                                        bubbleOn = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (bubbleOn) "Bubble Active" else "Start Bubble", color = Color.White)
                                }
                                OutlinedButton(
                                    onClick = {
                                        context.stopService(Intent(context, LaunchpadOverlayService::class.java))
                                        context.getSharedPreferences(LaunchpadOverlayService.PREFS, Context.MODE_PRIVATE)
                                            .edit().putBoolean(LaunchpadOverlayService.KEY_ENABLED, false).apply()
                                        bubbleOn = false
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Hide", color = textPrimary)
                                }
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Phase 1 Ready",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Notes, To-Do's, Auto-Updater, Login & 5 Themes adutha phases-il add cheyyam.",
                            fontSize = 12.sp,
                            color = textSecondary
                        )
                    }
                }

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Close Panel", color = textPrimary)
                }
            }
        }
    }
}
