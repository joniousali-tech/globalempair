package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BondPosition
import com.example.model.CommodityQuote
import com.example.model.CryptoQuote
import com.example.model.DerivativePosition
import com.example.model.MarketIndexQuote
import com.example.model.PlayerProfile
import com.example.model.PortfolioHolding
import com.example.model.PublicCompany
import com.example.model.WorldCountry
import com.example.ui.EmpireFormatters
import com.example.ui.LocalEmpireStrings
import com.example.ui.components.EmpireCard
import com.example.ui.components.ExchangeCandlestickChart
import com.example.ui.components.ExchangeOrderBookCard
import com.example.ui.components.MetricRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.SparklineChart
import com.example.ui.components.SpotOrderTicketCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalEmpireColors

@Composable
fun StockMarketScreen(
    profile: PlayerProfile,
    companies: List<PublicCompany>,
    indices: List<MarketIndexQuote>,
    holdings: List<PortfolioHolding>,
    busy: Boolean,
    onBuyShare: (PublicCompany, Double) -> Unit,
    onSellHolding: (PortfolioHolding, Double, Double, String?) -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian
    var search by remember { mutableStateOf("") }
    var selectedCompanyId by remember { mutableStateOf<String?>(null) }
    val listed = companies.filter {
        it.publiclyTraded && (search.isBlank() || it.name.contains(search, true) || it.ticker.contains(search, true))
    }
    val activeCompany = listed.firstOrNull { it.id == selectedCompanyId } ?: listed.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(s.stockTitle, s.stockSub)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text(if (fa) "جستجوی نماد یا نام شرکت" else "Search ticker or company") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            EmpireCard(highlightGold = true) {
                Text(if (fa) "شاخص‌های بورس" else "Market Indices", style = MaterialTheme.typography.titleMedium)
                indices.forEach { idx ->
                    val col = if (idx.changePct >= 0) empireColors.profit else empireColors.loss
                    MetricRow("${idx.symbol} (${idx.name})", "${EmpireFormatters.money(idx.points, "")} (${EmpireFormatters.signedPct(idx.changePct)})", col)
                }
            }
        }

        if (activeCompany != null) {
            val activeHeld = holdings.firstOrNull { it.symbol.equals(activeCompany.ticker, true) && it.assetClass == "STOCK" }
            val syntheticHistory = listOf(
                activeCompany.sharePrice * 0.96,
                activeCompany.sharePrice * 0.975,
                activeCompany.sharePrice * 0.968,
                activeCompany.sharePrice * 0.985,
                activeCompany.sharePrice * 0.992,
                activeCompany.sharePrice
            )
            item {
                EmpireCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${activeCompany.ticker}/USD • ${activeCompany.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("${activeCompany.industry} • ${activeCompany.creditRating} • Float ${activeCompany.availableShares}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(EmpireFormatters.fullUsd(activeCompany.sharePrice), style = MaterialTheme.typography.headlineSmall, color = empireColors.gold)
                    }
                    ExchangeCandlestickChart(
                        points = syntheticHistory,
                        symbol = activeCompany.ticker,
                        currentPrice = activeCompany.sharePrice
                    )
                }
            }
            item {
                SpotOrderTicketCard(
                    symbol = activeCompany.ticker,
                    unitPrice = activeCompany.sharePrice,
                    availableCash = profile.cashBalance,
                    heldQuantity = activeHeld?.quantity ?: 0.0,
                    busy = busy,
                    integerOnly = true,
                    onBuy = { qty ->
                        if (qty >= 1.0 && qty <= activeCompany.availableShares.toDouble()) {
                            onBuyShare(activeCompany, qty)
                        }
                    },
                    onSell = { qty ->
                        if (activeHeld != null && qty >= 1.0) {
                            onSellHolding(activeHeld, qty, activeCompany.sharePrice, activeCompany.id)
                        }
                    }
                )
            }
        }

        items(listed, key = { it.id }) { co ->
            val held = holdings.firstOrNull { it.symbol.equals(co.ticker, true) && it.assetClass == "STOCK" }
            val isSelected = activeCompany?.id == co.id
            EmpireCard(highlightGold = isSelected) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedCompanyId = co.id },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("${co.ticker} • ${co.name}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (fa) "${co.industry} • ${co.countryId.uppercase()} • سود نقدی ${EmpireFormatters.pct(co.dividendYield)}"
                            else "${co.industry} • ${co.countryId.uppercase()} • Div ${EmpireFormatters.pct(co.dividendYield)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(EmpireFormatters.fullUsd(co.sharePrice), style = MaterialTheme.typography.titleMedium, color = empireColors.gold)
                }
                MetricRow(if (fa) "سهام قابل معامله" else "Available Float", "${co.availableShares} / ${co.totalShares}")
                if (held != null) {
                    val pnl = (co.sharePrice - held.avgCost) * held.quantity
                    val pnlColor = if (pnl >= 0.0) empireColors.profit else empireColors.loss
                    MetricRow(
                        if (fa) "دارایی شما" else "Your Position",
                        "${held.quantity.toLong()} (${EmpireFormatters.money(held.quantity * co.sharePrice)})",
                        pnlColor
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onBuyShare(co, 10.0) },
                        enabled = !busy && co.availableShares >= 10L && profile.cashBalance >= co.sharePrice * 10.0,
                        colors = ButtonDefaults.buttonColors(containerColor = empireColors.profit, contentColor = Color(0xFF0B0E11)),
                        modifier = Modifier.weight(1f)
                    ) { Text(s.buy10) }
                    Button(
                        onClick = { onBuyShare(co, 50.0) },
                        enabled = !busy && co.availableShares >= 50L && profile.cashBalance >= co.sharePrice * 50.0,
                        colors = ButtonDefaults.buttonColors(containerColor = empireColors.profit, contentColor = Color(0xFF0B0E11)),
                        modifier = Modifier.weight(1f)
                    ) { Text(s.buy50) }
                    if (held != null && held.quantity >= 1.0) {
                        OutlinedButton(
                            onClick = { onSellHolding(held, held.quantity.coerceAtMost(10.0), co.sharePrice, co.id) },
                            enabled = !busy,
                            modifier = Modifier.weight(1f)
                        ) { Text(s.sell10, color = empireColors.loss) }
                    }
                }
            }
        }
    }
}

