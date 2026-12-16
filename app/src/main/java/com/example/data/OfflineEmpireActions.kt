package com.example.data

import com.example.data.OfflineEmpireRepository.Companion.OFFLINE_UID
import com.example.engine.WorldSeedCatalog
import com.example.model.BankAccountRecord
import com.example.model.BondPosition
import com.example.model.DerivativePosition
import com.example.model.FinancialInstitution
import com.example.model.LedgerEntry
import com.example.model.LoanRecord
import com.example.model.PhysicalAsset
import com.example.model.PlayerBusiness
import com.example.model.PortfolioHolding
import com.example.model.PublicCompany
import com.example.model.SocialRelationship
import com.example.model.TaxRecord
import com.example.model.TradeContract
import com.example.model.TradeOffer
import com.example.model.WorkHistoryEntry
import com.example.model.WorldCountry
import java.util.Locale
import java.util.UUID

/**
 * Implements all trading, banking, corporate, trade logistics, personal life,
 * asset, and political actions locally for Offline Mode.
 */
class OfflineEmpireActions(private val repo: OfflineEmpireRepository) {

    private fun newLedger(category: String, description: String, amount: Double, tax: Double, balanceAfter: Double) =
        LedgerEntry(
            id = "tx_${UUID.randomUUID()}",
            userId = OFFLINE_UID,
            idempotencyKey = UUID.randomUUID().toString(),
            category = category,
            description = description.take(140),
            amount = amount,
            taxAmount = tax,
            balanceAfter = balanceAfter
        )

    private fun newTax(taxType: String, countryId: String, taxable: Double, paid: Double) =
        TaxRecord(
            id = "tax_${UUID.randomUUID()}",
            userId = OFFLINE_UID,
            taxType = taxType,
            countryId = countryId,
            taxableAmount = taxable,
            taxPaid = paid,
            exemptionApplied = 0.0,
            auditStatus = "COMPLIANT"
        )

    suspend fun buySecurityOrAsset(
        assetClass: String,
        symbol: String,
        name: String,
        quantity: Double,
        unitPrice: Double,
        dividendYield: Double = 0.0,
        companyId: String? = null,
        txFeeRate: Double = 0.0025
    ): Result<Unit> = repo.updateState { cur ->
        require(quantity.isFinite() && unitPrice.isFinite() && quantity > 0.0 && unitPrice > 0.0) {
            "Quantity and price must be positive."
        }
        val safeSymbol = symbol.trim().uppercase(Locale.US).ifBlank { "ASSET" }.take(32)
        val safeName = name.trim().ifBlank { safeSymbol }.take(60)
        val gross = quantity * unitPrice
        val fee = gross * txFeeRate
        val totalCost = gross + fee
        if (cur.profile.cashBalance < totalCost) throw IllegalStateException("Insufficient cash balance for trade.")

        val nextCompanies = if (!companyId.isNullOrBlank()) {
            val target = cur.companies.firstOrNull { it.id == companyId }
                ?: throw IllegalStateException("Company not listed.")
            val shareQty = quantity.toLong()
            if (target.availableShares < shareQty) throw IllegalStateException("Not enough shares available on exchange.")
            cur.companies.map { c ->
                if (c.id == companyId) c.copy(availableShares = c.availableShares - shareQty) else c
            }
        } else cur.companies

        val holdingId = "${assetClass.lowercase(Locale.US)}_${safeSymbol.replace(Regex("[^a-zA-Z0-9_-]"), "_")}"
        val existing = cur.holdings.firstOrNull { it.id == holdingId }
        val nextHoldings = if (existing != null) {
            val newQty = existing.quantity + quantity
            val newAvg = ((existing.quantity * existing.avgCost) + gross) / newQty
            cur.holdings.map { h ->
                if (h.id == holdingId) h.copy(quantity = newQty, avgCost = newAvg, currentPrice = unitPrice) else h
            }
        } else {
            cur.holdings + PortfolioHolding(
                id = holdingId,
                userId = OFFLINE_UID,
                assetClass = assetClass,
                symbol = safeSymbol,
                name = safeName,
                quantity = quantity,
                avgCost = unitPrice,
                currentPrice = unitPrice,
                dividendYield = dividendYield.coerceIn(0.0, 0.50)
            )
        }

        val newCash = cur.profile.cashBalance - totalCost
        val entry = newLedger(
            category = "${assetClass}_BUY",
            description = "Bought ${String.format(Locale.US, "%.4f", quantity)} $safeSymbol @ ${String.format(Locale.US, "%.2f", unitPrice)}",
            amount = -totalCost,
            tax = fee,
            balanceAfter = newCash
        )
        val tax = newTax("TRANSACTION", cur.profile.countryId, gross, fee)
        cur.copy(
            profile = cur.profile.copy(cashBalance = newCash),
            companies = nextCompanies,
            holdings = nextHoldings,
            ledger = listOf(entry) + cur.ledger,
            taxRecords = listOf(tax) + cur.taxRecords
        )
    }

