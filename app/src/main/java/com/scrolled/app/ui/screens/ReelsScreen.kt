package com.scrolled.app.ui.screens

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrolled.app.data.AppDatabase
import com.scrolled.app.data.Prefs
import com.scrolled.app.data.StudyReelEntity
import com.scrolled.app.data.lines
import com.scrolled.app.ui.components.PrimaryButton
import com.scrolled.app.ui.theme.Brand
import kotlinx.coroutines.delay
import java.util.Locale

/** Infinite vertical feed of Study Reels generated from the student's own notes, voiced by TTS. */
@Composable
fun ReelsScreen(onScan: () -> Unit) {
    val context = LocalContext.current
    val reels by remember { AppDatabase.get(context).dao().reels() }.collectAsState(initial = null)

    when (val list = reels) {
        null -> Box(Modifier.fillMaxSize())
        else -> if (list.isEmpty()) EmptyReels(onScan) else ReelFeed(list)
    }
}

@Composable
private fun ReelFeed(reels: List<StudyReelEntity>) {
    val context = LocalContext.current
    // A very large page count makes the feed feel endless; reels loop.
    val pager = rememberPagerState { if (reels.size == 1) 1 else 10_000 }

    var muted by remember { mutableStateOf(false) }
    var ttsReady by remember { mutableStateOf(false) }
    var spokenLine by remember { mutableIntStateOf(-1) }
    var replayKey by remember { mutableIntStateOf(0) }
    val learned = remember { mutableStateMapOf<Long, Boolean>() }

    val tts = remember {
        var engine: TextToSpeech? = null
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine?.language = Locale.getDefault()
                engine?.setSpeechRate(1.05f)
                ttsReady = true
            }
        }
        engine!!
    }
    DisposableEffect(Unit) {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                utteranceId?.substringAfterLast('_')?.toIntOrNull()?.let { spokenLine = it }
            }

            override fun onDone(utteranceId: String?) {}

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {}
        })
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val page = pager.currentPage
    val reel = reels[page % reels.size]
    val lines = reel.lines()

    // Narrate the visible reel (or advance by timer when muted).
    LaunchedEffect(page, muted, ttsReady, replayKey) {
        tts.stop()
        spokenLine = -1
        if (!muted && ttsReady) {
            tts.speak(reel.title, TextToSpeech.QUEUE_FLUSH, null, "title_${page}_-1")
            lines.forEachIndexed { i, l -> tts.speak(l, TextToSpeech.QUEUE_ADD, null, "line_${page}_$i") }
        } else {
            delay(600)
            for (i in lines.indices) {
                spokenLine = i
                delay(900L + lines[i].split(" ").size * 260L)
            }
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        VerticalPager(state = pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { p ->
            val r = reels[p % reels.size]
            ReelPage(
                reel = r,
                index = p % reels.size,
                count = reels.size,
                activeLine = if (p == page) spokenLine else -1,
                background = Brand.reelBackgrounds[(p % reels.size) % Brand.reelBackgrounds.size],
            )
        }

        // Right-side action rail
        Column(
            Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            val isLearned = learned[reel.id] == true
            RailButton(
                icon = Icons.Outlined.CheckCircle,
                label = if (isLearned) "Learned" else "Got it",
                tint = if (isLearned) Brand.Teal else Color.White,
            ) {
                if (!isLearned) {
                    learned[reel.id] = true
                    Prefs.addPoints(1)
                }
            }
            RailButton(
                icon = if (muted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                label = if (muted) "Muted" else "Voice",
            ) { muted = !muted }
            RailButton(icon = Icons.Outlined.Replay, label = "Replay") { replayKey++ }
        }

        Row(
            Modifier.align(Alignment.TopStart).statusBarsPadding().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.School, null, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Study Reels", color = Color.White, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun ReelPage(
    reel: StudyReelEntity,
    index: Int,
    count: Int,
    activeLine: Int,
    background: androidx.compose.ui.graphics.Brush,
) {
    val lines = reel.lines()
    Box(Modifier.fillMaxSize().background(background)) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().padding(start = 24.dp, end = 84.dp, top = 64.dp, bottom = 40.dp),
        ) {
            // Segmented progress bar, one segment per line
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                lines.indices.forEach { i ->
                    val fill by animateFloatAsState(if (i <= activeLine) 1f else 0f, label = "seg")
                    Box(
                        Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.25f)),
                    ) {
                        Box(
                            Modifier.fillMaxWidth(fill).height(4.dp).clip(RoundedCornerShape(4.dp))
                                .background(Color.White),
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(
                "REEL ${index + 1} OF $count",
                color = Color.White.copy(alpha = 0.7f),
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 1.5.sp,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                reel.title,
                color = Color.White,
                fontSize = 38.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = com.scrolled.app.ui.theme.Fonts.Display,
                letterSpacing = (-0.8).sp,
            )
            Spacer(Modifier.weight(1f))
            lines.forEachIndexed { i, line ->
                val active = i == activeLine
                val color by animateColorAsState(
                    when {
                        active -> Color.White
                        i < activeLine -> Color.White.copy(alpha = 0.75f)
                        else -> Color.White.copy(alpha = 0.38f)
                    },
                    label = "line",
                )
                Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        Modifier.padding(top = 9.dp).size(if (active) 10.dp else 6.dp).clip(CircleShape)
                            .background(if (active) Brand.Amber else Color.White.copy(alpha = 0.5f)),
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        line,
                        color = color,
                        fontSize = if (active) 21.sp else 18.sp,
                        lineHeight = if (active) 28.sp else 25.sp,
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.KeyboardArrowUp, null, tint = Color.White.copy(alpha = 0.6f))
                Text("Swipe up for the next one", color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun RailButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = Color.White,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(50.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.28f)).clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun EmptyReels(onScan: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(140.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.PlayCircle, null, tint = Color.White, modifier = Modifier.size(64.dp))
        }
        Spacer(Modifier.height(28.dp))
        Text("Nothing to swipe yet.", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text(
            "Scan a page of notes and it turns into a feed of short, spoken recaps — your notes, in the format your thumb already loves.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        PrimaryButton("Scan my notes", icon = Icons.Outlined.DocumentScanner, onClick = onScan)
    }
}