@Composable
fun CryptoScreen(
    profile: PlayerProfile,
    cryptos: List<CryptoQuote>,
    holdings: List<PortfolioHolding>,
    busy: Boolean,
    onBuyCrypto: (CryptoQuote, Double) -> Unit,
    onSellHolding: (PortfolioHolding, Double, Double) -> Unit,
    onUpgradeMining: (Double, Long) -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian

    var selectedSymbol by remember { mutableStateOf(cryptos.firstOrNull()?.symbol ?: "AURUM") }
    val activeCoin = cryptos.firstOrNull { it.symbol == selectedSymbol } ?: cryptos.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("crypto_list"),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(s.cryptoTitle, s.cryptoSub)
            Spacer(Modifier.height(8.dp))
            // Exchange Pair Tabs
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(cryptos, key = { it.symbol }) { coin ->
                    val selected = activeCoin?.symbol == coin.symbol
                    val trendCol = if (coin.changePct >= 0.0) empireColors.profit else empireColors.loss
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) empireColors.gold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface)
                            .border(1.dp, if (selected) empireColors.gold else MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            .clickable { selectedSymbol = coin.symbol }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("${coin.symbol}/USD", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(EmpireFormatters.money(coin.priceUsd), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(EmpireFormatters.signedPct(coin.changePct), style = MaterialTheme.typography.labelSmall, color = trendCol, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (activeCoin != null) {
            val held = holdings.firstOrNull { it.symbol.equals(activeCoin.symbol, true) && it.assetClass == "CRYPTO" }
            val trendColor = if (activeCoin.changePct >= 0.0) empireColors.profit else empireColors.loss

            // Selected Pair Live Price + Candlestick Terminal
            item {
                EmpireCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${activeCoin.symbol}/USD", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(activeCoin.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = EmpireFormatters.fullUsd(activeCoin.priceUsd),
                                style = MaterialTheme.typography.headlineMedium,
                                color = trendColor,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(EmpireFormatters.signedPct(activeCoin.changePct), trendColor)
                        }
                    }
                    ExchangeCandlestickChart(
                        points = activeCoin.history,
                        symbol = activeCoin.symbol,
                        currentPrice = activeCoin.priceUsd
                    )
                    if (held != null) {
                        val valueNow = held.quantity * activeCoin.priceUsd
                        val unrealizedPnl = (activeCoin.priceUsd - held.avgCost) * held.quantity
                        val pnlCol = if (unrealizedPnl >= 0.0) empireColors.profit else empireColors.loss
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        MetricRow(
                            if (fa) "دارایی کیف پول" else "Spot Wallet Balance",
                            "${EmpireFormatters.decimal(held.quantity, 4)} ${activeCoin.symbol} (${EmpireFormatters.money(valueNow)})"
                        )
                        MetricRow(
                            if (fa) "میانگین خرید / سود و زیان" else "Avg Entry / Unrealized P&L",
                            "${EmpireFormatters.fullUsd(held.avgCost)} / ${EmpireFormatters.money(unrealizedPnl)}",
                            pnlCol
                        )
                    }
                }
            }

            // Live Order Book Depth
            item {
                ExchangeOrderBookCard(
                    symbol = activeCoin.symbol,
                    spotPrice = activeCoin.priceUsd
                )
            }

            // Spot Order Ticket (Buy/Sell + 25/50/75/100%)
            item {
                SpotOrderTicketCard(
                    symbol = activeCoin.symbol,
                    unitPrice = activeCoin.priceUsd,
                    availableCash = profile.cashBalance,
                    heldQuantity = held?.quantity ?: 0.0,
                    busy = busy,
                    integerOnly = false,
                    onBuy = { qty -> onBuyCrypto(activeCoin, qty) },
                    onSell = { qty ->
                        if (held != null) onSellHolding(held, qty, activeCoin.priceUsd)
                    }
                )
            }
        }

        // All Markets Overview List
        item {
            EmpireCard {
                Text(if (fa) "فهرست همه رمزارزها" else "All Crypto Markets", style = MaterialTheme.typography.titleMedium)
                cryptos.forEach { coin ->
                    val held = holdings.firstOrNull { it.symbol.equals(coin.symbol, true) && it.assetClass == "CRYPTO" }
                    val trendCol = if (coin.changePct >= 0.0) empireColors.profit else empireColors.loss
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedSymbol = coin.symbol }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("${coin.symbol}/USD", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                if (held != null) "${EmpireFormatters.decimal(held.quantity, 3)} ${coin.symbol}" else coin.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (held != null) empireColors.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(EmpireFormatters.fullUsd(coin.priceUsd), style = MaterialTheme.typography.labelLarge)
                            StatusPill(EmpireFormatters.signedPct(coin.changePct), trendCol)
                        }
                    }
                }
            }
        }

        // Simulated Cloud/Node Mining Card
        item {
            EmpireCard(highlightGold = true) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(if (fa) "زیرساخت استخراج شبیه‌سازی‌شده" else "Simulated Mining Node Farm", style = MaterialTheme.typography.titleMedium)
                        Text(if (fa) "قدرت پردازش فعال: ${profile.miningHashRate} TH/s" else "Active Hashrate: ${profile.miningHashRate} TH/s", style = MaterialTheme.typography.bodySmall)
                    }
                    StatusPill("${EmpireFormatters.money(profile.miningHashRate * 0.85)}/cyc", empireColors.gold)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onUpgradeMining(4000.0, 25L) },
                        enabled = !busy && profile.cashBalance >= 4000.0,
                        colors = ButtonDefaults.buttonColors(containerColor = empireColors.gold, contentColor = Color(0xFF0B0E11)),
                        modifier = Modifier.weight(1f)
                    ) { Text("+25 TH/s ($4k)") }
                    OutlinedButton(
                        onClick = { onUpgradeMining(15000.0, 110L) },
                        enabled = !busy && profile.cashBalance >= 15000.0,
                        modifier = Modifier.weight(1f)
                    ) { Text("+110 TH/s ($15k)") }
                }
            }
        }
    }
}