    suspend fun sellSecurityOrAsset(
        holdingId: String,
        quantityToSell: Double,
        marketPrice: Double,
        companyId: String? = null,
        capitalGainsTaxRate: Double = 0.12
    ): Result<Unit> = repo.updateState { cur ->
        require(holdingId.isNotBlank() && quantityToSell.isFinite() && marketPrice.isFinite() && quantityToSell > 0.0 && marketPrice > 0.0) {
            "Invalid sell order."
        }
        val holding = cur.holdings.firstOrNull { it.id == holdingId } ?: throw IllegalStateException("Holding not found.")
        if (holding.quantity + 1e-6 < quantityToSell) throw IllegalStateException("Insufficient units held.")
        val execQty = quantityToSell.coerceAtMost(holding.quantity)

        val grossProceeds = execQty * marketPrice
        val gain = ((marketPrice - holding.avgCost) * execQty).coerceAtLeast(0.0)
        val tax = gain * capitalGainsTaxRate.coerceIn(0.0, 0.35)
        val netProceeds = (grossProceeds - tax).coerceAtLeast(0.0)

        val nextCompanies = if (!companyId.isNullOrBlank()) {
            cur.companies.map { c ->
                if (c.id == companyId) c.copy(availableShares = (c.availableShares + execQty.toLong()).coerceAtMost(c.totalShares)) else c
            }
        } else cur.companies

        val remaining = (holding.quantity - execQty).coerceAtLeast(0.0)
        val nextHoldings = if (remaining <= 0.0001) {
            cur.holdings.filterNot { it.id == holdingId }
        } else {
            cur.holdings.map { h ->
                if (h.id == holdingId) h.copy(quantity = remaining, currentPrice = marketPrice) else h
            }
        }

        val newCash = cur.profile.cashBalance + netProceeds
        val entry = newLedger(
            category = "${holding.assetClass}_SELL",
            description = "Sold ${String.format(Locale.US, "%.4f", execQty)} ${holding.symbol} @ ${String.format(Locale.US, "%.2f", marketPrice)}",
            amount = netProceeds,
            tax = tax,
            balanceAfter = newCash
        )
        val nextTaxes = if (tax > 0.0) {
            listOf(newTax("INVESTMENT", cur.profile.countryId, gain, tax)) + cur.taxRecords
        } else cur.taxRecords

        cur.copy(
            profile = cur.profile.copy(cashBalance = newCash),
            companies = nextCompanies,
            holdings = nextHoldings,
            ledger = listOf(entry) + cur.ledger,
            taxRecords = nextTaxes
        )
    }

    suspend fun buyBond(issuerName: String, bondType: String, principal: Double, couponRate: Double, durationTicks: Long): Result<Unit> =
        repo.updateState { cur ->
            require(principal > 0.0 && couponRate in 0.0..0.35) { "Invalid bond parameters." }
            if (cur.profile.cashBalance < principal) throw IllegalStateException("Insufficient cash for bond purchase.")
            val newCash = cur.profile.cashBalance - principal
            val bond = BondPosition(
                id = "bond_${UUID.randomUUID()}",
                userId = OFFLINE_UID,
                issuerName = issuerName.trim().take(60),
                bondType = bondType,
                principal = principal,
                couponRate = couponRate,
                accruedInterest = 0.0,
                ticksRemaining = durationTicks.coerceAtLeast(6L),
                status = "ACTIVE"
            )
            val entry = newLedger("BOND_BUY", "Acquired $bondType Bond: ${issuerName.take(40)}", -principal, 0.0, newCash)
            cur.copy(
                profile = cur.profile.copy(cashBalance = newCash),
                bonds = listOf(bond) + cur.bonds,
                ledger = listOf(entry) + cur.ledger
            )
        }

    suspend fun openDerivative(underlyingSymbol: String, contractType: String, direction: String, spotPrice: Double, notionalUnits: Double, marginRequired: Double): Result<Unit> =
        repo.updateState { cur ->
            require(spotPrice > 0.0 && notionalUnits > 0.0 && marginRequired > 0.0) { "Invalid contract size." }
            if (cur.profile.cashBalance < marginRequired) throw IllegalStateException("Insufficient cash for margin collateral.")
            val newCash = cur.profile.cashBalance - marginRequired
            val deriv = DerivativePosition(
                id = "deriv_${UUID.randomUUID()}",
                userId = OFFLINE_UID,
                underlyingSymbol = underlyingSymbol.trim().take(32),
                contractType = contractType,
                direction = direction,
                strikePrice = spotPrice,
                entryPrice = spotPrice,
                notionalUnits = notionalUnits,
                marginLocked = marginRequired,
                ticksToExpiry = 12L,
                status = "OPEN",
                realizedPnl = 0.0
            )
            val entry = newLedger("DERIVATIVE_OPEN", "Opened $direction $contractType on $underlyingSymbol", -marginRequired, 0.0, newCash)
            cur.copy(
                profile = cur.profile.copy(cashBalance = newCash),
                derivatives = listOf(deriv) + cur.derivatives,
                ledger = listOf(entry) + cur.ledger
            )
        }

