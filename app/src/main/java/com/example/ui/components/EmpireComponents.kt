package com.example.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.OfflineReportSummary
import com.example.ui.EmpireFormatters
import com.example.ui.LocalEmpireStrings
import com.example.ui.theme.LocalEmpireColors
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

@Composable
fun EmpireCard(
    modifier: Modifier = Modifier,
    highlightGold: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val borderColor = if (highlightGold) {
        empireColors.gold.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outline
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    color: Color
) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(6.dp),
        modifier = Modifier.border(0.8.dp, color.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun MetricRow(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.labelLarge,
            color = valueColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

data class TickerStripItem(
    val symbol: String,
    val priceText: String,
    val changePct: Double,
    val onClick: () -> Unit
)

@Composable
fun ExchangeTickerStrip(
    items: List<TickerStripItem>,
    modifier: Modifier = Modifier
) {
    val empireColors = LocalEmpireColors.current
    if (items.isEmpty()) return
    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(vertical = 6.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(items, key = { it.symbol }) { item ->
            val trendColor = if (item.changePct >= 0.0) empireColors.profit else empireColors.loss
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    .clickable(onClick = item.onClick)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.symbol,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.priceText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = EmpireFormatters.signedPct(item.changePct),
                    style = MaterialTheme.typography.labelSmall,
                    color = trendColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun SparklineChart(
    points: List<Double>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    val safePoints = if (points.size >= 2) points else listOf(100.0, 100.0)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val minVal = safePoints.minOrNull() ?: 0.0
        val maxVal = safePoints.maxOrNull() ?: 1.0
        val range = (maxVal - minVal).takeIf { it > 1e-6 } ?: 1.0

        val path = Path()
        val fillPath = Path()
        safePoints.forEachIndexed { index, value ->
            val x = (index.toFloat() / (safePoints.size - 1).coerceAtLeast(1)) * w
            val y = h - (((value - minVal) / range).toFloat() * (h * 0.84f) + h * 0.08f)
            if (index == 0) {
                path.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                path.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (index == safePoints.lastIndex) {
                fillPath.lineTo(x, h)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.25f), Color.Transparent)
            )
        )
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
        val lastY = h - (((safePoints.last() - minVal) / range).toFloat() * (h * 0.84f) + h * 0.08f)
        drawCircle(
            color = lineColor,
            radius = 3.5.dp.toPx(),
            center = Offset(w, lastY)
        )
    }
}

@Composable
fun ExchangeCandlestickChart(
    points: List<Double>,
    symbol: String,
    currentPrice: Double,
    modifier: Modifier = Modifier
) {
    val empireColors = LocalEmpireColors.current
    var timeframe by remember { mutableStateOf("1H") }
    val timeframes = listOf("15m", "1H", "4H", "1D", "1W")

    // Expand series to 14 deterministic OHLC candles derived from market history
    val candles = remember(points, currentPrice, timeframe) {
        val base = if (points.size >= 2) points else listOf(currentPrice * 0.97, currentPrice * 0.99, currentPrice)
        val multiplier = when (timeframe) {
            "15m" -> 0.5
            "4H" -> 1.4
            "1D" -> 1.8
            "1W" -> 2.3
            else -> 1.0
        }
        val count = 14
        List(count) { idx ->
            val srcPos = (idx.toDouble() / (count - 1)) * (base.size - 1)
            val lo = srcPos.toInt().coerceIn(0, base.lastIndex)
            val hi = (lo + 1).coerceIn(0, base.lastIndex)
            val frac = srcPos - lo
            val close = if (idx == count - 1) currentPrice else base[lo] + (base[hi] - base[lo]) * frac
            val prev = if (idx == 0) close * 0.994 else base[((idx - 1).coerceAtLeast(0) * (base.size - 1)) / (count - 1)]
            val open = if (idx == 0) prev else prev + (close - prev) * 0.35
            val spread = max(close * 0.008 * multiplier, abs(close - open) * 0.65)
            val high = max(open, close) + spread * (0.4 + ((idx * 7) % 5) * 0.12)
            val low = min(open, close) - spread * (0.4 + ((idx * 3) % 5) * 0.12)
            Candle(open, high, low.coerceAtLeast(0.01), close)
        }
    }

    val periodHigh = candles.maxOfOrNull { it.high } ?: currentPrice
    val periodLow = candles.minOfOrNull { it.low } ?: currentPrice
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                timeframes.forEach { tf ->
                    val selected = timeframe == tf
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (selected) empireColors.gold.copy(alpha = 0.2f) else Color.Transparent)
                            .border(
                                1.dp,
                                if (selected) empireColors.gold else Color.Transparent,
                                RoundedCornerShape(6.dp)
                            )
                            .clickable { timeframe = tf }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = tf,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) empireColors.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
            Text(
                text = "H ${EmpireFormatters.money(periodHigh)} • L ${EmpireFormatters.money(periodLow)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
        ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val chartH = h * 0.78f
            val volTop = h * 0.82f
            val volH = h - volTop

            val range = (periodHigh - periodLow).takeIf { it > 1e-6 } ?: 1.0
            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

            // Horizontal dashed exchange gridlines
            listOf(0.15f, 0.5f, 0.85f).forEach { frac ->
                val gy = chartH * frac
                drawLine(
                    color = gridColor,
                    start = Offset(0f, gy),
                    end = Offset(w, gy),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dash
                )
            }

            val slotW = w / candles.size.coerceAtLeast(1)
            val bodyW = (slotW * 0.56f).coerceAtLeast(4.dp.toPx())

            fun priceToY(price: Double): Float {
                val norm = ((price - periodLow) / range).toFloat().coerceIn(0f, 1f)
                return chartH - (norm * chartH * 0.88f + chartH * 0.06f)
            }

            candles.forEachIndexed { i, c ->
                val cx = slotW * i + slotW * 0.5f
                val isBull = c.close >= c.open
                val candleColor = if (isBull) empireColors.profit else empireColors.loss

                val yHigh = priceToY(c.high)
                val yLow = priceToY(c.low)
                val yOpen = priceToY(c.open)
                val yClose = priceToY(c.close)

                // Wick
                drawLine(
                    color = candleColor,
                    start = Offset(cx, yHigh),
                    end = Offset(cx, yLow),
                    strokeWidth = 1.5.dp.toPx()
                )

                // Body
                val top = min(yOpen, yClose)
                val bodyHeight = max(2.dp.toPx(), abs(yClose - yOpen))
                drawRect(
                    color = candleColor,
                    topLeft = Offset(cx - bodyW / 2f, top),
                    size = Size(bodyW, bodyHeight)
                )

                // Volume histogram bar
                val volRatio = ((abs(c.close - c.open) / range).toFloat() * 3.5f + 0.25f).coerceIn(0.2f, 1f)
                val barH = volH * volRatio
                drawRect(
                    color = candleColor.copy(alpha = 0.35f),
                    topLeft = Offset(cx - bodyW / 2f, h - barH),
                    size = Size(bodyW, barH)
                )
            }

            // Current live price horizontal line
            val spotY = priceToY(currentPrice)
            drawLine(
                color = empireColors.gold.copy(alpha = 0.8f),
                start = Offset(0f, spotY),
                end = Offset(w, spotY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dash
            )
        }
    }
}

private data class Candle(
    val open: Double,
    val high: Double,
    val low: Double,
    val close: Double
)

@Composable
fun ExchangeOrderBookCard(
    symbol: String,
    spotPrice: Double,
    modifier: Modifier = Modifier
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian

    val asks = remember(symbol, spotPrice) {
        listOf(
            Triple(spotPrice * 1.006, 18.4, 0.88f),
            Triple(spotPrice * 1.004, 11.2, 0.62f),
            Triple(spotPrice * 1.002, 6.7, 0.38f)
        )
    }
    val bids = remember(symbol, spotPrice) {
        listOf(
            Triple(spotPrice * 0.998, 8.9, 0.44f),
            Triple(spotPrice * 0.996, 14.5, 0.71f),
            Triple(spotPrice * 0.993, 21.8, 0.94f)
        )
    }

    EmpireCard(modifier = modifier.testTag("order_book_card")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (fa) "دفتر سفارشات لحظه‌ای ($symbol/USD)" else "Live Order Book ($symbol/USD)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            StatusPill(
                text = if (fa) "اسپرد 0.40%" else "Spread 0.40%",
                color = empireColors.gold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(if (fa) "قیمت فروش (Ask)" else "Ask Price", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(if (fa) "حجم" else "Size", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            asks.forEach { (price, qty, depth) ->
                OrderBookDepthRow(price, qty, depth, empireColors.loss)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (fa) "قیمت لحظه‌ای بازار" else "Mark Price",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = EmpireFormatters.fullUsd(spotPrice),
                    style = MaterialTheme.typography.titleSmall,
                    color = empireColors.gold,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            bids.forEach { (price, qty, depth) ->
                OrderBookDepthRow(price, qty, depth, empireColors.profit)
            }
        }
    }
}

@Composable
private fun OrderBookDepthRow(
    price: Double,
    qty: Double,
    depthFraction: Float,
    color: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .clip(RoundedCornerShape(4.dp))
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxWidth(depthFraction.coerceIn(0.1f, 1f))
                .fillMaxHeight()
                .background(color.copy(alpha = 0.14f))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .align(Alignment.Center),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = EmpireFormatters.fullUsd(price),
                style = MaterialTheme.typography.labelSmall,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = EmpireFormatters.decimal(qty, 2),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun SpotOrderTicketCard(
    symbol: String,
    unitPrice: Double,
    availableCash: Double,
    heldQuantity: Double,
    busy: Boolean,
    integerOnly: Boolean = false,
    onBuy: (Double) -> Unit,
    onSell: (Double) -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian

    var isBuy by remember { mutableStateOf(true) }
    var qtyText by remember(symbol, unitPrice) {
        mutableStateOf(
            if (integerOnly) "10" else if (unitPrice > 1000.0) "0.5" else "5"
        )
    }

    val safePrice = unitPrice.coerceAtLeast(0.01)
    val maxBuyQty = ((availableCash * 0.997) / safePrice).let {
        if (integerOnly) kotlin.math.floor(it) else it
    }.coerceAtLeast(0.0)
    val maxSellQty = heldQuantity.coerceAtLeast(0.0)
    val parsedQty = qtyText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val grossTotal = parsedQty * safePrice
    val fee = if (isBuy) grossTotal * 0.0025 else 0.0
    val netTotal = grossTotal + fee

    EmpireCard(highlightGold = true) {
        // Segmented Buy / Sell Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val buyBg = if (isBuy) empireColors.profit else Color.Transparent
            val sellBg = if (!isBuy) empireColors.loss else Color.Transparent
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(buyBg)
                    .clickable { isBuy = true }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (fa) "خرید $symbol" else "Buy $symbol",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isBuy) Color(0xFF0B0E11) else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(sellBg)
                    .clickable { isBuy = false }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (fa) "فروش $symbol" else "Sell $symbol",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (!isBuy) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        MetricRow(
            label = if (isBuy) (if (fa) "موجودی نقد در دسترس" else "Available Cash") else (if (fa) "موجودی قابل فروش" else "Available $symbol"),
            value = if (isBuy) EmpireFormatters.fullUsd(availableCash) else "${EmpireFormatters.decimal(heldQuantity, if (integerOnly) 0 else 4)} $symbol",
            valueColor = empireColors.gold
        )

        OutlinedTextField(
            value = qtyText,
            onValueChange = { qtyText = EmpireFormatters.normalizeAsciiDigits(it, allowDecimal = !integerOnly) },
            label = { Text(if (fa) "مقدار سفارش ($symbol)" else "Order Amount ($symbol)") },
            keyboardOptions = KeyboardOptions(keyboardType = if (integerOnly) KeyboardType.Number else KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        // 25% / 50% / 75% / 100% Quick Percentage Allocation Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(0.25 to "25%", 0.50 to "50%", 0.75 to "75%", 1.0 to "100%").forEach { (pct, label) ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                        .clickable {
                            val base = if (isBuy) maxBuyQty else maxSellQty
                            val target = (base * pct).coerceAtLeast(0.0)
                            qtyText = if (integerOnly) {
                                target.toLong().coerceAtLeast(0L).toString()
                            } else {
                                EmpireFormatters.decimal(target, 3)
                            }
                        }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
        }

        MetricRow(
            label = if (fa) "ارزش کل + کارمزد (۰.۲۵٪)" else "Est. Total (incl. 0.25% fee)",
            value = EmpireFormatters.fullUsd(netTotal)
        )

        val canExecute = if (isBuy) {
            !busy && parsedQty > 0.0 && netTotal <= availableCash + 1e-4
        } else {
            !busy && parsedQty > 0.0 && parsedQty <= heldQuantity + 1e-4
        }

        Button(
            onClick = {
                if (isBuy) onBuy(parsedQty) else onSell(parsedQty.coerceAtMost(heldQuantity))
            },
            enabled = canExecute,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("spot_order_submit_button"),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isBuy) empireColors.profit else empireColors.loss,
                contentColor = if (isBuy) Color(0xFF0B0E11) else Color.White
            )
        ) {
            Text(
                text = if (isBuy) {
                    if (fa) "ثبت سفارش خرید $symbol" else "Place Buy Order ($symbol)"
                } else {
                    if (fa) "ثبت سفارش فروش $symbol" else "Place Sell Order ($symbol)"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun EmptyEmpireState(
    icon: ImageVector,
    title: String,
    tip: String
) {
    val empireColors = LocalEmpireColors.current
    EmpireCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(empireColors.gold.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = empireColors.gold)
            }
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                tip,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun OfflineReportDialog(
    report: OfflineReportSummary,
    onDismiss: () -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val strings = LocalEmpireStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(strings.offlineReportTitle, style = MaterialTheme.typography.headlineSmall, color = empireColors.gold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (strings.isPersian) {
                        "زمان سرور ${report.elapsedMinutes} دقیقه غیبت (${report.ticksProcessed} چرخه اقتصادی) را ثبت کرد."
                    } else {
                        "Authoritative server time recorded ${report.elapsedMinutes} min away (${report.ticksProcessed} economic cycles)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                HorizontalDivider()
                MetricRow(strings.netSalaryEarned, EmpireFormatters.money(report.salaryEarned), empireColors.profit)
                MetricRow(
                    strings.businessNetProfit,
                    EmpireFormatters.money(report.businessNetProfit),
                    if (report.businessNetProfit >= 0) empireColors.profit else empireColors.loss
                )
                MetricRow(strings.dividendsAndYield, EmpireFormatters.money(report.dividendsAndYield), empireColors.profit)
                MetricRow(strings.cryptoMiningYield, EmpireFormatters.money(report.miningRewardsValue), empireColors.gold)
                MetricRow(strings.taxesAssessed, "-${EmpireFormatters.money(report.taxesAssessed)}", empireColors.loss)
                MetricRow(strings.contractsDelivered, "${report.contractsDelivered}")
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "${strings.worldHeadline}: ${report.notableEvent}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = empireColors.gold, contentColor = Color(0xFF0B0E11))
            ) {
                Text(strings.acknowledge)
            }
        }
    )
}