@Composable
fun ForexScreen(
    profile: PlayerProfile,
    countries: List<WorldCountry>,
    holdings: List<PortfolioHolding>,
    busy: Boolean,
    onBuyCurrency: (WorldCountry, Double) -> Unit,
    onSellHolding: (PortfolioHolding, Double, Double) -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(s.forexTitle, s.forexSub)
        }

        items(countries.distinctBy { it.currencyCode }, key = { it.currencyCode }) { c ->
            val held = holdings.firstOrNull { it.symbol.equals(c.currencyCode, true) && it.assetClass == "FOREX" }
            val unitsPerTrade = (1000.0 / c.fxToUsd).coerceIn(10.0, 500000.0)
            EmpireCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("${c.currencyCode}/USD — ${c.name}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (fa) "نرخ بهره ${EmpireFormatters.pct(c.centralBankRate)} • تورم ${EmpireFormatters.pct(c.inflationRate)}"
                            else "CB Rate ${EmpireFormatters.pct(c.centralBankRate)} • Inflation ${EmpireFormatters.pct(c.inflationRate)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill("1 ${c.currencyCode} = $${EmpireFormatters.decimal(c.fxToUsd, 4)}", empireColors.gold)
                }
                if (held != null) {
                    MetricRow(if (fa) "ذخیره ارزی" else "Held Reserve", "${EmpireFormatters.decimal(held.quantity, 1)} ${c.currencyCode} (${EmpireFormatters.money(held.quantity * c.fxToUsd)})", empireColors.profit)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onBuyCurrency(c, unitsPerTrade) },
                        enabled = !busy && profile.cashBalance >= 1000.0,
                        colors = ButtonDefaults.buttonColors(containerColor = empireColors.profit, contentColor = Color(0xFF0B0E11)),
                        modifier = Modifier.weight(1f)
                    ) { Text(if (fa) "تبدیل ۱,۰۰۰ دلار" else "Convert $1,000") }
                    if (held != null && held.quantity > 0.0) {
                        OutlinedButton(
                            onClick = { onSellHolding(held, held.quantity, c.fxToUsd) },
                            enabled = !busy,
                            modifier = Modifier.weight(1f)
                        ) { Text(if (fa) "بازگشت به دلار" else "Close to USD", color = empireColors.loss) }
                    }
                }
            }
        }
    }
}