    suspend fun upgradeCryptoMiningRig(costUsd: Double, hashIncrement: Long): Result<Unit> =
        repo.updateState { cur ->
            if (cur.profile.cashBalance < costUsd) throw IllegalStateException("Insufficient cash for mining infrastructure.")
            val newCash = cur.profile.cashBalance - costUsd
            val newHash = (cur.profile.miningHashRate + hashIncrement).coerceAtMost(100000L)
            val entry = newLedger("CRYPTO_MINING", "Deployed +$hashIncrement TH/s Simulated Mining Node", -costUsd, 0.0, newCash)
            cur.copy(
                profile = cur.profile.copy(cashBalance = newCash, miningHashRate = newHash),
                ledger = listOf(entry) + cur.ledger
            )
        }

    suspend fun fulfillTradeOffer(offer: TradeOffer, unitsToBuy: Long, transportMode: String, destCountry: String): Result<Unit> =
        repo.updateState { cur ->
            val currentOffer = cur.tradeOffers.firstOrNull { it.id == offer.id } ?: offer
            require(unitsToBuy > 0 && unitsToBuy <= currentOffer.unitsAvailable) { "Invalid unit quantity." }
            val goodsCost = unitsToBuy * currentOffer.unitPrice
            val tariff = goodsCost * currentOffer.tariffRate
            val logisticsFee = when (transportMode) {
                "AIR" -> currentOffer.transportCost * 1.8
                "SHIPPING" -> currentOffer.transportCost
                "LAND" -> currentOffer.transportCost * 1.25
                else -> currentOffer.transportCost * 0.6
            }
            val totalCost = goodsCost + tariff + logisticsFee
            if (cur.profile.cashBalance < totalCost) throw IllegalStateException("Insufficient capital for trade + tariffs + freight.")
            val newCash = cur.profile.cashBalance - totalCost
            val remaining = currentOffer.unitsAvailable - unitsToBuy
            val nextOffers = cur.tradeOffers.map { o ->
                if (o.id == offer.id) o.copy(unitsAvailable = remaining, status = if (remaining == 0L) "FULFILLED" else "OPEN") else o
            }
            val transitTicks = when (transportMode) { "AIR" -> 2L; "LAND" -> 4L; "WAREHOUSE" -> 1L; else -> 5L }
            val contract = TradeContract(
                id = "ctr_${UUID.randomUUID()}",
                userId = OFFLINE_UID,
                title = "${currentOffer.commodity} (${currentOffer.marketTier})".take(80),
                commodity = currentOffer.commodity,
                transportMode = transportMode,
                originCountry = currentOffer.countryId,
                destCountry = destCountry,
                units = unitsToBuy,
                contractValue = goodsCost,
                tariffPaid = tariff,
                ticksRemaining = transitTicks,
                status = "IN_TRANSIT"
            )
            val entry = newLedger("TRADE_CONTRACT", "Procured $unitsToBuy x ${currentOffer.commodity} via $transportMode", -totalCost, tariff, newCash)
            val tax = newTax(if (currentOffer.countryId != destCountry) "IMPORT" else "SALES", destCountry, goodsCost, tariff)
            cur.copy(
                profile = cur.profile.copy(cashBalance = newCash, skillTrade = (cur.profile.skillTrade + 1L).coerceAtMost(100L)),
                tradeOffers = nextOffers,
                contracts = listOf(contract) + cur.contracts,
                ledger = listOf(entry) + cur.ledger,
                taxRecords = listOf(tax) + cur.taxRecords
            )
        }

    suspend fun postTradeOffer(sellerName: String, marketTier: String, commodity: String, category: String, countryId: String, units: Long, unitPrice: Double): Result<Unit> =
        repo.updateState { cur ->
            require(commodity.trim().isNotEmpty() && units > 0 && unitPrice >= 0.01) { "Invalid offer parameters (min price $0.01)." }
            val offer = TradeOffer(
                id = "offer_${UUID.randomUUID()}",
                sellerId = OFFLINE_UID,
                sellerName = sellerName.trim().ifBlank { "Player Syndicate" }.take(50),
                marketTier = marketTier,
                commodity = commodity.trim().take(40),
                category = category,
                countryId = countryId,
                unitsAvailable = units,
                unitPrice = unitPrice,
                tariffRate = 0.04,
                transportCost = 150.0,
                status = "OPEN"
            )
            cur.copy(tradeOffers = listOf(offer) + cur.tradeOffers)
        }

