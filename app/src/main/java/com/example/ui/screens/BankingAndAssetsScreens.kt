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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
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
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.example.engine.WorldSeedCatalog
import com.example.model.BankAccountRecord
import com.example.model.FinancialInstitution
import com.example.model.LoanRecord
import com.example.model.PhysicalAsset
import com.example.model.PlayerProfile
import com.example.ui.EmpireFormatters
import com.example.ui.LocalEmpireStrings
import com.example.ui.components.EmpireCard
import com.example.ui.components.EmptyEmpireState
import com.example.ui.components.MetricRow
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.LocalEmpireColors

@Composable
fun BankingScreen(
    profile: PlayerProfile,
    accounts: List<BankAccountRecord>,
    loans: List<LoanRecord>,
    banks: List<FinancialInstitution>,
    busy: Boolean,
    onOpenAccount: (FinancialInstitution, String) -> Unit,
    onTransfer: (BankAccountRecord, Double, Boolean) -> Unit,
    onTakeLoan: (FinancialInstitution, String, Double) -> Unit,
    onRepayLoan: (LoanRecord, Double) -> Unit,
    onCharterBank: (String, String, String, Double, Double, Double) -> Unit,
    onRestructurePersonal: () -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian
    var tab by remember { mutableStateOf("ACCOUNTS") }
    var transferAmt by remember { mutableStateOf("1000") }
    var bankNameInput by remember { mutableStateOf("") }
    var bankType by remember { mutableStateOf("COMMERCIAL_BANK") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(s.bankTitle, s.bankSub)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == "ACCOUNTS", onClick = { tab = "ACCOUNTS" }, label = { Text(if (fa) "حساب‌ها (${accounts.size})" else "Accounts (${accounts.size})") })
                FilterChip(selected = tab == "LOANS", onClick = { tab = "LOANS" }, label = { Text(if (fa) "وام‌ها (${loans.size})" else "Loans (${loans.size})") })
                FilterChip(selected = tab == "CHARTER", onClick = { tab = "CHARTER" }, label = { Text(if (fa) "نهادهای مالی" else "Institutions") })
            }
        }

        item {
            EmpireCard(highlightGold = true) {
                MetricRow(if (fa) "نقدینگی در دست" else "Liquid Cash on Hand", EmpireFormatters.fullUsd(profile.cashBalance), empireColors.gold)
                MetricRow(if (fa) "مجموع موجودی بانک" else "Total Bank Balances", EmpireFormatters.fullUsd(profile.bankBalance), empireColors.profit)
                MetricRow(if (fa) "امتیاز اعتباری" else "Sovereign Credit Score", "${profile.creditScore} / 850")
            }
        }

        when (tab) {
            "ACCOUNTS" -> {
                item {
                    OutlinedTextField(
                        value = transferAmt,
                        onValueChange = { transferAmt = EmpireFormatters.normalizeAsciiDigits(it, allowDecimal = false) },
                        label = { Text(if (fa) "مبلغ واریز / برداشت ($)" else "Deposit / Withdraw Amount ($)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                items(accounts, key = { it.id }) { acc ->
                    val amt = transferAmt.toDoubleOrNull() ?: 1000.0
                    EmpireCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(acc.bankName, style = MaterialTheme.typography.titleMedium)
                                Text("${acc.accountType} • APY ${EmpireFormatters.pct(acc.interestRate)}", style = MaterialTheme.typography.bodySmall)
                            }
                            Text(EmpireFormatters.fullUsd(acc.balance), style = MaterialTheme.typography.titleMedium, color = empireColors.gold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onTransfer(acc, amt, true) },
                                enabled = !busy && amt > 0 && profile.cashBalance >= amt,
                                modifier = Modifier.weight(1f)
                            ) { Text(s.deposit) }
                            OutlinedButton(
                                onClick = { onTransfer(acc, amt, false) },
                                enabled = !busy && amt > 0 && acc.balance >= amt,
                                modifier = Modifier.weight(1f)
                            ) { Text(s.withdraw) }
                        }
                    }
                }
                item { SectionHeader(if (fa) "افتتاح حساب جدید" else "Open New Account") }
                items(banks.take(4), key = { "open_${it.id}" }) { b ->
                    EmpireCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(b.name, style = MaterialTheme.typography.titleSmall)
                                Text("${b.institutionType} • ${EmpireFormatters.pct(b.depositRate)}", style = MaterialTheme.typography.bodySmall)
                            }
                            Button(onClick = { onOpenAccount(b, "BUSINESS") }, enabled = !busy) { Text(if (fa) "حساب شرکتی" else "Open Business") }
                        }
                    }
                }
            }

            "LOANS" -> {
                item { SectionHeader(if (fa) "درخواست تسهیلات و خط اعتباری" else "Request Credit Line") }
                items(banks.take(3), key = { "loan_${it.id}" }) { b ->
                    EmpireCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(b.name, style = MaterialTheme.typography.titleSmall)
                            StatusPill("APR ${EmpireFormatters.pct(b.loanRate)}", empireColors.gold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onTakeLoan(b, "PERSONAL", 10000.0) },
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            ) { Text(s.borrow10k) }
                            OutlinedButton(
                                onClick = { onTakeLoan(b, "BUSINESS", 50000.0) },
                                enabled = !busy,
                                modifier = Modifier.weight(1f)
                            ) { Text(s.bizLoan50k) }
                        }
                    }
                }

                if (loans.isNotEmpty()) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(if (fa) "بدهی‌ها و وام‌های فعال" else "Active Debt Facilities", style = MaterialTheme.typography.titleMedium)
                            OutlinedButton(onClick = onRestructurePersonal, enabled = !busy) { Text(if (fa) "بازسازی بدهی" else "Restructure Debt") }
                        }
                    }
                    items(loans, key = { it.id }) { loan ->
                        EmpireCard {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${loan.lenderName} (${loan.loanType})", style = MaterialTheme.typography.titleSmall)
                                StatusPill(loan.status, if (loan.status == "PAID") empireColors.profit else empireColors.warning)
                            }
                            MetricRow(if (fa) "باقی‌مانده / اصل وام" else "Remaining / Principal", "${EmpireFormatters.money(loan.remainingBalance)} / ${EmpireFormatters.money(loan.principal)}")
                            if (loan.status != "PAID") {
                                Button(
                                    onClick = { onRepayLoan(loan, loan.remainingBalance.coerceAtMost(2500.0)) },
                                    enabled = !busy && profile.cashBalance >= 100.0,
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text(if (fa) "بازپرداخت تا ۲,۵۰۰ دلار" else "Pay Down up to $2,500") }
                            }
                        }
                    }
                }
            }

            "CHARTER" -> {
                item {
                    EmpireCard(highlightGold = true) {
                        Text(if (fa) "تأسیس بانک یا نهاد مالی (سرمایه ۵۰,۰۰۰ دلار)" else "Charter Financial Institution ($50,000 Capital)", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = bankNameInput,
                            onValueChange = { bankNameInput = it },
                            label = { Text(if (fa) "نام نهاد مالی" else "Institution Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("COMMERCIAL_BANK", "INVESTMENT_BANK", "BROKER", "INSURANCE", "INVESTMENT_FUND", "CRYPTO_EXCHANGE")) { t ->
                                val lbl = if (!fa) t.replace("_", " ") else when (t) {
                                    "COMMERCIAL_BANK" -> "بانک تجاری"
                                    "INVESTMENT_BANK" -> "بانک سرمایه‌گذاری"
                                    "BROKER" -> "کارگزاری"
                                    "INSURANCE" -> "بیمه"
                                    "INVESTMENT_FUND" -> "صندوق سرمایه‌گذاری"
                                    else -> "صرافی رمزارز"
                                }
                                FilterChip(selected = bankType == t, onClick = { bankType = t }, label = { Text(lbl) })
                            }
                        }
                        Button(
                            onClick = {
                                onCharterBank(bankNameInput, bankType, profile.countryId, 50000.0, 0.045, 0.085)
                                bankNameInput = ""
                            },
                            enabled = !busy && bankNameInput.trim().length >= 2 && profile.cashBalance >= 50000.0,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = empireColors.gold, contentColor = Color(0xFF060913))
                        ) { Text(s.charterInstitution) }
                    }
                }
                items(banks, key = { it.id }) { b ->
                    EmpireCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(b.name, style = MaterialTheme.typography.titleSmall)
                            StatusPill(b.creditRating, empireColors.gold)
                        }
                        MetricRow(b.institutionType.replace("_", " "), "${b.countryId.uppercase()} • Cap $${EmpireFormatters.decimal(b.capitalBillions, 2)}B")
                    }
                }
            }
        }
    }
}

