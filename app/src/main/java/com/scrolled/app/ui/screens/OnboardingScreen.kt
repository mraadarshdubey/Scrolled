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
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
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
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.scrolled.app.ui.components.ActionRow
import com.scrolled.app.ui.components.AppCard
import com.scrolled.app.ui.components.PrimaryButton
import com.scrolled.app.ui.theme.Brand
import com.scrolled.app.shield.Shield
import com.scrolled.app.util.Permissions
import kotlinx.coroutines.launch

private data class Slide(val icon: ImageVector, val brush: Brush, val title: String, val body: String)

private val slides = listOf(
    Slide(
        Icons.Outlined.Shield, Brand.hero,
        if (Shield.IS_LITE) "Block the scroll,\nwhen it matters" else "Block the scroll,\nkeep the chats",
        if (Shield.IS_LITE) "ScrollEd Lite locks Instagram, YouTube and TikTok during your focus hours — no Accessibility needed."
        else "ScrollEd pauses only Reels, Shorts and the TikTok feed. DMs, group chats and notifications keep working.",
    ),
    Slide(
        Icons.Outlined.DocumentScanner, Brush.linearGradient(listOf(Brand.Teal, Brand.Sky)),
        "Study first,\nscroll after",
        "Photograph a page of your notes — handwritten is fine. ScrollEd reads it on your phone and asks you three questions about it. Get them right and your feed opens.",
    ),
    Slide(
        Icons.Outlined.PlayCircle, Brush.linearGradient(listOf(Brand.Amber, Brand.Rose)),
        "Same swipe,\nbetter feed",
        "Still itching to swipe? Swipe Study Reels instead — short, spoken recaps of your own notes, in the same thumb-flick format.",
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
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = com.scrolled.app.ui.theme.Fonts.Display),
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
    val index = slides.indexOf(slide) + 1
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            "%02d".format(index),
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 88.sp, lineHeight = 88.sp),
            color = MaterialTheme.colorScheme.primary,
        )
        Box(
            Modifier.padding(top = 8.dp, bottom = 28.dp).width(40.dp).height(2.dp)
                .background(MaterialTheme.colorScheme.onBackground),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(slide.icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                listOf("THE IDEA", "THE DEAL", "THE SWAP")[index - 1],
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(slide.title, style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(16.dp))
        Text(
            slide.body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(48.dp))
    }
}

@Composable
private fun SetupPage() {
    val context = LocalContext.current
    var accessibility by remember { mutableStateOf(Shield.isReady(context)) }
    var usage by remember { mutableStateOf(Permissions.hasUsageAccess(context)) }
    var battery by remember { mutableStateOf(Shield.isBatteryUnrestricted(context)) }
    var camera by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { camera = it }

    LifecycleResumeEffect(Unit) {
        accessibility = Shield.isReady(context)
        usage = Permissions.hasUsageAccess(context)
        battery = Shield.isBatteryUnrestricted(context)
        onPauseOrDispose { }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(8.dp))
        Text("Set up your shield.", style = MaterialTheme.typography.displaySmall)
        Text(
            "Three switches and you're done. Each one says exactly why it's needed, and you can change them later in Settings.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        AppCard(Modifier.fillMaxWidth(), padding = 10.dp) {
            ActionRow(
                icon = Icons.Outlined.Accessibility,
                tint = Brand.Violet,
                title = Shield.SETUP_TITLE,
                subtitle = Shield.SETUP_SUBTITLE,
                trailing = { StatusMark(accessibility) },
                onClick = { Shield.openSetup(context) },
            )
            ActionRow(
                icon = Icons.Outlined.Timer,
                tint = Brand.Sky,
                title = "Usage access",
                subtitle = if (Shield.IS_LITE) "Required in Lite. Tells ScrollEd which app is open." else "Optional. Shows today's time on short-video apps.",
                trailing = { StatusMark(usage) },
                onClick = { Permissions.openUsageSettings(context) },
            )
            if (Shield.HAS_BATTERY_STEP) {
                ActionRow(
                    icon = Icons.Outlined.BatteryChargingFull,
                    tint = Brand.Ochre,
                    title = "Battery: unrestricted",
                    subtitle = "Recommended. Stops your phone from switching the shield off in the background.",
                    trailing = { StatusMark(battery) },
                    onClick = { Shield.openBatterySettings(context) },
                )
            }
            ActionRow(
                icon = Icons.Outlined.CameraAlt,
                tint = Brand.Teal,
                title = "Camera",
                subtitle = "Used to snap your notes. Photos stay on your phone.",
                trailing = { StatusMark(camera) },
                onClick = { cameraLauncher.launch(Manifest.permission.CAMERA) },
            )
        }

        AppCard(Modifier.fillMaxWidth()) {
            Text(if (Shield.IS_LITE) "How ScrollEd Lite works" else "How ScrollEd uses Accessibility", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(6.dp))
            Text(
                Shield.DISCLOSURE,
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
        Icon(Icons.Outlined.CheckCircle, contentDescription = "Granted", tint = Brand.Teal)
    } else {
        Text("Allow", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}
