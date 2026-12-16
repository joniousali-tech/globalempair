package com.example.data

import com.example.model.PublicCompany
import com.example.model.TradeOffer
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.Locale
import java.util.UUID

/**
 * Atomic transactional repository for Stock Market, Crypto, Forex, Commodities,
 * Bonds, Derivatives, and Global Trade / Supply Chains.
 */
class EmpireMarketRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Google Sign-In required.")

    suspend fun buySecurityOrAsset(
        assetClass: String,
        symbol: String,
        name: String,
        quantity: Double,
        unitPrice: Double,
        dividendYield: Double = 0.0,
        companyId: String? = null,
        txFeeRate: Double = 0.0025
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            require(quantity.isFinite() && unitPrice.isFinite() && quantity > 0.0 && unitPrice > 0.0) { "Quantity and price must be positive." }
            val safeSymbol = symbol.trim().uppercase(Locale.US).ifBlank { "ASSET" }.take(32)
            val safeName = name.trim().ifBlank { safeSymbol }.take(60)
            val gross = quantity * unitPrice
            val fee = gross * txFeeRate
            val totalCost = gross + fee
            val holdingId = "${assetClass.lowercase(Locale.US)}_${safeSymbol.replace(Regex("[^a-zA-Z0-9_-]"), "_")}"
            val userRef = db.collection("users").document(uid)
            val holdingRef = userRef.collection("holdings").document(holdingId)
            val ledgerRef = userRef.collection("ledger").document()
            val taxRef = userRef.collection("taxRecords").document()
            val companyRef = if (!companyId.isNullOrBlank()) db.collection("companies").document(companyId) else null

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                if (cash < totalCost) throw IllegalStateException("Insufficient cash balance for trade.")
                val countryId = userSnap.getString("countryId") ?: "usa"

                if (companyRef != null) {
                    val compSnap = tx.get(companyRef)
                    val avail = compSnap.getLong("availableShares") ?: 0L
                    val shareQty = quantity.toLong()
                    if (avail < shareQty) throw IllegalStateException("Not enough shares available on exchange.")
                    tx.update(
                        companyRef,
                        mapOf(
                            "availableShares" to (avail - shareQty),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val hSnap = tx.get(holdingRef)
                if (hSnap.exists()) {
                    val oldQty = hSnap.getDouble("quantity") ?: 0.0
                    val oldAvg = hSnap.getDouble("avgCost") ?: unitPrice
                    val newQty = oldQty + quantity
                    val newAvg = ((oldQty * oldAvg) + gross) / newQty
                    tx.update(
                        holdingRef,
                        mapOf(
                            "quantity" to newQty,
                            "avgCost" to newAvg,
                            "currentPrice" to unitPrice,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        holdingRef,
                        mapOf(
                            "userId" to uid,
                            "assetClass" to assetClass,
                            "symbol" to safeSymbol,
                            "name" to safeName,
                            "quantity" to quantity,
                            "avgCost" to unitPrice,
                            "currentPrice" to unitPrice,
                            "dividendYield" to dividendYield.coerceIn(0.0, 0.50),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val newCash = cash - totalCost
                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to newCash,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to UUID.randomUUID().toString(),
                        "category" to "${assetClass}_BUY",
                        "description" to "Bought ${String.format(Locale.US, "%.4f", quantity)} $safeSymbol @ ${String.format(Locale.US, "%.2f", unitPrice)}".take(140),
                        "amount" to -totalCost,
                        "taxAmount" to fee,
                        "balanceAfter" to newCash,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    taxRef,
                    mapOf(
                        "userId" to uid,
                        "taxType" to "TRANSACTION",
                        "countryId" to countryId,
                        "taxableAmount" to gross,
                        "taxPaid" to fee,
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
            handleFirestoreError(e, OperationType.WRITE, "market/buy/$symbol")
            Result.failure(e)
        }
    }

    suspend fun sellSecurityOrAsset(
        holdingId: String,
        quantityToSell: Double,
        marketPrice: Double,
        companyId: String? = null,
        capitalGainsTaxRate: Double = 0.12
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            require(holdingId.isNotBlank() && quantityToSell.isFinite() && marketPrice.isFinite() && quantityToSell > 0.0 && marketPrice > 0.0) { "Invalid sell order." }
            val userRef = db.collection("users").document(uid)
            val holdingRef = userRef.collection("holdings").document(holdingId)
            val ledgerRef = userRef.collection("ledger").document()
            val taxRef = userRef.collection("taxRecords").document()
            val companyRef = if (!companyId.isNullOrBlank()) db.collection("companies").document(companyId) else null

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val hSnap = tx.get(holdingRef)
                if (!hSnap.exists()) throw IllegalStateException("Holding not found.")
                val owned = hSnap.getDouble("quantity") ?: 0.0
                if (owned + 1e-6 < quantityToSell) throw IllegalStateException("Insufficient units held.")
                val execQty = quantityToSell.coerceAtMost(owned)
                val avgCost = hSnap.getDouble("avgCost") ?: marketPrice
                val symbol = hSnap.getString("symbol") ?: "ASSET"
                val assetClass = hSnap.getString("assetClass") ?: "STOCK"
                val countryId = userSnap.getString("countryId") ?: "usa"

                val grossProceeds = execQty * marketPrice
                val gain = ((marketPrice - avgCost) * execQty).coerceAtLeast(0.0)
                val tax = gain * capitalGainsTaxRate.coerceIn(0.0, 0.35)
                val netProceeds = (grossProceeds - tax).coerceAtLeast(0.0)

                if (companyRef != null) {
                    val compSnap = tx.get(companyRef)
                    val avail = compSnap.getLong("availableShares") ?: 0L
                    val total = compSnap.getLong("totalShares") ?: avail
                    tx.update(
                        companyRef,
                        mapOf(
                            "availableShares" to (avail + execQty.toLong()).coerceAtMost(total),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val remaining = (owned - execQty).coerceAtLeast(0.0)
                if (remaining <= 0.0001) {
                    tx.delete(holdingRef)
                } else {
                    tx.update(
                        holdingRef,
                        mapOf(
                            "quantity" to remaining,
                            "currentPrice" to marketPrice,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                val newCash = cash + netProceeds
                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to newCash,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to UUID.randomUUID().toString(),
                        "category" to "${assetClass}_SELL",
                        "description" to "Sold ${String.format(Locale.US, "%.4f", execQty)} $symbol @ ${String.format(Locale.US, "%.2f", marketPrice)}".take(140),
                        "amount" to netProceeds,
                        "taxAmount" to tax,
                        "balanceAfter" to newCash,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                if (tax > 0.0) {
                    tx.set(
                        taxRef,
                        mapOf(
                            "userId" to uid,
                            "taxType" to "INVESTMENT",
                            "countryId" to countryId,
                            "taxableAmount" to gain,
                            "taxPaid" to tax,
                            "exemptionApplied" to 0.0,
                            "auditStatus" to "COMPLIANT",
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "market/sell/$holdingId")
            Result.failure(e)
        }
    }

    suspend fun buyBond(
        issuerName: String,
        bondType: String,
        principal: Double,
        couponRate: Double,
        durationTicks: Long
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            require(principal > 0.0 && couponRate in 0.0..0.35) { "Invalid bond parameters." }
            val userRef = db.collection("users").document(uid)
            val bondRef = userRef.collection("bonds").document()
            val ledgerRef = userRef.collection("ledger").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                if (cash < principal) throw IllegalStateException("Insufficient cash for bond purchase.")
                val newCash = cash - principal

                tx.update(userRef, mapOf("cashBalance" to newCash, "updatedAt" to FieldValue.serverTimestamp()))
                tx.set(
                    bondRef,
                    mapOf(
                        "userId" to uid,
                        "issuerName" to issuerName.trim().take(60),
                        "bondType" to bondType,
                        "principal" to principal,
                        "couponRate" to couponRate,
                        "accruedInterest" to 0.0,
                        "ticksRemaining" to durationTicks.coerceAtLeast(6L),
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
                        "category" to "BOND_BUY",
                        "description" to "Acquired $bondType Bond: ${issuerName.take(40)}",
                        "amount" to -principal,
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
            handleFirestoreError(e, OperationType.CREATE, "users/bonds")
            Result.failure(e)
        }
    }

    suspend fun openDerivative(
        underlyingSymbol: String,
        contractType: String,
        direction: String,
        spotPrice: Double,
        notionalUnits: Double,
        marginRequired: Double
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            require(spotPrice > 0.0 && notionalUnits > 0.0 && marginRequired > 0.0) { "Invalid contract size." }
            val userRef = db.collection("users").document(uid)
            val derivRef = userRef.collection("derivatives").document()
            val ledgerRef = userRef.collection("ledger").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                if (cash < marginRequired) throw IllegalStateException("Insufficient cash for margin collateral.")
                val newCash = cash - marginRequired

                tx.update(userRef, mapOf("cashBalance" to newCash, "updatedAt" to FieldValue.serverTimestamp()))
                tx.set(
                    derivRef,
                    mapOf(
                        "userId" to uid,
                        "underlyingSymbol" to underlyingSymbol.trim().take(32),
                        "contractType" to contractType,
                        "direction" to direction,
                        "strikePrice" to spotPrice,
                        "entryPrice" to spotPrice,
                        "notionalUnits" to notionalUnits,
                        "marginLocked" to marginRequired,
                        "ticksToExpiry" to 12L,
                        "status" to "OPEN",
                        "realizedPnl" to 0.0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to UUID.randomUUID().toString(),
                        "category" to "DERIVATIVE_OPEN",
                        "description" to "Opened $direction $contractType on $underlyingSymbol",
                        "amount" to -marginRequired,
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
            handleFirestoreError(e, OperationType.CREATE, "users/derivatives")
            Result.failure(e)
        }
    }

    suspend fun upgradeCryptoMiningRig(costUsd: Double, hashIncrement: Long): Result<Unit> {
        return try {
            val uid = requireUid()
            val userRef = db.collection("users").document(uid)
            val ledgerRef = userRef.collection("ledger").document()

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val cash = snap.getDouble("cashBalance") ?: 0.0
                val currentHash = snap.getLong("miningHashRate") ?: 0L
                if (cash < costUsd) throw IllegalStateException("Insufficient cash for mining infrastructure.")
                val newCash = cash - costUsd
                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to newCash,
                        "miningHashRate" to (currentHash + hashIncrement).coerceAtMost(100000L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to UUID.randomUUID().toString(),
                        "category" to "CRYPTO_MINING",
                        "description" to "Deployed +$hashIncrement TH/s Simulated Mining Node",
                        "amount" to -costUsd,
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
            handleFirestoreError(e, OperationType.UPDATE, "users/mining")
            Result.failure(e)
        }
    }

    suspend fun fulfillTradeOffer(
        offer: TradeOffer,
        unitsToBuy: Long,
        transportMode: String,
        destCountry: String
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            require(unitsToBuy > 0 && unitsToBuy <= offer.unitsAvailable) { "Invalid unit quantity." }
            val userRef = db.collection("users").document(uid)
            val offerRef = db.collection("tradeOffers").document(offer.id)
            val contractRef = userRef.collection("contracts").document()
            val ledgerRef = userRef.collection("ledger").document()
            val taxRef = userRef.collection("taxRecords").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val offerSnap = tx.get(offerRef)
                val avail = offerSnap.getLong("unitsAvailable") ?: 0L
                if (avail < unitsToBuy) throw IllegalStateException("Offer quantity no longer available.")

                val goodsCost = unitsToBuy * offer.unitPrice
                val tariff = goodsCost * offer.tariffRate
                val logisticsFee = when (transportMode) {
                    "AIR" -> offer.transportCost * 1.8
                    "SHIPPING" -> offer.transportCost
                    "LAND" -> offer.transportCost * 1.25
                    else -> offer.transportCost * 0.6
                }
                val totalCost = goodsCost + tariff + logisticsFee
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                if (cash < totalCost) throw IllegalStateException("Insufficient capital for trade + tariffs + freight.")
                val newCash = cash - totalCost

                val remaining = avail - unitsToBuy
                tx.update(
                    offerRef,
                    mapOf(
                        "unitsAvailable" to remaining,
                        "status" to if (remaining == 0L) "FULFILLED" else "OPEN",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val transitTicks = when (transportMode) {
                    "AIR" -> 2L
                    "LAND" -> 4L
                    "WAREHOUSE" -> 1L
                    else -> 5L
                }

                tx.set(
                    contractRef,
                    mapOf(
                        "userId" to uid,
                        "title" to "${offer.commodity} (${offer.marketTier})".take(80),
                        "commodity" to offer.commodity,
                        "transportMode" to transportMode,
                        "originCountry" to offer.countryId,
                        "destCountry" to destCountry,
                        "units" to unitsToBuy,
                        "contractValue" to goodsCost,
                        "tariffPaid" to tariff,
                        "ticksRemaining" to transitTicks,
                        "status" to "IN_TRANSIT",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to newCash,
                        "skillTrade" to ((userSnap.getLong("skillTrade") ?: 10L) + 1L).coerceAtMost(100L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    ledgerRef,
                    mapOf(
                        "userId" to uid,
                        "idempotencyKey" to UUID.randomUUID().toString(),
                        "category" to "TRADE_CONTRACT",
                        "description" to "Procured $unitsToBuy x ${offer.commodity} via $transportMode".take(140),
                        "amount" to -totalCost,
                        "taxAmount" to tariff,
                        "balanceAfter" to newCash,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    taxRef,
                    mapOf(
                        "userId" to uid,
                        "taxType" to if (offer.countryId != destCountry) "IMPORT" else "SALES",
                        "countryId" to destCountry,
                        "taxableAmount" to goodsCost,
                        "taxPaid" to tariff,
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
            handleFirestoreError(e, OperationType.WRITE, "tradeOffers/${offer.id}")
            Result.failure(e)
        }
    }

    suspend fun postTradeOffer(
        sellerName: String,
        marketTier: String,
        commodity: String,
        category: String,
        countryId: String,
        units: Long,
        unitPrice: Double
    ): Result<Unit> {
        return try {
            val uid = requireUid()
            require(commodity.trim().isNotEmpty() && units > 0 && unitPrice >= 0.01) { "Invalid offer parameters (min price $0.01)." }
            val offerRef = db.collection("tradeOffers").document()
            offerRef.set(
                mapOf(
                    "sellerId" to uid,
                    "sellerName" to sellerName.trim().ifBlank { "Player Syndicate" }.take(50),
                    "marketTier" to marketTier,
                    "commodity" to commodity.trim().take(40),
                    "category" to category,
                    "countryId" to countryId,
                    "unitsAvailable" to units,
                    "unitPrice" to unitPrice,
                    "tariffRate" to 0.04,
                    "transportCost" to 150.0,
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "tradeOffers")
            Result.failure(e)
        }
    }

    suspend fun launchIpoForCompany(company: PublicCompany, sharesToFloat: Long): Result<Unit> {
        return try {
            val uid = requireUid()
            require(company.ownerId == uid) { "Only the controlling owner can launch an IPO." }
            val compRef = db.collection("companies").document(company.id)
            compRef.update(
                mapOf(
                    "publiclyTraded" to true,
                    "availableShares" to sharesToFloat.coerceIn(100L, company.totalShares),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "companies/${company.id}")
            Result.failure(e)
        }
    }
}
