package com.example.engine

import com.example.model.BankAccountRecord
import com.example.model.BondPosition
import com.example.model.CommodityQuote
import com.example.model.CryptoQuote
import com.example.model.DerivativePosition
import com.example.model.LoanRecord
import com.example.model.MarketIndexQuote
import com.example.model.OfflineReportSummary
import com.example.model.PhysicalAsset
import com.example.model.PlayerBusiness
import com.example.model.PlayerProfile
import com.example.model.PortfolioHolding
import com.example.model.PublicCompany
import com.example.model.TradeContract
import com.example.model.WorldCountry
import com.example.model.WorldEvent
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Authoritative deterministic economic, NPC, and hybrid offline simulation engine.
 * All time deltas are computed strictly from Firestore server timestamps.
 */
object SimulationEngine {

    private val eventTemplates = listOf(
        Triple("Sovereign Energy Supply Crunch", "ENERGY_SHORTAGE", "Energy"),
        Triple("Global Banking Liquidity Tightening", "BANKING_CRISIS", "Finance"),
        Triple("Next-Gen Automation Breakthrough", "TECH_BREAKTHROUGH", "Technology"),
        Triple("Transoceanic Shipping Bottleneck", "TRANSPORT_DISRUPTION", "Logistics"),
        Triple("Critical Lithium Vein Discovery", "RESOURCE_DISCOVERY", "Mining"),
        Triple("Global Manufacturing Supercycle", "INDUSTRIAL_BOOM", "Manufacturing"),
        Triple("Consumer Retail Demand Surge", "INDUSTRIAL_BOOM", "Retail"),
        Triple("Tariff & Customs Dispute", "TRADE_RESTRICTION", "Wholesale")
    )

    data class TickOutcome(
        val updatedProfile: PlayerProfile,
        val updatedBusinesses: List<PlayerBusiness>,
        val updatedAccounts: List<BankAccountRecord>,
        val updatedBonds: List<BondPosition>,
        val updatedLoans: List<LoanRecord>,
        val updatedAssets: List<PhysicalAsset>,
        val updatedContracts: List<TradeContract>,
        val updatedDerivatives: List<DerivativePosition>,
        val summary: OfflineReportSummary
    )

    fun simulateMarketQuotes(
        cryptos: List<CryptoQuote>,
        commodities: List<CommodityQuote>,
        indices: List<MarketIndexQuote>,
        events: List<WorldEvent>,
        seed: Long
    ): Triple<List<CryptoQuote>, List<CommodityQuote>, List<MarketIndexQuote>> {
        val rng = Random(seed)
        val activeEvents = events.filter { it.active }
        val macroBias = activeEvents.sumOf { it.growthImpact }.coerceIn(-0.08, 0.08)

        val nextCryptos = cryptos.map { c ->
            val drift = (rng.nextDouble(-1.0, 1.0) * c.volatility) + (macroBias * 0.4)
            val nextPrice = (c.priceUsd * (1.0 + drift)).coerceAtLeast(1.0)
            val pct = ((nextPrice - c.priceUsd) / c.priceUsd) * 100.0
            c.copy(
                priceUsd = nextPrice,
                changePct = pct,
                history = (c.history + nextPrice).takeLast(16)
            )
        }

        val nextCommodities = commodities.map { item ->
            val eventBoost = activeEvents.filter {
                it.affectedIndustry.equals("Energy", true) && item.category == "Energy" ||
                    it.affectedIndustry.equals("Mining", true) && item.category.contains("Metal") ||
                    it.affectedIndustry.equals("Logistics", true)
            }.fold(1.0) { acc, ev -> acc * (1.0 + (ev.priceMultiplier - 1.0) * 0.12) }

            val supplyShock = rng.nextDouble(-2.5, 2.5)
            val demandShock = rng.nextDouble(-2.0, 2.8) + (macroBias * 20.0)
            val nextSupply = (item.supplyIndex + supplyShock).coerceIn(55.0, 145.0)
            val nextDemand = (item.demandIndex + demandShock).coerceIn(55.0, 145.0)
            val ratioDelta = ((nextDemand - nextSupply) / 900.0)
            val nextPrice = (item.priceUsd * eventBoost * (1.0 + ratioDelta + rng.nextDouble(-0.012, 0.012)))
                .coerceAtLeast(0.5)
            val pct = ((nextPrice - item.priceUsd) / item.priceUsd) * 100.0
            item.copy(
                priceUsd = nextPrice,
                changePct = pct,
                supplyIndex = nextSupply,
                demandIndex = nextDemand,
                history = (item.history + nextPrice).takeLast(16)
            )
        }

        val nextIndices = indices.map { idx ->
            val delta = macroBias * 0.25 + rng.nextDouble(-0.008, 0.010)
            val nextPts = (idx.points * (1.0 + delta)).coerceAtLeast(250.0)
            val pct = ((nextPts - idx.points) / idx.points) * 100.0
            idx.copy(
                points = nextPts,
                changePct = pct,
                history = (idx.history + nextPts).takeLast(16)
            )
        }

        return Triple(nextCryptos, nextCommodities, nextIndices)
    }