    suspend fun launchIpoForCompany(company: PublicCompany, sharesToFloat: Long): Result<Unit> =
        repo.updateState { cur ->
            require(company.ownerId == OFFLINE_UID) { "Only the controlling owner can launch an IPO." }
            val nextCompanies = cur.companies.map { c ->
                if (c.id == company.id) c.copy(publiclyTraded = true, availableShares = sharesToFloat.coerceIn(100L, c.totalShares)) else c
            }
            cur.copy(companies = nextCompanies)
        }

    suspend fun openBankAccount(bank: FinancialInstitution, accountType: String): Result<Unit> =
        repo.updateState { cur ->
            val acc = BankAccountRecord(
                id = "acc_${UUID.randomUUID()}",
                userId = OFFLINE_UID,
                bankId = bank.id,
                bankName = bank.name.take(60),
                accountType = accountType,
                currencyCode = "USD",
                balance = 0.0,
                interestRate = bank.depositRate.coerceIn(0.0, 0.35),
                active = true
            )
            cur.copy(accounts = cur.accounts + acc)
        }

    suspend fun transferCashAndBank(account: BankAccountRecord, amount: Double, isDeposit: Boolean): Result<Unit> =
        repo.updateState { cur ->
            require(amount > 0.0) { "Transfer amount must be positive." }
            val acc = cur.accounts.firstOrNull { it.id == account.id } ?: throw IllegalStateException("Account not found.")
            val newCash: Double
            val newAccBal: Double
            val newTotalBank: Double
            if (isDeposit) {
                if (cur.profile.cashBalance < amount) throw IllegalStateException("Insufficient cash on hand.")
                newCash = cur.profile.cashBalance - amount
                newAccBal = acc.balance + amount
                newTotalBank = cur.profile.bankBalance + amount
            } else {
                if (acc.balance < amount) throw IllegalStateException("Insufficient funds in bank account.")
                newCash = cur.profile.cashBalance + amount
                newAccBal = acc.balance - amount
                newTotalBank = (cur.profile.bankBalance - amount).coerceAtLeast(0.0)
            }
            val nextAccounts = cur.accounts.map { a -> if (a.id == account.id) a.copy(balance = newAccBal) else a }
            val entry = newLedger(
                category = if (isDeposit) "BANK_DEPOSIT" else "BANK_WITHDRAW",
                description = "${if (isDeposit) "Deposited to" else "Withdrew from"} ${account.bankName}",
                amount = if (isDeposit) -amount else amount,
                tax = 0.0,
                balanceAfter = newCash
            )
            cur.copy(
                profile = cur.profile.copy(cashBalance = newCash, bankBalance = newTotalBank),
                accounts = nextAccounts,
                ledger = listOf(entry) + cur.ledger
            )
        }

    suspend fun takeLoan(bank: FinancialInstitution, loanType: String, amount: Double): Result<Unit> =
        repo.updateState { cur ->
            require(amount in 500.0..50_000_000.0) { "Loan amount out of permitted range." }
            val credit = cur.profile.creditScore
            val maxLoan = (credit - 250L).coerceAtLeast(50L) * 2000.0
            if (amount > maxLoan) throw IllegalStateException("Credit score ($credit) limits loan to $${maxLoan.toLong()}.")
            val newCash = cur.profile.cashBalance + amount
            val riskPremium = ((850L - credit).coerceAtLeast(0L) / 10000.0)
            val finalRate = (bank.loanRate + riskPremium).coerceIn(0.01, 0.45)
            val loan = LoanRecord(
                id = "loan_${UUID.randomUUID()}",
                userId = OFFLINE_UID,
                lenderName = bank.name.take(60),
                loanType = loanType,
                principal = amount,
                remainingBalance = amount,
                interestRate = finalRate,
                status = "ACTIVE"
            )
            val entry = newLedger("LOAN_ORIGINATION", "$loanType Loan from ${bank.name}", amount, 0.0, newCash)
            cur.copy(
                profile = cur.profile.copy(cashBalance = newCash, creditScore = (credit - 4L).coerceIn(300L, 850L)),
                loans = listOf(loan) + cur.loans,
                ledger = listOf(entry) + cur.ledger
            )
        }

    suspend fun repayLoan(loan: LoanRecord, payment: Double): Result<Unit> =
        repo.updateState { cur ->
            require(payment > 0.0) { "Payment must be positive." }
            val existing = cur.loans.firstOrNull { it.id == loan.id } ?: throw IllegalStateException("Loan not found.")
            val actualPay = payment.coerceAtMost(existing.remainingBalance)
            if (cur.profile.cashBalance < actualPay) throw IllegalStateException("Insufficient cash to repay loan.")
            val newCash = cur.profile.cashBalance - actualPay
            val newRem = (existing.remainingBalance - actualPay).coerceAtLeast(0.0)
            val nextLoans = cur.loans.map { l ->
                if (l.id == loan.id) l.copy(remainingBalance = newRem, status = if (newRem <= 0.01) "PAID" else "ACTIVE") else l
            }
            val entry = newLedger("LOAN_REPAYMENT", "Repaid ${loan.lenderName} loan", -actualPay, 0.0, newCash)
            cur.copy(
                profile = cur.profile.copy(cashBalance = newCash, creditScore = (cur.profile.creditScore + 6L).coerceAtMost(850L)),
                loans = nextLoans,
                ledger = listOf(entry) + cur.ledger
            )
        }

