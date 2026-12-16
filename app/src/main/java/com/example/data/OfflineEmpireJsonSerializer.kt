package com.example.data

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
import org.json.JSONArray
import org.json.JSONObject

data class OfflineEmpireState(
    val lastSimulatedEpochMillis: Long = System.currentTimeMillis(),
    val profile: PlayerProfile,
    val accounts: List<BankAccountRecord> = emptyList(),
    val businesses: List<PlayerBusiness> = emptyList(),
    val holdings: List<PortfolioHolding> = emptyList(),
    val bonds: List<BondPosition> = emptyList(),
    val derivatives: List<DerivativePosition> = emptyList(),
    val loans: List<LoanRecord> = emptyList(),
    val assets: List<PhysicalAsset> = emptyList(),
    val contracts: List<TradeContract> = emptyList(),
    val ledger: List<LedgerEntry> = emptyList(),
    val taxRecords: List<TaxRecord> = emptyList(),
    val relationships: List<SocialRelationship> = emptyList(),
    val workHistory: List<WorkHistoryEntry> = emptyList(),
    val notifications: List<EmpireNotification> = emptyList(),
    val countries: List<WorldCountry> = emptyList(),
    val companies: List<PublicCompany> = emptyList(),
    val banks: List<FinancialInstitution> = emptyList(),
    val tradeOffers: List<TradeOffer> = emptyList(),
    val worldEvents: List<WorldEvent> = emptyList(),
    val leaderboard: List<LeaderboardEntry> = emptyList()
)

object OfflineEmpireJsonSerializer {

    fun toJson(state: OfflineEmpireState): String {
        val root = JSONObject()
        root.put("lastSimulatedEpochMillis", state.lastSimulatedEpochMillis)
        root.put("profile", encodeProfile(state.profile))
        root.put("accounts", encodeList(state.accounts, ::encodeAccount))
        root.put("businesses", encodeList(state.businesses, ::encodeBusiness))
        root.put("holdings", encodeList(state.holdings, ::encodeHolding))
        root.put("bonds", encodeList(state.bonds, ::encodeBond))
        root.put("derivatives", encodeList(state.derivatives, ::encodeDerivative))
        root.put("loans", encodeList(state.loans, ::encodeLoan))
        root.put("assets", encodeList(state.assets, ::encodeAsset))
        root.put("contracts", encodeList(state.contracts, ::encodeContract))
        root.put("ledger", encodeList(state.ledger, ::encodeLedger))
        root.put("taxRecords", encodeList(state.taxRecords, ::encodeTax))
        root.put("relationships", encodeList(state.relationships, ::encodeRel))
        root.put("workHistory", encodeList(state.workHistory, ::encodeWork))
        root.put("notifications", encodeList(state.notifications, ::encodeNotif))
        root.put("countries", encodeList(state.countries, ::encodeCountry))
        root.put("companies", encodeList(state.companies, ::encodeCompany))
        root.put("banks", encodeList(state.banks, ::encodeBank))
        root.put("tradeOffers", encodeList(state.tradeOffers, ::encodeOffer))
        root.put("worldEvents", encodeList(state.worldEvents, ::encodeEvent))
        root.put("leaderboard", encodeList(state.leaderboard, ::encodeLeaderboard))
        return root.toString()
    }

