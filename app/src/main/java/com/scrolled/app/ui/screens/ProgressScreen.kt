package com.scrolled.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scrolled.app.data.Prefs
import com.scrolled.app.data.QuizAttemptEntity
import com.scrolled.app.ui.HomeViewModel
import com.scrolled.app.ui.components.ActionRow
import com.scrolled.app.ui.components.AppCard
import com.scrolled.app.ui.components.Pill
import com.scrolled.app.ui.components.PrimaryButton
import com.scrolled.app.ui.components.SectionHeader
import com.scrolled.app.ui.components.StatTile
import com.scrolled.app.ui.theme.Brand
import com.scrolled.app.util.TimeUtil
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ProgressScreen(onScan: () -> Unit, vm: HomeViewModel = viewModel()) {
    val points by Prefs.points.collectAsState()
    val streak by vm.streak.collectAsState()
    val passed by vm.passedCount.collectAsState()
    val blockedAll by vm.blockedAll.collectAsState()
    val notes by vm.noteCount.collectAsState()
    val reels by vm.reelCount.collectAsState()
    val attempts by vm.attempts.collectAsState()

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text("Your progress", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 4.dp))
            Text(
                "Every quiz you pass is study time you can prove.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(Icons.Rounded.AutoAwesome, "$points", "Study points", Brand.Amber, Modifier.weight(1f))
                StatTile(Icons.Rounded.LocalFireDepartment, "$streak", "Day streak", Brand.Teal, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(Icons.Rounded.TaskAlt, "$passed", "Unlocks earned", Brand.Violet, Modifier.weight(1f))
                StatTile(Icons.Rounded.Block, "$blockedAll", "Reels blocked", Brand.Rose, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(Icons.Rounded.DocumentScanner, "$notes", "Pages scanned", Brand.Sky, Modifier.weight(1f))
                StatTile(Icons.Rounded.PlayCircle, "$reels", "Study Reels", Brand.Purple, Modifier.weight(1f))
            }
        }
        item { WeekChart(attempts) }
        item { SectionHeader("Quiz history") }
        if (attempts.isEmpty()) {
            item {
                AppCard(Modifier.fillMaxWidth()) {
                    Text("Nothing here yet", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Scan your notes to take your first quiz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton("Scan notes", onClick = onScan, icon = Icons.Rounded.DocumentScanner)
                }
            }
        } else {
            items(attempts, key = { it.id }) { a ->
                AppCard(Modifier.fillMaxWidth(), padding = 8.dp) {
                    ActionRow(
                        icon = if (a.passed) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        tint = if (a.passed) Brand.Teal else Brand.Rose,
                        title = "${a.score}/${a.total} correct · ${(a.score * 100 / a.total.coerceAtLeast(1))}%",
                        subtitle = SimpleDateFormat("EEE d MMM, h:mm a", Locale.getDefault()).format(Date(a.createdAt)) +
                            if (a.usedAi) " · AI" else " · Offline",
                        trailing = { Pill(if (a.passed) "Passed" else "Failed", if (a.passed) Brand.Teal else Brand.Rose) },
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekChart(attempts: List<QuizAttemptEntity>) {
    val today = TimeUtil.localDay()
    val days = (6 downTo 0).map { today - it }
    val counts = days.map { d -> attempts.count { it.passed && TimeUtil.localDay(it.createdAt) == d } }
    val max = (counts.maxOrNull() ?: 0).coerceAtLeast(1)
    val labels = days.map { d ->
        SimpleDateFormat("EEEEE", Locale.getDefault()).format(Date(d * 86_400_000L - TimeUtil.tzOffset() + 43_200_000L))
    }
    AppCard(Modifier.fillMaxWidth()) {
        Text("Unlocks this week", style = MaterialTheme.typography.titleSmall)
        Text(
            "${counts.sum()} quizzes passed in the last 7 days",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().height(120.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            counts.forEachIndexed { i, c ->
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .fillMaxHeight((c / max.toFloat()).coerceAtLeast(0.04f))
                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                .background(if (i == 6) Brand.hero else androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))),
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(labels[i], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
