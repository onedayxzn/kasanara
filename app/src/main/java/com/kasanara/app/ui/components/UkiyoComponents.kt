package com.kasanara.app.ui.components

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kasanara.app.ui.theme.IndigoInk
import com.kasanara.app.ui.theme.Ochre
import com.kasanara.app.ui.theme.Prussian
import com.kasanara.app.ui.theme.Sumi
import com.kasanara.app.ui.theme.Vermilion
import com.kasanara.app.ui.theme.Washi
import com.kasanara.app.ui.theme.WashiLight
import com.kasanara.app.ui.theme.WashiTrack
import java.text.NumberFormat
import java.time.LocalDate
import java.util.Locale
import kotlin.math.max

fun formatIdr(value: Double): String {
    val nf = NumberFormat.getCurrencyInstance(Locale("id", "ID"))
    nf.maximumFractionDigits = 0
    return nf.format(value)
}

fun todayIso(): String = LocalDate.now().toString()

fun parseHexColor(hex: String, fallback: Color = Vermilion): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}

@Composable
fun UkiyoCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = WashiLight,
    shadowOffset: Dp = 3.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(Sumi, shape)
        )
        Surface(
            shape = shape,
            color = backgroundColor,
            border = BorderStroke(1.5.dp, Sumi),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

@Composable
fun UkiyoButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Vermilion,
    contentColor: Color = Washi,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.5.dp, Sumi),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = WashiTrack,
            disabledContentColor = IndigoInk
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier = modifier
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun UkiyoProgressBar(percentage: Int, height: Dp = 10.dp) {
    val fill = when {
        percentage >= 90 -> Vermilion
        percentage >= 70 -> Ochre
        else -> Prussian
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(4.dp))
            .background(WashiTrack)
            .border(1.dp, Sumi, RoundedCornerShape(4.dp))
    ) {
        val fraction = (percentage.coerceIn(0, 100)) / 100f
        if (fraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .background(fill)
            )
        }
    }
}

@Composable
fun <T> UkiyoDropdownField(
    label: String,
    selectedText: String,
    items: List<T>,
    itemLabel: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        if (label.isNotBlank()) {
            Text(
                text = label.uppercase(),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = IndigoInk,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Box {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(WashiLight)
                    .border(1.5.dp, Sumi, RoundedCornerShape(8.dp))
                    .clickable { expanded = true }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Text(
                    text = selectedText,
                    fontSize = 13.sp,
                    color = Sumi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.background(WashiLight)
            ) {
                items.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(itemLabel(item), color = Sumi, fontSize = 13.sp) },
                        onClick = {
                            onSelect(item)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun UkiyoDateField(
    label: String,
    value: String,
    placeholder: String = "Pilih tanggal",
    onDateSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(modifier = modifier) {
        if (label.isNotBlank()) {
            Text(
                text = label.uppercase(),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = IndigoInk,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(WashiLight)
                .border(1.5.dp, Sumi, RoundedCornerShape(8.dp))
                .clickable {
                    val base = runCatching { LocalDate.parse(value) }.getOrElse { LocalDate.now() }
                    DatePickerDialog(
                        context,
                        { _, y, m, d ->
                            val picked = LocalDate.of(y, m + 1, d).toString()
                            onDateSelected(picked)
                        },
                        base.year,
                        base.monthValue - 1,
                        base.dayOfMonth
                    ).show()
                }
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = value.ifBlank { placeholder },
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = if (value.isBlank()) IndigoInk.copy(alpha = 0.6f) else Sumi,
                maxLines = 1
            )
        }
    }
}

@Composable
fun UkiyoTimeField(
    label: String,
    value: String,
    onTimeSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(modifier = modifier) {
        if (label.isNotBlank()) {
            Text(
                text = label.uppercase(),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = IndigoInk,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(WashiLight)
                .border(1.5.dp, Sumi, RoundedCornerShape(8.dp))
                .clickable {
                    val parts = value.split(":")
                    val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
                    val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
                    TimePickerDialog(
                        context,
                        { _, pickedH, pickedM ->
                            onTimeSelected(String.format(Locale.US, "%02d:%02d", pickedH, pickedM))
                        },
                        h,
                        m,
                        true
                    ).show()
                }
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = value.ifBlank { "09:00" },
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp,
                color = Sumi,
                maxLines = 1
            )
        }
    }
}

data class ChartSlice(val label: String, val value: Double, val color: Color)

@Composable
fun DoughnutChartCanvas(slices: List<ChartSlice>, modifier: Modifier = Modifier) {
    val total = slices.sumOf { max(0.0, it.value) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(150.dp)) {
                val stroke = 28.dp.toPx()
                if (total <= 0.0) {
                    drawArc(
                        color = WashiTrack,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = stroke)
                    )
                } else {
                    var start = -90f
                    slices.forEach { slice ->
                        val sweep = ((slice.value / total) * 360.0).toFloat()
                        if (sweep > 0f) {
                            drawArc(
                                color = slice.color,
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = false,
                                style = Stroke(width = stroke, cap = StrokeCap.Butt)
                            )
                            start += sweep
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (slices.isEmpty()) {
                Text("Belum ada pengeluaran.", fontSize = 12.sp, color = IndigoInk)
            } else {
                slices.forEach { s ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(s.color, RoundedCornerShape(2.dp))
                                    .border(1.dp, Sumi, RoundedCornerShape(2.dp))
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(s.label, fontSize = 12.sp, color = Sumi)
                        }
                        Text(
                            formatIdr(s.value),
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Sumi
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BarChartCanvas(
    income: Double,
    expense: Double,
    modifier: Modifier = Modifier
) {
    val net = max(0.0, income - expense)
    val maxVal = max(1.0, maxOf(income, expense, net))
    val bars = listOf(
        Triple("Pemasukan", income, Prussian),
        Triple("Pengeluaran", expense, Vermilion),
        Triple("Arus Bersih", net, Ochre)
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
        ) {
            val slotWidth = size.width / bars.size
            val barWidth = slotWidth * 0.48f
            val baseY = size.height - 8.dp.toPx()
            val maxBarHeight = baseY - 12.dp.toPx()

            drawLine(
                color = Sumi,
                start = Offset(0f, baseY),
                end = Offset(size.width, baseY),
                strokeWidth = 2.dp.toPx()
            )

            bars.forEachIndexed { idx, (_, value, color) ->
                val h = ((value / maxVal) * maxBarHeight).toFloat().coerceAtLeast(4f)
                val x = idx * slotWidth + (slotWidth - barWidth) / 2f
                val y = baseY - h
                drawRect(
                    color = color,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, h)
                )
                drawRect(
                    color = Sumi,
                    topLeft = Offset(x, y),
                    size = Size(barWidth, h),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            bars.forEach { (label, value, _) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, fontFamily = FontFamily.Monospace, fontSize = 10.sp, color = IndigoInk)
                    Text(formatIdr(value), fontFamily = FontFamily.Monospace, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Sumi)
                }
            }
        }
    }
}
