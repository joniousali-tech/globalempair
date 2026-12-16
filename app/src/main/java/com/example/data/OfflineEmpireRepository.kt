package com.example.data

import android.content.Context
import com.example.engine.SimulationEngine
import com.example.engine.WorldSeedCatalog
import com.example.model.BankAccountRecord
import com.example.model.BondPosition
import com.example.model.DerivativePosition
import com.example.model.EmpireNotification
import com.example.model.FinancialInstitution
import com.example.model.LeaderboardEntry
import com.example.model.LedgerEntry
import com.example.model.LoanRecord
import com.example.model.PhysicalAsset
import com.example.model.PlayerBusiness
import com.example.model.PlayerProfile
import com.example.model.PortfolioHolding
import com.example.model.PublicCompany
import com.example.model.SocialRelationship
import com.example.model.TaxRecord
import com.example.model.TradeContract
import com.example.model.TradeOffer
import com.example.model.WorkHistoryEntry
import com.example.model.WorldCountry
import com.example.model.WorldEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

/**
 * Local file-backed repository enabling complete offline play across every Global Empire module.
 */
class OfflineEmpireRepository(context: Context) {
    private val appContext = context.applicationContext
    private val saveFile = File(appContext.filesDir, SAVE_FILE_NAME)
    private val mutex = Mutex()

    private val _state = MutableStateFlow<OfflineEmpireState?>(null)
    val lastSimulatedEpochMillis: Long
        get() = _state.value?.lastSimulatedEpochMillis ?: System.currentTimeMillis()

    private val _profileState = MutableStateFlow<UiState<PlayerProfile?>>(UiState.Loading)
    val profileState: StateFlow<UiState<PlayerProfile?>> = _profileState.asStateFlow()

    private val _accounts = MutableStateFlow<List<BankAccountRecord>>(emptyList())
    val accounts: StateFlow<List<BankAccountRecord>> = _accounts.asStateFlow()

    private val _businesses = MutableStateFlow<List<PlayerBusiness>>(emptyList())
    val businesses: StateFlow<List<PlayerBusiness>> = _businesses.asStateFlow()

    private val _holdings = MutableStateFlow<List<PortfolioHolding>>(emptyList())
    val holdings: StateFlow<List<PortfolioHolding>> = _holdings.asStateFlow()

    private val _bonds = MutableStateFlow<List<BondPosition>>(emptyList())
    val bonds: StateFlow<List<BondPosition>> = _bonds.asStateFlow()

    private val _derivatives = MutableStateFlow<List<DerivativePosition>>(emptyList())
    val derivatives: StateFlow<List<DerivativePosition>> = _derivatives.asStateFlow()

    private val _loans = MutableStateFlow<List<LoanRecord>>(emptyList())
    val loans: StateFlow<List<LoanRecord>> = _loans.asStateFlow()

    private val _assets = MutableStateFlow<List<PhysicalAsset>>(emptyList())
    val assets: StateFlow<List<PhysicalAsset>> = _assets.asStateFlow()

    private val _contracts = MutableStateFlow<List<TradeContract>>(emptyList())
    val contracts: StateFlow<List<TradeContract>> = _contracts.asStateFlow()

    private val _ledger = MutableStateFlow<List<LedgerEntry>>(emptyList())
    val ledger: StateFlow<List<LedgerEntry>> = _ledger.asStateFlow()

    private val _taxRecords = MutableStateFlow<List<TaxRecord>>(emptyList())
    val taxRecords: StateFlow<List<TaxRecord>> = _taxRecords.asStateFlow()

    private val _relationships = MutableStateFlow<List<SocialRelationship>>(emptyList())
    val relationships: StateFlow<List<SocialRelationship>> = _relationships.asStateFlow()

    private val _workHistory = MutableStateFlow<List<WorkHistoryEntry>>(emptyList())
    val workHistory: StateFlow<List<WorkHistoryEntry>> = _workHistory.asStateFlow()

