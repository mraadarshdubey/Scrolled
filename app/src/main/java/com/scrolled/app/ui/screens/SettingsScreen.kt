package com.scrolled.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.scrolled.app.BuildConfig
import com.scrolled.app.data.AiProvider
import com.scrolled.app.data.Prefs
import com.scrolled.app.shield.Shield
import com.scrolled.app.ui.components.ActionRow
import com.scrolled.app.ui.components.AppCard
import com.scrolled.app.ui.components.SectionHeader
import com.scrolled.app.ui.theme.Brand
import com.scrolled.app.util.Permissions
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val s by Prefs.settings.collectAsState()

    var accessibility by remember { mutableStateOf(false) }
    var usage by remember { mutableStateOf(false) }
    var camera by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        accessibility = Shield.isReady(context)
        usage = Permissions.hasUsageAccess(context)
        camera = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        onPauseOrDispose { }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Settings.", style = MaterialTheme.typography.headlineLarge)

        // ------------------------------------------------ protection
        SectionHeader("Protected feeds")
        AppCard(Modifier.fillMaxWidth(), padding = 10.dp) {
            ToggleRow("Instagram Reels", if (Shield.IS_LITE) "Whole app · quick DM checks allowed" else "Reels tab and viewer · DMs stay open", s.blockInstagram) { v ->
                Prefs.update { it.copy(blockInstagram = v) }
            }
            ToggleRow("YouTube Shorts", if (Shield.IS_LITE) "Whole app during focus time" else "Shorts player · normal videos stay open", s.blockYoutube) { v ->
                Prefs.update { it.copy(blockYoutube = v) }
            }
            ToggleRow("TikTok", "Whole For You feed", s.blockTiktok) { v ->
                Prefs.update { it.copy(blockTiktok = v) }
            }
            ToggleRow(
                "Offer Study Reels",
                "Show a \"Watch Study Reels\" option on the lock screen",
                s.studyReelsOnIntercept,
                icon = Icons.Outlined.PlayCircle,
            ) { v -> Prefs.update { it.copy(studyReelsOnIntercept = v) } }
        }

        // ------------------------------------------------ schedule
        SectionHeader("Focus hours")
        AppCard(Modifier.fillMaxWidth()) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = !s.scheduleEnabled,
                    onClick = { Prefs.update { it.copy(scheduleEnabled = false) } },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text("Always on") }
                SegmentedButton(
                    selected = s.scheduleEnabled,
                    onClick = { Prefs.update { it.copy(scheduleEnabled = true) } },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text("Scheduled") }
            }
            if (s.scheduleEnabled) {
                Spacer(Modifier.height(14.dp))
                HourStepper("Starts", s.scheduleStartHour) { h -> Prefs.update { it.copy(scheduleStartHour = h) } }
                HourStepper("Ends", s.scheduleEndHour) { h -> Prefs.update { it.copy(scheduleEndHour = h) } }
                Text(
                    "Reels are locked between ${hourLabel(s.scheduleStartHour)} and ${hourLabel(s.scheduleEndHour)}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // ------------------------------------------------ unlock
        SectionHeader("Unlock reward")
        AppCard(Modifier.fillMaxWidth()) {
            Text("Minutes earned per passed quiz", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(5, 10, 15, 20, 30).forEach { m ->
                    FilterChip(
                        selected = s.unlockMinutes == m,
                        onClick = { Prefs.update { it.copy(unlockMinutes = m) } },
                        label = { Text("$m min") },
                        leadingIcon = if (s.unlockMinutes == m) {
                            { Icon(Icons.Outlined.CheckCircle, null) }
                        } else null,
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Pass mark is 80% on a 3-question quiz. The same notes can earn one unlock per day.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // ------------------------------------------------ quick check (Lite only)
        if (Shield.IS_LITE) {
            SectionHeader("Quick check")
            AppCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Allow quick checks", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "A \"Just checking DMs\" button on the lock screen opens the app briefly. Leaving the app ends the pass.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(
                        checked = s.quickPassEnabled,
                        onCheckedChange = { v -> Prefs.update { it.copy(quickPassEnabled = v) } },
                    )
                }
                if (s.quickPassEnabled) {
                    Spacer(Modifier.height(14.dp))
                    Text("Length", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3, 5).forEach { m ->
                            FilterChip(
                                selected = s.quickPassMinutes == m,
                                onClick = { Prefs.update { it.copy(quickPassMinutes = m) } },
                                label = { Text("$m min") },
                                shape = RoundedCornerShape(10.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("Per day", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 5, 10).forEach { n ->
                            FilterChip(
                                selected = s.quickPassPerDay == n,
                                onClick = { Prefs.update { it.copy(quickPassPerDay = n) } },
                                label = { Text("$n times") },
                                shape = RoundedCornerShape(10.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Used today: ${Prefs.quickPassesUsedToday()} of ${s.quickPassPerDay}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // ------------------------------------------------ AI
        SectionHeader("Quiz & Study Reel engine")
        AppCard(Modifier.fillMaxWidth()) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                val options = listOf(AiProvider.OFFLINE to "Offline", AiProvider.GEMINI to "Gemini", AiProvider.OPENAI to "OpenAI")
                options.forEachIndexed { i, (key, label) ->
                    SegmentedButton(
                        selected = s.aiProvider == key,
                        onClick = { Prefs.update { it.copy(aiProvider = key, model = "") } },
                        shape = SegmentedButtonDefaults.itemShape(i, options.size),
                    ) { Text(label) }
                }
            }
            Spacer(Modifier.height(12.dp))
            if (s.aiProvider == AiProvider.OFFLINE) {
                Text(
                    "Fill-in-the-blank questions and reels are built on your phone from the scanned text. No key, no internet needed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                var showKey by remember { mutableStateOf(false) }
                OutlinedTextField(
                    value = s.apiKey,
                    onValueChange = { v -> Prefs.update { it.copy(apiKey = v.trim()) } },
                    label = { Text("${AiProvider.label(s.aiProvider)} API key") },
                    leadingIcon = { Icon(Icons.Outlined.Key, null) },
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(if (showKey) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility, "Show key")
                        }
                    },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = s.model,
                    onValueChange = { v -> Prefs.update { it.copy(model = v.trim()) } },
                    label = { Text("Model") },
                    placeholder = { Text(AiProvider.defaultModel(s.aiProvider)) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Leave Model empty to use ${AiProvider.defaultModel(s.aiProvider)}. The key is stored encrypted on this " +
                        "device and only the OCR text is sent to the provider. If the call fails, the offline generator is used.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // ------------------------------------------------ permissions
        SectionHeader("Shield status")
        var status by remember { mutableStateOf(Shield.status(context)) }
        var battery by remember { mutableStateOf(Shield.isBatteryUnrestricted(context)) }
        LaunchedEffect(Unit) {
            while (true) {
                status = Shield.status(context)
                battery = Shield.isBatteryUnrestricted(context)
                delay(2000)
            }
        }
        AppCard(Modifier.fillMaxWidth(), padding = 10.dp) {
            val healthy = status.startsWith("Running")
            ActionRow(
                Icons.Outlined.Shield, if (healthy) Brand.Moss else Brand.Signal, "Shield",
                status,
                trailing = { StatusIcon(healthy) },
                onClick = {
                    if (Shield.isReady(context)) Shield.ensureRunning(context) else Shield.openSetup(context)
                    status = Shield.status(context)
                },
            )
            if (Shield.HAS_BATTERY_STEP) {
                ActionRow(
                    Icons.Outlined.BatteryChargingFull, Brand.Ochre, "Battery: unrestricted",
                    if (battery) "Android won't stop the shield in the background" else "Needed so the phone doesn't stop the shield",
                    trailing = { StatusIcon(battery) },
                    onClick = { Shield.openBatterySettings(context) },
                )
                Text(
                    "Xiaomi, Redmi, POCO, Realme, Oppo, Vivo: also open App info and turn on Autostart and " +
                        "\"Display pop-up windows while running in background\". These phones block overlays otherwise.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                )
                ActionRow(
                    Icons.Outlined.Settings, Brand.Slate, "Open App info",
                    "Autostart, pop-up windows and other phone-specific switches",
                    onClick = { Permissions.openAppSettings(context) },
                )
            }
        }

        SectionHeader("Permissions")
        AppCard(Modifier.fillMaxWidth(), padding = 10.dp) {
            ActionRow(
                Icons.Outlined.Accessibility, Brand.Violet, Shield.SETUP_TITLE,
                if (accessibility) "On" else "Off — tap to turn on",
                trailing = { StatusIcon(accessibility) },
                onClick = { Shield.openSetup(context) },
            )
            ActionRow(
                Icons.Outlined.Timer, Brand.Sky, "Usage access",
                if (usage) "Allowed" else if (Shield.IS_LITE) "Required for the Lite shield" else "Needed for screen-time stats",
                trailing = { StatusIcon(usage) },
                onClick = { Permissions.openUsageSettings(context) },
            )
            ActionRow(
                Icons.Outlined.CameraAlt, Brand.Teal, "Camera",
                if (camera) "Allowed" else "Needed to scan notes",
                trailing = { StatusIcon(camera) },
                onClick = { Permissions.openAppSettings(context) },
            )
        }

        AppCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Smartphone, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Column {
                    Text((if (Shield.IS_LITE) "ScrollEd Lite " else "ScrollEd ") + BuildConfig.VERSION_NAME, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Stops doomscrolling by turning it into study time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Outlined.Schedule,
    onChange: (Boolean) -> Unit,
) {
    val tint = when (title) {
        "Instagram Reels" -> Brand.Rose
        "YouTube Shorts" -> Color(0xFFEF4444)
        "TikTok" -> Brand.Teal
        else -> Brand.Violet
    }
    ActionRow(
        icon = if (icon == Icons.Outlined.Schedule) Icons.Outlined.PlayCircle else icon,
        tint = tint,
        title = title,
        subtitle = subtitle,
        trailing = { Switch(checked = checked, onCheckedChange = onChange) },
        onClick = { onChange(!checked) },
    )
}

@Composable
private fun HourStepper(label: String, hour: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        IconButton(onClick = { onChange((hour + 23) % 24) }) { Icon(Icons.Outlined.Remove, "Earlier") }
        Text(hourLabel(hour), style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(76.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        IconButton(onClick = { onChange((hour + 1) % 24) }) { Icon(Icons.Outlined.Add, "Later") }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
}

private fun hourLabel(h: Int): String {
    val suffix = if (h < 12) "AM" else "PM"
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "$h12:00 $suffix"
}

@Composable
private fun StatusIcon(ok: Boolean) {
    if (ok) Icon(Icons.Outlined.CheckCircle, "OK", tint = Brand.Teal)
    else Text("Fix", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
}
