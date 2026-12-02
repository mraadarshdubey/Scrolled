package com.scrolled.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.scrolled.app.ui.StudyViewModel
import com.scrolled.app.ui.components.AppCard
import com.scrolled.app.ui.components.Pill
import com.scrolled.app.ui.components.PrimaryButton
import com.scrolled.app.ui.components.ScreenTopBar
import com.scrolled.app.ui.theme.Brand

@Composable
fun QuizScreen(vm: StudyViewModel, onBack: () -> Unit, onFinished: () -> Unit) {
    val pack = vm.pack
    if (pack == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val total = pack.questions.size
    val index = vm.current.coerceIn(0, total - 1)
    val selected = vm.answers.getOrNull(index)
    val isLast = index == total - 1

    Column(Modifier.fillMaxSize()) {
        ScreenTopBar("Micro-quiz", onBack = {
            if (index > 0) vm.current = index - 1 else onBack()
        })
        Column(Modifier.padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Question ${index + 1} of $total",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                if (vm.usedAi) Pill("AI generated", Brand.Violet) else Pill("From your notes", Brand.Teal)
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { (index + 1) / total.toFloat() },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
            )
        }

        vm.notice?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = Brand.Amber,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
        }

        AnimatedContent(
            targetState = index,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally { it * dir / 3 } + fadeIn()) togetherWith (slideOutHorizontally { -it * dir / 3 } + fadeOut())
            },
            modifier = Modifier.weight(1f),
            label = "question",
        ) { qi ->
            val q = pack.questions[qi]
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AppCard(Modifier.fillMaxWidth(), padding = 22.dp) {
                    Text(q.question, style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.height(4.dp))
                q.options.forEachIndexed { oi, option ->
                    OptionCard(
                        letter = ('A' + oi).toString(),
                        text = option,
                        selected = vm.answers.getOrNull(qi) == oi,
                        onClick = { vm.select(oi) },
                    )
                }
            }
        }

        Column(Modifier.navigationBarsPadding().padding(20.dp)) {
            Text(
                "Pass mark ${StudyViewModel.PASS_PERCENT}% — answer every question correctly to unlock.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 10.dp),
            )
            PrimaryButton(
                text = if (isLast) "Submit answers" else "Next question",
                icon = if (isLast) Icons.Rounded.AutoAwesome else null,
                enabled = selected != null,
                onClick = {
                    if (isLast) {
                        vm.submit()
                        onFinished()
                    } else {
                        vm.current = index + 1
                    }
                },
            )
        }
    }
}

@Composable
private fun OptionCard(letter: String, text: String, selected: Boolean, onClick: () -> Unit) {
    val border by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "border",
    )
    val bg by animateColorAsState(
        if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceContainer,
        label = "bg",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(bg)
            .border(1.5.dp, border, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
            else Text(letter, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(14.dp))
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}
