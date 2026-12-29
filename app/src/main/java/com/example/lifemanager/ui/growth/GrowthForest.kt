package com.example.lifemanager.ui.growth

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lifemanager.domain.growth.*

internal val LocalGrowth = staticCompositionLocalOf<GrowthViewModel?> { null }

@Composable
internal fun MemorialForest(enabled: Boolean) {
    val model = LocalGrowth.current ?: return
    val state by model.uiState.collectAsStateWithLifecycle()
    val data = state.snapshot
    if (state.readFailed) return
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("纪念林 · ${data.drops} 滴水", style = MaterialTheme.typography.titleMedium)
            Text("完成目标解锁纪念树，信件到期开花。每次完整专注获得一滴水。", style = MaterialTheme.typography.bodySmall)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(data.goals.filter { it.progress == 100 }, key = { it.id }) {
                    MemorialTree(it.id, it.title, true, false, data, enabled, model)
                }
                items(data.letters, key = { it.id }) {
                    MemorialTree(it.id, it.title, it.openDate <= state.today, true, data, enabled, model)
                }
            }
        }
    }
}

@Composable
private fun MemorialTree(id: Long, title: String, bloom: Boolean, letter: Boolean,
    data: GrowthSnapshot, enabled: Boolean, model: GrowthViewModel) {
    val count = data.watering[id] ?: 0
    Column(Modifier.width(148.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(110.dp)) {
            val w = size.width
            val radius = w * (.16f + count * .004f)
            fun point(x: Float, y: Float) = Offset(w * x, w * y)
            drawOval(Color(0xFFB8D8A3), point(.15f,.84f), androidx.compose.ui.geometry.Size(.7f*w,.12f*w))
            drawLine(Color(0xFF876243), point(.5f,.88f), point(.5f,.36f), w*.075f, StrokeCap.Round)
            val leaf = if (letter) Color(0xFF488873) else Color(0xFF90A849)
            drawCircle(leaf, radius, point(.34f,.49f))
            drawCircle(leaf, radius, point(.66f,.48f))
            drawCircle(if (letter) Color(0xFF7AB892) else Color(0xFFB6CD67), radius*1.1f, point(.5f,.32f))
            if (bloom) listOf(point(.32f,.48f),point(.52f,.29f),point(.64f,.5f)).forEach { center ->
                repeat(5) { n ->
                    val angle = n * 2.0 * Math.PI / 5
                    val petal = Offset(kotlin.math.cos(angle).toFloat(), kotlin.math.sin(angle).toFloat()) * (.045f*w)
                    drawCircle(if (letter) Color(0xFFFFB5C4) else Color(0xFFFFE9B4), .035f*w, center + petal)
                }
                drawCircle(Color(0xFFFFB347), .026f*w, center)
            }
        }
        Text(title, maxLines = 1)
        Text(if (!letter) "目标达成" else if (bloom) "信树已开花" else "等待花期", style = MaterialTheme.typography.labelSmall)
        TextButton({ model.water(id) }, enabled = enabled && data.drops > 0 && count < 20) { Text("浇水 $count/20") }
    }
}
