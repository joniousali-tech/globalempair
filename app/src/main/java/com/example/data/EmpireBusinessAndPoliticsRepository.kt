package com.example.data

import com.example.engine.SimulationEngine
import com.example.model.OfflineReportSummary
import com.example.model.PlayerBusiness
import com.example.model.PlayerProfile
import com.example.model.PublicCompany
import com.example.model.WorldCountry
import com.example.model.WorldEvent
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Atomic repository for Character Life, Careers, Business Management & M&A,
 * Government & Politics, Authoritative Server-Time Sync, and World Events.
 */
class EmpireBusinessAndPoliticsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    suspend fun fetchAuthoritativeServerTime(): Result<Timestamp> {
        return try {
            val uid = requireUid()
            val syncRef = db.collection("users").document(uid).collection("sync").document("clock")
            syncRef.set(
                mapOf(
                    "userId" to uid,
                    "serverTime" to FieldValue.serverTimestamp()
                )
            ).await()
            val snap = syncRef.get(Source.SERVER).await()
            val ts = snap.getTimestamp("serverTime") ?: Timestamp.now()
            Result.success(ts)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/sync/clock")
            Result.failure(e)
        }
    }

    suspend fun updateProfileIdentityAndLocation(
        displayName: String,
        countryId: String,
        cityId: String,
        currencyCode: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            require(displayName.trim().isNotEmpty()) { "Name cannot be empty." }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to displayName.trim().take(40),
                    "countryId" to countryId,
                    "cityId" to cityId.take(40),
                    "currencyCode" to currencyCode.take(5),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/profile")
            Result.failure(e)
        }
    }

    suspend fun performLifeAction(
        actionName: String,
        cost: Double,
        healthDelta: Long,
        energyDelta: Long,
        hungerDelta: Long
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val ledgerRef = userRef.collection("ledger").document()

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val cash = snap.getDouble("cashBalance") ?: 0.0
                if (cash < cost) throw IllegalStateException("Insufficient cash for $actionName.")
                val newCash = cash - cost
                val h = ((snap.getLong("health") ?: 80L) + healthDelta).coerceIn(0L, 100L)
                val e = ((snap.getLong("energy") ?: 80L) + energyDelta).coerceIn(0L, 100L)
                val hu = ((snap.getLong("hunger") ?: 80L) + hungerDelta).coerceIn(0L, 100L)

                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to newCash,
                        "health" to h,
                        "energy" to e,
                        "hunger" to hu,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                if (cost > 0.0) {
                    tx.set(
                        ledgerRef,
                        mapOf(
                            "userId" to uid,
                            "idempotencyKey" to UUID.randomUUID().toString(),
                            "category" to "PERSONAL_LIFE",
                            "description" to actionName.take(140),
                            "amount" to -cost,
                            "taxAmount" to 0.0,
                            "balanceAfter" to newCash,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/life")
            Result.failure(e)
        }
    }

    suspend fun enrollEducationOrTrainSkill(
        title: String,
        cost: Double,
        skillField: String,
        skillGain: Long,
        newEducationLevel: String? = null,
        specialization: String? = null
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val ledgerRef = userRef.collection("ledger").document()

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val cash = snap.getDouble("cashBalance") ?: 0.0
                if (cash < cost) throw IllegalStateException("Insufficient funds for $title.")
                val newCash = cash - cost
                val currentSkill = snap.getLong(skillField) ?: 10L
                val updates = mutableMapOf<String, Any>(
                    "cashBalance" to newCash,
                    skillField to (currentSkill + skillGain).coerceAtMost(100L),
                    "reputation" to ((snap.getLong("reputation") ?: 100L) + 25L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (newEducationLevel != null) updates["educationLevel"] = newEducationLevel.take(40)
                if (specialization != null) updates["specialization"] = specialization.take(40)

                tx.update(userRef, updates)
                if (cost > 0.0) {
                    tx.set(
                        ledgerRef,
                        mapOf(
                            "userId" to uid,
                            "idempotencyKey" to UUID.randomUUID().toString(),
                            "category" to "EDUCATION",
                            "description" to title.take(140),
                            "amount" to -cost,
                            "taxAmount" to 0.0,
                            "balanceAfter" to newCash,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/education")
            Result.failure(e)
        }
    }

    suspend fun acceptEmployment(company: PublicCompany, roleTitle: String): Result<Unit> {
        return try {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val workRef = userRef.collection("workHistory").document()

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val skillBonus = ((snap.getLong("skillFinance") ?: 10L) + (snap.getLong("skillManagement") ?: 10L)) * 18.0
                val finalSalary = company.salaryOffered + skillBonus
                tx.update(
                    userRef,
                    mapOf(
                        "occupation" to roleTitle.take(60),
                        "employerId" to company.id,
                        "employerName" to company.name.take(60),
                        "salary" to finalSalary,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    workRef,
                    mapOf(
                        "userId" to uid,
                        "roleTitle" to roleTitle.take(60),
                        "companyName" to company.name.take(60),
                        "countryId" to company.countryId,
                        "salary" to finalSalary,
                        "status" to "CURRENT",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/career")
            Result.failure(e)
        }
    }

    suspend fun addSocialConnection(personName: String, relationType: String): Result<Unit> {
        return try {
            val uid = requireUid()
            require(personName.trim().isNotEmpty()) { "Name required." }
            db.collection("users").document(uid).collection("relationships").document().set(
                mapOf(
                    "userId" to uid,
                    "personName" to personName.trim().take(50),
                    "relationType" to relationType,
                    "trustLevel" to 65L,
                    "supportBonus" to 0.02,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/relationships")
            Result.failure(e)
        }
    }

    suspend fun foundBusiness(
        name: String,
        industry: String,
        countryId: String,
        cityId: String,
        startupCapital: Double
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            require(name.trim().length >= 2 && startupCapital >= 5000.0) { "Minimum $5,000 capital required." }
            val userRef = db.collection("users").document(uid)
            val bizRef = userRef.collection("businesses").document()
            val compRef = db.collection("companies").document()
            val ledgerRef = userRef.collection("ledger").document()

            val rawTicker = name.trim().uppercase().replace(Regex("[^A-Z]"), "")
            val ticker = when {
                rawTicker.isEmpty() -> "EMP"
                rawTicker.length == 1 -> "${rawTicker}X"
                else -> rawTicker.take(4)
            }

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val cash = snap.getDouble("cashBalance") ?: 0.0
                if (cash < startupCapital) throw IllegalStateException("Insufficient cash to register company.")
                val newCash = cash - startupCapital
                val reserve = startupCapital * 0.75
                val baseRev = startupCapital * 0.06
                val baseExp = startupCapital * 0.025

                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to newCash,
                        "reputation" to ((snap.getLong("reputation") ?: 100L) + 60L),
                        "skillManagement" to ((snap.getLong("skillManagement") ?: 12L) + 2L).coerceAtMost(100L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    compRef,
                    mapOf(
                        "ownerId" to uid,
                        "name" to name.trim().take(60),
                        "ticker" to ticker,
                        "industry" to industry,
                        "countryId" to countryId,
                        "cityId" to cityId,
                        "sharePrice" to 25.0,
                        "totalShares" to 10000L,
                        "availableShares" to 0L,
                        "dividendYield" to 0.02,
                        "valuation" to (startupCapital * 1.4),
                        "revenuePerTick" to baseRev,
                        "profitMargin" to 0.18,
                        "employeeCount" to 4L,
                        "openJobsCount" to 5L,
                        "salaryOffered" to 3200.0,
                        "creditRating" to "A",
                        "status" to "ACTIVE",
                        "publiclyTraded" to false,
                        "npcControlled" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    bizRef,
                    mapOf(
                        "userId" to uid,
                        "publicCompanyId" to compRef.id,
                        "name" to name.trim().take(60),
                        "industry" to industry,
                        "countryId" to countryId,
                        "cityId" to cityId,
                        "cashReserve" to reserve,
                        "revenuePerTick" to baseRev,
                        "expensesPerTick" to baseExp,
                        "inventoryUnits" to 100L,
                        "warehouseCapacity" to 400L,
                        "branchesCount" to 1L,
                        "employeesCount" to 4L,
                        "avgSalary" to 320.0,
                        "debtAmount" to 0.0,
                        "valuation" to (startupCapital * 1.4),
                        "creditRating" to "A",
                        "status" to "ACTIVE",
                        "publiclyTraded" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to UUID.randomUUID().toString(),
                        "category" to "COMPANY_FOUNDING",
                        "description" to "Incorporated ${name.trim()} ($industry)".take(140),
                        "amount" to -startupCapital,
                        "taxAmount" to 0.0,
                        "balanceAfter" to newCash,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/businesses")
            Result.failure(e)
        }
    }

    suspend fun acquireExistingCompany(company: PublicCompany, buyoutOffer: Double): Result<Unit> {
        return try {
            val uid = requireUid()
            require(company.ownerId != uid) { "You already control this corporation." }
            val userRef = db.collection("users").document(uid)
            val compRef = db.collection("companies").document(company.id)
            val bizRef = userRef.collection("businesses").document()
            val ledgerRef = userRef.collection("ledger").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                if (cash < buyoutOffer) throw IllegalStateException("Insufficient funds for M&A buyout.")
                val newCash = cash - buyoutOffer

                tx.update(userRef, mapOf("cashBalance" to newCash, "updatedAt" to FieldValue.serverTimestamp()))
                tx.update(
                    compRef,
                    mapOf(
                        "ownerId" to uid,
                        "status" to "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    bizRef,
                    mapOf(
                        "userId" to uid,
                        "publicCompanyId" to company.id,
                        "name" to company.name,
                        "industry" to company.industry,
                        "countryId" to company.countryId,
                        "cityId" to company.cityId,
                        "cashReserve" to (buyoutOffer * 0.15),
                        "revenuePerTick" to (company.revenuePerTick * 0.05).coerceAtLeast(1500.0),
                        "expensesPerTick" to (company.revenuePerTick * 0.025).coerceAtLeast(600.0),
                        "inventoryUnits" to 400L,
                        "warehouseCapacity" to 1200L,
                        "branchesCount" to 3L,
                        "employeesCount" to company.employeeCount.coerceAtMost(5000L),
                        "avgSalary" to (company.salaryOffered / 10.0),
                        "debtAmount" to 0.0,
                        "valuation" to buyoutOffer,
                        "creditRating" to company.creditRating,
                        "status" to "ACTIVE",
                        "publiclyTraded" to company.publiclyTraded,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to UUID.randomUUID().toString(),
                        "category" to "MA_ACQUISITION",
                        "description" to "Acquired ${company.name} (${company.ticker})".take(140),
                        "amount" to -buyoutOffer,
                        "taxAmount" to 0.0,
                        "balanceAfter" to newCash,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "companies/acquire/${company.id}")
            Result.failure(e)
        }
    }

    suspend fun manageBusinessOperation(
        business: PlayerBusiness,
        action: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val bizRef = userRef.collection("businesses").document(business.id)
            val ledgerRef = userRef.collection("ledger").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                when (action) {
                    "HIRE" -> {
                        val cost = 2500.0
                        if (cash < cost) throw IllegalStateException("Need $2,500 recruitment fee.")
                        tx.update(userRef, mapOf("cashBalance" to cash - cost, "updatedAt" to FieldValue.serverTimestamp()))
                        tx.update(
                            bizRef,
                            mapOf(
                                "employeesCount" to (business.employeesCount + 2L).coerceAtMost(50000L),
                                "revenuePerTick" to (business.revenuePerTick + 450.0),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            ledgerRef,
                            mapOf(
                                "userId" to uid, "idempotencyKey" to UUID.randomUUID().toString(),
                                "category" to "BIZ_HIRE", "description" to "Hired 2 specialists at ${business.name}".take(140),
                                "amount" to -cost, "taxAmount" to 0.0, "balanceAfter" to (cash - cost),
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    "EXPAND_BRANCH" -> {
                        val cost = 15000.0
                        if (cash < cost) throw IllegalStateException("Need $15,000 to open a new branch.")
                        tx.update(userRef, mapOf("cashBalance" to cash - cost, "updatedAt" to FieldValue.serverTimestamp()))
                        tx.update(
                            bizRef,
                            mapOf(
                                "branchesCount" to (business.branchesCount + 1L).coerceAtMost(500L),
                                "warehouseCapacity" to (business.warehouseCapacity + 250L),
                                "revenuePerTick" to (business.revenuePerTick + 1200.0),
                                "valuation" to (business.valuation + 20000.0),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            ledgerRef,
                            mapOf(
                                "userId" to uid, "idempotencyKey" to UUID.randomUUID().toString(),
                                "category" to "BIZ_EXPANSION", "description" to "Opened branch for ${business.name}".take(140),
                                "amount" to -cost, "taxAmount" to 0.0, "balanceAfter" to (cash - cost),
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    "LAYOFF" -> {
                        val nextEmp = (business.employeesCount - 1L).coerceAtLeast(1L)
                        tx.update(
                            bizRef,
                            mapOf(
                                "employeesCount" to nextEmp,
                                "expensesPerTick" to (business.expensesPerTick * 0.92).coerceAtLeast(50.0),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    "RESTRUCTURE" -> {
                        val fee = 3000.0
                        if (cash < fee) throw IllegalStateException("Need $3,000 restructuring legal fee.")
                        tx.update(userRef, mapOf("cashBalance" to cash - fee, "updatedAt" to FieldValue.serverTimestamp()))
                        tx.update(
                            bizRef,
                            mapOf(
                                "status" to "ACTIVE",
                                "debtAmount" to (business.debtAmount * 0.5),
                                "cashReserve" to (business.cashReserve + 5000.0),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    "LIQUIDATE" -> {
                        val payout = (business.valuation * 0.45 + business.cashReserve - business.debtAmount).coerceAtLeast(1000.0)
                        tx.update(userRef, mapOf("cashBalance" to cash + payout, "updatedAt" to FieldValue.serverTimestamp()))
                        tx.update(
                            bizRef,
                            mapOf(
                                "status" to "BANKRUPT",
                                "cashReserve" to 0.0,
                                "valuation" to 0.0,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            ledgerRef,
                            mapOf(
                                "userId" to uid, "idempotencyKey" to UUID.randomUUID().toString(),
                                "category" to "BIZ_LIQUIDATION", "description" to "Liquidated ${business.name}".take(140),
                                "amount" to payout, "taxAmount" to 0.0, "balanceAfter" to (cash + payout),
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/businesses/${business.id}")
            Result.failure(e)
        }
    }

    suspend fun runForNationalOffice(country: WorldCountry, candidateName: String): Result<Unit> {
        return try {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val countryRef = db.collection("countries").document(country.id)
            val campaignCost = 25000.0

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val countrySnap = tx.get(countryRef)
                val currentGov = countrySnap.getString("governorUserId") ?: ""
                if (currentGov.isNotBlank() && currentGov != uid) {
                    throw IllegalStateException("Seat already held by ${countrySnap.getString("governorName")}.")
                }
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                if (cash < campaignCost) throw IllegalStateException("Election campaign requires $25,000.")
                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to cash - campaignCost,
                        "politicalRole" to "Head of State",
                        "governedCountryId" to country.id,
                        "skillPolitics" to ((userSnap.getLong("skillPolitics") ?: 10L) + 12L).coerceAtMost(100L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val safeGovName = candidateName.trim().ifBlank { "Governor" }.take(50)
                tx.update(
                    countryRef,
                    mapOf(
                        "governorUserId" to uid,
                        "governorName" to safeGovName,
                        "cabinetSummary" to "Leader: ${safeGovName.take(30)} | Treasury Active",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "countries/elect/${country.id}")
            Result.failure(e)
        }
    }

    suspend fun enactNationalPolicy(
        country: WorldCountry,
        incomeTax: Double,
        corpTax: Double,
        salesTax: Double,
        importTariff: Double,
        cbRate: Double,
        infraSpendBillions: Double,
        activeLaw: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val countryRef = db.collection("countries").document(country.id)
            countryRef.update(
                mapOf(
                    "governorUserId" to uid,
                    "incomeTaxRate" to incomeTax.coerceIn(0.02, 0.55),
                    "corporateTaxRate" to corpTax.coerceIn(0.02, 0.50),
                    "salesTaxRate" to salesTax.coerceIn(0.0, 0.25),
                    "importTariffRate" to importTariff.coerceIn(0.0, 0.45),
                    "centralBankRate" to cbRate.coerceIn(0.0025, 0.30),
                    "infrastructureScore" to (country.infrastructureScore + if (infraSpendBillions > 0) 2L else 0L).coerceIn(0L, 100L),
                    "publicDebtBillions" to (country.publicDebtBillions + infraSpendBillions).coerceAtLeast(0.0),
                    "activeLaw" to activeLaw.trim().ifBlank { country.activeLaw }.take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "countries/policy/${country.id}")
            Result.failure(e)
        }
    }

    suspend fun commitSimulationOutcome(
        outcome: SimulationEngine.TickOutcome,
        profile: PlayerProfile,
        notifyOfflineReport: Boolean
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            val p = outcome.updatedProfile

            batch.update(
                userRef,
                mapOf(
                    "empireTitle" to p.empireTitle,
                    "cashBalance" to p.cashBalance,
                    "bankBalance" to p.bankBalance,
                    "netWorth" to p.netWorth,
                    "monthlyIncome" to p.monthlyIncome,
                    "health" to p.health,
                    "energy" to p.energy,
                    "hunger" to p.hunger,
                    "bankrupt" to p.bankrupt,
                    "totalTicksSimulated" to p.totalTicksSimulated,
                    "lastSimulatedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            outcome.updatedBusinesses.forEach { b ->
                batch.update(
                    userRef.collection("businesses").document(b.id),
                    mapOf(
                        "cashReserve" to b.cashReserve,
                        "inventoryUnits" to b.inventoryUnits,
                        "valuation" to b.valuation,
                        "debtAmount" to b.debtAmount,
                        "status" to b.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            outcome.updatedAccounts.forEach { a ->
                batch.update(
                    userRef.collection("accounts").document(a.id),
                    mapOf("balance" to a.balance, "updatedAt" to FieldValue.serverTimestamp())
                )
            }

            outcome.updatedBonds.forEach { bond ->
                batch.update(
                    userRef.collection("bonds").document(bond.id),
                    mapOf(
                        "accruedInterest" to bond.accruedInterest,
                        "ticksRemaining" to bond.ticksRemaining,
                        "status" to bond.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            outcome.updatedLoans.forEach { loan ->
                batch.update(
                    userRef.collection("loans").document(loan.id),
                    mapOf(
                        "remainingBalance" to loan.remainingBalance,
                        "status" to loan.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            outcome.updatedAssets.forEach { asset ->
                batch.update(
                    userRef.collection("assets").document(asset.id),
                    mapOf("conditionPct" to asset.conditionPct, "updatedAt" to FieldValue.serverTimestamp())
                )
            }

            outcome.updatedContracts.forEach { c ->
                batch.update(
                    userRef.collection("contracts").document(c.id),
                    mapOf(
                        "ticksRemaining" to c.ticksRemaining,
                        "status" to c.status,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            outcome.updatedDerivatives.forEach { d ->
                batch.update(
                    userRef.collection("derivatives").document(d.id),
                    mapOf(
                        "ticksToExpiry" to d.ticksToExpiry,
                        "status" to d.status,
                        "realizedPnl" to d.realizedPnl,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (outcome.summary.taxesAssessed > 1.0) {
                batch.set(
                    userRef.collection("taxRecords").document(),
                    mapOf(
                        "userId" to uid,
                        "taxType" to "CORPORATE",
                        "countryId" to profile.countryId,
                        "taxableAmount" to (outcome.summary.taxesAssessed * 4.0),
                        "taxPaid" to outcome.summary.taxesAssessed,
                        "exemptionApplied" to 0.0,
                        "auditStatus" to "COMPLIANT",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (notifyOfflineReport) {
                val s = outcome.summary
                batch.set(
                    userRef.collection("notifications").document(),
                    mapOf(
                        "userId" to uid,
                        "title" to "Offline Operations Report (${s.ticksProcessed} Cycles)",
                        "message" to "Salary +$${s.salaryEarned.toLong()}, Business +$${s.businessNetProfit.toLong()}, Yield +$${s.dividendsAndYield.toLong()}, Taxes -$${s.taxesAssessed.toLong()}".take(240),
                        "category" to "OFFLINE_REPORT",
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val totalBizVal = outcome.updatedBusinesses.sumOf { it.valuation }
            val totalAssetsVal = outcome.updatedAssets.sumOf { it.currentValue }
            val totalOutput = outcome.updatedBusinesses.sumOf { it.employeesCount * 10L }

            batch.set(
                db.collection("leaderboard").document(uid),
                mapOf(
                    "userId" to uid,
                    "displayName" to p.displayName,
                    "empireTitle" to p.empireTitle,
                    "countryId" to p.countryId,
                    "netWorth" to p.netWorth,
                    "monthlyIncome" to p.monthlyIncome,
                    "companyValue" to totalBizVal,
                    "investmentReturnPct" to ((p.netWorth - 25000.0) / 250.0).coerceIn(-99.0, 9999.0),
                    "assetsValue" to totalAssetsVal,
                    "creditScore" to p.creditScore,
                    "industrialOutput" to totalOutput,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "simulation/commit")
            Result.failure(e)
        }
    }

    suspend fun persistWorldEvent(event: WorldEvent): Result<Unit> {
        return try {
            requireUid()
            db.collection("worldEvents").document(event.id).set(
                mapOf(
                    "title" to event.title.take(80),
                    "description" to event.description.take(240),
                    "category" to event.category,
                    "scope" to event.scope,
                    "countryId" to event.countryId,
                    "affectedIndustry" to event.affectedIndustry,
                    "severity" to event.severity,
                    "priceMultiplier" to event.priceMultiplier,
                    "growthImpact" to event.growthImpact,
                    "durationTicks" to event.durationTicks,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "worldEvents")
            Result.failure(e)
        }
    }
}