    fun fromJson(raw: String): OfflineEmpireState? {
        return runCatching {
            val root = JSONObject(raw)
            val profileObj = root.optJSONObject("profile") ?: return null
            OfflineEmpireState(
                lastSimulatedEpochMillis = root.optLong("lastSimulatedEpochMillis", System.currentTimeMillis()),
                profile = decodeProfile(profileObj),
                accounts = decodeList(root.optJSONArray("accounts"), ::decodeAccount),
                businesses = decodeList(root.optJSONArray("businesses"), ::decodeBusiness),
                holdings = decodeList(root.optJSONArray("holdings"), ::decodeHolding),
                bonds = decodeList(root.optJSONArray("bonds"), ::decodeBond),
                derivatives = decodeList(root.optJSONArray("derivatives"), ::decodeDerivative),
                loans = decodeList(root.optJSONArray("loans"), ::decodeLoan),
                assets = decodeList(root.optJSONArray("assets"), ::decodeAsset),
                contracts = decodeList(root.optJSONArray("contracts"), ::decodeContract),
                ledger = decodeList(root.optJSONArray("ledger"), ::decodeLedger),
                taxRecords = decodeList(root.optJSONArray("taxRecords"), ::decodeTax),
                relationships = decodeList(root.optJSONArray("relationships"), ::decodeRel),
                workHistory = decodeList(root.optJSONArray("workHistory"), ::decodeWork),
                notifications = decodeList(root.optJSONArray("notifications"), ::decodeNotif),
                countries = decodeList(root.optJSONArray("countries"), ::decodeCountry),
                companies = decodeList(root.optJSONArray("companies"), ::decodeCompany),
                banks = decodeList(root.optJSONArray("banks"), ::decodeBank),
                tradeOffers = decodeList(root.optJSONArray("tradeOffers"), ::decodeOffer),
                worldEvents = decodeList(root.optJSONArray("worldEvents"), ::decodeEvent),
                leaderboard = decodeList(root.optJSONArray("leaderboard"), ::decodeLeaderboard)
            )
        }.getOrNull()
    }

    private fun <T> encodeList(items: List<T>, mapper: (T) -> JSONObject): JSONArray {
        val arr = JSONArray()
        items.forEach { arr.put(mapper(it)) }
        return arr
    }

    private fun <T> decodeList(arr: JSONArray?, mapper: (JSONObject) -> T): List<T> {
        if (arr == null) return emptyList()
        return List(arr.length()) { i -> mapper(arr.getJSONObject(i)) }
    }

    private fun JSONObject.optStringList(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return List(arr.length()) { i -> arr.optString(i, "") }.filter { it.isNotEmpty() }
    }

    private fun List<String>.toJsonArray(): JSONArray = JSONArray().apply {
        this@toJsonArray.forEach { put(it) }
    }

    private fun encodeProfile(p: PlayerProfile) = JSONObject().apply {
        put("id", p.id); put("userId", p.userId); put("displayName", p.displayName)
        put("empireTitle", p.empireTitle); put("countryId", p.countryId); put("cityId", p.cityId)
        put("currencyCode", p.currencyCode); put("cashBalance", p.cashBalance)
        put("bankBalance", p.bankBalance); put("netWorth", p.netWorth); put("monthlyIncome", p.monthlyIncome)
        put("occupation", p.occupation); put("employerId", p.employerId); put("employerName", p.employerName)
        put("salary", p.salary); put("educationLevel", p.educationLevel); put("specialization", p.specialization)
        put("skillFinance", p.skillFinance); put("skillManagement", p.skillManagement)
        put("skillTrade", p.skillTrade); put("skillPolitics", p.skillPolitics)
        put("health", p.health); put("energy", p.energy); put("hunger", p.hunger)
        put("reputation", p.reputation); put("creditScore", p.creditScore)
        put("politicalRole", p.politicalRole); put("governedCountryId", p.governedCountryId)
        put("bankrupt", p.bankrupt); put("miningHashRate", p.miningHashRate)
        put("achievementsCount", p.achievementsCount); put("totalTicksSimulated", p.totalTicksSimulated)
    }

