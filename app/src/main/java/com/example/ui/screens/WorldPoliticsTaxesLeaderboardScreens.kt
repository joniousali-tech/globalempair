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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.model.BankAccountRecord
import com.example.model.FinancialInstitution
import com.example.model.LeaderboardEntry
import com.example.model.LedgerEntry
import com.example.model.LoanRecord
import com.example.model.PhysicalAsset
import com.example.model.PlayerBusiness
import com.example.model.PlayerProfile
import com.example.model.PortfolioHolding
import com.example.model.TaxRecord
import com.example.model.WorldCountry
import com.example.ui.EmpireFormatters
import com.example.ui.LocalEmpireStrings
import com.example.ui.components.EmpireCard
import com.example.ui.components.MetricRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalEmpireColors

@Composable
fun CountriesScreen(
    countries: List<WorldCountry>,
    profile: PlayerProfile,
    busy: Boolean,
    onRelocate: (String, WorldCountry, String) -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian
    var query by remember { mutableStateOf("") }
    val filtered = countries.filter {
        query.isBlank() || it.name.contains(query, true) || it.currencyCode.contains(query, true)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader("${s.countriesTitle} (${countries.size})", s.countriesSub)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(if (fa) "جستجوی کشور یا واحد پول" else "Filter countries or currencies") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        items(filtered, key = { it.id }) { c ->
            EmpireCard(highlightGold = c.id == profile.countryId) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("${c.name} (${c.code})", style = MaterialTheme.typography.titleMedium)
                        Text(
                            if (fa) "پایتخت: ${c.capital} • ارز: ${c.currencyCode}"
                            else "Capital: ${c.capital} • Currency: ${c.currencyCode}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    StatusPill("GDP $${c.gdpBillions.toLong()}B", empireColors.gold)
                }
                MetricRow(if (fa) "جمعیت / زیرساخت" else "Population / Infra", "${c.populationMillions}M • ${c.infrastructureScore}/100")
                MetricRow(if (fa) "بنادر / فرودگاه‌ها" else "Ports / Airports", "${c.portsCount} • ${c.airportsCount}")
                MetricRow(if (fa) "نرخ بهره / تورم" else "CB Rate / Inflation", "${EmpireFormatters.pct(c.centralBankRate)} / ${EmpireFormatters.pct(c.inflationRate)}")
                Text(if (fa) "منابع: ${c.resources.joinToString("، ")}" else "Resources: ${c.resources.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (fa) "شهرها: ${c.cities.joinToString("، ")}" else "Cities: ${c.cities.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (c.id != profile.countryId) {
                    Button(
                        onClick = { onRelocate(profile.displayName, c, c.cities.firstOrNull() ?: c.capital) },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("${s.relocateTo} ${c.capital}") }
                } else {
                    StatusPill(s.currentResidence, empireColors.profit)
                }
            }
        }
    }
}

@Composable
fun PoliticsScreen(
    profile: PlayerProfile,
    countries: List<WorldCountry>,
    busy: Boolean,
    onRunForGovernor: (WorldCountry, String) -> Unit,
    onEnactPolicy: (WorldCountry, Double, Double, Double, Double, Double, Double, String) -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian
    val homeCountry = countries.firstOrNull { it.id == (profile.governedCountryId.ifBlank { profile.countryId }) }
        ?: countries.firstOrNull()

    var incomeTax by remember(homeCountry?.id) { mutableFloatStateOf((homeCountry?.incomeTaxRate ?: 0.20).toFloat()) }
    var corpTax by remember(homeCountry?.id) { mutableFloatStateOf((homeCountry?.corporateTaxRate ?: 0.21).toFloat()) }
    var salesTax by remember(homeCountry?.id) { mutableFloatStateOf((homeCountry?.salesTaxRate ?: 0.07).toFloat()) }
    var tariff by remember(homeCountry?.id) { mutableFloatStateOf((homeCountry?.importTariffRate ?: 0.05).toFloat()) }
    var cbRate by remember(homeCountry?.id) { mutableFloatStateOf((homeCountry?.centralBankRate ?: 0.045).toFloat()) }
    var lawText by remember(homeCountry?.activeLaw) { mutableStateOf(homeCountry?.activeLaw ?: "") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(s.politicsTitle, s.politicsSub)
        }

        if (homeCountry != null) {
            val isGovernor = homeCountry.governorUserId == profile.userId
            item {
                EmpireCard(highlightGold = true) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(if (fa) "دولت ${homeCountry.name}" else "${homeCountry.name} Government", style = MaterialTheme.typography.titleLarge)
                            Text(if (fa) "رئیس دولت: ${homeCountry.governorName}" else "Head: ${homeCountry.governorName}", style = MaterialTheme.typography.bodySmall)
                        }
                        StatusPill(
                            if (isGovernor) (if (fa) "دولت شما" else "YOUR ADMIN") else (if (fa) "دولت NPC / آزاد" else "NPC / OPEN"),
                            if (isGovernor) empireColors.profit else empireColors.gold
                        )
                    }
                    MetricRow(if (fa) "کابینه" else "Cabinet", homeCountry.cabinetSummary)
                    MetricRow(if (fa) "خزانه / بدهی عمومی" else "Treasury / Public Debt", "$${homeCountry.treasuryBalanceBillions.toLong()}B / $${homeCountry.publicDebtBillions.toLong()}B")
                    MetricRow(if (fa) "پیمان‌های تجاری" else "Trade Agreements", homeCountry.tradeAgreementWith.joinToString(", ").uppercase())

                    if (!isGovernor && homeCountry.governorUserId.isBlank()) {
                        Button(
                            onClick = { onRunForGovernor(homeCountry, profile.displayName) },
                            enabled = !busy && profile.cashBalance >= 25000.0,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = empireColors.gold, contentColor = Color(0xFF060913))
                        ) {
                            Text(s.runForGovernor)
                        }
                    }
                }
            }

            item {
                EmpireCard {
                    Text(if (fa) "تنظیمات مالیاتی، تعرفه و بانک مرکزی" else "Fiscal, Tariff & Central Bank Controls (Bounded Guardrails)", style = MaterialTheme.typography.titleMedium)
                    PolicySlider("${if (fa) "مالیات بر درآمد" else "Income Tax"} (${EmpireFormatters.pct(incomeTax.toDouble())})", incomeTax, 0.02f..0.55f) { incomeTax = it }
                    PolicySlider("${if (fa) "مالیات شرکت‌ها" else "Corporate Tax"} (${EmpireFormatters.pct(corpTax.toDouble())})", corpTax, 0.02f..0.50f) { corpTax = it }
                    PolicySlider("${if (fa) "مالیات بر فروش" else "Sales Tax"} (${EmpireFormatters.pct(salesTax.toDouble())})", salesTax, 0.0f..0.25f) { salesTax = it }
                    PolicySlider("${if (fa) "تعرفه واردات" else "Import Tariff"} (${EmpireFormatters.pct(tariff.toDouble())})", tariff, 0.0f..0.45f) { tariff = it }
                    PolicySlider("${if (fa) "نرخ بهره بانک مرکزی" else "Central Bank Rate"} (${EmpireFormatters.pct(cbRate.toDouble())})", cbRate, 0.005f..0.25f) { cbRate = it }
                    OutlinedTextField(
                        value = lawText,
                        onValueChange = { lawText = it },
                        label = { Text(if (fa) "مصوبه یا قانون فعال" else "Active Legislative Decree") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            onEnactPolicy(homeCountry, incomeTax.toDouble(), corpTax.toDouble(), salesTax.toDouble(), tariff.toDouble(), cbRate.toDouble(), 10.0, lawText)
                        },
                        enabled = !busy && (isGovernor || homeCountry.governorUserId.isBlank()),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isGovernor) s.enactPolicy else (if (fa) "برای حکومت ابتدا در انتخابات شرکت کنید" else "Run for Office Above to Govern"))
                    }
                }
            }
        }
    }
}