    suspend fun foundFinancialInstitution(name: String, institutionType: String, countryId: String, capitalCost: Double, depositRate: Double, loanRate: Double): Result<Unit> =
        repo.updateState { cur ->
            require(name.trim().length >= 2 && capitalCost >= 50000.0) { "Minimum $50,000 charter capital required." }
            if (cur.profile.cashBalance < capitalCost) throw IllegalStateException("Insufficient capital to charter institution.")
            val newCash = cur.profile.cashBalance - capitalCost
            val bank = FinancialInstitution(
                id = "bank_${UUID.randomUUID()}",
                ownerId = OFFLINE_UID,
                name = name.trim().take(60),
                institutionType = institutionType,
                countryId = countryId,
                depositRate = depositRate.coerceIn(0.0, 0.25),
                loanRate = loanRate.coerceIn(0.005, 0.40),
                reserveRatio = 0.20,
                capitalBillions = (capitalCost / 1_000_000_000.0).coerceAtLeast(0.0001),
                creditRating = "A",
                npcControlled = false
            )
            val entry = newLedger("BANK_CHARTER", "Chartered $institutionType: ${name.trim()}", -capitalCost, 0.0, newCash)
            cur.copy(
                profile = cur.profile.copy(cashBalance = newCash, reputation = cur.profile.reputation + 150L),
                banks = listOf(bank) + cur.banks,
                ledger = listOf(entry) + cur.ledger
            )
        }

    suspend fun buyPhysicalAsset(template: WorldSeedCatalog.AssetTemplate, countryId: String): Result<Unit> =
        repo.updateState { cur ->
            val stampDuty = template.price * 0.02
            val totalCost = template.price + stampDuty
            if (cur.profile.cashBalance < totalCost) throw IllegalStateException("Insufficient cash to acquire ${template.name}.")
            val newCash = cur.profile.cashBalance - totalCost
            val asset = PhysicalAsset(
                id = "asset_${UUID.randomUUID()}",
                userId = OFFLINE_UID,
                category = template.category,
                name = template.name,
                countryId = countryId,
                purchaseValue = template.price,
                currentValue = template.price,
                maintenancePerTick = template.maintenancePerTick,
                yieldPerTick = template.yieldPerTick,
                conditionPct = 100L
            )
            val entry = newLedger("ASSET_PURCHASE", "Acquired ${template.name} (${template.category})", -totalCost, stampDuty, newCash)
            val tax = newTax("PROPERTY", countryId, template.price, stampDuty)
            cur.copy(
                profile = cur.profile.copy(cashBalance = newCash),
                assets = listOf(asset) + cur.assets,
                ledger = listOf(entry) + cur.ledger,
                taxRecords = listOf(tax) + cur.taxRecords
            )
        }

    suspend fun maintainOrSellAsset(asset: PhysicalAsset, sell: Boolean): Result<Unit> =
        repo.updateState { cur ->
            if (sell) {
                val proceeds = asset.currentValue * (asset.conditionPct / 100.0) * 0.92
                val newCash = cur.profile.cashBalance + proceeds
                val entry = newLedger("ASSET_LIQUIDATION", "Sold ${asset.name}", proceeds, 0.0, newCash)
                cur.copy(
                    profile = cur.profile.copy(cashBalance = newCash),
                    assets = cur.assets.filterNot { it.id == asset.id },
                    ledger = listOf(entry) + cur.ledger
                )
            } else {
                val repairCost = (asset.currentValue * 0.03).coerceAtLeast(150.0)
                if (cur.profile.cashBalance < repairCost) throw IllegalStateException("Insufficient cash for maintenance.")
                val newCash = cur.profile.cashBalance - repairCost
                val entry = newLedger("ASSET_MAINTENANCE", "Refurbished ${asset.name} to 100%", -repairCost, 0.0, newCash)
                cur.copy(
                    profile = cur.profile.copy(cashBalance = newCash),
                    assets = cur.assets.map { a -> if (a.id == asset.id) a.copy(conditionPct = 100L) else a },
                    ledger = listOf(entry) + cur.ledger
                )
            }
        }

