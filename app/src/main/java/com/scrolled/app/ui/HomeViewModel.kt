package com.scrolled.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.scrolled.app.data.AppDatabase
import com.scrolled.app.shield.Shield
import com.scrolled.app.util.Permissions
import com.scrolled.app.util.TimeUtil
import com.scrolled.app.util.UsageHelper
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).dao()

    val blockedToday = dao.blockCountSince(TimeUtil.startOfToday())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val blockedAll = dao.blockCountAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val passedCount = dao.passedCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val attempts = dao.recentAttempts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val reelCount = dao.reelCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val noteCount = dao.noteCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val streak = dao.passedDays(TimeUtil.tzOffset())
        .map { TimeUtil.streak(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    var shieldOn by mutableStateOf(false)
        private set
    var usageAccess by mutableStateOf(false)
        private set
    var usage by mutableStateOf<List<Pair<String, Long>>>(emptyList())
        private set

    fun refresh() {
        val ctx = getApplication<Application>()
        shieldOn = Shield.isReady(ctx)
        if (shieldOn) Shield.ensureRunning(ctx)
        usageAccess = Permissions.hasUsageAccess(ctx)
        usage = if (usageAccess) UsageHelper.todayUsage(ctx) else emptyList()
    }
}
