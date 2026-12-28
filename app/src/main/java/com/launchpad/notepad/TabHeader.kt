package com.launchpad.notepad

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun TabHeader(active: LpTab, counts: Map<LpTab, Int>, p: LpPalette, onSelect: (LpTab) -> Unit) {
    val onAcc = if (p.isDark) Color(0xFF181612) else Color.White
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.card).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        LpTab.entries.forEach { tab ->
            val sel = tab == active
            val count = counts[tab] ?: 0
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(12.dp))
                    .background(if (sel) p.accent else Color.Transparent)
                    .clickable { onSelect(tab) }.padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (count > 0) "${tab.label} · $count" else tab.label,
                    fontSize = 12.sp,
                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                    color = if (sel) onAcc else p.sub,
                    maxLines = 1
                )
            }
        }
    }
}