    suspend fun declarePersonalRestructuring(): Result<Unit> =
        repo.updateState { cur ->
            val recoveryCash = cur.profile.cashBalance.coerceAtLeast(2500.0)
            val nextLoans = cur.loans.map { loan ->
                if (loan.status == "ACTIVE") {
                    loan.copy(
                        remainingBalance = loan.remainingBalance * 0.45,
                        interestRate = (loan.interestRate * 0.6).coerceAtLeast(0.02),
                        status = "RESTRUCTURED"
                    )
                } else loan
            }
            val entry = newLedger("RESTRUCTURING", "Court-supervised personal debt restructuring completed", 0.0, 0.0, recoveryCash)
            cur.copy(
                profile = cur.profile.copy(
                    cashBalance = recoveryCash,
                    bankrupt = false,
                    creditScore = 480L,
                    reputation = (cur.profile.reputation - 40L).coerceAtLeast(0L)
                ),
                loans = nextLoans,
                ledger = listOf(entry) + cur.ledger
            )
        }

    suspend fun updateProfileIdentityAndLocation(displayName: String, countryId: String, cityId: String, currencyCode: String): Result<Unit> =
        repo.updateState { cur ->
            require(displayName.trim().isNotEmpty()) { "Name cannot be empty." }
            cur.copy(
                profile = cur.profile.copy(
                    displayName = displayName.trim().take(40),
                    countryId = countryId,
                    cityId = cityId.take(40),
                    currencyCode = currencyCode.take(5)
                )
            )
        }

    suspend fun performLifeAction(actionName: String, cost: Double, healthDelta: Long, energyDelta: Long, hungerDelta: Long): Result<Unit> =
        repo.updateState { cur ->
            if (cur.profile.cashBalance < cost) throw IllegalStateException("Insufficient cash for $actionName.")
            val newCash = cur.profile.cashBalance - cost
            val nextLedger = if (cost > 0.0) listOf(newLedger("PERSONAL_LIFE", actionName, -cost, 0.0, newCash)) + cur.ledger else cur.ledger
            cur.copy(
                profile = cur.profile.copy(
                    cashBalance = newCash,
                    health = (cur.profile.health + healthDelta).coerceIn(0L, 100L),
                    energy = (cur.profile.energy + energyDelta).coerceIn(0L, 100L),
                    hunger = (cur.profile.hunger + hungerDelta).coerceIn(0L, 100L)
                ),
                ledger = nextLedger
            )
        }

    suspend fun enrollEducationOrTrainSkill(title: String, cost: Double, skillField: String, skillGain: Long, newEducationLevel: String?, specialization: String?): Result<Unit> =
        repo.updateState { cur ->
            if (cur.profile.cashBalance < cost) throw IllegalStateException("Insufficient funds for $title.")
            val newCash = cur.profile.cashBalance - cost
            val p = cur.profile
            val updatedProfile = p.copy(
                cashBalance = newCash,
                reputation = p.reputation + 25L,
                educationLevel = newEducationLevel?.take(40) ?: p.educationLevel,
                specialization = specialization?.take(40) ?: p.specialization,
                skillFinance = if (skillField == "skillFinance") (p.skillFinance + skillGain).coerceAtMost(100L) else p.skillFinance,
                skillManagement = if (skillField == "skillManagement") (p.skillManagement + skillGain).coerceAtMost(100L) else p.skillManagement,
                skillTrade = if (skillField == "skillTrade") (p.skillTrade + skillGain).coerceAtMost(100L) else p.skillTrade,
                skillPolitics = if (skillField == "skillPolitics") (p.skillPolitics + skillGain).coerceAtMost(100L) else p.skillPolitics
            )
            val nextLedger = if (cost > 0.0) listOf(newLedger("EDUCATION", title, -cost, 0.0, newCash)) + cur.ledger else cur.ledger
            cur.copy(profile = updatedProfile, ledger = nextLedger)
        }

    suspend fun acceptEmployment(company: PublicCompany, roleTitle: String): Result<Unit> =
        repo.updateState { cur ->
            val p = cur.profile
            val skillBonus = (p.skillFinance + p.skillManagement) * 18.0
            val finalSalary = company.salaryOffered + skillBonus
            val work = WorkHistoryEntry(
                id = "work_${UUID.randomUUID()}",
                userId = OFFLINE_UID,
                roleTitle = roleTitle.take(60),
                companyName = company.name.take(60),
                countryId = company.countryId,
                salary = finalSalary,
                status = "CURRENT"
            )
            cur.copy(
                profile = p.copy(
                    occupation = roleTitle.take(60),
                    employerId = company.id,
                    employerName = company.name.take(60),
                    salary = finalSalary
                ),
                workHistory = listOf(work) + cur.workHistory
            )
        }

    suspend fun addSocialConnection(personName: String, relationType: String): Result<Unit> =
        repo.updateState { cur ->
            require(personName.trim().isNotEmpty()) { "Name required." }
            val rel = SocialRelationship(
                id = "rel_${UUID.randomUUID()}",
                userId = OFFLINE_UID,
                personName = personName.trim().take(50),
                relationType = relationType,
                trustLevel = 65L,
                supportBonus = 0.02
            )
            cur.copy(relationships = cur.relationships + rel)
        }