    private val _notifications = MutableStateFlow<List<EmpireNotification>>(emptyList())
    val notifications: StateFlow<List<EmpireNotification>> = _notifications.asStateFlow()

    private val _countries = MutableStateFlow<List<WorldCountry>>(emptyList())
    val countries: StateFlow<List<WorldCountry>> = _countries.asStateFlow()

    private val _companies = MutableStateFlow<List<PublicCompany>>(emptyList())
    val companies: StateFlow<List<PublicCompany>> = _companies.asStateFlow()

    private val _banks = MutableStateFlow<List<FinancialInstitution>>(emptyList())
    val banks: StateFlow<List<FinancialInstitution>> = _banks.asStateFlow()

    private val _tradeOffers = MutableStateFlow<List<TradeOffer>>(emptyList())
    val tradeOffers: StateFlow<List<TradeOffer>> = _tradeOffers.asStateFlow()

    private val _worldEvents = MutableStateFlow<List<WorldEvent>>(emptyList())
    val worldEvents: StateFlow<List<WorldEvent>> = _worldEvents.asStateFlow()

    private val _leaderboard = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val leaderboard: StateFlow<List<LeaderboardEntry>> = _leaderboard.asStateFlow()

    suspend fun ensureSeeded(displayName: String = "Offline Commander"): Result<Unit> = mutex.withLock {
        runCatching {
            val loaded = withContext(Dispatchers.IO) {
                if (saveFile.exists()) {
                    OfflineEmpireJsonSerializer.fromJson(saveFile.readText())
                } else {
                    null
                }
            }
            val initial = loaded ?: createGenesisState(displayName)
            publishAndPersist(initial)
        }
    }

