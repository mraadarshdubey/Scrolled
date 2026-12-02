package com.scrolled.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.scrolled.app.ui.StudyViewModel
import com.scrolled.app.ui.components.AppCard
import com.scrolled.app.ui.components.PrimaryButton
import com.scrolled.app.ui.theme.Brand

@Composable
fun ResultScreen(
    vm: StudyViewModel,
    onDone: () -> Unit,
    onReels: () -> Unit,
    onRetry: () -> Unit,
    onNewNotes: () -> Unit,
) {
    val result = vm.result
    val pack = vm.pack
    if (result == null || pack == null) {
        LaunchedEffect(Unit) { onDone() }
        return
    }
    val ratio = result.score / result.total.toFloat()
    val progress = remember { Animatable(0f) }
    LaunchedEffect(result) { progress.animateTo(ratio, tween(900)) }
    val ringColors = if (result.passed) listOf(Brand.Teal, Brand.Sky) else listOf(Brand.Amber, Brand.Rose)
    val track = MaterialTheme.colorScheme.surfaceVariant

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(12.dp))
        Box(Modifier.size(180.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 16.dp.toPx()
                val inset = stroke / 2
                val arcSize = Size(size.width - stroke, size.height - stroke)
                drawArc(track, -90f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                drawArc(
                    Brush.sweepGradient(ringColors + ringColors.first()),
                    -90f, 360f * progress.value, false, Offset(inset, inset), arcSize,
                    style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${result.score}/${result.total}", style = MaterialTheme.typography.displaySmall)
                Text("${(ratio * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Text(
            if (result.passed) "${result.minutes} minutes, earned." else "So close.",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            if (result.passed) "Reels and Shorts are open. +${10 + result.score * 2} study points added to your streak."
            else "It takes ${StudyViewModel.PASS_PERCENT}% to unlock. Look over the answers below — a fresh quiz is one tap away.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        if (result.passed) {
            PrimaryButton("Done", onClick = onDone)
            OutlinedButton(onClick = onReels, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Outlined.PlayCircle, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Watch Study Reels from these notes")
            }
        } else {
            PrimaryButton("Try a new quiz", icon = Icons.Outlined.Refresh, onClick = onRetry, loading = vm.busy)
            OutlinedButton(onClick = onNewNotes, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Icon(Icons.Outlined.DocumentScanner, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Scan different notes")
            }
            vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }

        Text(
            "Answer review",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )
        pack.questions.forEachIndexed { i, q ->
            val chosen = vm.answers.getOrNull(i)
            val correct = chosen == q.answerIndex
            AppCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        if (correct) Icons.Outlined.CheckCircle else Icons.Outlined.Cancel,
                        null,
                        tint = if (correct) Brand.Teal else Brand.Rose,
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(q.question, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        if (!correct && chosen != null) {
                            Text(
                                "Your answer: ${q.options.getOrNull(chosen) ?: "-"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Brand.Rose,
                            )
                        }
                        Text(
                            "Correct: ${q.options[q.answerIndex]}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Brand.Teal,
                        )
                        if (q.explanation.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                q.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.navigationBarsPadding().height(8.dp))
    }
}
