package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.WorldSeedCatalog
import com.example.model.CryptoQuote
import com.example.model.EmpireNotification
import com.example.model.MarketIndexQuote
import com.example.model.PlayerBusiness
import com.example.model.PlayerProfile
import com.example.model.PortfolioHolding
import com.example.model.WorldEvent
import com.example.ui.EmpireDestination
import com.example.ui.EmpireFormatters
import com.example.ui.LocalEmpireStrings
import com.example.ui.components.EmpireCard
import com.example.ui.components.MetricRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.SparklineChart
import com.example.ui.components.StatusPill
import com.example.ui.localizedLabel
import com.example.ui.theme.LocalEmpireColors

@Composable
fun DashboardScreen(
    profile: PlayerProfile,
    businesses: List<PlayerBusiness>,
    holdings: List<PortfolioHolding>,
    indices: List<MarketIndexQuote>,
    events: List<WorldEvent>,
    notifications: List<EmpireNotification>,
    busy: Boolean,
    onNavigate: (EmpireDestination) -> Unit,
    onAdvanceCycle: () -> Unit,
    onRestructurePersonal: () -> Unit,
    cryptos: List<CryptoQuote> = WorldSeedCatalog.initialCryptos()
) {
    val empireColors = LocalEmpireColors.current
    val strings = LocalEmpireStrings.current
    val fa = strings.isPersian
    val genesisReturnPct = ((profile.netWorth - 25000.0) / 250.0).coerceIn(-99.9, 99999.0)
    val returnColor = if (genesisReturnPct >= 0.0) empireColors.profit else empireColors.loss

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Exchange Portfolio Equity Header Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, empireColors.gold.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empire_hero_1797091506820),
                    contentDescription = "Global Empire Exchange Portfolio Banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(186.dp)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xEE0B0E11), Color(0xB3181A20))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${profile.displayName} • ${profile.empireTitle}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFEAECEF)
                            )
                            Text(
                                text = "${profile.cityId}, ${profile.countryId.uppercase()} • ${profile.politicalRole}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF848E9C)
                            )
                        }
                        StatusPill(
                            text = "CS ${profile.creditScore}",
                            color = empireColors.gold
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.totalNetWorth,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFB7BDC6)
                        )
                        StatusPill(EmpireFormatters.signedPct(genesisReturnPct), returnColor)
                    }
                    Text(
                        text = EmpireFormatters.fullUsd(profile.netWorth),
                        style = MaterialTheme.typography.displayLarge,
                        color = empireColors.gold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column {
                            Text(strings.liquidCash, style = MaterialTheme.typography.labelSmall, color = Color(0xFF848E9C))
                            Text(EmpireFormatters.money(profile.cashBalance), style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                        Column {
                            Text(strings.bankDeposits, style = MaterialTheme.typography.labelSmall, color = Color(0xFF848E9C))
                            Text(EmpireFormatters.money(profile.bankBalance), style = MaterialTheme.typography.labelLarge, color = Color.White)
                        }
                        Column {
                            Text(strings.monthlyIncome, style = MaterialTheme.typography.labelSmall, color = Color(0xFF848E9C))
                            Text(EmpireFormatters.money(profile.monthlyIncome), style = MaterialTheme.typography.labelLarge, color = empireColors.profit)
                        }
                    }
                }
            }
        }

        if (profile.bankrupt) {
            item {
                EmpireCard(highlightGold = true) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = empireColors.loss)
                        Text(strings.solvencyAlert, style = MaterialTheme.typography.titleMedium, color = empireColors.loss)
                    }
                    Text(strings.solvencyBody, style = MaterialTheme.typography.bodySmall)
                    Button(
                        onClick = onRestructurePersonal,
                        enabled = !busy,
                        colors = ButtonDefaults.buttonColors(containerColor = empireColors.loss)
                    ) {
                        Text(strings.enactRestructuring)
                    }
                }
            }
        }

        // Primary Cycle Execution + Energy Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAdvanceCycle,
                    enabled = !busy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("advance_cycle_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = empireColors.gold, contentColor = Color(0xFF0B0E11)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.runEconomicCycle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { onNavigate(EmpireDestination.CHARACTER) },
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, tint = empireColors.gold, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${strings.needsLabel} ${profile.energy}%")
                }
            }
        }

        // Real Exchange Quick Shortcuts Dock
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExchangeShortcutButton(
                    icon = Icons.Filled.CurrencyBitcoin,
                    label = if (fa) "رمزارز" else "Spot",
                    onClick = { onNavigate(EmpireDestination.CRYPTOCURRENCY) },
                    modifier = Modifier.weight(1f)
                )
                ExchangeShortcutButton(
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    label = if (fa) "بورس" else "Equities",
                    onClick = { onNavigate(EmpireDestination.STOCK_MARKET) },
                    modifier = Modifier.weight(1f)
                )
                ExchangeShortcutButton(
                    icon = Icons.Filled.CurrencyExchange,
                    label = if (fa) "فارکس" else "FX",
                    onClick = { onNavigate(EmpireDestination.FOREX) },
                    modifier = Modifier.weight(1f)
                )
                ExchangeShortcutButton(
                    icon = Icons.Filled.AccountBalance,
                    label = if (fa) "بانک" else "Vault",
                    onClick = { onNavigate(EmpireDestination.BANKING) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Hot Spot Crypto & Index Order Board
        item {
            EmpireCard {
                SectionHeader(
                    title = if (fa) "بازار لحظه‌ای صرافی" else "Hot Spot Markets",
                    subtitle = if (fa) "کلیک برای ورود به ترمینال معاملاتی" else "Tap any pair to open spot trading terminal"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (fa) "جفت‌ارز / نماد" else "Trading Pair", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(if (fa) "آخرین قیمت / ۲۴س" else "Last Price / 24h Chg", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                cryptos.forEach { coin ->
                    val trendColor = if (coin.changePct >= 0.0) empireColors.profit else empireColors.loss
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onNavigate(EmpireDestination.CRYPTOCURRENCY) }
                            .padding(vertical = 7.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${coin.symbol}/USD", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(coin.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = EmpireFormatters.fullUsd(coin.priceUsd),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(trendColor)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = EmpireFormatters.signedPct(coin.changePct),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (coin.changePct >= 0.0) Color(0xFF0B0E11) else Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Global Indices Carousel
        item {
            SectionHeader(strings.globalIndices, strings.globalIndicesSub)
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(indices, key = { it.symbol }) { idx ->
                    val color = if (idx.changePct >= 0) empireColors.profit else empireColors.loss
                    EmpireCard(modifier = Modifier.width(205.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(idx.symbol, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusPill(EmpireFormatters.signedPct(idx.changePct), color)
                        }
                        Text(
                            EmpireFormatters.money(idx.points, ""),
                            style = MaterialTheme.typography.headlineSmall
                        )
                        SparklineChart(
                            points = idx.history,
                            lineColor = color,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                        )
                    }
                }
            }
        }

        // Command Modules Grid
        item {
            SectionHeader(strings.commandModules, strings.commandModulesSub)
            Spacer(modifier = Modifier.height(8.dp))
            val quickModules = EmpireDestination.entries.filter { it != EmpireDestination.DASHBOARD }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickModules.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { dest ->
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                    .clickable { onNavigate(dest) }
                                    .padding(vertical = 11.dp, horizontal = 8.dp)
                                    .testTag("quick_nav_${dest.route}"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(dest.icon, contentDescription = dest.localizedLabel(strings), tint = empireColors.gold, modifier = Modifier.size(21.dp))
                                Text(
                                    dest.localizedLabel(strings),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        repeat(3 - rowItems.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(strings.opsSnapshot, strings.opsSnapshotSub)
            Spacer(modifier = Modifier.height(8.dp))
            EmpireCard {
                MetricRow(strings.occupationLabel, "${profile.occupation} (${profile.employerName})")
                MetricRow(strings.businessesOwned, "${businesses.size}")
                MetricRow(strings.marketPositions, "${holdings.size}")
                MetricRow(strings.totalCycles, "${profile.totalTicksSimulated}")
                Spacer(modifier = Modifier.height(2.dp))
                Text("${profile.health}%  •  ${profile.energy}%  •  ${profile.hunger}%", style = MaterialTheme.typography.labelSmall)
                LinearProgressIndicator(
                    progress = { (profile.health / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                    color = empireColors.profit
                )
            }
        }

        if (events.isNotEmpty()) {
            item {
                SectionHeader(strings.activeWorldEvents, strings.activeWorldEventsSub)
            }
            items(events.filter { it.active }.take(4), key = { it.id }) { ev ->
                EmpireCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ev.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusPill("${ev.scope} • S${ev.severity}", if (ev.growthImpact >= 0) empireColors.profit else empireColors.warning)
                    }
                    Text(ev.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    MetricRow(strings.affectedIndustry, ev.affectedIndustry, empireColors.gold)
                }
            }
        }

        if (notifications.isNotEmpty()) {
            item {
                SectionHeader(strings.recentActivity)
            }
            items(notifications.take(5), key = { it.id }) { n ->
                EmpireCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Notifications, contentDescription = null, tint = empireColors.gold, modifier = Modifier.size(18.dp))
                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                    }
                    Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun ExchangeShortcutButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val empireColors = LocalEmpireColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(empireColors.gold.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = empireColors.gold, modifier = Modifier.size(18.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