@Composable
fun AssetsScreen(
    profile: PlayerProfile,
    assets: List<PhysicalAsset>,
    busy: Boolean,
    onBuyAsset: (WorldSeedCatalog.AssetTemplate, String) -> Unit,
    onMaintainAsset: (PhysicalAsset) -> Unit,
    onSellAsset: (PhysicalAsset) -> Unit
) {
    val empireColors = LocalEmpireColors.current
    val s = LocalEmpireStrings.current
    val fa = s.isPersian
    var tab by remember { mutableStateOf("OWNED") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(s.assetsTitle, s.assetsSub)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = tab == "OWNED", onClick = { tab = "OWNED" }, label = { Text(if (fa) "دارایی‌های من (${assets.size})" else "My Portfolio (${assets.size})") })
                FilterChip(selected = tab == "ACQUIRE", onClick = { tab = "ACQUIRE" }, label = { Text(if (fa) "خرید دارایی و زیرساخت" else "Acquire Assets") })
            }
        }

        if (tab == "ACQUIRE") {
            items(WorldSeedCatalog.assetCatalog, key = { it.category }) { tpl ->
                EmpireCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text(tpl.name, style = MaterialTheme.typography.titleMedium)
                            Text(tpl.category, style = MaterialTheme.typography.labelSmall, color = empireColors.gold)
                        }
                        Text(EmpireFormatters.money(tpl.price), style = MaterialTheme.typography.titleMedium)
                    }
                    MetricRow(if (fa) "بازده / هزینه نگهداری در چرخه" else "Yield / Maintenance per Cycle", "+${EmpireFormatters.money(tpl.yieldPerTick)} / -${EmpireFormatters.money(tpl.maintenancePerTick)}")
                    Button(
                        onClick = { onBuyAsset(tpl, profile.countryId) },
                        enabled = !busy && profile.cashBalance >= tpl.price * 1.02,
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(s.acquireAsset) }
                }
            }
        } else {
            if (assets.isEmpty()) {
                item {
                    EmptyEmpireState(
                        icon = Icons.Filled.Apartment,
                        title = if (fa) "دارایی فیزیکی ثبت نشده است" else "No Physical Assets Owned",
                        tip = if (fa) "برای خرید ناوگان حمل‌ونقل، کارخانه، بندر، املاک یا نیروگاه وارد بخش «خرید دارایی و زیرساخت» شوید." else "Visit 'Acquire Assets' to purchase Logistics Fleets, Factories, Buildings, Ports, or Solar Grids."
                    )
                }
            } else {
                items(assets, key = { it.id }) { a ->
                    EmpireCard(highlightGold = true) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(a.name, style = MaterialTheme.typography.titleMedium)
                            StatusPill("${a.conditionPct}%", if (a.conditionPct > 70) empireColors.profit else empireColors.warning)
                        }
                        MetricRow("${a.category} • ${a.countryId.uppercase()}", EmpireFormatters.money(a.currentValue))
                        MetricRow(if (fa) "بازده خالص / چرخه" else "Net Yield / Cycle", EmpireFormatters.money(a.yieldPerTick - a.maintenancePerTick), empireColors.profit)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { onMaintainAsset(a) }, enabled = !busy, modifier = Modifier.weight(1f)) { Text(s.refurbish) }
                            OutlinedButton(onClick = { onSellAsset(a) }, enabled = !busy, modifier = Modifier.weight(1f)) { Text(s.liquidate) }
                        }
                    }
                }
            }
        }
    }
}