@Composable
private fun PolicySlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

@Composable
fun TaxesAndAccountingScreen(
    profile: PlayerProfile,
    businesses: List<PlayerBusiness>,
    accounts: List<BankAccountRecord>,
    holdings: List<PortfolioHolding>,
    assets: List<PhysicalAsset>,
    loans: List<LoanRecord>,
    taxRecords: List<TaxRecord>,
    ledger: List<LedgerEntry>
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian
    var tab by remember { mutableStateOf("STATEMENTS") }

    val totalAssetsVal = profile.cashBalance + accounts.sumOf { it.balance } +
        holdings.sumOf { it.quantity * it.currentPrice } +
        businesses.sumOf { it.valuation + it.cashReserve } +
        assets.sumOf { it.currentValue }
    val totalLiabilities = loans.filter { it.status != "PAID" }.sumOf { it.remainingBalance } +
        businesses.sumOf { it.debtAmount }
    val totalTaxPaid = taxRecords.sumOf { it.taxPaid }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(s.taxesTitle, s.taxesSub)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == "STATEMENTS", onClick = { tab = "STATEMENTS" }, label = { Text(if (fa) "صورت‌های مالی" else "Financials") })
                FilterChip(selected = tab == "TAXES", onClick = { tab = "TAXES" }, label = { Text(if (fa) "مالیات‌ها (${taxRecords.size})" else "Tax Filings (${taxRecords.size})") })
                FilterChip(selected = tab == "LEDGER", onClick = { tab = "LEDGER" }, label = { Text(if (fa) "دفتر کل (${ledger.size})" else "Audit Ledger (${ledger.size})") })
            }
        }

        when (tab) {
            "STATEMENTS" -> {
                item {
                    EmpireCard(highlightGold = true) {
                        Text(if (fa) "ترازنامه تلفیقی" else "Consolidated Balance Sheet", style = MaterialTheme.typography.titleMedium)
                        MetricRow(if (fa) "کل دارایی‌ها" else "Total Assets", EmpireFormatters.fullUsd(totalAssetsVal), empireColors.profit)
                        MetricRow(if (fa) "کل بدهی‌ها" else "Total Liabilities", EmpireFormatters.fullUsd(totalLiabilities), empireColors.loss)
                        MetricRow(if (fa) "حقوق صاحبان سهام (خالص)" else "Net Equity", EmpireFormatters.fullUsd(totalAssetsVal - totalLiabilities), empireColors.gold)
                    }
                }
                item {
                    EmpireCard {
                        Text(if (fa) "خلاصه درآمد و جریان نقدی" else "Income & Cash Flow Summary", style = MaterialTheme.typography.titleMedium)
                        MetricRow(if (fa) "درآمد ماهانه برآوردی" else "Est. Monthly Income", EmpireFormatters.fullUsd(profile.monthlyIncome), empireColors.profit)
                        MetricRow(if (fa) "درآمد شرکت‌ها / چرخه" else "Business Revenue / Cycle", EmpireFormatters.money(businesses.sumOf { it.revenuePerTick }))
                        MetricRow(if (fa) "هزینه شرکت‌ها / چرخه" else "Business Expenses / Cycle", EmpireFormatters.money(businesses.sumOf { it.expensesPerTick }))
                        MetricRow(if (fa) "کل مالیات پرداخت‌شده" else "Cumulative Taxes Paid", EmpireFormatters.fullUsd(totalTaxPaid), empireColors.warning)
                        MetricRow(if (fa) "رتبه اعتباری / حسابرسی" else "Credit Rating / Audit", "CS ${profile.creditScore} • COMPLIANT")
                    }
                }
            }

            "TAXES" -> {
                items(taxRecords, key = { it.id }) { t ->
                    EmpireCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${t.taxType} (${t.countryId.uppercase()})", style = MaterialTheme.typography.titleSmall)
                            StatusPill(t.auditStatus, empireColors.profit)
                        }
                        MetricRow(if (fa) "پایه مشمول مالیات" else "Taxable Base", EmpireFormatters.money(t.taxableAmount))
                        MetricRow(if (fa) "مالیات پرداختی" else "Tax Assessed", EmpireFormatters.money(t.taxPaid), empireColors.warning)
                    }
                }
            }

            "LEDGER" -> {
                items(ledger, key = { it.id }) { entry ->
                    val amtColor = if (entry.amount >= 0) empireColors.profit else empireColors.loss
                    EmpireCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(entry.category, style = MaterialTheme.typography.labelMedium, color = empireColors.gold)
                            Text(EmpireFormatters.fullUsd(entry.amount), style = MaterialTheme.typography.labelLarge, color = amtColor)
                        }
                        Text(entry.description, style = MaterialTheme.typography.bodySmall)
                        MetricRow(if (fa) "موجودی نقد پس از تراکنش" else "Post-Tx Cash Balance", EmpireFormatters.fullUsd(entry.balanceAfter))
                    }
                }
            }
        }
    }
}