    private fun decodeProfile(o: JSONObject) = PlayerProfile(
        id = o.optString("id", "offline_local"),
        userId = o.optString("userId", "offline_local"),
        displayName = o.optString("displayName", "Offline Commander"),
        empireTitle = o.optString("empireTitle", "Citizen"),
        countryId = o.optString("countryId", "usa"),
        cityId = o.optString("cityId", "New York"),
        currencyCode = o.optString("currencyCode", "USD"),
        cashBalance = o.optDouble("cashBalance", 15000.0),
        bankBalance = o.optDouble("bankBalance", 10000.0),
        netWorth = o.optDouble("netWorth", 25000.0),
        monthlyIncome = o.optDouble("monthlyIncome", 0.0),
        occupation = o.optString("occupation", "Independent Strategist"),
        employerId = o.optString("employerId", ""),
        employerName = o.optString("employerName", "Self-Employed"),
        salary = o.optDouble("salary", 0.0),
        educationLevel = o.optString("educationLevel", "Bachelor of Commerce"),
        specialization = o.optString("specialization", "Finance"),
        skillFinance = o.optLong("skillFinance", 18L),
        skillManagement = o.optLong("skillManagement", 14L),
        skillTrade = o.optLong("skillTrade", 12L),
        skillPolitics = o.optLong("skillPolitics", 8L),
        health = o.optLong("health", 96L),
        energy = o.optLong("energy", 96L),
        hunger = o.optLong("hunger", 92L),
        reputation = o.optLong("reputation", 120L),
        creditScore = o.optLong("creditScore", 720L),
        politicalRole = o.optString("politicalRole", "Citizen"),
        governedCountryId = o.optString("governedCountryId", ""),
        bankrupt = o.optBoolean("bankrupt", false),
        miningHashRate = o.optLong("miningHashRate", 0L),
        achievementsCount = o.optLong("achievementsCount", 1L),
        totalTicksSimulated = o.optLong("totalTicksSimulated", 0L)
    )

    private fun encodeAccount(a: BankAccountRecord) = JSONObject().apply {
        put("id", a.id); put("userId", a.userId); put("bankId", a.bankId); put("bankName", a.bankName)
        put("accountType", a.accountType); put("currencyCode", a.currencyCode); put("balance", a.balance)
        put("interestRate", a.interestRate); put("active", a.active)
    }

    private fun decodeAccount(o: JSONObject) = BankAccountRecord(
        id = o.optString("id"), userId = o.optString("userId"), bankId = o.optString("bankId"),
        bankName = o.optString("bankName"), accountType = o.optString("accountType", "PERSONAL"),
        currencyCode = o.optString("currencyCode", "USD"), balance = o.optDouble("balance", 0.0),
        interestRate = o.optDouble("interestRate", 0.03), active = o.optBoolean("active", true)
    )

    private fun encodeBusiness(b: PlayerBusiness) = JSONObject().apply {
        put("id", b.id); put("userId", b.userId); put("publicCompanyId", b.publicCompanyId)
        put("name", b.name); put("industry", b.industry); put("countryId", b.countryId); put("cityId", b.cityId)
        put("cashReserve", b.cashReserve); put("revenuePerTick", b.revenuePerTick); put("expensesPerTick", b.expensesPerTick)
        put("inventoryUnits", b.inventoryUnits); put("warehouseCapacity", b.warehouseCapacity)
        put("branchesCount", b.branchesCount); put("employeesCount", b.employeesCount); put("avgSalary", b.avgSalary)
        put("debtAmount", b.debtAmount); put("valuation", b.valuation); put("creditRating", b.creditRating)
        put("status", b.status); put("publiclyTraded", b.publiclyTraded)
    }

    private fun decodeBusiness(o: JSONObject) = PlayerBusiness(
        id = o.optString("id"), userId = o.optString("userId"), publicCompanyId = o.optString("publicCompanyId"),
        name = o.optString("name"), industry = o.optString("industry", "Retail"),
        countryId = o.optString("countryId", "usa"), cityId = o.optString("cityId", "New York"),
        cashReserve = o.optDouble("cashReserve", 0.0), revenuePerTick = o.optDouble("revenuePerTick", 0.0),
        expensesPerTick = o.optDouble("expensesPerTick", 0.0), inventoryUnits = o.optLong("inventoryUnits", 0L),
        warehouseCapacity = o.optLong("warehouseCapacity", 200L), branchesCount = o.optLong("branchesCount", 1L),
        employeesCount = o.optLong("employeesCount", 2L), avgSalary = o.optDouble("avgSalary", 320.0),
        debtAmount = o.optDouble("debtAmount", 0.0), valuation = o.optDouble("valuation", 0.0),
        creditRating = o.optString("creditRating", "A"), status = o.optString("status", "ACTIVE"),
        publiclyTraded = o.optBoolean("publiclyTraded", false)
    )