@Composable
fun CommoditiesScreen(
    profile: PlayerProfile,
    commodities: List<CommodityQuote>,
    holdings: List<PortfolioHolding>,
    busy: Boolean,
    onBuyCommodity: (CommodityQuote, Double) -> Unit,
    onSellHolding: (PortfolioHolding, Double, Double) -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(s.commTitle, s.commSub)
        }

        items(commodities, key = { it.id }) { item ->
            val held = holdings.firstOrNull { it.symbol.equals(item.id.uppercase(), true) && it.assetClass == "COMMODITY" }
            val trendColor = if (item.changePct >= 0) empireColors.profit else empireColors.loss
            val lot = if (item.priceUsd > 5000.0) 0.5 else if (item.priceUsd > 500.0) 2.0 else 25.0
            EmpireCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("${item.name} (${item.unit})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            if (fa) "${item.category} • عرضه ${item.supplyIndex.toInt()} / تقاضا ${item.demandIndex.toInt()}"
                            else "${item.category} • Supply ${item.supplyIndex.toInt()} / Demand ${item.demandIndex.toInt()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(EmpireFormatters.signedPct(item.changePct), trendColor)
                }
                Text(EmpireFormatters.fullUsd(item.priceUsd), style = MaterialTheme.typography.titleSmall, color = empireColors.gold)
                SparklineChart(points = item.history, lineColor = trendColor, modifier = Modifier.fillMaxWidth().height(42.dp))
                if (held != null) {
                    MetricRow(if (fa) "موجودی قرارداد" else "Held Lot", "${EmpireFormatters.decimal(held.quantity, 2)} ${item.unit} (${EmpireFormatters.money(held.quantity * item.priceUsd)})")
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onBuyCommodity(item, lot) },
                        enabled = !busy && profile.cashBalance >= item.priceUsd * lot,
                        colors = ButtonDefaults.buttonColors(containerColor = empireColors.profit, contentColor = Color(0xFF0B0E11)),
                        modifier = Modifier.weight(1f)
                    ) { Text("${s.buy} $lot") }
                    if (held != null && held.quantity > 0.0) {
                        OutlinedButton(
                            onClick = { onSellHolding(held, held.quantity.coerceAtMost(lot), item.priceUsd) },
                            enabled = !busy,
                            modifier = Modifier.weight(1f)
                        ) { Text(s.sell, color = empireColors.loss) }
                    }
                }
            }
        }
    }
}