    suspend fun foundBusiness(name: String, industry: String, countryId: String, cityId: String, startupCapital: Double): Result<Unit> =
        repo.updateState { cur ->
            require(name.trim().length >= 2 && startupCapital >= 5000.0) { "Minimum $5,000 capital required." }
            if (cur.profile.cashBalance < startupCapital) throw IllegalStateException("Insufficient cash to register company.")
            val newCash = cur.profile.cashBalance - startupCapital
            val reserve = startupCapital * 0.75
            val baseRev = startupCapital * 0.06
            val baseExp = startupCapital * 0.025
            val rawTicker = name.trim().uppercase(Locale.US).replace(Regex("[^A-Z]"), "")
            val ticker = when {
                rawTicker.isEmpty() -> "EMP"
                rawTicker.length == 1 -> "${rawTicker}X"
                else -> rawTicker.take(4)
            }
            val compId = "comp_${UUID.randomUUID()}"
            val company = PublicCompany(
                id = compId, ownerId = OFFLINE_UID, name = name.trim().take(60), ticker = ticker,
                industry = industry, countryId = countryId, cityId = cityId,
                sharePrice = 25.0, totalShares = 10000L, availableShares = 0L, dividendYield = 0.02,
                valuation = startupCapital * 1.4, revenuePerTick = baseRev, profitMargin = 0.18,
                employeeCount = 4L, openJobsCount = 5L, salaryOffered = 3200.0,
                creditRating = "A", status = "ACTIVE", publiclyTraded = false, npcControlled = false
            )
            val biz = PlayerBusiness(
                id = "biz_${UUID.randomUUID()}", userId = OFFLINE_UID, publicCompanyId = compId,
                name = name.trim().take(60), industry = industry, countryId = countryId, cityId = cityId,
                cashReserve = reserve, revenuePerTick = baseRev, expensesPerTick = baseExp,
                inventoryUnits = 100L, warehouseCapacity = 400L, branchesCount = 1L, employeesCount = 4L,
                avgSalary = 320.0, debtAmount = 0.0, valuation = startupCapital * 1.4,
                creditRating = "A", status = "ACTIVE", publiclyTraded = false
            )
            val entry = newLedger("COMPANY_FOUNDING", "Incorporated ${name.trim()} ($industry)", -startupCapital, 0.0, newCash)
            cur.copy(
                profile = cur.profile.copy(
                    cashBalance = newCash,
                    reputation = cur.profile.reputation + 60L,
                    skillManagement = (cur.profile.skillManagement + 2L).coerceAtMost(100L)
                ),
                companies = listOf(company) + cur.companies,
                businesses = listOf(biz) + cur.businesses,
                ledger = listOf(entry) + cur.ledger
            )
        }

    suspend fun acquireExistingCompany(company: PublicCompany, buyoutOffer: Double): Result<Unit> =
        repo.updateState { cur ->
            require(company.ownerId != OFFLINE_UID) { "You already control this corporation." }
            if (cur.profile.cashBalance < buyoutOffer) throw IllegalStateException("Insufficient funds for M&A buyout.")
            val newCash = cur.profile.cashBalance - buyoutOffer
            val biz = PlayerBusiness(
                id = "biz_${UUID.randomUUID()}", userId = OFFLINE_UID, publicCompanyId = company.id,
                name = company.name, industry = company.industry, countryId = company.countryId, cityId = company.cityId,
                cashReserve = buyoutOffer * 0.15, revenuePerTick = (company.revenuePerTick * 0.05).coerceAtLeast(1500.0),
                expensesPerTick = (company.revenuePerTick * 0.025).coerceAtLeast(600.0),
                inventoryUnits = 400L, warehouseCapacity = 1200L, branchesCount = 3L,
                employeesCount = company.employeeCount.coerceAtMost(5000L), avgSalary = company.salaryOffered / 10.0,
                debtAmount = 0.0, valuation = buyoutOffer, creditRating = company.creditRating,
                status = "ACTIVE", publiclyTraded = company.publiclyTraded
            )
            val entry = newLedger("MA_ACQUISITION", "Acquired ${company.name} (${company.ticker})", -buyoutOffer, 0.0, newCash)
            cur.copy(
                profile = cur.profile.copy(cashBalance = newCash),
                companies = cur.companies.map { c -> if (c.id == company.id) c.copy(ownerId = OFFLINE_UID, status = "ACTIVE") else c },
                businesses = listOf(biz) + cur.businesses,
                ledger = listOf(entry) + cur.ledger
            )
        }