@Composable
fun LeaderboardsScreen(
    entries: List<LeaderboardEntry>,
    countries: List<WorldCountry>,
    banks: List<FinancialInstitution>,
    currentUserId: String
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian
    var mode by remember { mutableStateOf("WEALTH") }

    val sortedPlayers = when (mode) {
        "INCOME" -> entries.sortedByDescending { it.monthlyIncome }
        "COMPANY" -> entries.sortedByDescending { it.companyValue }
        "ROI" -> entries.sortedByDescending { it.investmentReturnPct }
        "ASSETS" -> entries.sortedByDescending { it.assetsValue }
        "CREDIT" -> entries.sortedByDescending { it.creditScore }
        "OUTPUT" -> entries.sortedByDescending { it.industrialOutput }
        else -> entries.sortedByDescending { it.netWorth }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(s.leaderboardsTitle, s.leaderboardsSub)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "WEALTH" to (if (fa) "ثروت" else "Wealth"),
                    "INCOME" to (if (fa) "درآمد" else "Income"),
                    "COMPANY" to (if (fa) "شرکت‌ها" else "Companies"),
                    "OUTPUT" to (if (fa) "تولید" else "Output")
                ).forEach { (k, lbl) ->
                    FilterChip(selected = mode == k, onClick = { mode = k }, label = { Text(lbl) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "ROI" to (if (fa) "بازده٪" else "ROI%"),
                    "CREDIT" to (if (fa) "اعتبار" else "Credit"),
                    "COUNTRIES" to (if (fa) "کشورها" else "Nations"),
                    "BANKS" to (if (fa) "بانک‌ها" else "Banks")
                ).forEach { (k, lbl) ->
                    FilterChip(selected = mode == k, onClick = { mode = k }, label = { Text(lbl) })
                }
            }
        }

        when (mode) {
            "COUNTRIES" -> {
                items(countries.sortedByDescending { it.gdpBillions }, key = { it.id }) { c ->
                    EmpireCard {
                        MetricRow("${c.name} (${c.code})", "GDP $${c.gdpBillions.toLong()}B", empireColors.gold)
                        MetricRow(if (fa) "زیرساخت ${c.infrastructureScore}/100 • حاکم" else "Infra ${c.infrastructureScore}/100 • Gov", c.governorName)
                    }
                }
            }
            "BANKS" -> {
                items(banks.sortedByDescending { it.capitalBillions }, key = { it.id }) { b ->
                    EmpireCard {
                        MetricRow("${b.name} (${b.creditRating})", "$${EmpireFormatters.decimal(b.capitalBillions, 2)}B Cap", empireColors.gold)
                        MetricRow(b.institutionType.replace("_", " "), b.countryId.uppercase())
                    }
                }
            }
            else -> {
                items(sortedPlayers.mapIndexed { idx, e -> idx + 1 to e }, key = { it.second.userId }) { (rank, e) ->
                    val isMe = e.userId == currentUserId
                    EmpireCard(highlightGold = isMe) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text("#$rank ${e.displayName}", style = MaterialTheme.typography.titleMedium)
                                Text("${e.empireTitle} • ${e.countryId.uppercase()}", style = MaterialTheme.typography.bodySmall)
                            }
                            StatusPill("CS ${e.creditScore}", empireColors.gold)
                        }
                        MetricRow(if (fa) "ارزش خالص" else "Net Worth", EmpireFormatters.money(e.netWorth), empireColors.gold)
                        MetricRow(if (fa) "درآمد ماهانه / ارزش شرکت" else "Monthly Income / Biz Value", "${EmpireFormatters.money(e.monthlyIncome)} / ${EmpireFormatters.money(e.companyValue)}")
                        MetricRow(if (fa) "بازده سرمایه‌گذاری / تولید" else "Investment ROI / Output", "${EmpireFormatters.signedPct(e.investmentReturnPct)} / ${e.industrialOutput}")
                    }
                }
            }
        }
    }
}