    private fun encodeHolding(h: PortfolioHolding) = JSONObject().apply {
        put("id", h.id); put("userId", h.userId); put("assetClass", h.assetClass); put("symbol", h.symbol)
        put("name", h.name); put("quantity", h.quantity); put("avgCost", h.avgCost)
        put("currentPrice", h.currentPrice); put("dividendYield", h.dividendYield)
    }

    private fun decodeHolding(o: JSONObject) = PortfolioHolding(
        id = o.optString("id"), userId = o.optString("userId"), assetClass = o.optString("assetClass", "STOCK"),
        symbol = o.optString("symbol"), name = o.optString("name"), quantity = o.optDouble("quantity", 0.0),
        avgCost = o.optDouble("avgCost", 0.0), currentPrice = o.optDouble("currentPrice", 0.0),
        dividendYield = o.optDouble("dividendYield", 0.0)
    )

    private fun encodeBond(b: BondPosition) = JSONObject().apply {
        put("id", b.id); put("userId", b.userId); put("issuerName", b.issuerName); put("bondType", b.bondType)
        put("principal", b.principal); put("couponRate", b.couponRate); put("accruedInterest", b.accruedInterest)
        put("ticksRemaining", b.ticksRemaining); put("status", b.status)
    }

    private fun decodeBond(o: JSONObject) = BondPosition(
        id = o.optString("id"), userId = o.optString("userId"), issuerName = o.optString("issuerName"),
        bondType = o.optString("bondType", "GOVERNMENT"), principal = o.optDouble("principal", 1000.0),
        couponRate = o.optDouble("couponRate", 0.045), accruedInterest = o.optDouble("accruedInterest", 0.0),
        ticksRemaining = o.optLong("ticksRemaining", 24L), status = o.optString("status", "ACTIVE")
    )

    private fun encodeDerivative(d: DerivativePosition) = JSONObject().apply {
        put("id", d.id); put("userId", d.userId); put("underlyingSymbol", d.underlyingSymbol)
        put("contractType", d.contractType); put("direction", d.direction); put("strikePrice", d.strikePrice)
        put("entryPrice", d.entryPrice); put("notionalUnits", d.notionalUnits); put("marginLocked", d.marginLocked)
        put("ticksToExpiry", d.ticksToExpiry); put("status", d.status); put("realizedPnl", d.realizedPnl)
    }

    private fun decodeDerivative(o: JSONObject) = DerivativePosition(
        id = o.optString("id"), userId = o.optString("userId"), underlyingSymbol = o.optString("underlyingSymbol"),
        contractType = o.optString("contractType", "FUTURE"), direction = o.optString("direction", "LONG"),
        strikePrice = o.optDouble("strikePrice", 100.0), entryPrice = o.optDouble("entryPrice", 100.0),
        notionalUnits = o.optDouble("notionalUnits", 1.0), marginLocked = o.optDouble("marginLocked", 100.0),
        ticksToExpiry = o.optLong("ticksToExpiry", 12L), status = o.optString("status", "OPEN"),
        realizedPnl = o.optDouble("realizedPnl", 0.0)
    )

    private fun encodeLoan(l: LoanRecord) = JSONObject().apply {
        put("id", l.id); put("userId", l.userId); put("lenderName", l.lenderName); put("loanType", l.loanType)
        put("principal", l.principal); put("remainingBalance", l.remainingBalance)
        put("interestRate", l.interestRate); put("status", l.status)
    }

    private fun decodeLoan(o: JSONObject) = LoanRecord(
        id = o.optString("id"), userId = o.optString("userId"), lenderName = o.optString("lenderName"),
        loanType = o.optString("loanType", "PERSONAL"), principal = o.optDouble("principal", 1000.0),
        remainingBalance = o.optDouble("remainingBalance", 1000.0), interestRate = o.optDouble("interestRate", 0.06),
        status = o.optString("status", "ACTIVE")
    )