    fun simulateNpcCompanies(
        companies: List<PublicCompany>,
        countries: List<WorldCountry>,
        events: List<WorldEvent>,
        seed: Long
    ): List<PublicCompany> {
        val rng = Random(seed)
        val countryMap = countries.associateBy { it.id }
        val activeEvents = events.filter { it.active }

        return companies.map { company ->
            if (!company.npcControlled) return@map company
            val country = countryMap[company.countryId]
            val rateDrag = (country?.centralBankRate ?: 0.04) * 0.15
            val industryMult = activeEvents
                .filter { it.affectedIndustry.equals(company.industry, ignoreCase = true) || it.affectedIndustry == "All" }
                .fold(1.0) { acc, ev -> acc * (1.0 + ev.growthImpact * 0.4) }
            val move = (rng.nextDouble(-0.018, 0.022) - rateDrag * 0.1) * industryMult
            val nextPrice = (company.sharePrice * (1.0 + move)).coerceIn(2.0, 5000.0)
            val nextRev = (company.revenuePerTick * (1.0 + move * 0.5)).coerceAtLeast(5000.0)
            company.copy(
                sharePrice = nextPrice,
                valuation = nextPrice * company.totalShares,
                revenuePerTick = nextRev
            )
        }
    }

    fun simulatePlayerTicks(
        ticks: Long,
        elapsedMinutes: Long,
        profile: PlayerProfile,
        country: WorldCountry?,
        businesses: List<PlayerBusiness>,
        accounts: List<BankAccountRecord>,
        holdings: List<PortfolioHolding>,
        bonds: List<BondPosition>,
        loans: List<LoanRecord>,
        assets: List<PhysicalAsset>,
        contracts: List<TradeContract>,
        derivatives: List<DerivativePosition>,
        activeEvents: List<WorldEvent>,
        quotePriceLookup: (String) -> Double?
    ): TickOutcome {
        val cappedTicks = ticks.coerceIn(1L, 360L)
        val incomeTaxRate = country?.incomeTaxRate ?: 0.20
        val corpTaxRate = country?.corporateTaxRate ?: 0.21
        val cbRate = country?.centralBankRate ?: 0.045

        var totalSalaryEarned = 0.0
        var totalBusinessNet = 0.0
        var totalDividendsAndYield = 0.0
        var totalTaxes = 0.0
        var totalMiningReward = 0.0
        var deliveredCount = 0

        // 1. Career salary (NPC or Player employer)
        val grossSalary = if (profile.salary > 0.0) (profile.salary / 10.0) * cappedTicks else 0.0
        val salaryTax = grossSalary * incomeTaxRate
        val netSalary = (grossSalary - salaryTax).coerceAtLeast(0.0)
        totalSalaryEarned = netSalary
        totalTaxes += salaryTax

        // 2. Businesses (Production, inventory, NPC customer sales, payroll, corporate tax, bankruptcy checks)
        val nextBusinesses = businesses.map { biz ->
            if (biz.status == "BANKRUPT" || biz.status == "SUSPENDED") return@map biz
            val eventBoost = activeEvents.filter {
                it.affectedIndustry.equals(biz.industry, ignoreCase = true) || it.affectedIndustry == "All"
            }.fold(1.0) { acc, ev -> acc * ev.priceMultiplier }

            val skillBonus = 1.0 + ((profile.skillManagement + profile.skillTrade) / 250.0)
            val producedUnits = (biz.employeesCount.coerceAtLeast(1L) * 4L * cappedTicks)
            val updatedInventory = min(biz.warehouseCapacity, biz.inventoryUnits + producedUnits)
            val unitsSold = min(updatedInventory, max(1L, (biz.branchesCount * 6L + biz.employeesCount * 3L) * cappedTicks))

            val baseServiceRev = (biz.revenuePerTick * eventBoost * skillBonus) * cappedTicks
            val salesRev = unitsSold * 18.0
            val grossRev = baseServiceRev + salesRev
            val payroll = biz.employeesCount * (biz.avgSalary / 12.0) * cappedTicks
            val operatingCosts = (biz.expensesPerTick * cappedTicks) + payroll
            val preTaxProfit = grossRev - operatingCosts
            val corpTax = if (preTaxProfit > 0.0) preTaxProfit * corpTaxRate else 0.0
            totalTaxes += corpTax
            val netProfit = preTaxProfit - corpTax
            totalBusinessNet += netProfit

            val newReserve = biz.cashReserve + netProfit
            val nextStatus = when {
                newReserve < 0.0 && biz.debtAmount > biz.valuation * 0.85 -> "BANKRUPT"
                newReserve < 0.0 -> "RESTRUCTURING"
                else -> "ACTIVE"
            }

            biz.copy(
                cashReserve = newReserve.coerceAtLeast(0.0),
                inventoryUnits = (updatedInventory - unitsSold).coerceAtLeast(0L),
                valuation = max(5000.0, (biz.valuation + netProfit * 1.4).coerceAtLeast(0.0)),
                debtAmount = if (newReserve < 0.0) biz.debtAmount + (-newReserve) else biz.debtAmount,
                status = nextStatus
            )
        }

        // 3. Bank Account Deposit Interest
        val nextAccounts = accounts.map { acc ->
            if (!acc.active || acc.balance <= 0.0) return@map acc
            val interest = acc.balance * (acc.interestRate / 365.0) * cappedTicks
            totalDividendsAndYield += interest
            acc.copy(balance = acc.balance + interest)
        }

        // 4. Stock / Investment Dividends
        holdings.forEach { h ->
            if (h.dividendYield > 0.0 && h.quantity > 0.0) {
                val div = (h.quantity * h.currentPrice) * (h.dividendYield / 180.0) * cappedTicks
                totalDividendsAndYield += div
            }
        }

        // 5. Bonds Coupon Accrual & Maturity
        var maturedBondsCash = 0.0
        val nextBonds = bonds.map { bond ->
            if (bond.status != "ACTIVE") return@map bond
            val coupon = bond.principal * (bond.couponRate / 120.0) * cappedTicks
            val remaining = (bond.ticksRemaining - cappedTicks).coerceAtLeast(0L)
            totalDividendsAndYield += coupon
            if (remaining == 0L) {
                maturedBondsCash += bond.principal + bond.accruedInterest + coupon
                bond.copy(accruedInterest = bond.accruedInterest + coupon, ticksRemaining = 0L, status = "MATURED")
            } else {
                bond.copy(accruedInterest = bond.accruedInterest + coupon, ticksRemaining = remaining)
            }
        }

        // 6. Loans Interest Accrual
        var autoLoanPayment = 0.0
        val nextLoans = loans.map { loan ->
            if (loan.status != "ACTIVE" && loan.status != "RESTRUCTURED") return@map loan
            val interest = loan.remainingBalance * ((loan.interestRate + cbRate * 0.25) / 240.0) * cappedTicks
            val installment = min(loan.remainingBalance + interest, (loan.principal / 60.0) * cappedTicks)
            autoLoanPayment += installment
            val remaining = (loan.remainingBalance + interest - installment).coerceAtLeast(0.0)
            loan.copy(
                remainingBalance = remaining,
                status = if (remaining <= 0.01) "PAID" else loan.status
            )
        }

        // 7. Physical Assets Yield & Maintenance
        var assetNetYield = 0.0
        val nextAssets = assets.map { asset ->
            val gross = asset.yieldPerTick * (asset.conditionPct / 100.0) * cappedTicks
            val maint = asset.maintenancePerTick * cappedTicks
            val propertyTax = (asset.currentValue * 0.00015) * cappedTicks
            totalTaxes += propertyTax
            assetNetYield += (gross - maint - propertyTax)
            totalDividendsAndYield += gross
            val nextCond = (asset.conditionPct - (cappedTicks / 8L)).coerceIn(35L, 100L)
            asset.copy(conditionPct = nextCond)
        }

        // 8. Trade & Logistics Contracts Transit Progression
        var contractPayouts = 0.0
        val nextContracts = contracts.map { contract ->
            if (contract.status != "IN_TRANSIT") return@map contract
            val rem = (contract.ticksRemaining - cappedTicks).coerceAtLeast(0L)
            if (rem == 0L) {
                deliveredCount++
                contractPayouts += contract.contractValue * 1.18
                contract.copy(ticksRemaining = 0L, status = "DELIVERED")
            } else {
                contract.copy(ticksRemaining = rem)
            }
        }

        // 9. Derivatives Mark-to-Market & Expiry Settlement
        var derivCashSettled = 0.0
        val nextDerivatives = derivatives.map { pos ->
            if (pos.status != "OPEN") return@map pos
            val spot = quotePriceLookup(pos.underlyingSymbol) ?: pos.entryPrice
            val rawPnl = when (pos.contractType) {
                "CALL_OPTION" -> max(0.0, spot - pos.strikePrice) * pos.notionalUnits
                "PUT_OPTION" -> max(0.0, pos.strikePrice - spot) * pos.notionalUnits
                else -> {
                    val diff = if (pos.direction == "LONG") spot - pos.entryPrice else pos.entryPrice - spot
                    diff * pos.notionalUnits
                }
            }
            val rem = (pos.ticksToExpiry - cappedTicks).coerceAtLeast(0L)
            if (rem == 0L) {
                val payout = (pos.marginLocked + rawPnl).coerceAtLeast(0.0)
                derivCashSettled += payout
                pos.copy(ticksToExpiry = 0L, status = "SETTLED", realizedPnl = rawPnl)
            } else {
                pos.copy(ticksToExpiry = rem, realizedPnl = rawPnl)
            }
        }

        // 10. Crypto Mining Rewards
        if (profile.miningHashRate > 0L) {
            totalMiningReward = (profile.miningHashRate * 0.85) * cappedTicks
        }

        // 11. Personal Life Needs (Gentle decay, never age-restricted!)
        val nextHunger = (profile.hunger - (cappedTicks / 3L).coerceAtLeast(1L)).coerceIn(15L, 100L)
        val nextEnergy = (profile.energy - (cappedTicks / 4L).coerceAtLeast(1L)).coerceIn(15L, 100L)
        val healthDelta = if (nextHunger < 25L || nextEnergy < 25L) -1L else 0L
        val nextHealth = (profile.health + healthDelta).coerceIn(20L, 100L)

        // 12. Net Cash & Net Worth Reconciliation
        val cashDelta = netSalary + totalDividendsAndYield + assetNetYield + maturedBondsCash +
            contractPayouts + derivCashSettled + totalMiningReward - autoLoanPayment

        val updatedCash = (profile.cashBalance + cashDelta).coerceAtLeast(0.0)
        val totalBankBal = nextAccounts.sumOf { it.balance }
        val totalHoldingsVal = holdings.sumOf { it.quantity * (quotePriceLookup(it.symbol) ?: it.currentPrice) }
        val totalBizVal = nextBusinesses.sumOf { it.valuation + it.cashReserve - it.debtAmount }
        val totalAssetsVal = nextAssets.sumOf { it.currentValue }
        val totalBondsVal = nextBonds.filter { it.status == "ACTIVE" }.sumOf { it.principal + it.accruedInterest }
        val totalDebt = nextLoans.filter { it.status == "ACTIVE" || it.status == "RESTRUCTURED" }.sumOf { it.remainingBalance }
        val nextNetWorth = updatedCash + totalBankBal + totalHoldingsVal + totalBizVal + totalAssetsVal + totalBondsVal - totalDebt

        val nextTitle = when {
            nextNetWorth >= 50_000_000.0 -> "Global Sovereign"
            nextNetWorth >= 5_000_000.0 -> "Titan"
            nextNetWorth >= 500_000.0 -> "Magnate"
            nextNetWorth >= 100_000.0 -> "Executive"
            nextBusinesses.isNotEmpty() -> "Founder"
            else -> "Citizen"
        }

        val updatedProfile = profile.copy(
            empireTitle = nextTitle,
            cashBalance = updatedCash,
            bankBalance = totalBankBal,
            netWorth = nextNetWorth,
            monthlyIncome = (netSalary + totalDividendsAndYield + max(0.0, totalBusinessNet)) / max(1L, cappedTicks) * 30.0,
            health = nextHealth,
            energy = nextEnergy,
            hunger = nextHunger,
            bankrupt = updatedCash <= 0.0 && nextNetWorth < -5000.0,
            totalTicksSimulated = profile.totalTicksSimulated + cappedTicks
        )

        val notable = activeEvents.firstOrNull()?.title ?: "Global markets operating steadily."
        val summary = OfflineReportSummary(
            ticksProcessed = cappedTicks,
            elapsedMinutes = elapsedMinutes,
            salaryEarned = netSalary,
            businessNetProfit = totalBusinessNet,
            dividendsAndYield = totalDividendsAndYield,
            taxesAssessed = totalTaxes,
            miningRewardsValue = totalMiningReward,
            contractsDelivered = deliveredCount,
            notableEvent = notable
        )

        return TickOutcome(
            updatedProfile = updatedProfile,
            updatedBusinesses = nextBusinesses,
            updatedAccounts = nextAccounts,
            updatedBonds = nextBonds,
            updatedLoans = nextLoans,
            updatedAssets = nextAssets,
            updatedContracts = nextContracts,
            updatedDerivatives = nextDerivatives,
            summary = summary
        )
    }

