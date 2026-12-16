package com.example.data

import com.example.engine.WorldSeedCatalog
import com.example.model.BankAccountRecord
import com.example.model.FinancialInstitution
import com.example.model.LoanRecord
import com.example.model.PhysicalAsset
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Atomic repository for Banking, Loans, Credit, Founding Financial Institutions,
 * Physical Assets, and Personal Bankruptcy Restructuring.
 */
class EmpireBankingAndAssetsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    suspend fun openBankAccount(bank: FinancialInstitution, accountType: String): Result<Unit> {
        return try {
            val uid = requireUid()
            val accRef = db.collection("users").document(uid).collection("accounts").document()
            accRef.set(
                mapOf(
                    "userId" to uid,
                    "bankId" to bank.id,
                    "bankName" to bank.name.take(60),
                    "accountType" to accountType,
                    "currencyCode" to "USD",
                    "balance" to 0.0,
                    "interestRate" to bank.depositRate.coerceIn(0.0, 0.35),
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/accounts")
            Result.failure(e)
        }
    }

    suspend fun transferCashAndBank(
        account: BankAccountRecord,
        amount: Double,
        isDeposit: Boolean
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            require(amount > 0.0) { "Transfer amount must be positive." }
            val userRef = db.collection("users").document(uid)
            val accRef = userRef.collection("accounts").document(account.id)
            val ledgerRef = userRef.collection("ledger").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val accSnap = tx.get(accRef)
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                val bankBal = accSnap.getDouble("balance") ?: 0.0
                val totalBank = userSnap.getDouble("bankBalance") ?: 0.0

                val newCash: Double
                val newAccBal: Double
                val newTotalBank: Double
                if (isDeposit) {
                    if (cash < amount) throw IllegalStateException("Insufficient cash on hand.")
                    newCash = cash - amount
                    newAccBal = bankBal + amount
                    newTotalBank = totalBank + amount
                } else {
                    if (bankBal < amount) throw IllegalStateException("Insufficient funds in bank account.")
                    newCash = cash + amount
                    newAccBal = bankBal - amount
                    newTotalBank = (totalBank - amount).coerceAtLeast(0.0)
                }

                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to newCash,
                        "bankBalance" to newTotalBank,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    accRef,
                    mapOf(
                        "balance" to newAccBal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to UUID.randomUUID().toString(),
                        "category" to if (isDeposit) "BANK_DEPOSIT" else "BANK_WITHDRAW",
                        "description" to "${if (isDeposit) "Deposited to" else "Withdrew from"} ${account.bankName}".take(140),
                        "amount" to if (isDeposit) -amount else amount,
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
            handleFirestoreError(e, OperationType.UPDATE, "users/accounts/${account.id}")
            Result.failure(e)
        }
    }

    suspend fun takeLoan(
        bank: FinancialInstitution,
        loanType: String,
        amount: Double
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            require(amount in 500.0..50_000_000.0) { "Loan amount out of permitted range." }
            val userRef = db.collection("users").document(uid)
            val loanRef = userRef.collection("loans").document()
            val ledgerRef = userRef.collection("ledger").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val credit = userSnap.getLong("creditScore") ?: 700L
                val maxLoan = (credit - 250L).coerceAtLeast(50L) * 2000.0
                if (amount > maxLoan) throw IllegalStateException("Credit score ($credit) limits loan to $${maxLoan.toLong()}.")
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                val newCash = cash + amount
                val riskPremium = ((850L - credit).coerceAtLeast(0L) / 10000.0)
                val finalRate = (bank.loanRate + riskPremium).coerceIn(0.01, 0.45)

                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to newCash,
                        "creditScore" to (credit - 4L).coerceIn(300L, 850L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    loanRef,
                    mapOf(
                        "userId" to uid,
                        "lenderName" to bank.name.take(60),
                        "loanType" to loanType,
                        "principal" to amount,
                        "remainingBalance" to amount,
                        "interestRate" to finalRate,
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to UUID.randomUUID().toString(),
                        "category" to "LOAN_ORIGINATION",
                        "description" to "$loanType Loan from ${bank.name}".take(140),
                        "amount" to amount,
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
            handleFirestoreError(e, OperationType.CREATE, "users/loans")
            Result.failure(e)
        }
    }

    suspend fun repayLoan(loan: LoanRecord, payment: Double): Result<Unit> {
        return try {
            val uid = requireUid()
            require(payment > 0.0) { "Payment must be positive." }
            val userRef = db.collection("users").document(uid)
            val loanRef = userRef.collection("loans").document(loan.id)
            val ledgerRef = userRef.collection("ledger").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val loanSnap = tx.get(loanRef)
                val remaining = loanSnap.getDouble("remainingBalance") ?: 0.0
                val actualPay = payment.coerceAtMost(remaining)
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                if (cash < actualPay) throw IllegalStateException("Insufficient cash to repay loan.")

                val newCash = cash - actualPay
                val newRem = (remaining - actualPay).coerceAtLeast(0.0)
                val credit = userSnap.getLong("creditScore") ?: 700L

                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to newCash,
                        "creditScore" to (credit + 6L).coerceAtMost(850L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    loanRef,
                    mapOf(
                        "remainingBalance" to newRem,
                        "status" to if (newRem <= 0.01) "PAID" else "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to UUID.randomUUID().toString(),
                        "category" to "LOAN_REPAYMENT",
                        "description" to "Repaid ${loan.lenderName} loan".take(140),
                        "amount" to -actualPay,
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
            handleFirestoreError(e, OperationType.UPDATE, "users/loans/${loan.id}")
            Result.failure(e)
        }
    }

    suspend fun foundFinancialInstitution(
        name: String,
        institutionType: String,
        countryId: String,
        capitalCost: Double,
        depositRate: Double,
        loanRate: Double
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            require(name.trim().length >= 2 && capitalCost >= 50000.0) { "Minimum $50,000 charter capital required." }
            val userRef = db.collection("users").document(uid)
            val bankRef = db.collection("banks").document()
            val ledgerRef = userRef.collection("ledger").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                if (cash < capitalCost) throw IllegalStateException("Insufficient capital to charter institution.")
                val newCash = cash - capitalCost

                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to newCash,
                        "reputation" to ((userSnap.getLong("reputation") ?: 100L) + 150L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    bankRef,
                    mapOf(
                        "ownerId" to uid,
                        "name" to name.trim().take(60),
                        "institutionType" to institutionType,
                        "countryId" to countryId,
                        "depositRate" to depositRate.coerceIn(0.0, 0.25),
                        "loanRate" to loanRate.coerceIn(0.005, 0.40),
                        "reserveRatio" to 0.20,
                        "capitalBillions" to (capitalCost / 1_000_000_000.0).coerceAtLeast(0.0001),
                        "creditRating" to "A",
                        "npcControlled" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to UUID.randomUUID().toString(),
                        "category" to "BANK_CHARTER",
                        "description" to "Chartered $institutionType: ${name.trim()}".take(140),
                        "amount" to -capitalCost,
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
            handleFirestoreError(e, OperationType.CREATE, "banks")
            Result.failure(e)
        }
    }

    suspend fun buyPhysicalAsset(template: WorldSeedCatalog.AssetTemplate, countryId: String): Result<Unit> {
        return try {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val assetRef = userRef.collection("assets").document()
            val ledgerRef = userRef.collection("ledger").document()
            val taxRef = userRef.collection("taxRecords").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                val stampDuty = template.price * 0.02
                val totalCost = template.price + stampDuty
                if (cash < totalCost) throw IllegalStateException("Insufficient cash to acquire ${template.name}.")
                val newCash = cash - totalCost

                tx.update(userRef, mapOf("cashBalance" to newCash, "updatedAt" to FieldValue.serverTimestamp()))
                tx.set(
                    assetRef,
                    mapOf(
                        "userId" to uid,
                        "category" to template.category,
                        "name" to template.name,
                        "countryId" to countryId,
                        "purchaseValue" to template.price,
                        "currentValue" to template.price,
                        "maintenancePerTick" to template.maintenancePerTick,
                        "yieldPerTick" to template.yieldPerTick,
                        "conditionPct" to 100L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to UUID.randomUUID().toString(),
                        "category" to "ASSET_PURCHASE",
                        "description" to "Acquired ${template.name} (${template.category})".take(140),
                        "amount" to -totalCost,
                        "taxAmount" to stampDuty,
                        "balanceAfter" to newCash,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    taxRef,
                    mapOf(
                        "userId" to uid,
                        "taxType" to "PROPERTY",
                        "countryId" to countryId,
                        "taxableAmount" to template.price,
                        "taxPaid" to stampDuty,
                        "exemptionApplied" to 0.0,
                        "auditStatus" to "COMPLIANT",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/assets")
            Result.failure(e)
        }
    }

    suspend fun maintainOrSellAsset(asset: PhysicalAsset, sell: Boolean): Result<Unit> {
        return try {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val assetRef = userRef.collection("assets").document(asset.id)
            val ledgerRef = userRef.collection("ledger").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                if (sell) {
                    val proceeds = asset.currentValue * (asset.conditionPct / 100.0) * 0.92
                    val newCash = cash + proceeds
                    tx.delete(assetRef)
                    tx.update(userRef, mapOf("cashBalance" to newCash, "updatedAt" to FieldValue.serverTimestamp()))
                    tx.set(
                        ledgerRef,
                        mapOf(
                            "userId" to uid,
                            "idempotencyKey" to UUID.randomUUID().toString(),
                            "category" to "ASSET_LIQUIDATION",
                            "description" to "Sold ${asset.name}".take(140),
                            "amount" to proceeds,
                            "taxAmount" to 0.0,
                            "balanceAfter" to newCash,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    val repairCost = (asset.currentValue * 0.03).coerceAtLeast(150.0)
                    if (cash < repairCost) throw IllegalStateException("Insufficient cash for maintenance.")
                    val newCash = cash - repairCost
                    tx.update(
                        assetRef,
                        mapOf("conditionPct" to 100L, "updatedAt" to FieldValue.serverTimestamp())
                    )
                    tx.update(userRef, mapOf("cashBalance" to newCash, "updatedAt" to FieldValue.serverTimestamp()))
                    tx.set(
                        ledgerRef,
                        mapOf(
                            "userId" to uid,
                            "idempotencyKey" to UUID.randomUUID().toString(),
                            "category" to "ASSET_MAINTENANCE",
                            "description" to "Refurbished ${asset.name} to 100%".take(140),
                            "amount" to -repairCost,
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
            handleFirestoreError(e, OperationType.UPDATE, "users/assets/${asset.id}")
            Result.failure(e)
        }
    }

    suspend fun declarePersonalRestructuring(activeLoans: List<LoanRecord>): Result<Unit> {
        return try {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val ledgerRef = userRef.collection("ledger").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                val recoveryCash = cash.coerceAtLeast(2500.0)
                activeLoans.forEach { loan ->
                    val lRef = userRef.collection("loans").document(loan.id)
                    tx.update(
                        lRef,
                        mapOf(
                            "remainingBalance" to (loan.remainingBalance * 0.45),
                            "interestRate" to (loan.interestRate * 0.6).coerceAtLeast(0.02),
                            "status" to "RESTRUCTURED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to recoveryCash,
                        "bankrupt" to false,
                        "creditScore" to 480L,
                        "reputation" to ((userSnap.getLong("reputation") ?: 100L) - 40L).coerceAtLeast(0L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to UUID.randomUUID().toString(),
                        "category" to "RESTRUCTURING",
                        "description" to "Court-supervised personal debt restructuring completed",
                        "amount" to 0.0,
                        "taxAmount" to 0.0,
                        "balanceAfter" to recoveryCash,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/restructure")
            Result.failure(e)
        }
    }
}