    private fun encodeAsset(a: PhysicalAsset) = JSONObject().apply {
        put("id", a.id); put("userId", a.userId); put("category", a.category); put("name", a.name)
        put("countryId", a.countryId); put("purchaseValue", a.purchaseValue); put("currentValue", a.currentValue)
        put("maintenancePerTick", a.maintenancePerTick); put("yieldPerTick", a.yieldPerTick)
        put("conditionPct", a.conditionPct)
    }

    private fun decodeAsset(o: JSONObject) = PhysicalAsset(
        id = o.optString("id"), userId = o.optString("userId"), category = o.optString("category", "BUILDING"),
        name = o.optString("name"), countryId = o.optString("countryId", "usa"),
        purchaseValue = o.optDouble("purchaseValue", 1000.0), currentValue = o.optDouble("currentValue", 1000.0),
        maintenancePerTick = o.optDouble("maintenancePerTick", 10.0), yieldPerTick = o.optDouble("yieldPerTick", 25.0),
        conditionPct = o.optLong("conditionPct", 100L)
    )

    private fun encodeContract(c: TradeContract) = JSONObject().apply {
        put("id", c.id); put("userId", c.userId); put("title", c.title); put("commodity", c.commodity)
        put("transportMode", c.transportMode); put("originCountry", c.originCountry); put("destCountry", c.destCountry)
        put("units", c.units); put("contractValue", c.contractValue); put("tariffPaid", c.tariffPaid)
        put("ticksRemaining", c.ticksRemaining); put("status", c.status)
    }

    private fun decodeContract(o: JSONObject) = TradeContract(
        id = o.optString("id"), userId = o.optString("userId"), title = o.optString("title"),
        commodity = o.optString("commodity"), transportMode = o.optString("transportMode", "SHIPPING"),
        originCountry = o.optString("originCountry", "usa"), destCountry = o.optString("destCountry", "germany"),
        units = o.optLong("units", 10L), contractValue = o.optDouble("contractValue", 1000.0),
        tariffPaid = o.optDouble("tariffPaid", 0.0), ticksRemaining = o.optLong("ticksRemaining", 3L),
        status = o.optString("status", "IN_TRANSIT")
    )

    private fun encodeLedger(e: LedgerEntry) = JSONObject().apply {
        put("id", e.id); put("userId", e.userId); put("idempotencyKey", e.idempotencyKey)
        put("category", e.category); put("description", e.description)
        put("amount", e.amount); put("taxAmount", e.taxAmount); put("balanceAfter", e.balanceAfter)
    }

    private fun decodeLedger(o: JSONObject) = LedgerEntry(
        id = o.optString("id"), userId = o.optString("userId"), idempotencyKey = o.optString("idempotencyKey"),
        category = o.optString("category", "TRADE"), description = o.optString("description"),
        amount = o.optDouble("amount", 0.0), taxAmount = o.optDouble("taxAmount", 0.0),
        balanceAfter = o.optDouble("balanceAfter", 0.0)
    )

    private fun encodeTax(t: TaxRecord) = JSONObject().apply {
        put("id", t.id); put("userId", t.userId); put("taxType", t.taxType); put("countryId", t.countryId)
        put("taxableAmount", t.taxableAmount); put("taxPaid", t.taxPaid)
        put("exemptionApplied", t.exemptionApplied); put("auditStatus", t.auditStatus)
    }

    private fun decodeTax(o: JSONObject) = TaxRecord(
        id = o.optString("id"), userId = o.optString("userId"), taxType = o.optString("taxType", "INCOME"),
        countryId = o.optString("countryId", "usa"), taxableAmount = o.optDouble("taxableAmount", 0.0),
        taxPaid = o.optDouble("taxPaid", 0.0), exemptionApplied = o.optDouble("exemptionApplied", 0.0),
        auditStatus = o.optString("auditStatus", "COMPLIANT")
    )

