package com.example.data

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
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Real-time Firestore observation and initial global world seeding repository.
 * Every read explicitly passes ServerTimestampBehavior.ESTIMATE and custom database ID.
 */
class EmpireReadRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before reading Firestore.")
    }

    suspend fun ensureWorldAndPlayerSeeded(
        displayName: String,
        countryId: String = "usa",
        cityId: String = "New York"
    ): Result<Unit> {
        return try {
            val uid = requireUserId()

            // 1. Seed Countries if empty
            val existingCountries = db.collection("countries").limit(1).get().await()
            if (existingCountries.isEmpty) {
                val batch = db.batch()
                WorldSeedCatalog.seedCountries().forEach { (id, c) ->
                    val data = mapOf(
                        "name" to c.name,
                        "code" to c.code,
                        "capital" to c.capital,
                        "currencyCode" to c.currencyCode,
                        "fxToUsd" to c.fxToUsd,
                        "populationMillions" to c.populationMillions,
                        "gdpBillions" to c.gdpBillions,
                        "inflationRate" to c.inflationRate,
                        "centralBankRate" to c.centralBankRate,
                        "incomeTaxRate" to c.incomeTaxRate,
                        "corporateTaxRate" to c.corporateTaxRate,
                        "salesTaxRate" to c.salesTaxRate,
                        "importTariffRate" to c.importTariffRate,
                        "exportTariffRate" to c.exportTariffRate,
                        "publicDebtBillions" to c.publicDebtBillions,
                        "treasuryBalanceBillions" to c.treasuryBalanceBillions,
                        "infrastructureScore" to c.infrastructureScore,
                        "portsCount" to c.portsCount,
                        "airportsCount" to c.airportsCount,
                        "resources" to c.resources,
                        "industries" to c.industries,
                        "cities" to c.cities,
                        "tradeAgreementWith" to c.tradeAgreementWith,
                        "governorUserId" to "",
                        "governorName" to c.governorName,
                        "cabinetSummary" to c.cabinetSummary,
                        "activeLaw" to c.activeLaw,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(db.collection("countries").document(id), data)
                }
                batch.commit().await()
            }

            // 2. Seed Public NPC Companies if empty
            val existingCompanies = db.collection("companies").limit(1).get().await()
            if (existingCompanies.isEmpty) {
                val batch = db.batch()
                WorldSeedCatalog.seedCompanies().forEach { (id, co) ->
                    val data = mapOf(
                        "ownerId" to co.ownerId,
                        "name" to co.name,
                        "ticker" to co.ticker,
                        "industry" to co.industry,
                        "countryId" to co.countryId,
                        "cityId" to co.cityId,
                        "sharePrice" to co.sharePrice,
                        "totalShares" to co.totalShares,
                        "availableShares" to co.availableShares,
                        "dividendYield" to co.dividendYield,
                        "valuation" to co.valuation,
                        "revenuePerTick" to co.revenuePerTick,
                        "profitMargin" to co.profitMargin,
                        "employeeCount" to co.employeeCount,
                        "openJobsCount" to co.openJobsCount,
                        "salaryOffered" to co.salaryOffered,
                        "creditRating" to co.creditRating,
                        "status" to co.status,
                        "publiclyTraded" to co.publiclyTraded,
                        "npcControlled" to co.npcControlled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(db.collection("companies").document(id), data)
                }
                batch.commit().await()
            }

            // 3. Seed Financial Institutions if empty
            val existingBanks = db.collection("banks").limit(1).get().await()
            if (existingBanks.isEmpty) {
                val batch = db.batch()
                WorldSeedCatalog.seedBanks().forEach { (id, b) ->
                    val data = mapOf(
                        "ownerId" to b.ownerId,
                        "name" to b.name,
                        "institutionType" to b.institutionType,
                        "countryId" to b.countryId,
                        "depositRate" to b.depositRate,
                        "loanRate" to b.loanRate,
                        "reserveRatio" to b.reserveRatio,
                        "capitalBillions" to b.capitalBillions,
                        "creditRating" to b.creditRating,
                        "npcControlled" to b.npcControlled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(db.collection("banks").document(id), data)
                }
                batch.commit().await()
            }

            // 4. Seed Trade Offers if empty
            val existingOffers = db.collection("tradeOffers").limit(1).get().await()
            if (existingOffers.isEmpty) {
                val batch = db.batch()
                WorldSeedCatalog.seedTradeOffers().forEach { (id, o) ->
                    val data = mapOf(
                        "sellerId" to o.sellerId,
                        "sellerName" to o.sellerName,
                        "marketTier" to o.marketTier,
                        "commodity" to o.commodity,
                        "category" to o.category,
                        "countryId" to o.countryId,
                        "unitsAvailable" to o.unitsAvailable,
                        "unitPrice" to o.unitPrice,
                        "tariffRate" to o.tariffRate,
                        "transportCost" to o.transportCost,
                        "status" to o.status,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(db.collection("tradeOffers").document(id), data)
                }
                batch.commit().await()
            }

            // 5. Seed World Events if empty
            val existingEvents = db.collection("worldEvents").limit(1).get().await()
            if (existingEvents.isEmpty) {
                val batch = db.batch()
                WorldSeedCatalog.seedWorldEvents().forEach { (id, ev) ->
                    val data = mapOf(
                        "title" to ev.title,
                        "description" to ev.description,
                        "category" to ev.category,
                        "scope" to ev.scope,
                        "countryId" to ev.countryId,
                        "affectedIndustry" to ev.affectedIndustry,
                        "severity" to ev.severity,
                        "priceMultiplier" to ev.priceMultiplier,
                        "growthImpact" to ev.growthImpact,
                        "durationTicks" to ev.durationTicks,
                        "active" to ev.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(db.collection("worldEvents").document(id), data)
                }
                batch.commit().await()
            }

            // 6. Seed Player Profile & Starter Account/Relationship if new player
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val safeName = displayName.trim().ifBlank { "Aurelius Founder" }.take(40)
                val country = WorldSeedCatalog.seedCountries()[countryId]
                val currency = country?.currencyCode ?: "USD"
                val batch = db.batch()

                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "empireTitle" to "Citizen",
                        "countryId" to countryId,
                        "cityId" to cityId,
                        "currencyCode" to currency,
                        "cashBalance" to 15000.0,
                        "bankBalance" to 10000.0,
                        "netWorth" to 25000.0,
                        "monthlyIncome" to 0.0,
                        "occupation" to "Independent Strategist",
                        "employerId" to "",
                        "employerName" to "Self-Employed",
                        "salary" to 0.0,
                        "educationLevel" to "Bachelor of Commerce",
                        "specialization" to "Finance",
                        "skillFinance" to 18L,
                        "skillManagement" to 14L,
                        "skillTrade" to 12L,
                        "skillPolitics" to 8L,
                        "health" to 96L,
                        "energy" to 96L,
                        "hunger" to 92L,
                        "reputation" to 120L,
                        "creditScore" to 720L,
                        "politicalRole" to "Citizen",
                        "governedCountryId" to "",
                        "bankrupt" to false,
                        "miningHashRate" to 0L,
                        "achievementsCount" to 1L,
                        "totalTicksSimulated" to 0L,
                        "lastSimulatedAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val accountRef = userRef.collection("accounts").document("acc_primary")
                batch.set(
                    accountRef,
                    mapOf(
                        "userId" to uid,
                        "bankId" to "bank_helvetia",
                        "bankName" to "Helvetia Private Bank",
                        "accountType" to "PERSONAL",
                        "currencyCode" to "USD",
                        "balance" to 10000.0,
                        "interestRate" to 0.038,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val relRef = userRef.collection("relationships").document("rel_mentor")
                batch.set(
                    relRef,
                    mapOf(
                        "userId" to uid,
                        "personName" to "Evelyn Vance",
                        "relationType" to "MENTOR",
                        "trustLevel" to 78L,
                        "supportBonus" to 0.03,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val ledgerRef = userRef.collection("ledger").document("tx_genesis")
                batch.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to "genesis_$uid",
                        "category" to "GENESIS",
                        "description" to "Initial Sovereign Capital Allocation",
                        "amount" to 25000.0,
                        "taxAmount" to 0.0,
                        "balanceAfter" to 15000.0,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                val lbRef = db.collection("leaderboard").document(uid)
                batch.set(
                    lbRef,
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "empireTitle" to "Citizen",
                        "countryId" to countryId,
                        "netWorth" to 25000.0,
                        "monthlyIncome" to 0.0,
                        "companyValue" to 0.0,
                        "investmentReturnPct" to 0.0,
                        "assetsValue" to 0.0,
                        "creditScore" to 720L,
                        "industrialOutput" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed")
            Result.failure(e)
        }
    }

    fun observePlayerProfile(uid: String): Flow<PlayerProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { it.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAccounts(uid: String): Flow<List<BankAccountRecord>> =
        db.collection("users").document(uid).collection("accounts")
            .snapshots()
            .map { it.toObjects(BankAccountRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeBusinesses(uid: String): Flow<List<PlayerBusiness>> =
        db.collection("users").document(uid).collection("businesses")
            .snapshots()
            .map { it.toObjects(PlayerBusiness::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeHoldings(uid: String): Flow<List<PortfolioHolding>> =
        db.collection("users").document(uid).collection("holdings")
            .snapshots()
            .map { it.toObjects(PortfolioHolding::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeBonds(uid: String): Flow<List<BondPosition>> =
        db.collection("users").document(uid).collection("bonds")
            .snapshots()
            .map { it.toObjects(BondPosition::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeDerivatives(uid: String): Flow<List<DerivativePosition>> =
        db.collection("users").document(uid).collection("derivatives")
            .snapshots()
            .map { it.toObjects(DerivativePosition::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeLoans(uid: String): Flow<List<LoanRecord>> =
        db.collection("users").document(uid).collection("loans")
            .snapshots()
            .map { it.toObjects(LoanRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAssets(uid: String): Flow<List<PhysicalAsset>> =
        db.collection("users").document(uid).collection("assets")
            .snapshots()
            .map { it.toObjects(PhysicalAsset::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeContracts(uid: String): Flow<List<TradeContract>> =
        db.collection("users").document(uid).collection("contracts")
            .snapshots()
            .map { it.toObjects(TradeContract::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeLedger(uid: String): Flow<List<LedgerEntry>> =
        db.collection("users").document(uid).collection("ledger")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60)
            .snapshots()
            .map { it.toObjects(LedgerEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeTaxRecords(uid: String): Flow<List<TaxRecord>> =
        db.collection("users").document(uid).collection("taxRecords")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { it.toObjects(TaxRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeRelationships(uid: String): Flow<List<SocialRelationship>> =
        db.collection("users").document(uid).collection("relationships")
            .snapshots()
            .map { it.toObjects(SocialRelationship::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeWorkHistory(uid: String): Flow<List<WorkHistoryEntry>> =
        db.collection("users").document(uid).collection("workHistory")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.toObjects(WorkHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeNotifications(uid: String): Flow<List<EmpireNotification>> =
        db.collection("users").document(uid).collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(40)
            .snapshots()
            .map { it.toObjects(EmpireNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeCountries(): Flow<List<WorldCountry>> =
        db.collection("countries")
            .snapshots()
            .map { it.toObjects(WorldCountry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeCompanies(): Flow<List<PublicCompany>> =
        db.collection("companies")
            .snapshots()
            .map { it.toObjects(PublicCompany::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeBanks(): Flow<List<FinancialInstitution>> =
        db.collection("banks")
            .snapshots()
            .map { it.toObjects(FinancialInstitution::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeTradeOffers(): Flow<List<TradeOffer>> =
        db.collection("tradeOffers")
            .snapshots()
            .map { it.toObjects(TradeOffer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeWorldEvents(): Flow<List<WorldEvent>> =
        db.collection("worldEvents")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { it.toObjects(WorldEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeLeaderboard(): Flow<List<LeaderboardEntry>> =
        db.collection("leaderboard")
            .orderBy("netWorth", Query.Direction.DESCENDING)
            .limit(50)
            .snapshots()
            .map { it.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
}
