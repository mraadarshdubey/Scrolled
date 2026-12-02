package com.scrolled.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.SolidColor
import com.scrolled.app.ui.theme.Fonts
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Warning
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
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("ScrollEd", style = MaterialTheme.typography.titleLarge.copy(fontFamily = Fonts.Display), modifier = Modifier.weight(1f))
            Text(
                SimpleDateFormat("EEEE · d MMM", Locale.getDefault()).format(Date()).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(Modifier.padding(top = 10.dp, bottom = 4.dp)) {
            Text(greeting() + ".", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                when {
                    !vm.shieldOn -> "Let's get your shield up."
                    unlocked -> "Time well earned."
                    else -> if (Shield.IS_LITE) "Your feed can wait." else "Reels can wait."
                },
                style = MaterialTheme.typography.headlineLarge,
            )
        }

        // ---------------------------------------------------- hero status
        val inverseBg = MaterialTheme.colorScheme.inverseSurface
        val inverseFg = MaterialTheme.colorScheme.inverseOnSurface
        when {
            !vm.shieldOn -> GradientCard(SolidColor(Brand.Signal), Modifier.fillMaxWidth()) {
                Eyebrow("SHIELD OFF", Color.White)
                Text(
                    "Your feed is unguarded",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    modifier = Modifier.padding(top = 10.dp),
                )
                Text(
                    Shield.OFF_MESSAGE,
                    color = Color.White.copy(alpha = 0.88f),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Spacer(Modifier.height(20.dp))
                HeroButton("Turn on shield", container = Color.White, content = Brand.Signal) { Shield.openSetup(context) }
            }

            unlocked -> GradientCard(Brand.heroUnlocked, Modifier.fillMaxWidth()) {
                Eyebrow("TIME EARNED · OPEN NOW", Color(0xFFBFE3CF), dot = Color(0xFF86C7A3))
                Text(
                    TimeUtil.formatCountdown(remaining),
                    style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum"),
                    color = Color(0xFFF1F7F3),
                    modifier = Modifier.padding(top = 8.dp),
                )
                val total = settings.unlockMinutes * 60_000f
                LinearProgressIndicator(
                    progress = { (remaining / total).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp).height(3.dp),
                    color = Color(0xFF86C7A3),
                    trackColor = Color.White.copy(alpha = 0.18f),
                    strokeCap = StrokeCap.Butt,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
                Text(
                    if (Shield.IS_LITE) "Your apps are open until the timer runs out. Enjoy it — you studied for this."
                    else "Reels and Shorts are open until the timer runs out. Enjoy it — you studied for this.",
                    color = Color(0xFFD8EADF),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(20.dp))
                HeroButton("Lock again now", container = Color(0xFFF1F7F3), content = Color(0xFF1B3D2C)) { Prefs.lockNow() }
            }

            else -> GradientCard(SolidColor(inverseBg), Modifier.fillMaxWidth()) {
                val focus = Prefs.isFocusTime(settings)
                Eyebrow(
                    if (focus) (if (Shield.IS_LITE) "SHIELD ON · APPS LOCKED" else "SHIELD ON · REELS PAUSED") else "OUTSIDE FOCUS HOURS",
                    inverseFg.copy(alpha = 0.7f),
                    dot = if (focus) Brand.Signal else inverseFg.copy(alpha = 0.4f),
                )
                Text(
                    "Earn ${settings.unlockMinutes} minutes.",
                    style = MaterialTheme.typography.displaySmall,
                    color = inverseFg,
                    modifier = Modifier.padding(top = 12.dp),
                )
                Text(
                    "Snap a page of your notes and get three questions right. That's the whole deal.",
                    color = inverseFg.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Spacer(Modifier.height(22.dp))
                HeroButton(
                    "Scan notes to unlock",
                    container = MaterialTheme.colorScheme.primary,
                    content = MaterialTheme.colorScheme.onPrimary,
                    icon = Icons.Outlined.DocumentScanner,
                    onClick = onScan,
                )
            }
        }

        // ---------------------------------------------------- stats
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatTile(Icons.Outlined.Block, "$blockedToday", "Blocked today", Brand.Signal, Modifier.weight(1f))
            StatTile(Icons.Outlined.AutoAwesome, "$points", "Points", Brand.Ochre, Modifier.weight(1f))
            StatTile(Icons.Outlined.LocalFireDepartment, "$streak", "Day streak", Brand.Moss, Modifier.weight(1f))
        }

        AppCard(Modifier.fillMaxWidth(), padding = 10.dp) {
            ActionRow(
                icon = Icons.Outlined.PlayCircle,
                tint = Brand.Violet,
                title = "Study Reels",
                subtitle = if (reelCount == 0) "Scan notes to generate your first reels"
                else "$reelCount bite-sized reels from your own notes",
                onClick = onReels,
            )
            ActionRow(
                icon = Icons.Outlined.DocumentScanner,
                tint = Brand.Teal,
                title = "Scan notes",
                subtitle = "Handwritten pages or textbook — OCR runs on your phone",
                onClick = onScan,
            )
            ActionRow(
                icon = Icons.Outlined.QueryStats,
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
                    icon = Icons.Outlined.Timer,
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
                        icon = if (a.passed) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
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
private fun HeroButton(
    text: String,
    container: Color,
    content: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) {
        if (icon != null) {
            Icon(icon, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Eyebrow(text: String, color: Color, dot: Color? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (dot != null) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelSmall, color = color)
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
