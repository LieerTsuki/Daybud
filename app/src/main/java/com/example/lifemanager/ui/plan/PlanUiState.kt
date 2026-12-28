package com.example.lifemanager.ui.plan

import com.example.lifemanager.domain.maintenance.DataGeneration
import com.example.lifemanager.domain.model.Tag
import com.example.lifemanager.domain.plan.PlanFilter
import com.example.lifemanager.domain.plan.PlanListRow
import com.example.lifemanager.domain.plan.PlanWriteReceipt
import java.time.ZoneId

data class PlanUiState(
    val generation: DataGeneration? = null,
    val rows: List<PlanListRow> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val filter: PlanFilter = PlanFilter(status = com.example.lifemanager.domain.plan.PlanStatus.ALL),
    val isLoading: Boolean = true,
    val isAvailable: Boolean = false,
    val isMaintaining: Boolean = false,
    val pendingIds: Set<Long> = emptySet(),
    val reminderFailures: Map<Long, PlanWriteReceipt> = emptyMap(),
    val readError: String? = null,
    val message: String? = null,
    val displayZone: ZoneId = ZoneId.systemDefault(),
    val today: java.time.LocalDate = java.time.LocalDate.now(displayZone),
    val exceptions: Map<Long, List<com.example.lifemanager.domain.plan.PlanException>> = emptyMap(),
    val skipped: List<PlanListRow> = emptyList(),
    val todayPriorities: List<Long> = emptyList(),
)