    suspend fun manageBusinessOperation(business: PlayerBusiness, action: String): Result<Unit> =
        repo.updateState { cur ->
            var newCash = cur.profile.cashBalance
            var nextEntry: LedgerEntry? = null
            var updatedBiz = business
            when (action) {
                "HIRE" -> {
                    val cost = 2500.0
                    if (newCash < cost) throw IllegalStateException("Need $2,500 recruitment fee.")
                    newCash -= cost
                    updatedBiz = business.copy(
                        employeesCount = (business.employeesCount + 2L).coerceAtMost(50000L),
                        revenuePerTick = business.revenuePerTick + 450.0
                    )
                    nextEntry = newLedger("BIZ_HIRE", "Hired 2 specialists at ${business.name}", -cost, 0.0, newCash)
                }
                "EXPAND_BRANCH" -> {
                    val cost = 15000.0
                    if (newCash < cost) throw IllegalStateException("Need $15,000 to open a new branch.")
                    newCash -= cost
                    updatedBiz = business.copy(
                        branchesCount = (business.branchesCount + 1L).coerceAtMost(500L),
                        warehouseCapacity = business.warehouseCapacity + 250L,
                        revenuePerTick = business.revenuePerTick + 1200.0,
                        valuation = business.valuation + 20000.0
                    )
                    nextEntry = newLedger("BIZ_EXPANSION", "Opened branch for ${business.name}", -cost, 0.0, newCash)
                }
                "LAYOFF" -> {
                    updatedBiz = business.copy(
                        employeesCount = (business.employeesCount - 1L).coerceAtLeast(1L),
                        expensesPerTick = (business.expensesPerTick * 0.92).coerceAtLeast(50.0)
                    )
                }
                "RESTRUCTURE" -> {
                    val fee = 3000.0
                    if (newCash < fee) throw IllegalStateException("Need $3,000 restructuring legal fee.")
                    newCash -= fee
                    updatedBiz = business.copy(status = "ACTIVE", debtAmount = business.debtAmount * 0.5, cashReserve = business.cashReserve + 5000.0)
                }
                "LIQUIDATE" -> {
                    val payout = (business.valuation * 0.45 + business.cashReserve - business.debtAmount).coerceAtLeast(1000.0)
                    newCash += payout
                    updatedBiz = business.copy(status = "BANKRUPT", cashReserve = 0.0, valuation = 0.0)
                    nextEntry = newLedger("BIZ_LIQUIDATION", "Liquidated ${business.name}", payout, 0.0, newCash)
                }
            }
            cur.copy(
                profile = cur.profile.copy(cashBalance = newCash),
                businesses = cur.businesses.map { b -> if (b.id == business.id) updatedBiz else b },
                ledger = if (nextEntry != null) listOf(nextEntry) + cur.ledger else cur.ledger
            )
        }

    suspend fun runForNationalOffice(country: WorldCountry, candidateName: String): Result<Unit> =
        repo.updateState { cur ->
            val currentCountry = cur.countries.firstOrNull { it.id == country.id } ?: country
            if (currentCountry.governorUserId.isNotBlank() && currentCountry.governorUserId != OFFLINE_UID) {
                throw IllegalStateException("Seat already held by ${currentCountry.governorName}.")
            }
            val campaignCost = 25000.0
            if (cur.profile.cashBalance < campaignCost) throw IllegalStateException("Election campaign requires $25,000.")
            val safeGovName = candidateName.trim().ifBlank { "Governor" }.take(50)
            cur.copy(
                profile = cur.profile.copy(
                    cashBalance = cur.profile.cashBalance - campaignCost,
                    politicalRole = "Head of State",
                    governedCountryId = country.id,
                    skillPolitics = (cur.profile.skillPolitics + 12L).coerceAtMost(100L)
                ),
                countries = cur.countries.map { c ->
                    if (c.id == country.id) {
                        c.copy(
                            governorUserId = OFFLINE_UID,
                            governorName = safeGovName,
                            cabinetSummary = "Leader: ${safeGovName.take(30)} | Treasury Active"
                        )
                    } else c
                }
            )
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
    ): Result<Unit> = repo.updateState { cur ->
        cur.copy(
            countries = cur.countries.map { c ->
                if (c.id == country.id) {
                    c.copy(
                        governorUserId = OFFLINE_UID,
                        incomeTaxRate = incomeTax.coerceIn(0.02, 0.55),
                        corporateTaxRate = corpTax.coerceIn(0.02, 0.50),
                        salesTaxRate = salesTax.coerceIn(0.0, 0.25),
                        importTariffRate = importTariff.coerceIn(0.0, 0.45),
                        centralBankRate = cbRate.coerceIn(0.0025, 0.30),
                        infrastructureScore = (c.infrastructureScore + if (infraSpendBillions > 0) 2L else 0L).coerceIn(0L, 100L),
                        publicDebtBillions = (c.publicDebtBillions + infraSpendBillions).coerceAtLeast(0.0),
                        activeLaw = activeLaw.trim().ifBlank { c.activeLaw }.take(120)
                    )
                } else c
            }
        )
    }
}