    private fun encodeRel(r: SocialRelationship) = JSONObject().apply {
        put("id", r.id); put("userId", r.userId); put("personName", r.personName)
        put("relationType", r.relationType); put("trustLevel", r.trustLevel); put("supportBonus", r.supportBonus)
    }

    private fun decodeRel(o: JSONObject) = SocialRelationship(
        id = o.optString("id"), userId = o.optString("userId"), personName = o.optString("personName"),
        relationType = o.optString("relationType", "MENTOR"), trustLevel = o.optLong("trustLevel", 60L),
        supportBonus = o.optDouble("supportBonus", 0.02)
    )

    private fun encodeWork(w: WorkHistoryEntry) = JSONObject().apply {
        put("id", w.id); put("userId", w.userId); put("roleTitle", w.roleTitle); put("companyName", w.companyName)
        put("countryId", w.countryId); put("salary", w.salary); put("status", w.status)
    }

    private fun decodeWork(o: JSONObject) = WorkHistoryEntry(
        id = o.optString("id"), userId = o.optString("userId"), roleTitle = o.optString("roleTitle"),
        companyName = o.optString("companyName"), countryId = o.optString("countryId", "usa"),
        salary = o.optDouble("salary", 0.0), status = o.optString("status", "CURRENT")
    )

    private fun encodeNotif(n: EmpireNotification) = JSONObject().apply {
        put("id", n.id); put("userId", n.userId); put("title", n.title)
        put("message", n.message); put("category", n.category); put("readFlag", n.readFlag)
    }

    private fun decodeNotif(o: JSONObject) = EmpireNotification(
        id = o.optString("id"), userId = o.optString("userId"), title = o.optString("title"),
        message = o.optString("message"), category = o.optString("category", "ECONOMY"),
        readFlag = o.optBoolean("readFlag", false)
    )

    private fun encodeCountry(c: WorldCountry) = JSONObject().apply {
        put("id", c.id); put("name", c.name); put("code", c.code); put("capital", c.capital)
        put("currencyCode", c.currencyCode); put("fxToUsd", c.fxToUsd)
        put("populationMillions", c.populationMillions); put("gdpBillions", c.gdpBillions)
        put("inflationRate", c.inflationRate); put("centralBankRate", c.centralBankRate)
        put("incomeTaxRate", c.incomeTaxRate); put("corporateTaxRate", c.corporateTaxRate)
        put("salesTaxRate", c.salesTaxRate); put("importTariffRate", c.importTariffRate)
        put("exportTariffRate", c.exportTariffRate); put("publicDebtBillions", c.publicDebtBillions)
        put("treasuryBalanceBillions", c.treasuryBalanceBillions); put("infrastructureScore", c.infrastructureScore)
        put("portsCount", c.portsCount); put("airportsCount", c.airportsCount)
        put("resources", c.resources.toJsonArray()); put("industries", c.industries.toJsonArray())
        put("cities", c.cities.toJsonArray()); put("tradeAgreementWith", c.tradeAgreementWith.toJsonArray())
        put("governorUserId", c.governorUserId); put("governorName", c.governorName)
        put("cabinetSummary", c.cabinetSummary); put("activeLaw", c.activeLaw)
    }

