package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.CurrencyFormatter
import com.example.ui.state.BarPeriodPoint
import com.example.ui.state.DonutSlice
import com.example.ui.state.HeatmapDay
import com.example.ui.state.LineTrendPoint
import com.example.ui.state.Rule503020Summary
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.TransferBlue
import com.example.ui.theme.WarningAmber
import kotlin.math.atan2
import kotlin.math.hypot

@Composable
fun EmptyFinanceState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_finance_1797052396960),
            contentDescription = title,
            modifier = Modifier
                .fillMaxWidth(0.68f)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(20.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InteractiveDonutChart(
    slices: List<DonutSlice>,
    totalExpenseVnd: Double,
    privacyMode: Boolean,
    modifier: Modifier = Modifier,
    centerLabel: String = "Tổng cộng",
    onInspectSlice: ((DonutSlice) -> Unit)? = null
) {
    if (slices.isEmpty()) {
        EmptyFinanceState(
            title = "Chưa có dữ liệu trong kỳ",
            subtitle = "Ghi nhận giao dịch hoặc điều chỉnh bộ lọc thời gian/ví để xem biểu đồ phân bổ.",
            modifier = modifier
        )
        return
    }

    var selectedIndex by remember(slices) { mutableIntStateOf(-1) }
    val sweepProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 650),
        label = "donut_sweep"
    )

    val activeSlice = slices.getOrNull(selectedIndex)
    val surfaceColor = MaterialTheme.colorScheme.surface

    Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(220.dp)
                .pointerInput(slices) {
                    detectTapGestures { tapOffset ->
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val dx = tapOffset.x - cx
                        val dy = tapOffset.y - cy
                        val dist = hypot(dx, dy)
                        val outerR = minOf(size.width, size.height) / 2f
                        val innerR = outerR * 0.54f
                        if (dist in innerR..outerR) {
                            var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                            angle = (angle + 90f + 360f) % 360f
                            var acc = 0f
                            var found = -1
                            slices.forEachIndexed { idx, s ->
                                val sweep = s.percentage * 360f
                                if (angle >= acc && angle <= acc + sweep) {
                                    found = idx
                                }
                                acc += sweep
                            }
                            selectedIndex = if (selectedIndex == found) -1 else found
                        } else {
                            selectedIndex = -1
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
                val strokeWidth = size.minDimension * 0.20f
                var startAngle = -90f
                slices.forEachIndexed { index, slice ->
                    val sweep = (slice.percentage * 360f) * sweepProgress
                    val color = IconCatalog.parseColor(slice.colorHex)
                    val isSelected = index == selectedIndex
                    drawArc(
                        color = color,
                        startAngle = startAngle,
                        sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                        useCenter = false,
                        style = Stroke(
                            width = if (isSelected) strokeWidth * 1.18f else strokeWidth,
                            cap = StrokeCap.Butt
                        )
                    )
                    startAngle += sweep
                }
                drawCircle(
                    color = surfaceColor,
                    radius = (size.minDimension - strokeWidth * 2.2f) / 2f
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                Text(
                    text = activeSlice?.label ?: centerLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = CurrencyFormatter.formatCompactVnd(
                        activeSlice?.amountVnd ?: totalExpenseVnd,
                        privacyMode
                    ),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (activeSlice != null) {
                    Text(
                        text = "${(activeSlice.percentage * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = IconCatalog.parseColor(activeSlice.colorHex)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            slices.forEachIndexed { idx, slice ->
                val isSelected = idx == selectedIndex
                val dotColor = IconCatalog.parseColor(slice.colorHex)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) dotColor.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { selectedIndex = if (isSelected) -1 else idx }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${slice.label} ${(slice.percentage * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (activeSlice != null) {
            Spacer(modifier = Modifier.height(12.dp))
            val sliceColor = IconCatalog.parseColor(activeSlice.colorHex)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = sliceColor.copy(alpha = 0.12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${activeSlice.label} • ${(activeSlice.percentage * 100).toInt()}%",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        val countInfo = if (activeSlice.txCount > 0) {
                            val avg = activeSlice.amountVnd / activeSlice.txCount
                            "${activeSlice.txCount} giao dịch • TB ${CurrencyFormatter.formatCompactVnd(avg, privacyMode)}/lần"
                        } else {
                            CurrencyFormatter.formatVnd(activeSlice.amountVnd, privacyMode)
                        }
                        Text(
                            text = countInfo,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (onInspectSlice != null) {
                        TextButton(onClick = { onInspectSlice(activeSlice) }) {
                            Text("Xem GD")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Xem giao dịch của ${activeSlice.label}",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GroupedIncomeExpenseBarChart(
    points: List<BarPeriodPoint>,
    privacyMode: Boolean,
    modifier: Modifier = Modifier,
    onInspectPeriod: ((BarPeriodPoint) -> Unit)? = null
) {
    var selectedIdx by remember(points) { mutableIntStateOf(points.lastIndex.coerceAtLeast(0)) }
    val maxVal = remember(points) {
        points.maxOfOrNull { maxOf(it.incomeVnd, it.expenseVnd) }?.takeIf { it > 0.0 } ?: 1.0
    }
    val animProgress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 600),
        label = "bar_anim"
    )
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

    Column(modifier = modifier.fillMaxWidth()) {
        val activePoint = points.getOrNull(selectedIdx)
        if (activePoint != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kỳ ${activePoint.label}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Thu: ${CurrencyFormatter.formatCompactVnd(activePoint.incomeVnd, privacyMode)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = IncomeGreen
                        )
                        Text(
                            text = "Chi: ${CurrencyFormatter.formatCompactVnd(activePoint.expenseVnd, privacyMode)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                            color = ExpenseCoral
                        )
                    }
                }
                if (onInspectPeriod != null && activePoint.startEpochMs > 0L &&
                    (activePoint.incomeCount + activePoint.expenseCount) > 0
                ) {
                    TextButton(onClick = { onInspectPeriod(activePoint) }) {
                        Text("Xem (${activePoint.incomeCount + activePoint.expenseCount})")
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Xem giao dịch kỳ ${activePoint.label}",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(175.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isNotEmpty()) {
                            val slotWidth = size.width / points.size.toFloat()
                            val idx = (offset.x / slotWidth).toInt().coerceIn(0, points.lastIndex)
                            selectedIdx = idx
                        }
                    }
                }
        ) {
            val count = points.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = (slotW * 0.28f).coerceAtLeast(10f)
            val chartH = size.height - 12f

            // Horizontal reference lines
            for (step in 1..3) {
                val y = chartH - (chartH * (step / 3f))
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.5f
                )
            }

            points.forEachIndexed { idx, pt ->
                val centerX = slotW * idx + slotW / 2f
                val incH = ((pt.incomeVnd / maxVal).toFloat() * chartH * animProgress).coerceAtLeast(4f)
                val expH = ((pt.expenseVnd / maxVal).toFloat() * chartH * animProgress).coerceAtLeast(4f)

                if (idx == selectedIdx) {
                    drawRoundRect(
                        color = IncomeGreen.copy(alpha = 0.08f),
                        topLeft = Offset(slotW * idx + 4f, 0f),
                        size = Size(slotW - 8f, chartH),
                        cornerRadius = CornerRadius(14f, 14f)
                    )
                }

                drawRoundRect(
                    color = IncomeGreen,
                    topLeft = Offset(centerX - barW - 3f, chartH - incH),
                    size = Size(barW, incH),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = ExpenseCoral,
                    topLeft = Offset(centerX + 3f, chartH - expH),
                    size = Size(barW, expH),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            points.forEachIndexed { idx, pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (idx == selectedIdx) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (idx == selectedIdx) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { selectedIdx = idx }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun AssetTrendLineChart(
    points: List<LineTrendPoint>,
    privacyMode: Boolean,
    modifier: Modifier = Modifier,
    isPercentage: Boolean = false
) {
    if (points.isEmpty()) return
    var selectedIdx by remember(points) { mutableIntStateOf(points.lastIndex) }
    val minV = remember(points) { points.minOf { it.valueVnd } }
    val maxV = remember(points) { points.maxOf { it.valueVnd } }
    val range = (maxV - minV).takeIf { it > 0.0 } ?: 1.0
    val lineColor = MaterialTheme.colorScheme.primary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)

    Column(modifier = modifier.fillMaxWidth()) {
        val currentPt = points.getOrNull(selectedIdx)
        if (currentPt != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Mốc ${currentPt.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val formattedVal = if (isPercentage) {
                    if (privacyMode) "••%" else "${currentPt.valueVnd.toInt()}%"
                } else {
                    CurrencyFormatter.formatVnd(currentPt.valueVnd, privacyMode)
                }
                Text(
                    text = formattedVal,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = lineColor
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp)
                .pointerInput(points) {
                    detectTapGestures { tap ->
                        if (points.size > 1) {
                            val stepX = size.width / (points.size - 1).toFloat()
                            selectedIdx = ((tap.x / stepX) + 0.5f).toInt().coerceIn(0, points.lastIndex)
                        }
                    }
                }
        ) {
            val padTop = 18f
            val padBottom = 18f
            val usableH = (size.height - padTop - padBottom).coerceAtLeast(10f)
            val stepX = if (points.size > 1) size.width / (points.size - 1).toFloat() else size.width

            for (i in 0..2) {
                val y = padTop + usableH * (i / 2f)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.2f)
            }

            val coords = points.mapIndexed { idx, pt ->
                val x = idx * stepX
                val normY = ((pt.valueVnd - minV) / range).toFloat()
                val y = padTop + usableH * (1f - normY)
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, size.height - padBottom)
                    lineTo(coords.first().x, size.height - padBottom)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(lineColor.copy(alpha = 0.28f), Color.Transparent)
                    )
                )
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 5f, cap = StrokeCap.Round)
                )
            }

            coords.forEachIndexed { idx, offset ->
                val isSel = idx == selectedIdx
                drawCircle(
                    color = if (isSel) lineColor else surfaceColor,
                    radius = if (isSel) 11f else 7f,
                    center = offset
                )
                drawCircle(
                    color = lineColor,
                    radius = if (isSel) 11f else 7f,
                    center = offset,
                    style = Stroke(width = 3.5f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            points.forEachIndexed { idx, pt ->
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (idx == selectedIdx) lineColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (idx == selectedIdx) FontWeight.SemiBold else FontWeight.Normal
                )
            }
        }
    }
}

@Composable
fun SpendingHeatmapCalendar(
    days: List<HeatmapDay>,
    privacyMode: Boolean,
    modifier: Modifier = Modifier,
    onInspectDay: ((HeatmapDay) -> Unit)? = null
) {
    var selectedDay by remember(days) { mutableStateOf<HeatmapDay?>(null) }
    val baseColor = MaterialTheme.colorScheme.primary
    val emptyBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)

    Column(modifier = modifier.fillMaxWidth()) {
        if (selectedDay != null) {
            val d = selectedDay!!
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ngày ${d.dayOfMonth}: ${CurrencyFormatter.formatVnd(d.amountVnd, privacyMode)} (${d.txCount} GD)",
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFamily),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                )
                if (onInspectDay != null && d.txCount > 0 && d.dateStartMs > 0L) {
                    TextButton(onClick = { onInspectDay(d) }) {
                        Text("Xem GD", maxLines = 1)
                    }
                }
            }
        }

        val rows = days.chunked(7)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            rows.forEach { week ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    week.forEach { day ->
                        val cellColor = when {
                            day.amountVnd <= 0.0 -> emptyBg
                            day.intensity > 0.75f -> ExpenseCoral.copy(alpha = 0.85f)
                            day.intensity > 0.45f -> WarningAmber.copy(alpha = 0.75f)
                            else -> baseColor.copy(alpha = 0.25f + day.intensity * 0.55f)
                        }
                        val isSel = selectedDay?.dayOfMonth == day.dayOfMonth
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(cellColor)
                                .then(
                                    if (isSel) Modifier.border(2.dp, MaterialTheme.colorScheme.onSurface, RoundedCornerShape(8.dp))
                                    else Modifier
                                )
                                .clickable { selectedDay = day },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (day.amountVnd > 0) FontWeight.Medium else FontWeight.Normal,
                                color = if (day.intensity > 0.5f) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    repeat(7 - week.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun Rule503020Card(
    summary: Rule503020Summary,
    privacyMode: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RuleProgressRow(
            label = "Thiết yếu (50%)",
            spent = summary.needsSpentVnd,
            target = summary.needsTargetVnd,
            color = MaterialTheme.colorScheme.primary,
            privacyMode = privacyMode
        )
        RuleProgressRow(
            label = "Mong muốn (30%)",
            spent = summary.wantsSpentVnd,
            target = summary.wantsTargetVnd,
            color = WarningAmber,
            privacyMode = privacyMode
        )
        RuleProgressRow(
            label = "Tiết kiệm & Đầu tư (20%)",
            spent = summary.savingsSpentVnd,
            target = summary.savingsTargetVnd,
            color = TransferBlue,
            privacyMode = privacyMode
        )
    }
}

@Composable
private fun RuleProgressRow(
    label: String,
    spent: Double,
    target: Double,
    color: Color,
    privacyMode: Boolean
) {
    val ratio = if (target > 0) (spent / target).toFloat().coerceIn(0f, 1.3f) else 0f
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            Text(
                text = "${CurrencyFormatter.formatCompactVnd(spent, privacyMode)} / ${CurrencyFormatter.formatCompactVnd(target, privacyMode)}",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFamily),
                color = if (ratio > 1f) ExpenseCoral else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { ratio.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = if (ratio > 1f) ExpenseCoral else color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}