    fun generateRandomWorldEvent(seed: Long, countries: List<WorldCountry>): WorldEvent {
        val rng = Random(seed)
        val (title, category, industry) = eventTemplates[rng.nextInt(eventTemplates.size)]
        val isPositive = category in listOf("TECH_BREAKTHROUGH", "RESOURCE_DISCOVERY", "INDUSTRIAL_BOOM")
        val severity = rng.nextLong(2L, 5L)
        val priceMult = if (isPositive) rng.nextDouble(1.04, 1.18) else rng.nextDouble(0.84, 1.12)
        val growth = if (isPositive) rng.nextDouble(0.015, 0.05) else rng.nextDouble(-0.05, -0.01)
        val scope = if (rng.nextBoolean()) "GLOBAL" else "NATIONAL"
        val country = if (scope == "NATIONAL" && countries.isNotEmpty()) countries[rng.nextInt(countries.size)] else null

        return WorldEvent(
            id = "evt_${seed}_${rng.nextInt(1000, 9999)}",
            title = if (country != null) "${country.name}: $title" else title,
            description = "Impacts $industry across ${country?.name ?: "global supply chains"} (Severity $severity/5).",
            category = category,
            scope = scope,
            countryId = country?.id ?: "",
            affectedIndustry = industry,
            severity = severity,
            priceMultiplier = priceMult,
            growthImpact = growth,
            durationTicks = rng.nextLong(8L, 20L),
            active = true
        )
    }
}