    private fun decodeCountry(o: JSONObject) = WorldCountry(
        id = o.optString("id"), name = o.optString("name"), code = o.optString("code", "US"),
        capital = o.optString("capital"), currencyCode = o.optString("currencyCode", "USD"),
        fxToUsd = o.optDouble("fxToUsd", 1.0), populationMillions = o.optDouble("populationMillions", 50.0),
        gdpBillions = o.optDouble("gdpBillions", 1000.0), inflationRate = o.optDouble("inflationRate", 0.025),
        centralBankRate = o.optDouble("centralBankRate", 0.045), incomeTaxRate = o.optDouble("incomeTaxRate", 0.2),
        corporateTaxRate = o.optDouble("corporateTaxRate", 0.21), salesTaxRate = o.optDouble("salesTaxRate", 0.07),
        importTariffRate = o.optDouble("importTariffRate", 0.05), exportTariffRate = o.optDouble("exportTariffRate", 0.02),
        publicDebtBillions = o.optDouble("publicDebtBillions", 500.0), treasuryBalanceBillions = o.optDouble("treasuryBalanceBillions", 150.0),
        infrastructureScore = o.optLong("infrastructureScore", 80L), portsCount = o.optLong("portsCount", 10L),
        airportsCount = o.optLong("airportsCount", 20L),
        resources = o.optStringList("resources"), industries = o.optStringList("industries"),
        cities = o.optStringList("cities"), tradeAgreementWith = o.optStringList("tradeAgreementWith"),
        governorUserId = o.optString("governorUserId"), governorName = o.optString("governorName", "NPC Coalition"),
        cabinetSummary = o.optString("cabinetSummary"), activeLaw = o.optString("activeLaw")
    )

    private fun encodeCompany(c: PublicCompany) = JSONObject().apply {
        put("id", c.id); put("ownerId", c.ownerId); put("name", c.name); put("ticker", c.ticker)
        put("industry", c.industry); put("countryId", c.countryId); put("cityId", c.cityId)
        put("sharePrice", c.sharePrice); put("totalShares", c.totalShares); put("availableShares", c.availableShares)
        put("dividendYield", c.dividendYield); put("valuation", c.valuation); put("revenuePerTick", c.revenuePerTick)
        put("profitMargin", c.profitMargin); put("employeeCount", c.employeeCount); put("openJobsCount", c.openJobsCount)
        put("salaryOffered", c.salaryOffered); put("creditRating", c.creditRating); put("status", c.status)
        put("publiclyTraded", c.publiclyTraded); put("npcControlled", c.npcControlled)
    }

    private fun decodeCompany(o: JSONObject) = PublicCompany(
        id = o.optString("id"), ownerId = o.optString("ownerId", "npc_system"), name = o.optString("name"),
        ticker = o.optString("ticker"), industry = o.optString("industry", "Technology"),
        countryId = o.optString("countryId", "usa"), cityId = o.optString("cityId", "New York"),
        sharePrice = o.optDouble("sharePrice", 100.0), totalShares = o.optLong("totalShares", 100000L),
        availableShares = o.optLong("availableShares", 50000L), dividendYield = o.optDouble("dividendYield", 0.02),
        valuation = o.optDouble("valuation", 10000000.0), revenuePerTick = o.optDouble("revenuePerTick", 50000.0),
        profitMargin = o.optDouble("profitMargin", 0.18), employeeCount = o.optLong("employeeCount", 500L),
        openJobsCount = o.optLong("openJobsCount", 10L), salaryOffered = o.optDouble("salaryOffered", 4200.0),
        creditRating = o.optString("creditRating", "AA"), status = o.optString("status", "ACTIVE"),
        publiclyTraded = o.optBoolean("publiclyTraded", true), npcControlled = o.optBoolean("npcControlled", true)
    )

    private fun encodeBank(b: FinancialInstitution) = JSONObject().apply {
        put("id", b.id); put("ownerId", b.ownerId); put("name", b.name)
        put("institutionType", b.institutionType); put("countryId", b.countryId)
        put("depositRate", b.depositRate); put("loanRate", b.loanRate); put("reserveRatio", b.reserveRatio)
        put("capitalBillions", b.capitalBillions); put("creditRating", b.creditRating); put("npcControlled", b.npcControlled)
    }

    private fun decodeBank(o: JSONObject) = FinancialInstitution(
        id = o.optString("id"), ownerId = o.optString("ownerId", "npc_system"), name = o.optString("name"),
        institutionType = o.optString("institutionType", "COMMERCIAL_BANK"), countryId = o.optString("countryId", "usa"),
        depositRate = o.optDouble("depositRate", 0.04), loanRate = o.optDouble("loanRate", 0.075),
        reserveRatio = o.optDouble("reserveRatio", 0.15), capitalBillions = o.optDouble("capitalBillions", 120.0),
        creditRating = o.optString("creditRating", "AA"), npcControlled = o.optBoolean("npcControlled", true)
    )

