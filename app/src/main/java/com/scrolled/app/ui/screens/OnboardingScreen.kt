package com.scrolled.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Accessibility
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.scrolled.app.ui.components.ActionRow
import com.scrolled.app.ui.components.AppCard
import com.scrolled.app.ui.components.PrimaryButton
import com.scrolled.app.ui.theme.Brand
import com.scrolled.app.util.Permissions
import kotlinx.coroutines.launch

private data class Slide(val icon: ImageVector, val brush: Brush, val title: String, val body: String)

private val slides = listOf(
    Slide(
        Icons.Rounded.Shield, Brand.hero,
        "Block the scroll,\nkeep the chats",
        "ScrollEd pauses only Reels, Shorts and the TikTok feed. DMs, group chats and notifications keep working.",
    ),
    Slide(
        Icons.Rounded.DocumentScanner, Brush.linearGradient(listOf(Brand.Teal, Brand.Sky)),
        "Prove you studied",
        "Snap your handwritten notes or a textbook page. ScrollEd reads them on-device and builds a 3-question quiz. Score 80% to unlock.",
    ),
    Slide(
        Icons.Rounded.PlayCircle, Brush.linearGradient(listOf(Brand.Amber, Brand.Rose)),
        "Swap the habit",
        "When the urge hits, scroll Study Reels instead — bite-sized, voiced revision clips made from your own notes.",
    ),
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pager = rememberPagerState { slides.size + 1 }
    val scope = rememberCoroutineScope()

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "ScrollEd",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
            if (pager.currentPage < slides.size) {
                TextButton(onClick = { scope.launch { pager.animateScrollToPage(slides.size) } }) { Text("Skip") }
            }
        }

        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            if (page < slides.size) SlidePage(slides[page]) else SetupPage()
        }

        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(slides.size + 1) { i ->
                val selected = pager.currentPage == i
                val w by animateDpAsState(if (selected) 24.dp else 8.dp, label = "dot")
                val c by animateColorAsState(
                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    label = "dotColor",
                )
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(w)
                        .clip(CircleShape)
                        .background(c),
                )
            }
        }

        PrimaryButton(
            text = if (pager.currentPage < slides.size) "Continue" else "Start using ScrollEd",
            onClick = {
                if (pager.currentPage < slides.size) scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                else onFinish()
            },
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun SlidePage(slide: Slide) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.size(180.dp).clip(CircleShape).background(slide.brush),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(120.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(slide.icon, null, tint = Color.White, modifier = Modifier.size(64.dp))
            }
        }
        Spacer(Modifier.height(40.dp))
        Text(slide.title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Text(
            slide.body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SetupPage() {
    val context = LocalContext.current
    var accessibility by remember { mutableStateOf(Permissions.isAccessibilityEnabled(context)) }
    var usage by remember { mutableStateOf(Permissions.hasUsageAccess(context)) }
    var camera by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { camera = it }

    LifecycleResumeEffect(Unit) {
        accessibility = Permissions.isAccessibilityEnabled(context)
        usage = Permissions.hasUsageAccess(context)
        onPauseOrDispose { }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Text("Set up your shield", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Three quick permissions. You can change any of them later in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AppCard(Modifier.fillMaxWidth(), padding = 10.dp) {
            ActionRow(
                icon = Icons.Rounded.Accessibility,
                tint = Brand.Violet,
                title = "Reels Shield (Accessibility)",
                subtitle = "Required. Detects when a Reels/Shorts feed is on screen so only that part is paused.",
                trailing = { StatusMark(accessibility) },
                onClick = { Permissions.openAccessibilitySettings(context) },
            )
            ActionRow(
                icon = Icons.Rounded.Timer,
                tint = Brand.Sky,
                title = "Usage access",
                subtitle = "Optional. Shows today's time on short-video apps.",
                trailing = { StatusMark(usage) },
                onClick = { Permissions.openUsageSettings(context) },
            )
            ActionRow(
                icon = Icons.Rounded.CameraAlt,
                tint = Brand.Teal,
                title = "Camera",
                subtitle = "Used to snap your notes. Photos stay on your phone.",
                trailing = { StatusMark(camera) },
                onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) },
            )
        }

        AppCard(Modifier.fillMaxWidth()) {
            Text("How ScrollEd uses Accessibility", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                "The Reels Shield looks only at the layout IDs of Instagram, YouTube and TikTok screens to recognise " +
                    "a short-video feed. It never reads messages, passwords or anything you type, stores nothing from " +
                    "the screen, and sends nothing off your phone. In Accessibility settings, open " +
                    "\"Installed apps\" → \"ScrollEd Reels Shield\" and switch it on.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun StatusMark(ok: Boolean) {
    if (ok) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = "Granted", tint = Brand.Teal)
    } else {
        Text("Allow", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}