@Composable
fun InvestmentScreen(
    profile: PlayerProfile,
    holdings: List<PortfolioHolding>,
    bonds: List<BondPosition>,
    derivatives: List<DerivativePosition>,
    countries: List<WorldCountry>,
    companies: List<PublicCompany>,
    busy: Boolean,
    onBuyProject: (String, String, String, Double, Double) -> Unit,
    onBuyBond: (String, String, Double, Double, Long) -> Unit,
    onOpenDerivative: (String, String, String, Double, Double, Double) -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian
    var tab by remember { mutableStateOf("PROJECTS") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(s.investTitle, s.investSub)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == "PROJECTS", onClick = { tab = "PROJECTS" }, label = { Text(if (fa) "پروژه‌ها و سبد" else "Projects & Portfolio") })
                FilterChip(selected = tab == "BONDS", onClick = { tab = "BONDS" }, label = { Text(if (fa) "اوراق (${bonds.size})" else "Bonds (${bonds.size})") })
                FilterChip(selected = tab == "DERIV", onClick = { tab = "DERIV" }, label = { Text(if (fa) "مشتقات (${derivatives.size})" else "Derivatives (${derivatives.size})") })
            }
        }

        when (tab) {
            "BONDS" -> {
                item { SectionHeader(if (fa) "انتشار اوراق قرضه دولتی و شرکتی" else "Sovereign & Corporate Debt Issuance") }
                items(countries.take(6), key = { it.id }) { c ->
                    val yield = (c.centralBankRate + 0.012).coerceIn(0.02, 0.25)
                    EmpireCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (fa) "اوراق خزانه ۱۰ ساله ${c.name}" else "${c.name} 10Y Treasury Bond", style = MaterialTheme.typography.titleSmall)
                            StatusPill("${EmpireFormatters.pct(yield)}", empireColors.gold)
                        }
                        MetricRow(if (fa) "بدهی دولتی / GDP" else "Issuer Debt / GDP", "${c.publicDebtBillions.toLong()}B / ${c.gdpBillions.toLong()}B")
                        Button(
                            onClick = { onBuyBond("${c.name} Treasury", "GOVERNMENT", 5000.0, yield, 24L) },
                            enabled = !busy && profile.cashBalance >= 5000.0,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (fa) "خرید ۵,۰۰۰ دلار اوراق دولتی" else "Subscribe $5,000 Face Value") }
                    }
                }
                items(companies.take(3), key = { "cb_${it.id}" }) { co ->
                    val corpYield = 0.068
                    EmpireCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(if (fa) "اوراق قرضه ${co.name}" else "${co.name} Senior Note", style = MaterialTheme.typography.titleSmall)
                            StatusPill("${EmpireFormatters.pct(corpYield)} • ${co.creditRating}", empireColors.profit)
                        }
                        Button(
                            onClick = { onBuyBond(co.name, "CORPORATE", 5000.0, corpYield, 18L) },
                            enabled = !busy && profile.cashBalance >= 5000.0,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (fa) "خرید ۵,۰۰۰ دلار اوراق شرکتی" else "Purchase $5,000 Corporate Bond") }
                    }
                }
                items(bonds, key = { it.id }) { b ->
                    EmpireCard(highlightGold = true) {
                        MetricRow("${b.issuerName} (${b.bondType})", b.status, empireColors.gold)
                        MetricRow(if (fa) "اصل سرمایه / سود انباشته" else "Principal / Accrued", "${EmpireFormatters.money(b.principal)} / +${EmpireFormatters.money(b.accruedInterest)}")
                        MetricRow(if (fa) "چرخه‌های مانده تا سررسید" else "Cycles to Maturity", "${b.ticksRemaining}")
                    }
                }
            }

            "DERIV" -> {
                item { SectionHeader(if (fa) "میز معاملات آتی و اختیار معامله" else "Futures & Options Hedging Desk") }
                items(companies.take(4), key = { "drv_${it.id}" }) { co ->
                    val margin = co.sharePrice * 5.0
                    EmpireCard {
                        Text("${co.ticker} (${co.name}) — ${EmpireFormatters.fullUsd(co.sharePrice)}", style = MaterialTheme.typography.titleSmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onOpenDerivative(co.ticker, "FUTURE", "LONG", co.sharePrice, 20.0, margin) },
                                enabled = !busy && profile.cashBalance >= margin,
                                colors = ButtonDefaults.buttonColors(containerColor = empireColors.profit, contentColor = Color(0xFF0B0E11)),
                                modifier = Modifier.weight(1f)
                            ) { Text(if (fa) "آتی خرید" else "Long Future") }
                            OutlinedButton(
                                onClick = { onOpenDerivative(co.ticker, "CALL_OPTION", "LONG", co.sharePrice, 25.0, margin * 0.6) },
                                enabled = !busy && profile.cashBalance >= margin * 0.6,
                                modifier = Modifier.weight(1f)
                            ) { Text(if (fa) "اختیار خرید" else "Call Option") }
                            OutlinedButton(
                                onClick = { onOpenDerivative(co.ticker, "PUT_OPTION", "SHORT", co.sharePrice, 25.0, margin * 0.6) },
                                enabled = !busy && profile.cashBalance >= margin * 0.6,
                                modifier = Modifier.weight(1f)
                            ) { Text(if (fa) "اختیار فروش" else "Put Hedge", color = empireColors.loss) }
                        }
                    }
                }
                items(derivatives, key = { it.id }) { d ->
                    val pnlColor = if (d.realizedPnl >= 0) empireColors.profit else empireColors.loss
                    EmpireCard(highlightGold = d.status == "OPEN") {
                        MetricRow("${d.underlyingSymbol} ${d.direction} ${d.contractType}", d.status)
                        MetricRow(if (fa) "قیمت اعمال / وجه تضمین" else "Strike / Margin", "${EmpireFormatters.money(d.strikePrice)} / ${EmpireFormatters.money(d.marginLocked)}")
                        MetricRow(if (fa) "سود و زیان باز" else "Mark-to-Market PnL", EmpireFormatters.money(d.realizedPnl), pnlColor)
                    }
                }
            }

            else -> {
                item {
                    val projects = listOf(
                        Triple("RE_MANHATTAN", if (fa) "سهام صندوق املاک تجاری منهتن" else "Manhattan Commercial REIT Share", 2500.0),
                        Triple("INFRA_PORT_SG", if (fa) "کنسرسیوم بندر آب‌عمیق سنگاپور" else "Singapore Deepwater Port Syndicate", 8000.0),
                        Triple("INFRA_SOLAR_UAE", if (fa) "کنسرسیوم نیروگاه خورشیدی گیگاوات" else "Desert Solar Gigawatt Consortium", 5000.0),
                        Triple("IND_SEMI_JP", if (fa) "صندوق زیرساخت نیمه‌هادی کیوشو" else "Kyushu Fab Infrastructure Fund", 12000.0)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        projects.forEach { (sym, name, price) ->
                            val isInfra = sym.startsWith("INFRA") || sym.startsWith("IND")
                            EmpireCard {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column(Modifier.weight(1f)) {
                                        Text(name, style = MaterialTheme.typography.titleSmall)
                                        Text(if (fa) "بازده سالانه ۷.۵٪ • سرمایه‌گذاری گروهی" else "Annualized Yield 7.5% • Fractional Syndicate", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(EmpireFormatters.money(price), style = MaterialTheme.typography.titleSmall, color = empireColors.gold)
                                }
                                Button(
                                    onClick = { onBuyProject(if (isInfra) "INFRASTRUCTURE" else "REAL_ESTATE", sym, name, 1.0, price) },
                                    enabled = !busy && profile.cashBalance >= price,
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(if (fa) "سرمایه‌گذاری ۱ واحد در پروژه" else "Invest 1 Syndicate Unit") }
                            }
                        }
                    }
                }

                if (holdings.isNotEmpty()) {
                    item { SectionHeader(if (fa) "سبد کل سرمایه‌گذاری (${holdings.size})" else "Consolidated Portfolio Holdings (${holdings.size})") }
                    items(holdings, key = { it.id }) { h ->
                        EmpireCard {
                            MetricRow("${h.symbol} (${h.assetClass})", EmpireFormatters.decimal(h.quantity, 2))
                            MetricRow(if (fa) "میانگین خرید / ارزش" else "Avg Cost / Value", "${EmpireFormatters.money(h.avgCost)} / ${EmpireFormatters.money(h.quantity * h.currentPrice)}", empireColors.gold)
                        }
                    }
                }
            }
        }
    }
}
