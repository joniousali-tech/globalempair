package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.EmpireBankingAndAssetsRepository
import com.example.data.EmpireBusinessAndPoliticsRepository
import com.example.data.EmpireMarketRepository
import com.example.data.EmpireReadRepository
import com.example.data.OfflineEmpireActions
import com.example.data.OfflineEmpireRepository
import com.example.data.UiState
import com.example.engine.SimulationEngine
import com.example.engine.WorldSeedCatalog
import com.example.model.BankAccountRecord
import com.example.model.BondPosition
import com.example.model.CommodityQuote
import com.example.model.CryptoQuote
import com.example.model.DerivativePosition
import com.example.model.EmpireNotification
import com.example.model.FinancialInstitution
import com.example.model.LeaderboardEntry
import com.example.model.LedgerEntry
import com.example.model.LoanRecord
import com.example.model.MarketIndexQuote
import com.example.model.OfflineReportSummary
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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

data class EmpireSnackbarMessage(
    val text: String,
    val isError: Boolean = false
)

class GlobalEmpireViewModel(
    private val readRepo: EmpireReadRepository? = null,
    private val marketRepo: EmpireMarketRepository? = null,
    private val bankRepo: EmpireBankingAndAssetsRepository? = null,
    private val bizRepo: EmpireBusinessAndPoliticsRepository? = null,
    private val currentUserId: String,
    private val initialDisplayName: String,
    private val auth: FirebaseAuth = Firebase.auth,
    val isOfflineMode: Boolean = false,
    private val offlineRepo: OfflineEmpireRepository? = null
) : ViewModel() {

    private val offlineActions: OfflineEmpireActions? = offlineRepo?.let { OfflineEmpireActions(it) }

    private fun <T> Flow<T>.toUiStateFlow(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = UiState.Loading
            )

    private fun <T> Flow<List<T>>.toListFlow(label: String, eager: Boolean = false): StateFlow<List<T>> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing $label list", firestoreError ?: error)
            emit(emptyList())
        }.stateIn(
            scope = viewModelScope,
            started = if (eager) SharingStarted.Eagerly else SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private inline fun <T> observeOnlineList(
        label: String,
        eager: Boolean = false,
        offlineFlow: OfflineEmpireRepository.() -> StateFlow<List<T>>,
        onlineFlow: EmpireReadRepository.() -> Flow<List<T>>
    ): StateFlow<List<T>> = if (isOfflineMode && offlineRepo != null) {
        offlineRepo.offlineFlow()
    } else {
        readRepo?.onlineFlow()?.toListFlow(label, eager) ?: MutableStateFlow(emptyList())
    }

    val profileState: StateFlow<UiState<PlayerProfile?>> =
        if (isOfflineMode && offlineRepo != null) {
            offlineRepo.profileState
        } else {
            readRepo?.observePlayerProfile(currentUserId)?.toUiStateFlow("profile")
                ?: MutableStateFlow(UiState.Error("Repository unavailable"))
        }

    val accounts: StateFlow<List<BankAccountRecord>> =
        observeOnlineList("accounts", true, { accounts }, { observeAccounts(currentUserId) })
    val businesses: StateFlow<List<PlayerBusiness>> =
        observeOnlineList("businesses", true, { businesses }, { observeBusinesses(currentUserId) })
    val holdings: StateFlow<List<PortfolioHolding>> =
        observeOnlineList("holdings", true, { holdings }, { observeHoldings(currentUserId) })
    val bonds: StateFlow<List<BondPosition>> =
        observeOnlineList("bonds", true, { bonds }, { observeBonds(currentUserId) })
    val derivatives: StateFlow<List<DerivativePosition>> =
        observeOnlineList("derivatives", true, { derivatives }, { observeDerivatives(currentUserId) })
    val loans: StateFlow<List<LoanRecord>> =
        observeOnlineList("loans", true, { loans }, { observeLoans(currentUserId) })
    val assets: StateFlow<List<PhysicalAsset>> =
        observeOnlineList("assets", true, { assets }, { observeAssets(currentUserId) })
    val contracts: StateFlow<List<TradeContract>> =
        observeOnlineList("contracts", true, { contracts }, { observeContracts(currentUserId) })
    val ledger: StateFlow<List<LedgerEntry>> =
        observeOnlineList("ledger", false, { ledger }, { observeLedger(currentUserId) })
    val taxRecords: StateFlow<List<TaxRecord>> =
        observeOnlineList("taxRecords", false, { taxRecords }, { observeTaxRecords(currentUserId) })
    val relationships: StateFlow<List<SocialRelationship>> =
        observeOnlineList("relationships", false, { relationships }, { observeRelationships(currentUserId) })
    val workHistory: StateFlow<List<WorkHistoryEntry>> =
        observeOnlineList("workHistory", false, { workHistory }, { observeWorkHistory(currentUserId) })
    val notifications: StateFlow<List<EmpireNotification>> =
        observeOnlineList("notifications", false, { notifications }, { observeNotifications(currentUserId) })

    val countries: StateFlow<List<WorldCountry>> =
        observeOnlineList("countries", true, { countries }, { observeCountries() })
    val companies: StateFlow<List<PublicCompany>> =
        observeOnlineList("companies", true, { companies }, { observeCompanies() })
    val banks: StateFlow<List<FinancialInstitution>> =
        observeOnlineList("banks", false, { banks }, { observeBanks() })
    val tradeOffers: StateFlow<List<TradeOffer>> =
        observeOnlineList("tradeOffers", false, { tradeOffers }, { observeTradeOffers() })
    val worldEvents: StateFlow<List<WorldEvent>> =
        observeOnlineList("worldEvents", true, { worldEvents }, { observeWorldEvents() })
    val leaderboard: StateFlow<List<LeaderboardEntry>> =
        observeOnlineList("leaderboard", false, { leaderboard }, { observeLeaderboard() })

    private val _cryptos = MutableStateFlow(WorldSeedCatalog.initialCryptos())
    val cryptos: StateFlow<List<CryptoQuote>> = _cryptos.asStateFlow()

    private val _commodities = MutableStateFlow(WorldSeedCatalog.initialCommodities())
    val commodities: StateFlow<List<CommodityQuote>> = _commodities.asStateFlow()

    private val _indices = MutableStateFlow(WorldSeedCatalog.initialIndices())
    val indices: StateFlow<List<MarketIndexQuote>> = _indices.asStateFlow()

    private val _offlineReport = MutableStateFlow<OfflineReportSummary?>(null)
    val offlineReport: StateFlow<OfflineReportSummary?> = _offlineReport.asStateFlow()

    private val _actionBusy = MutableStateFlow(false)
    val actionBusy: StateFlow<Boolean> = _actionBusy.asStateFlow()

    private val _feedback = MutableStateFlow<EmpireSnackbarMessage?>(null)
    val feedback: StateFlow<EmpireSnackbarMessage?> = _feedback.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)
    val initError: StateFlow<String?> = _initError.asStateFlow()

    private var offlineProcessedOnce = false
    private var tickCounter = 0L
    @Volatile
    private var sessionActive = true

    init {
        bootstrapAndRunSimulationLoop()
    }

    fun onSessionAttached() {
        sessionActive = true
        if (_initError.value != null) {
            retryInitialization()
        }
    }

    fun onSessionDetached() {
        sessionActive = false
    }

    private fun isSignedInSession(): Boolean =
        sessionActive && (isOfflineMode || auth.currentUser?.uid == currentUserId)

    fun clearFeedback() {
        _feedback.value = null
    }

    fun dismissOfflineReport() {
        _offlineReport.value = null
    }

    fun retryInitialization() {
        _initError.value = null
        viewModelScope.launch {
            if (seedWithRetry()) {
                val prof = (profileState.value as? UiState.Success)?.data
                if (prof != null && !offlineProcessedOnce) {
                    offlineProcessedOnce = true
                    processAuthoritativeOfflineProgression(prof)
                }
            }
        }
    }

    private suspend fun seedWithRetry(): Boolean {
        if (!isSignedInSession()) return false
        if (isOfflineMode && offlineRepo != null) {
            val res = offlineRepo.ensureSeeded(initialDisplayName)
            if (res.isSuccess) {
                _initError.value = null
                return true
            }
            val msg = res.exceptionOrNull()?.localizedMessage ?: "Failed to load local offline storage."
            _initError.value = msg
            emitError(msg)
            return false
        }

        val repo = readRepo ?: return false
        var lastError: Throwable? = null
        repeat(3) { attempt ->
            if (!isSignedInSession()) return false
            val res = runCatching {
                withTimeout(12_000L) {
                    repo.ensureWorldAndPlayerSeeded(initialDisplayName)
                }
            }.getOrElse { Result.failure(it) }
            if (res.isSuccess) {
                _initError.value = null
                return true
            }
            lastError = res.exceptionOrNull()
            if (attempt < 2) {
                delay(1200L * (attempt + 1))
            }
        }
        val msg = lastError?.localizedMessage
            ?: "Connection timeout reaching Global Empire servers. Check VPN or 1.1.1.1 DNS."
        _initError.value = msg
        emitError(msg)
        return false
    }

    private fun bootstrapAndRunSimulationLoop() {
        viewModelScope.launch {
            val seeded = seedWithRetry()
            if (seeded && isSignedInSession()) {
                val initialProfile = (profileState.value as? UiState.Success)?.data
                    ?: if (!isOfflineMode && readRepo != null) {
                        withTimeoutOrNull(8_000L) {
                            readRepo.observePlayerProfile(currentUserId).firstOrNull { it != null }
                        }
                    } else null
                if (initialProfile != null && !offlineProcessedOnce) {
                    offlineProcessedOnce = true
                    processAuthoritativeOfflineProgression(initialProfile)
                }
            }

            // Live exchange & economic ticker every 10s (updates market quotes live even offline)
            while (true) {
                delay(10_000L)
                if (!sessionActive) continue
                tickCounter++
                val seed = System.currentTimeMillis() + tickCounter
                val events = worldEvents.value
                val (nextCryptos, nextComm, nextIdx) = SimulationEngine.simulateMarketQuotes(
                    _cryptos.value,
                    _commodities.value,
                    _indices.value,
                    events,
                    seed
                )
                _cryptos.value = nextCryptos
                _commodities.value = nextComm
                _indices.value = nextIdx

                if (isSignedInSession() && (profileState.value as? UiState.Success)?.data != null) {
                    if (tickCounter % 4L == 0L) {
                        runLiveSimulationCycle(ticks = 1L, showOfflineDialog = false)
                    }

                    if (tickCounter % 10L == 0L && events.count { it.active } < 3 && countries.value.isNotEmpty()) {
                        val newEvent = SimulationEngine.generateRandomWorldEvent(seed, countries.value)
                        if (isOfflineMode && offlineRepo != null) {
                            offlineRepo.persistWorldEvent(newEvent)
                        } else {
                            bizRepo?.persistWorldEvent(newEvent)
                        }
                    }
                }
            }
        }
    }

    private suspend fun processAuthoritativeOfflineProgression(profile: PlayerProfile) {
        val elapsedSeconds: Long = if (isOfflineMode && offlineRepo != null) {
            val lastMs = offlineRepo.lastSimulatedEpochMillis
            ((System.currentTimeMillis() - lastMs) / 1000L).coerceIn(0L, 7L * 24L * 3600L)
        } else {
            val lastSim = profile.lastSimulatedAt ?: return
            val serverNowResult = bizRepo?.fetchAuthoritativeServerTime() ?: return
            val serverNow = serverNowResult.getOrNull() ?: return
            (serverNow.seconds - lastSim.seconds).coerceIn(0L, 7L * 24L * 3600L)
        }
        if (elapsedSeconds >= 45L) {
            val ticks = (elapsedSeconds / 30L).coerceIn(1L, 360L)
            runLiveSimulationCycle(
                ticks = ticks,
                elapsedMinutes = elapsedSeconds / 60L,
                showOfflineDialog = true
            )
        }
    }

    fun advanceSimulationCycleManually() {
        runAction("Simulated 1 Economic Cycle") {
            val profile = (profileState.value as? UiState.Success)?.data
                ?: return@runAction Result.failure(IllegalStateException("Profile loading"))
            val summary = executeCycle(profile, ticks = 1L, elapsedMinutes = 1L)
            if (summary != null) Result.success(Unit)
            else Result.failure(IllegalStateException("Unable to commit cycle"))
        }
    }

    private suspend fun runLiveSimulationCycle(
        ticks: Long,
        elapsedMinutes: Long = 1L,
        showOfflineDialog: Boolean
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: return
        val summary = executeCycle(profile, ticks, elapsedMinutes, notify = showOfflineDialog)
        if (showOfflineDialog && summary != null) {
            _offlineReport.value = summary
        }
    }

    private suspend fun executeCycle(
        profile: PlayerProfile,
        ticks: Long,
        elapsedMinutes: Long,
        notify: Boolean = false
    ): OfflineReportSummary? {
        val country = countries.value.firstOrNull { it.id == profile.countryId }
        val outcome = SimulationEngine.simulatePlayerTicks(
            ticks = ticks,
            elapsedMinutes = elapsedMinutes,
            profile = profile,
            country = country,
            businesses = businesses.value,
            accounts = accounts.value,
            holdings = holdings.value,
            bonds = bonds.value,
            loans = loans.value,
            assets = assets.value,
            contracts = contracts.value,
            derivatives = derivatives.value,
            activeEvents = worldEvents.value.filter { it.active },
            quotePriceLookup = { sym -> lookupSpotPrice(sym) }
        )
        val res = if (isOfflineMode && offlineRepo != null) {
            offlineRepo.commitSimulationOutcome(outcome, notifyOfflineReport = notify)
        } else {
            bizRepo?.commitSimulationOutcome(outcome, profile, notifyOfflineReport = notify)
                ?: Result.failure(IllegalStateException("Simulation repository unavailable"))
        }
        return if (res.isSuccess) outcome.summary else null
    }

    fun lookupSpotPrice(symbol: String): Double? {
        companies.value.firstOrNull { it.ticker.equals(symbol, true) }?.let { return it.sharePrice }
        _cryptos.value.firstOrNull { it.symbol.equals(symbol, true) }?.let { return it.priceUsd }
        _commodities.value.firstOrNull { it.id.equals(symbol, true) || it.name.equals(symbol, true) }?.let { return it.priceUsd }
        _indices.value.firstOrNull { it.symbol.equals(symbol, true) }?.let { return it.points }
        return null
    }

    private fun emitError(msg: String) {
        _feedback.value = EmpireSnackbarMessage(msg, isError = true)
    }

    private fun emitSuccess(msg: String) {
        _feedback.value = EmpireSnackbarMessage(msg, isError = false)
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _actionBusy.value = true
            try {
                block().fold(
                    onSuccess = { emitSuccess(successMessage) },
                    onFailure = { emitError(it.message ?: "Operation failed") }
                )
            } finally {
                _actionBusy.value = false
            }
        }
    }

    // --- CHARACTER & LIFE ACTIONS ---
    fun updateIdentity(name: String, country: WorldCountry, city: String) =
        runAction("Profile updated: $city, ${country.name}") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.updateProfileIdentityAndLocation(name, country.id, city, country.currencyCode)
            } else {
                bizRepo!!.updateProfileIdentityAndLocation(name, country.id, city, country.currencyCode)
            }
        }

    fun satisfyLifeNeed(title: String, cost: Double, health: Long, energy: Long, hunger: Long) =
        runAction("$title completed") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.performLifeAction(title, cost, health, energy, hunger)
            } else {
                bizRepo!!.performLifeAction(title, cost, health, energy, hunger)
            }
        }

    fun studyOrTrain(
        title: String,
        cost: Double,
        skillField: String,
        gain: Long,
        newEducation: String? = null,
        specialization: String? = null
    ) = runAction("$title completed") {
        if (isOfflineMode && offlineActions != null) {
            offlineActions.enrollEducationOrTrainSkill(title, cost, skillField, gain, newEducation, specialization)
        } else {
            bizRepo!!.enrollEducationOrTrainSkill(title, cost, skillField, gain, newEducation, specialization)
        }
    }

    fun acceptJob(company: PublicCompany, roleTitle: String) =
        runAction("Hired as $roleTitle at ${company.name}") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.acceptEmployment(company, roleTitle)
            } else {
                bizRepo!!.acceptEmployment(company, roleTitle)
            }
        }

    fun addRelationship(name: String, relationType: String) =
        runAction("Connected with $name ($relationType)") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.addSocialConnection(name, relationType)
            } else {
                bizRepo!!.addSocialConnection(name, relationType)
            }
        }

    // --- BUSINESS & M&A ACTIONS ---
    fun foundBusiness(name: String, industry: String, countryId: String, cityId: String, capital: Double) =
        runAction("Incorporated $name") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.foundBusiness(name, industry, countryId, cityId, capital)
            } else {
                bizRepo!!.foundBusiness(name, industry, countryId, cityId, capital)
            }
        }

    fun acquireCompany(company: PublicCompany, buyoutPrice: Double) =
        runAction("Acquired ${company.name}") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.acquireExistingCompany(company, buyoutPrice)
            } else {
                bizRepo!!.acquireExistingCompany(company, buyoutPrice)
            }
        }

    fun manageBusiness(business: PlayerBusiness, action: String) =
        runAction("Business operation ($action) executed") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.manageBusinessOperation(business, action)
            } else {
                bizRepo!!.manageBusinessOperation(business, action)
            }
        }

    fun launchIpo(company: PublicCompany, sharesToFloat: Long) =
        runAction("${company.ticker} IPO listed on exchange") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.launchIpoForCompany(company, sharesToFloat)
            } else {
                marketRepo!!.launchIpoForCompany(company, sharesToFloat)
            }
        }

    // --- FINANCIAL MARKETS & TRADE ACTIONS ---
    fun buySecurity(
        assetClass: String,
        symbol: String,
        name: String,
        qty: Double,
        price: Double,
        dividendYield: Double = 0.0,
        companyId: String? = null
    ) = runAction("Purchased $qty $symbol") {
        if (isOfflineMode && offlineActions != null) {
            offlineActions.buySecurityOrAsset(assetClass, symbol, name, qty, price, dividendYield, companyId)
        } else {
            marketRepo!!.buySecurityOrAsset(assetClass, symbol, name, qty, price, dividendYield, companyId)
        }
    }

    fun sellHolding(holding: PortfolioHolding, qty: Double, price: Double, companyId: String? = null) =
        runAction("Sold $qty ${holding.symbol}") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.sellSecurityOrAsset(holding.id, qty, price, companyId)
            } else {
                marketRepo!!.sellSecurityOrAsset(holding.id, qty, price, companyId)
            }
        }

    fun buyBond(issuer: String, type: String, principal: Double, couponRate: Double, duration: Long) =
        runAction("Purchased $type Bond ($issuer)") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.buyBond(issuer, type, principal, couponRate, duration)
            } else {
                marketRepo!!.buyBond(issuer, type, principal, couponRate, duration)
            }
        }

    fun openDerivative(symbol: String, type: String, direction: String, spotPrice: Double, units: Double, margin: Double) =
        runAction("Opened $direction $type on $symbol") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.openDerivative(symbol, type, direction, spotPrice, units, margin)
            } else {
                marketRepo!!.openDerivative(symbol, type, direction, spotPrice, units, margin)
            }
        }

    fun upgradeMiningRig(cost: Double, hashGain: Long) =
        runAction("Upgraded mining rig (+$hashGain TH/s)") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.upgradeCryptoMiningRig(cost, hashGain)
            } else {
                marketRepo!!.upgradeCryptoMiningRig(cost, hashGain)
            }
        }

    fun acceptTradeOffer(offer: TradeOffer, units: Long, mode: String, destCountry: String) =
        runAction("Dispatched $units x ${offer.commodity} ($mode)") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.fulfillTradeOffer(offer, units, mode, destCountry)
            } else {
                marketRepo!!.fulfillTradeOffer(offer, units, mode, destCountry)
            }
        }

    fun postTradeOffer(
        sellerName: String,
        tier: String,
        commodity: String,
        category: String,
        countryId: String,
        units: Long,
        unitPrice: Double
    ) = runAction("Listed $commodity on $tier market") {
        if (isOfflineMode && offlineActions != null) {
            offlineActions.postTradeOffer(sellerName, tier, commodity, category, countryId, units, unitPrice)
        } else {
            marketRepo!!.postTradeOffer(sellerName, tier, commodity, category, countryId, units, unitPrice)
        }
    }

    // --- BANKING, ASSETS & BANKRUPTCY ACTIONS ---
    fun openBankAccount(bank: FinancialInstitution, type: String) =
        runAction("Opened $type account at ${bank.name}") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.openBankAccount(bank, type)
            } else {
                bankRepo!!.openBankAccount(bank, type)
            }
        }

    fun transferBank(account: BankAccountRecord, amount: Double, isDeposit: Boolean) =
        runAction(if (isDeposit) "Deposited to ${account.bankName}" else "Withdrew from ${account.bankName}") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.transferCashAndBank(account, amount, isDeposit)
            } else {
                bankRepo!!.transferCashAndBank(account, amount, isDeposit)
            }
        }

    fun takeLoan(bank: FinancialInstitution, type: String, amount: Double) =
        runAction("Loan approved by ${bank.name}") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.takeLoan(bank, type, amount)
            } else {
                bankRepo!!.takeLoan(bank, type, amount)
            }
        }

    fun repayLoan(loan: LoanRecord, amount: Double) =
        runAction("Loan payment applied") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.repayLoan(loan, amount)
            } else {
                bankRepo!!.repayLoan(loan, amount)
            }
        }

    fun charterInstitution(name: String, type: String, countryId: String, capital: Double, depRate: Double, loanRate: Double) =
        runAction("Chartered $name") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.foundFinancialInstitution(name, type, countryId, capital, depRate, loanRate)
            } else {
                bankRepo!!.foundFinancialInstitution(name, type, countryId, capital, depRate, loanRate)
            }
        }

    fun buyPhysicalAsset(template: WorldSeedCatalog.AssetTemplate, countryId: String) =
        runAction("Acquired ${template.name}") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.buyPhysicalAsset(template, countryId)
            } else {
                bankRepo!!.buyPhysicalAsset(template, countryId)
            }
        }

    fun maintainAsset(asset: PhysicalAsset) =
        runAction("Refurbished ${asset.name}") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.maintainOrSellAsset(asset, sell = false)
            } else {
                bankRepo!!.maintainOrSellAsset(asset, sell = false)
            }
        }

    fun sellAsset(asset: PhysicalAsset) =
        runAction("Sold ${asset.name}") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.maintainOrSellAsset(asset, sell = true)
            } else {
                bankRepo!!.maintainOrSellAsset(asset, sell = true)
            }
        }

    fun declarePersonalRestructuring() =
        runAction("Debt restructuring plan enacted") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.declarePersonalRestructuring()
            } else {
                bankRepo!!.declarePersonalRestructuring(loans.value.filter { it.status == "ACTIVE" })
            }
        }

    // --- GOVERNMENT & POLITICS ACTIONS ---
    fun runForGovernor(country: WorldCountry, candidateName: String) =
        runAction("Elected Governor of ${country.name}!") {
            if (isOfflineMode && offlineActions != null) {
                offlineActions.runForNationalOffice(country, candidateName)
            } else {
                bizRepo!!.runForNationalOffice(country, candidateName)
            }
        }

    fun enactPolicy(
        country: WorldCountry,
        incomeTax: Double,
        corpTax: Double,
        salesTax: Double,
        importTariff: Double,
        cbRate: Double,
        infraSpendBillions: Double,
        law: String
    ) = runAction("Enacted sovereign policy for ${country.name}") {
        if (isOfflineMode && offlineActions != null) {
            offlineActions.enactNationalPolicy(country, incomeTax, corpTax, salesTax, importTariff, cbRate, infraSpendBillions, law)
        } else {
            bizRepo!!.enactNationalPolicy(country, incomeTax, corpTax, salesTax, importTariff, cbRate, infraSpendBillions, law)
        }
    }

    companion object {
        private const val TAG = "GlobalEmpireVM"
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