    private fun encodeOffer(t: TradeOffer) = JSONObject().apply {
        put("id", t.id); put("sellerId", t.sellerId); put("sellerName", t.sellerName)
        put("marketTier", t.marketTier); put("commodity", t.commodity); put("category", t.category)
        put("countryId", t.countryId); put("unitsAvailable", t.unitsAvailable); put("unitPrice", t.unitPrice)
        put("tariffRate", t.tariffRate); put("transportCost", t.transportCost); put("status", t.status)
    }

    private fun decodeOffer(o: JSONObject) = TradeOffer(
        id = o.optString("id"), sellerId = o.optString("sellerId", "npc_system"), sellerName = o.optString("sellerName"),
        marketTier = o.optString("marketTier", "WHOLESALE"), commodity = o.optString("commodity"),
        category = o.optString("category", "RAW_MATERIAL"), countryId = o.optString("countryId", "usa"),
        unitsAvailable = o.optLong("unitsAvailable", 100L), unitPrice = o.optDouble("unitPrice", 50.0),
        tariffRate = o.optDouble("tariffRate", 0.04), transportCost = o.optDouble("transportCost", 120.0),
        status = o.optString("status", "OPEN")
    )

    private fun encodeEvent(e: WorldEvent) = JSONObject().apply {
        put("id", e.id); put("title", e.title); put("description", e.description)
        put("category", e.category); put("scope", e.scope); put("countryId", e.countryId)
        put("affectedIndustry", e.affectedIndustry); put("severity", e.severity)
        put("priceMultiplier", e.priceMultiplier); put("growthImpact", e.growthImpact)
        put("durationTicks", e.durationTicks); put("active", e.active)
    }

    private fun decodeEvent(o: JSONObject) = WorldEvent(
        id = o.optString("id"), title = o.optString("title"), description = o.optString("description"),
        category = o.optString("category", "INDUSTRIAL_BOOM"), scope = o.optString("scope", "GLOBAL"),
        countryId = o.optString("countryId"), affectedIndustry = o.optString("affectedIndustry", "All"),
        severity = o.optLong("severity", 2L), priceMultiplier = o.optDouble("priceMultiplier", 1.05),
        growthImpact = o.optDouble("growthImpact", 0.02), durationTicks = o.optLong("durationTicks", 10L),
        active = o.optBoolean("active", true)
    )

    private fun encodeLeaderboard(e: LeaderboardEntry) = JSONObject().apply {
        put("id", e.id); put("userId", e.userId); put("displayName", e.displayName)
        put("empireTitle", e.empireTitle); put("countryId", e.countryId); put("netWorth", e.netWorth)
        put("monthlyIncome", e.monthlyIncome); put("companyValue", e.companyValue)
        put("investmentReturnPct", e.investmentReturnPct); put("assetsValue", e.assetsValue)
        put("creditScore", e.creditScore); put("industrialOutput", e.industrialOutput)
    }

    private fun decodeLeaderboard(o: JSONObject) = LeaderboardEntry(
        id = o.optString("id"), userId = o.optString("userId"), displayName = o.optString("displayName"),
        empireTitle = o.optString("empireTitle", "Citizen"), countryId = o.optString("countryId", "usa"),
        netWorth = o.optDouble("netWorth", 0.0), monthlyIncome = o.optDouble("monthlyIncome", 0.0),
        companyValue = o.optDouble("companyValue", 0.0), investmentReturnPct = o.optDouble("investmentReturnPct", 0.0),
        assetsValue = o.optDouble("assetsValue", 0.0), creditScore = o.optLong("creditScore", 700L),
        industrialOutput = o.optLong("industrialOutput", 0L)
    )
}
