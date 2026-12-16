package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.engine.WorldSeedCatalog
import com.example.model.PlayerBusiness
import com.example.model.PlayerProfile
import com.example.model.PublicCompany
import com.example.model.TradeContract
import com.example.model.TradeOffer
import com.example.model.WorldCountry
import com.example.ui.EmpireFormatters
import com.example.ui.LocalEmpireStrings
import com.example.ui.components.EmpireCard
import com.example.ui.components.EmptyEmpireState
import com.example.ui.components.MetricRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalEmpireColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.LocalShipping

@Composable
fun BusinessScreen(
    profile: PlayerProfile,
    businesses: List<PlayerBusiness>,
    companies: List<PublicCompany>,
    countries: List<WorldCountry>,
    busy: Boolean,
    onFoundBusiness: (String, String, String, String, Double) -> Unit,
    onAcquireCompany: (PublicCompany, Double) -> Unit,
    onManageBusiness: (PlayerBusiness, String) -> Unit,
    onLaunchIpo: (PublicCompany, Long) -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian
    var companyName by remember { mutableStateOf("") }
    var selectedIndustry by remember { mutableStateOf("Technology") }
    var startupCapText by remember { mutableStateOf("10000") }
    var activeTab by remember { mutableStateOf("MY_CORPS") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(s.bizTitle, s.bizSub)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = activeTab == "MY_CORPS", onClick = { activeTab = "MY_CORPS" }, label = { Text("${s.myCompanies} (${businesses.size})") })
                FilterChip(selected = activeTab == "START", onClick = { activeTab = "START" }, label = { Text(s.incorporate) })
                FilterChip(selected = activeTab == "MA", onClick = { activeTab = "MA" }, label = { Text(s.maBuyouts) })
            }
        }

        when (activeTab) {
            "START" -> {
                item {
                    EmpireCard(highlightGold = true) {
                        Text(if (fa) "ثبت شرکت جدید" else "Register New Corporation", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = companyName,
                            onValueChange = { companyName = it },
                            label = { Text(if (fa) "نام قانونی شرکت" else "Company Legal Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("company_name_input")
                        )
                        OutlinedTextField(
                            value = startupCapText,
                            onValueChange = { startupCapText = EmpireFormatters.normalizeAsciiDigits(it, allowDecimal = false) },
                            label = { Text(if (fa) "سرمایه اولیه ثبت (حداقل ۵,۰۰۰ دلار)" else "Initial Paid-In Capital (Min $5,000)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(if (fa) "بخش صنعتی:" else "Industry Sector:", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(WorldSeedCatalog.allIndustries) { ind ->
                                FilterChip(selected = selectedIndustry == ind, onClick = { selectedIndustry = ind }, label = { Text(ind) })
                            }
                        }
                        val cap = startupCapText.toDoubleOrNull() ?: 0.0
                        Button(
                            onClick = {
                                onFoundBusiness(companyName, selectedIndustry, profile.countryId, profile.cityId, cap)
                                companyName = ""
                            },
                            enabled = !busy && companyName.trim().length >= 2 && cap >= 5000.0,
                            modifier = Modifier.fillMaxWidth().testTag("incorporate_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = empireColors.gold, contentColor = Color(0xFF060913))
                        ) {
                            Text("${s.incorporateBtn} ${profile.cityId}")
                        }
                    }
                }
            }

            "MA" -> {
                items(companies.filter { it.ownerId != profile.userId }, key = { it.id }) { target ->
                    val buyout = (target.valuation * 0.12).coerceAtLeast(35000.0)
                    EmpireCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("${target.name} (${target.ticker})", style = MaterialTheme.typography.titleSmall)
                                Text("${target.industry} • ${target.countryId.uppercase()} • ${target.creditRating}", style = MaterialTheme.typography.bodySmall)
                            }
                            StatusPill(target.status, empireColors.gold)
                        }
                        MetricRow(if (fa) "سهام کنترلی خرید" else "Controlling Buyout Stake", EmpireFormatters.money(buyout))
                        MetricRow(if (fa) "درآمد / چرخه" else "Revenue / Cycle", EmpireFormatters.money(target.revenuePerTick), empireColors.profit)
                        Button(
                            onClick = { onAcquireCompany(target, buyout) },
                            enabled = !busy && profile.cashBalance >= buyout,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (fa) "اجرای خرید و تملک (M&A)" else "Execute M&A Acquisition")
                        }
                    }
                }
            }

            else -> {
                if (businesses.isEmpty()) {
                    item {
                        EmptyEmpireState(
                            icon = Icons.Filled.Business,
                            title = if (fa) "هنوز شرکتی ثبت نشده است" else "No Operating Companies Yet",
                            tip = if (fa) "برای تأسیس شرکت با ۵,۰۰۰ دلار به بخش «تأسیس شرکت» بروید یا از «خرید و ادغام» شرکت رقیب بخرید." else "Switch to 'Incorporate' to found a startup from $5,000 or acquire a competitor via M&A."
                        )
                    }
                } else {
                    items(businesses, key = { it.id }) { biz ->
                        val pubMatch = companies.firstOrNull { it.id == biz.publicCompanyId }
                        EmpireCard(highlightGold = biz.status == "ACTIVE") {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(biz.name, style = MaterialTheme.typography.titleMedium)
                                    Text("${biz.industry} • ${biz.cityId}, ${biz.countryId.uppercase()}", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusPill(biz.status, if (biz.status == "ACTIVE") empireColors.profit else empireColors.loss)
                            }
                            MetricRow(if (fa) "ارزش‌گذاری" else "Valuation", EmpireFormatters.money(biz.valuation), empireColors.gold)
                            MetricRow(if (fa) "ذخیره نقدی / بدهی" else "Cash Reserve / Debt", "${EmpireFormatters.money(biz.cashReserve)} / ${EmpireFormatters.money(biz.debtAmount)}")
                            MetricRow(if (fa) "شعب / کارکنان" else "Branches / Staff", if (fa) "${biz.branchesCount} شعبه • ${biz.employeesCount} نیرو" else "${biz.branchesCount} Branches • ${biz.employeesCount} Staff")
                            MetricRow(if (fa) "موجودی / ظرفیت انبار" else "Inventory / Capacity", "${biz.inventoryUnits} / ${biz.warehouseCapacity}")
                            MetricRow(if (fa) "درآمد / هزینه در چرخه" else "Rev / Exp per Cycle", "${EmpireFormatters.money(biz.revenuePerTick)} / ${EmpireFormatters.money(biz.expensesPerTick)}")

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onManageBusiness(biz, "HIRE") }, enabled = !busy, modifier = Modifier.weight(1f)) {
                                    Text(if (fa) "استخدام ($2.5k)" else "Hire ($2.5k)")
                                }
                                OutlinedButton(onClick = { onManageBusiness(biz, "EXPAND_BRANCH") }, enabled = !busy, modifier = Modifier.weight(1f)) {
                                    Text(if (fa) "شعبه جدید ($15k)" else "Branch ($15k)")
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onManageBusiness(biz, "LAYOFF") }, enabled = !busy, modifier = Modifier.weight(1f)) {
                                    Text(if (fa) "کاهش نیرو" else "Trim Payroll")
                                }
                                if (biz.status == "RESTRUCTURING" || biz.debtAmount > 0.0) {
                                    OutlinedButton(onClick = { onManageBusiness(biz, "RESTRUCTURE") }, enabled = !busy, modifier = Modifier.weight(1f)) {
                                        Text(if (fa) "بازسازی" else "Restructure")
                                    }
                                } else {
                                    OutlinedButton(onClick = { onManageBusiness(biz, "LIQUIDATE") }, enabled = !busy, modifier = Modifier.weight(1f)) {
                                        Text(s.liquidate)
                                    }
                                }
                            }
                            if (pubMatch != null && !pubMatch.publiclyTraded) {
                                Button(
                                    onClick = { onLaunchIpo(pubMatch, 4000L) },
                                    enabled = !busy,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = empireColors.gold, contentColor = Color(0xFF060913))
                                ) {
                                    Text(if (fa) "عرضه اولیه در بورس (${pubMatch.ticker})" else "Launch IPO on Stock Exchange (${pubMatch.ticker})")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TradeMarketScreen(
    profile: PlayerProfile,
    offers: List<TradeOffer>,
    contracts: List<TradeContract>,
    busy: Boolean,
    onAcceptOffer: (TradeOffer, Long, String, String) -> Unit,
    onPostOffer: (String, String, String, String, String, Long, Double) -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian
    var selectedTier by remember { mutableStateOf("ALL") }
    var selectedMode by remember { mutableStateOf("SHIPPING") }
    var commodityName by remember { mutableStateOf("") }
    var unitsText by remember { mutableStateOf("100") }
    var priceText by remember { mutableStateOf("120") }

    val tiers = listOf("ALL", "LOCAL", "WHOLESALE", "RETAIL", "IMPORT_EXPORT", "AUCTION", "TENDER")
    val filtered = offers.filter { it.status == "OPEN" && (selectedTier == "ALL" || it.marketTier == selectedTier) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(s.tradeTitle, s.tradeSub)
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(tiers) { t ->
                    val lbl = if (!fa) t.replace("_", " ") else when (t) {
                        "ALL" -> "همه"
                        "LOCAL" -> "محلی"
                        "WHOLESALE" -> "عمده‌فروشی"
                        "RETAIL" -> "خرده‌فروشی"
                        "IMPORT_EXPORT" -> "واردات/صادرات"
                        "AUCTION" -> "حراج"
                        else -> "مناقصه"
                    }
                    FilterChip(selected = selectedTier == t, onClick = { selectedTier = t }, label = { Text(lbl) })
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(if (fa) "شیوه ارسال بار:" else "Dispatch Transport Mode:", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("SHIPPING", "AIR", "LAND", "WAREHOUSE").forEach { mode ->
                    val modeLbl = if (!fa) mode else when (mode) {
                        "SHIPPING" -> "کشتیرانی"
                        "AIR" -> "هوایی"
                        "LAND" -> "زمینی"
                        else -> "انبارداری"
                    }
                    FilterChip(selected = selectedMode == mode, onClick = { selectedMode = mode }, label = { Text(modeLbl) })
                }
            }
        }

        items(filtered, key = { it.id }) { offer ->
            val orderUnits = 25L.coerceAtMost(offer.unitsAvailable)
            val estTotal = (orderUnits * offer.unitPrice) * (1.0 + offer.tariffRate) + offer.transportCost
            EmpireCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(offer.commodity, style = MaterialTheme.typography.titleMedium)
                        Text("${offer.sellerName} • ${offer.countryId.uppercase()}", style = MaterialTheme.typography.bodySmall)
                    }
                    StatusPill(offer.marketTier, empireColors.gold)
                }
                MetricRow(if (fa) "قیمت واحد / موجودی" else "Unit Price / Avail", "${EmpireFormatters.money(offer.unitPrice)} • ${offer.unitsAvailable}")
                MetricRow(if (fa) "تعرفه گمرکی / حمل" else "Import Tariff / Freight", "${EmpireFormatters.pct(offer.tariffRate)} • ${EmpireFormatters.money(offer.transportCost)}")
                Button(
                    onClick = { onAcceptOffer(offer, orderUnits, selectedMode, profile.countryId) },
                    enabled = !busy && orderUnits > 0 && profile.cashBalance >= estTotal,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (fa) "خرید $orderUnits واحد (${EmpireFormatters.money(estTotal)})" else "Procure $orderUnits Units (${EmpireFormatters.money(estTotal)})")
                }
            }
        }

        item {
            SectionHeader(if (fa) "انتشار آگهی تجارت / حراج" else "Post Player Trade Offer / Auction")
            Spacer(Modifier.height(6.dp))
            EmpireCard {
                OutlinedTextField(
                    value = commodityName,
                    onValueChange = { commodityName = it },
                    label = { Text(if (fa) "نام کالا یا محصول" else "Commodity / Goods Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = unitsText,
                        onValueChange = { unitsText = EmpireFormatters.normalizeAsciiDigits(it, allowDecimal = false) },
                        label = { Text(if (fa) "تعداد" else "Units") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = EmpireFormatters.normalizeAsciiDigits(it, allowDecimal = true) },
                        label = { Text(if (fa) "قیمت واحد ($)" else "Unit Price ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        val u = unitsText.toLongOrNull() ?: 50L
                        val p = priceText.toDoubleOrNull() ?: 100.0
                        onPostOffer(profile.displayName, if (selectedTier == "ALL") "WHOLESALE" else selectedTier, commodityName, "FINISHED_GOOD", profile.countryId, u, p)
                        commodityName = ""
                    },
                    enabled = !busy && commodityName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = empireColors.gold, contentColor = Color(0xFF060913))
                ) {
                    Text(s.publishTradeOffer)
                }
            }
        }

        item { SectionHeader(if (fa) "محموله‌های فعال لجستیک (${contracts.size})" else "Active Logistics Shipments (${contracts.size})") }
        if (contracts.isEmpty()) {
            item {
                EmptyEmpireState(
                    icon = Icons.Filled.LocalShipping,
                    title = if (fa) "هیچ محموله فعالی وجود ندارد" else "No Active Shipments",
                    tip = if (fa) "برای راه‌اندازی قرارداد حمل دریایی، هوایی یا زمینی یکی از آگهی‌های بالا را خریداری کنید." else "Procure goods above to launch Shipping, Air, Land, or Warehouse logistics contracts."
                )
            }
        } else {
            items(contracts, key = { it.id }) { c ->
                EmpireCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(c.title, style = MaterialTheme.typography.titleSmall)
                        StatusPill(c.status, if (c.status == "DELIVERED") empireColors.profit else empireColors.gold)
                    }
                    MetricRow("${c.originCountry.uppercase()} → ${c.destCountry.uppercase()} (${c.transportMode})", if (fa) "${c.ticksRemaining} چرخه باقی‌مانده" else "${c.ticksRemaining} cycles left")
                    MetricRow(if (fa) "ارزش قرارداد / تعرفه" else "Contract Value / Tariff", "${EmpireFormatters.money(c.contractValue)} / ${EmpireFormatters.money(c.tariffPaid)}")
                }
            }
        }
    }
}
