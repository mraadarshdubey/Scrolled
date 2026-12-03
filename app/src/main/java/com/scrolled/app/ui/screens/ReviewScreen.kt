package com.scrolled.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.scrolled.app.data.AiProvider
import com.scrolled.app.data.Prefs
import com.scrolled.app.ui.StudyViewModel
import com.scrolled.app.ui.components.Pill
import com.scrolled.app.ui.components.PrimaryButton
import com.scrolled.app.ui.components.ScreenTopBar
import com.scrolled.app.ui.theme.Brand

@Composable
fun ReviewScreen(
    vm: StudyViewModel,
    onBack: () -> Unit,
    onAddPage: () -> Unit,
    onQuizReady: () -> Unit,
) {
    val settings by Prefs.settings.collectAsState()
    val aiReady = settings.aiProvider != AiProvider.OFFLINE && settings.apiKey.isNotBlank()
    val chars = vm.notesText.trim().length

    Column(Modifier.fillMaxSize().imePadding()) {
        ScreenTopBar("Review your notes", onBack = onBack)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "Fix anything the scanner misread. Your quiz is built only from this text.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Pill(
                    if (aiReady) "Quiz by ${AiProvider.label(settings.aiProvider)}" else "Offline quiz generator",
                    if (aiReady) Brand.Violet else Brand.Teal,
                )
                Spacer(Modifier.width(8.dp))
                Pill("$chars characters", if (chars >= 80) Brand.Teal else Brand.Amber)
            }
            vm.scanEngine?.let { engine ->
                Text(
                    "Read by $engine",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedTextField(
                value = vm.notesText,
                onValueChange = {
                    vm.notesText = it
                    vm.error = null
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 280.dp),
                placeholder = { Text("Type or paste your notes here…") },
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                textStyle = MaterialTheme.typography.bodyMedium,
            )
            OutlinedButton(onClick = onAddPage, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Icon(Icons.Outlined.AddAPhoto, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Scan another page")
            }
            if (!aiReady) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Handwritten notes coming out garbled? Add a free Gemini key in Settings → Quiz engine. It reads handwriting far better than on-device OCR, and writes smarter questions too.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            vm.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(8.dp))
        }
        PrimaryButton(
            text = if (vm.busy) "Building your quiz…" else "Generate my quiz",
            icon = if (aiReady) Icons.Outlined.AutoAwesome else Icons.Outlined.Quiz,
            onClick = { vm.generateQuiz(onQuizReady) },
            loading = vm.busy,
            modifier = Modifier.navigationBarsPadding().padding(20.dp),
        )
    }
}
