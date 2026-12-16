package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Founder",
    val empireTitle: String = "Citizen",
    val countryId: String = "usa",
    val cityId: String = "New York",
    val currencyCode: String = "USD",
    val cashBalance: Double = 10000.0,
    val bankBalance: Double = 5000.0,
    val netWorth: Double = 15000.0,
    val monthlyIncome: Double = 0.0,
    val occupation: String = "Independent Analyst",
    val employerId: String = "",
    val employerName: String = "Self-Employed",
    val salary: Double = 0.0,
    val educationLevel: String = "Bachelor",
    val specialization: String = "Finance",
    val skillFinance: Long = 15L,
    val skillManagement: Long = 12L,
    val skillTrade: Long = 10L,
    val skillPolitics: Long = 5L,
    val health: Long = 95L,
    val energy: Long = 95L,
    val hunger: Long = 90L,
    val reputation: Long = 100L,
    val creditScore: Long = 700L,
    val politicalRole: String = "Citizen",
    val governedCountryId: String = "",
    val bankrupt: Boolean = false,
    val miningHashRate: Long = 0L,
    val achievementsCount: Long = 1L,
    val totalTicksSimulated: Long = 0L,
    @ServerTimestamp val lastSimulatedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BankAccountRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bankId: String = "",
    val bankName: String = "",
    val accountType: String = "PERSONAL",
    val currencyCode: String = "USD",
    val balance: Double = 0.0,
    val interestRate: Double = 0.03,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlayerBusiness(
    @DocumentId val id: String = "",
    val userId: String = "",
    val publicCompanyId: String = "",
    val name: String = "",
    val industry: String = "Retail",
    val countryId: String = "usa",
    val cityId: String = "New York",
    val cashReserve: Double = 0.0,
    val revenuePerTick: Double = 0.0,
    val expensesPerTick: Double = 0.0,
    val inventoryUnits: Long = 0L,
    val warehouseCapacity: Long = 200L,
    val branchesCount: Long = 1L,
    val employeesCount: Long = 2L,
    val avgSalary: Double = 320.0,
    val debtAmount: Double = 0.0,
    val valuation: Double = 0.0,
    val creditRating: String = "A",
    val status: String = "ACTIVE",
    val publiclyTraded: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PortfolioHolding(
    @DocumentId val id: String = "",
    val userId: String = "",
    val assetClass: String = "STOCK",
    val symbol: String = "",
    val name: String = "",
    val quantity: Double = 0.0,
    val avgCost: Double = 0.0,
    val currentPrice: Double = 0.0,
    val dividendYield: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BondPosition(
    @DocumentId val id: String = "",
    val userId: String = "",
    val issuerName: String = "",
    val bondType: String = "GOVERNMENT",
    val principal: Double = 1000.0,
    val couponRate: Double = 0.045,
    val accruedInterest: Double = 0.0,
    val ticksRemaining: Long = 24L,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DerivativePosition(
    @DocumentId val id: String = "",
    val userId: String = "",
    val underlyingSymbol: String = "",
    val contractType: String = "FUTURE",
    val direction: String = "LONG",
    val strikePrice: Double = 100.0,
    val entryPrice: Double = 100.0,
    val notionalUnits: Double = 1.0,
    val marginLocked: Double = 100.0,
    val ticksToExpiry: Long = 12L,
    val status: String = "OPEN",
    val realizedPnl: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LoanRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val lenderName: String = "",
    val loanType: String = "PERSONAL",
    val principal: Double = 1000.0,
    val remainingBalance: Double = 1000.0,
    val interestRate: Double = 0.06,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PhysicalAsset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val category: String = "BUILDING",
    val name: String = "",
    val countryId: String = "usa",
    val purchaseValue: Double = 1000.0,
    val currentValue: Double = 1000.0,
    val maintenancePerTick: Double = 10.0,
    val yieldPerTick: Double = 25.0,
    val conditionPct: Long = 100L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TradeContract(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val commodity: String = "",
    val transportMode: String = "SHIPPING",
    val originCountry: String = "usa",
    val destCountry: String = "germany",
    val units: Long = 10L,
    val contractValue: Double = 1000.0,
    val tariffPaid: Double = 0.0,
    val ticksRemaining: Long = 3L,
    val status: String = "IN_TRANSIT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val idempotencyKey: String = "",
    val category: String = "TRADE",
    val description: String = "",
    val amount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val balanceAfter: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TaxRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val taxType: String = "INCOME",
    val countryId: String = "usa",
    val taxableAmount: Double = 0.0,
    val taxPaid: Double = 0.0,
    val exemptionApplied: Double = 0.0,
    val auditStatus: String = "COMPLIANT",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SocialRelationship(
    @DocumentId val id: String = "",
    val userId: String = "",
    val personName: String = "",
    val relationType: String = "MENTOR",
    val trustLevel: Long = 60L,
    val supportBonus: Double = 0.02,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roleTitle: String = "",
    val companyName: String = "",
    val countryId: String = "usa",
    val salary: Double = 0.0,
    val status: String = "CURRENT",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EmpireNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "ECONOMY",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorldCountry(
    @DocumentId val id: String = "",
    val name: String = "",
    val code: String = "US",
    val capital: String = "",
    val currencyCode: String = "USD",
    val fxToUsd: Double = 1.0,
    val populationMillions: Double = 50.0,
    val gdpBillions: Double = 1000.0,
    val inflationRate: Double = 0.025,
    val centralBankRate: Double = 0.045,
    val incomeTaxRate: Double = 0.20,
    val corporateTaxRate: Double = 0.21,
    val salesTaxRate: Double = 0.07,
    val importTariffRate: Double = 0.05,
    val exportTariffRate: Double = 0.02,
    val publicDebtBillions: Double = 500.0,
    val treasuryBalanceBillions: Double = 150.0,
    val infrastructureScore: Long = 80L,
    val portsCount: Long = 10L,
    val airportsCount: Long = 20L,
    val resources: List<String> = emptyList(),
    val industries: List<String> = emptyList(),
    val cities: List<String> = emptyList(),
    val tradeAgreementWith: List<String> = emptyList(),
    val governorUserId: String = "",
    val governorName: String = "NPC Coalition",
    val cabinetSummary: String = "",
    val activeLaw: String = "Balanced Fiscal Charter",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicCompany(
    @DocumentId val id: String = "",
    val ownerId: String = "npc_system",
    val name: String = "",
    val ticker: String = "",
    val industry: String = "Technology",
    val countryId: String = "usa",
    val cityId: String = "New York",
    val sharePrice: Double = 100.0,
    val totalShares: Long = 100000L,
    val availableShares: Long = 50000L,
    val dividendYield: Double = 0.02,
    val valuation: Double = 10000000.0,
    val revenuePerTick: Double = 50000.0,
    val profitMargin: Double = 0.18,
    val employeeCount: Long = 500L,
    val openJobsCount: Long = 10L,
    val salaryOffered: Double = 4200.0,
    val creditRating: String = "AA",
    val status: String = "ACTIVE",
    val publiclyTraded: Boolean = true,
    val npcControlled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TradeOffer(
    @DocumentId val id: String = "",
    val sellerId: String = "npc_system",
    val sellerName: String = "",
    val marketTier: String = "WHOLESALE",
    val commodity: String = "",
    val category: String = "RAW_MATERIAL",
    val countryId: String = "usa",
    val unitsAvailable: Long = 100L,
    val unitPrice: Double = 50.0,
    val tariffRate: Double = 0.04,
    val transportCost: Double = 120.0,
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FinancialInstitution(
    @DocumentId val id: String = "",
    val ownerId: String = "npc_system",
    val name: String = "",
    val institutionType: String = "COMMERCIAL_BANK",
    val countryId: String = "usa",
    val depositRate: Double = 0.04,
    val loanRate: Double = 0.075,
    val reserveRatio: Double = 0.15,
    val capitalBillions: Double = 120.0,
    val creditRating: String = "AA",
    val npcControlled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorldEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "INDUSTRIAL_BOOM",
    val scope: String = "GLOBAL",
    val countryId: String = "",
    val affectedIndustry: String = "All",
    val severity: Long = 2L,
    val priceMultiplier: Double = 1.05,
    val growthImpact: Double = 0.02,
    val durationTicks: Long = 10L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val empireTitle: String = "Citizen",
    val countryId: String = "usa",
    val netWorth: Double = 0.0,
    val monthlyIncome: Double = 0.0,
    val companyValue: Double = 0.0,
    val investmentReturnPct: Double = 0.0,
    val assetsValue: Double = 0.0,
    val creditScore: Long = 700L,
    val industrialOutput: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// Live In-Memory Market Quotes & Simulation Reports
data class CryptoQuote(
    val symbol: String,
    val name: String,
    val priceUsd: Double,
    val changePct: Double,
    val volatility: Double,
    val history: List<Double>
)

data class CommodityQuote(
    val id: String,
    val name: String,
    val unit: String,
    val category: String,
    val priceUsd: Double,
    val changePct: Double,
    val supplyIndex: Double,
    val demandIndex: Double,
    val history: List<Double>
)

data class MarketIndexQuote(
    val symbol: String,
    val name: String,
    val points: Double,
    val changePct: Double,
    val history: List<Double>
)

data class OfflineReportSummary(
    val ticksProcessed: Long,
    val elapsedMinutes: Long,
    val salaryEarned: Double,
    val businessNetProfit: Double,
    val dividendsAndYield: Double,
    val taxesAssessed: Double,
    val miningRewardsValue: Double,
    val contractsDelivered: Int,
    val notableEvent: String
)