    internal suspend fun updateState(transform: (OfflineEmpireState) -> OfflineEmpireState): Result<Unit> =
        mutex.withLock {
            try {
                val cur = _state.value ?: createGenesisState("Offline Commander")
                val next = transform(cur)
                publishAndPersist(next)
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private suspend fun publishAndPersist(next: OfflineEmpireState) {
        _state.value = next
        _profileState.value = UiState.Success(next.profile)
        _accounts.value = next.accounts
        _businesses.value = next.businesses
        _holdings.value = next.holdings
        _bonds.value = next.bonds
        _derivatives.value = next.derivatives
        _loans.value = next.loans
        _assets.value = next.assets
        _contracts.value = next.contracts
        _ledger.value = next.ledger.take(60)
        _taxRecords.value = next.taxRecords.take(40)
        _relationships.value = next.relationships
        _workHistory.value = next.workHistory
        _notifications.value = next.notifications.take(40)
        _countries.value = next.countries
        _companies.value = next.companies
        _banks.value = next.banks
        _tradeOffers.value = next.tradeOffers
        _worldEvents.value = next.worldEvents.take(20)
        _leaderboard.value = next.leaderboard.sortedByDescending { it.netWorth }

        withContext(Dispatchers.IO) {
            saveFile.parentFile?.mkdirs()
            saveFile.writeText(OfflineEmpireJsonSerializer.toJson(next))
        }
    }

    suspend fun commitSimulationOutcome(
        outcome: SimulationEngine.TickOutcome,
        notifyOfflineReport: Boolean
    ): Result<Unit> = updateState { cur ->
        val p = outcome.updatedProfile
        val updatedAccounts = cur.accounts.map { a ->
            outcome.updatedAccounts.firstOrNull { it.id == a.id } ?: a
        }
        val updatedBusinesses = cur.businesses.map { b ->
            outcome.updatedBusinesses.firstOrNull { it.id == b.id } ?: b
        }
        val updatedBonds = cur.bonds.map { b ->
            outcome.updatedBonds.firstOrNull { it.id == b.id } ?: b
        }
        val updatedLoans = cur.loans.map { l ->
            outcome.updatedLoans.firstOrNull { it.id == l.id } ?: l
        }
        val updatedAssets = cur.assets.map { a ->
            outcome.updatedAssets.firstOrNull { it.id == a.id } ?: a
        }
        val updatedContracts = cur.contracts.map { c ->
            outcome.updatedContracts.firstOrNull { it.id == c.id } ?: c
        }
        val updatedDerivatives = cur.derivatives.map { d ->
            outcome.updatedDerivatives.firstOrNull { it.id == d.id } ?: d
        }

        val nextTaxes = if (outcome.summary.taxesAssessed > 1.0) {
            listOf(
                TaxRecord(
                    id = "tax_${UUID.randomUUID()}",
                    userId = OFFLINE_UID,
                    taxType = "CORPORATE",
                    countryId = p.countryId,
                    taxableAmount = outcome.summary.taxesAssessed * 4.0,
                    taxPaid = outcome.summary.taxesAssessed,
                    exemptionApplied = 0.0,
                    auditStatus = "COMPLIANT"
                )
            ) + cur.taxRecords
        } else cur.taxRecords

        val nextNotifs = if (notifyOfflineReport) {
            val s = outcome.summary
            listOf(
                EmpireNotification(
                    id = "notif_${UUID.randomUUID()}",
                    userId = OFFLINE_UID,
                    title = "Offline Operations Report (${s.ticksProcessed} Cycles)",
                    message = String.format(
                        Locale.US,
                        "Salary +$%d, Business +$%d, Yield +$%d, Taxes -$%d",
                        s.salaryEarned.toLong(),
                        s.businessNetProfit.toLong(),
                        s.dividendsAndYield.toLong(),
                        s.taxesAssessed.toLong()
                    ).take(240),
                    category = "OFFLINE_REPORT",
                    readFlag = false
                )
            ) + cur.notifications
        } else cur.notifications

        val totalBizVal = updatedBusinesses.sumOf { it.valuation }
        val totalAssetsVal = updatedAssets.sumOf { it.currentValue }
        val totalOutput = updatedBusinesses.sumOf { it.employeesCount * 10L }
        val playerLb = LeaderboardEntry(
            id = OFFLINE_UID,
            userId = OFFLINE_UID,
            displayName = p.displayName,
            empireTitle = p.empireTitle,
            countryId = p.countryId,
            netWorth = p.netWorth,
            monthlyIncome = p.monthlyIncome,
            companyValue = totalBizVal,
            investmentReturnPct = ((p.netWorth - 25000.0) / 250.0).coerceIn(-99.0, 9999.0),
            assetsValue = totalAssetsVal,
            creditScore = p.creditScore,
            industrialOutput = totalOutput
        )
        val nextLb = (cur.leaderboard.filterNot { it.userId == OFFLINE_UID } + playerLb)
            .sortedByDescending { it.netWorth }

        cur.copy(
            lastSimulatedEpochMillis = System.currentTimeMillis(),
            profile = p,
            accounts = updatedAccounts,
            businesses = updatedBusinesses,
            bonds = updatedBonds,
            loans = updatedLoans,
            assets = updatedAssets,
            contracts = updatedContracts,
            derivatives = updatedDerivatives,
            taxRecords = nextTaxes.take(40),
            notifications = nextNotifs.take(40),
            leaderboard = nextLb
        )
    }

    suspend fun persistWorldEvent(event: WorldEvent): Result<Unit> = updateState { cur ->
        val updated = (listOf(event) + cur.worldEvents.filterNot { it.id == event.id }).take(20)
        cur.copy(worldEvents = updated)
    }

    private fun createGenesisState(displayName: String): OfflineEmpireState {
        val safeName = displayName.trim().ifBlank { "Offline Commander" }.take(40)
        val profile = PlayerProfile(
            id = OFFLINE_UID,
            userId = OFFLINE_UID,
            displayName = safeName,
            empireTitle = "Citizen",
            countryId = "usa",
            cityId = "New York",
            currencyCode = "USD",
            cashBalance = 15000.0,
            bankBalance = 10000.0,
            netWorth = 25000.0,
            monthlyIncome = 0.0,
            occupation = "Independent Strategist",
            employerId = "",
            employerName = "Self-Employed",
            salary = 0.0,
            educationLevel = "Bachelor of Commerce",
            specialization = "Finance",
            skillFinance = 18L,
            skillManagement = 14L,
            skillTrade = 12L,
            skillPolitics = 8L,
            health = 96L,
            energy = 96L,
            hunger = 92L,
            reputation = 120L,
            creditScore = 720L,
            politicalRole = "Citizen",
            governedCountryId = "",
            bankrupt = false,
            miningHashRate = 0L,
            achievementsCount = 1L,
            totalTicksSimulated = 0L
        )
        val initialAccount = BankAccountRecord(
            id = "acc_primary",
            userId = OFFLINE_UID,
            bankId = "bank_helvetia",
            bankName = "Helvetia Private Bank",
            accountType = "PERSONAL",
            currencyCode = "USD",
            balance = 10000.0,
            interestRate = 0.038,
            active = true
        )
        val initialRel = SocialRelationship(
            id = "rel_mentor",
            userId = OFFLINE_UID,
            personName = "Evelyn Vance",
            relationType = "MENTOR",
            trustLevel = 78L,
            supportBonus = 0.03
        )
        val initialLedger = LedgerEntry(
            id = "tx_genesis",
            userId = OFFLINE_UID,
            idempotencyKey = "genesis_$OFFLINE_UID",
            category = "GENESIS",
            description = "Initial Sovereign Capital Allocation (Offline)",
            amount = 25000.0,
            taxAmount = 0.0,
            balanceAfter = 15000.0
        )
        val lbEntries = listOf(
            LeaderboardEntry(
                id = OFFLINE_UID, userId = OFFLINE_UID, displayName = safeName,
                empireTitle = "Citizen", countryId = "usa", netWorth = 25000.0,
                monthlyIncome = 0.0, creditScore = 720L
            ),
            LeaderboardEntry(
                id = "npc_sterling", userId = "npc_sterling", displayName = "Arthur Sterling",
                empireTitle = "Global Sovereign", countryId = "uk", netWorth = 14200000.0,
                monthlyIncome = 340000.0, companyValue = 8200000.0, investmentReturnPct = 420.5,
                assetsValue = 4500000.0, creditScore = 840L, industrialOutput = 1850L
            ),
            LeaderboardEntry(
                id = "npc_sato", userId = "npc_sato", displayName = "Kenji Sato",
                empireTitle = "Titan", countryId = "japan", netWorth = 4850000.0,
                monthlyIncome = 125000.0, companyValue = 3100000.0, investmentReturnPct = 188.0,
                assetsValue = 1250000.0, creditScore = 815L, industrialOutput = 940L
            ),
            LeaderboardEntry(
                id = "npc_weber", userId = "npc_weber", displayName = "Klara Weber",
                empireTitle = "Tycoon", countryId = "germany", netWorth = 1150000.0,
                monthlyIncome = 38000.0, companyValue = 760000.0, investmentReturnPct = 84.2,
                assetsValue = 280000.0, creditScore = 795L, industrialOutput = 420L
            )
        )
        return OfflineEmpireState(
            lastSimulatedEpochMillis = System.currentTimeMillis(),
            profile = profile,
            accounts = listOf(initialAccount),
            relationships = listOf(initialRel),
            ledger = listOf(initialLedger),
            countries = WorldSeedCatalog.seedCountries().values.toList(),
            companies = WorldSeedCatalog.seedCompanies().values.toList(),
            banks = WorldSeedCatalog.seedBanks().values.toList(),
            tradeOffers = WorldSeedCatalog.seedTradeOffers().values.toList(),
            worldEvents = WorldSeedCatalog.seedWorldEvents().values.toList(),
            leaderboard = lbEntries.sortedByDescending { it.netWorth }
        )
    }

    companion object {
        const val OFFLINE_UID = "offline_local"
        private const val SAVE_FILE_NAME = "offline_empire_state_v1.json"
    }
}
