package com.scrolled.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.QueryStats
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.scrolled.app.data.Prefs
import com.scrolled.app.shield.Shield
import com.scrolled.app.ui.HomeViewModel
import com.scrolled.app.ui.components.ActionRow
import com.scrolled.app.ui.components.AppCard
import com.scrolled.app.ui.components.GradientCard
import com.scrolled.app.ui.components.Pill
import com.scrolled.app.ui.components.SectionHeader
import com.scrolled.app.ui.components.StatTile
import com.scrolled.app.ui.theme.Brand
import com.scrolled.app.util.Permissions
import com.scrolled.app.util.TimeUtil
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    onScan: () -> Unit,
    onReels: () -> Unit,
    onProgress: () -> Unit,
    onSettings: () -> Unit,
    vm: HomeViewModel = viewModel(),
) {
    val context = LocalContext.current
    LifecycleResumeEffect(Unit) {
        vm.refresh()
        onPauseOrDispose { }
    }

    val unlockUntil by Prefs.unlockUntil.collectAsState()
    val settings by Prefs.settings.collectAsState()
    val points by Prefs.points.collectAsState()
    val blockedToday by vm.blockedToday.collectAsState()
    val streak by vm.streak.collectAsState()
    val reelCount by vm.reelCount.collectAsState()
    val attempts by vm.attempts.collectAsState()

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(unlockUntil) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val remaining = unlockUntil - now
    val unlocked = remaining > 0

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    greeting(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("ScrollEd", style = MaterialTheme.typography.headlineLarge)
            }
            Pill(
                SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date()),
                MaterialTheme.colorScheme.primary,
            )
        }

        // ---------------------------------------------------- hero status
        when {
            !vm.shieldOn -> GradientCard(Brand.warning, Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Warning, null, tint = Color.White)
                    Spacer(Modifier.width(10.dp))
                    Text("Shield is off", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    Shield.OFF_MESSAGE,
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(16.dp))
                HeroButton("Turn on shield") { Shield.openSetup(context) }
            }

            unlocked -> GradientCard(Brand.heroUnlocked, Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LockOpen, null, tint = Color.White)
                    Spacer(Modifier.width(10.dp))
                    Text("Scroll time earned", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                Text(
                    TimeUtil.formatCountdown(remaining),
                    style = MaterialTheme.typography.displaySmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp),
                )
                val total = settings.unlockMinutes * 60_000f
                LinearProgressIndicator(
                    progress = { (remaining / total).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).height(8.dp).clip(RoundedCornerShape(8.dp)),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    strokeCap = StrokeCap.Round,
                    drawStopIndicator = {},
                )
                Text(
                    if (Shield.IS_LITE) "Short-video apps are open until the timer ends. Enjoy — you earned it." else "Reels and Shorts are open until the timer ends. Enjoy — you earned it.",
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(14.dp))
                HeroButton("Lock again now") { Prefs.lockNow() }
            }

            else -> GradientCard(Brand.hero, Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, null, tint = Color.White)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (Prefs.isFocusTime(settings)) (if (Shield.IS_LITE) "App shield is ON" else "Reels shield is ON") else "Outside focus hours",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
                Text(
                    "Earn ${settings.unlockMinutes} minutes",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Text(
                    if (Shield.IS_LITE) "Snap a page of your notes, pass a 3-question quiz made from it, and your apps unlock." else "Snap a page of your notes, pass a 3-question quiz made from it, and Reels unlock.",
                    color = Color.White.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Spacer(Modifier.height(16.dp))
                HeroButton("Scan notes to unlock", Icons.Rounded.DocumentScanner, onScan)
            }
        }

        // ---------------------------------------------------- stats
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(Icons.Rounded.Block, "$blockedToday", "Reels blocked today", Brand.Rose, Modifier.weight(1f))
            StatTile(Icons.Rounded.AutoAwesome, "$points", "Study points", Brand.Amber, Modifier.weight(1f))
            StatTile(Icons.Rounded.LocalFireDepartment, "$streak", "Day streak", Brand.Teal, Modifier.weight(1f))
        }

        AppCard(Modifier.fillMaxWidth(), padding = 10.dp) {
            ActionRow(
                icon = Icons.Rounded.PlayCircle,
                tint = Brand.Violet,
                title = "Study Reels",
                subtitle = if (reelCount == 0) "Scan notes to generate your first reels"
                else "$reelCount bite-sized reels from your own notes",
                onClick = onReels,
            )
            ActionRow(
                icon = Icons.Rounded.DocumentScanner,
                tint = Brand.Teal,
                title = "Scan notes",
                subtitle = "Handwritten pages or textbook — OCR runs on your phone",
                onClick = onScan,
            )
            ActionRow(
                icon = Icons.Rounded.QueryStats,
                tint = Brand.Amber,
                title = "Your progress",
                subtitle = "Quiz history, unlocks and focus stats",
                onClick = onProgress,
            )
        }

        // ---------------------------------------------------- screen time
        SectionHeader("Short-video time today")
        AppCard(Modifier.fillMaxWidth()) {
            if (!vm.usageAccess) {
                ActionRow(
                    icon = Icons.Rounded.Timer,
                    tint = Brand.Sky,
                    title = "Allow usage access",
                    subtitle = "See how long you spend on Instagram, YouTube and TikTok",
                    onClick = { Permissions.openUsageSettings(context) },
                )
            } else {
                val max = (vm.usage.maxOfOrNull { it.second } ?: 0L).coerceAtLeast(60_000L)
                val totalMs = vm.usage.sumOf { it.second }
                Text(
                    TimeUtil.formatDuration(totalMs),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Text(
                    "across short-video apps",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                vm.usage.forEachIndexed { i, (label, ms) ->
                    val color = listOf(Brand.Rose, Brand.Violet, Brand.Teal)[i % 3]
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.width(84.dp))
                        LinearProgressIndicator(
                            progress = { ms / max.toFloat() },
                            modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(10.dp)),
                            color = color,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            strokeCap = StrokeCap.Round,
                            drawStopIndicator = {},
                        )
                        Text(
                            TimeUtil.formatDuration(ms),
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.width(64.dp).padding(start = 10.dp),
                        )
                    }
                }
            }
        }

        // ---------------------------------------------------- recent quizzes
        SectionHeader("Recent quizzes", action = if (attempts.isNotEmpty()) "See all" else null, onAction = onProgress)
        if (attempts.isEmpty()) {
            AppCard(Modifier.fillMaxWidth()) {
                Text("No quizzes yet", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Your first scan turns into a quiz and a set of Study Reels.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            AppCard(Modifier.fillMaxWidth(), padding = 10.dp) {
                attempts.take(3).forEach { a ->
                    ActionRow(
                        icon = if (a.passed) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                        tint = if (a.passed) Brand.Teal else Brand.Rose,
                        title = "${a.score}/${a.total} correct",
                        subtitle = relativeTime(a.createdAt) + if (a.usedAi) " · AI quiz" else " · Offline quiz",
                        trailing = { Pill(if (a.passed) "Unlocked" else "Retry", if (a.passed) Brand.Teal else Brand.Rose) },
                    )
                }
            }
        }

        if (!settings.blockInstagram && !settings.blockYoutube && !settings.blockTiktok) {
            AppCard(Modifier.fillMaxWidth(), onClick = onSettings) {
                Text("All apps are unguarded", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Pick at least one app to protect in Settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun HeroButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF1A0F4D)),
        modifier = Modifier.height(48.dp),
    ) {
        if (icon != null) {
            Icon(icon, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

private fun greeting(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
    in 5..11 -> "Good morning"
    in 12..16 -> "Good afternoon"
    else -> "Good evening"
}

fun relativeTime(ms: Long): String {
    val diff = System.currentTimeMillis() - ms
    val min = diff / 60_000
    return when {
        min < 1 -> "Just now"
        min < 60 -> "$min min ago"
        min < 24 * 60 -> "${min / 60} h ago"
        else -> SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(ms))
    }
}
