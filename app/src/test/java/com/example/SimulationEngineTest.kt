package com.example

import com.example.engine.SimulationEngine
import com.example.engine.WorldSeedCatalog
import com.example.model.BankAccountRecord
import com.example.model.BondPosition
import com.example.model.DerivativePosition
import com.example.model.LoanRecord
import com.example.model.PhysicalAsset
import com.example.model.PlayerBusiness
import com.example.model.PlayerProfile
import com.example.model.PortfolioHolding
import com.example.model.TradeContract
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SimulationEngineTest {

    @Test
    fun worldSeedCatalog_hasCompleteInitialWorld() {
        val countries = WorldSeedCatalog.seedCountries()
        val companies = WorldSeedCatalog.seedCompanies()
        val banks = WorldSeedCatalog.seedBanks()
        val offers = WorldSeedCatalog.seedTradeOffers()
        val events = WorldSeedCatalog.seedWorldEvents()

        assertTrue(countries.size >= 16)
        assertTrue(companies.size >= 10)
        assertTrue(banks.size >= 6)
        assertTrue(offers.size >= 7)
        assertTrue(events.size >= 2)
        assertEquals(5, WorldSeedCatalog.initialCryptos().size)
        assertEquals(8, WorldSeedCatalog.initialCommodities().size)
        assertEquals(4, WorldSeedCatalog.initialIndices().size)
        assertTrue(WorldSeedCatalog.assetCatalog.size >= 12)
    }

    @Test
    fun simulatePlayerTicks_scalesSalaryBusinessesBondsContractsMiningAndTaxes() {
        val usa = WorldSeedCatalog.seedCountries()["usa"]
        val profile = PlayerProfile(
            userId = "u1",
            displayName = "Aurelius",
            countryId = "usa",
            cashBalance = 50000.0,
            salary = 10000.0,
            miningHashRate = 20L,
            health = 90L,
            energy = 90L,
            hunger = 90L
        )
        val biz = PlayerBusiness(
            id = "b1",
            userId = "u1",
            name = "Apex Logistics",
            industry = "Logistics",
            cashReserve = 10000.0,
            revenuePerTick = 2000.0,
            expensesPerTick = 400.0,
            inventoryUnits = 200L,
            warehouseCapacity = 500L,
            branchesCount = 2L,
            employeesCount = 4L,
            avgSalary = 240.0,
            valuation = 40000.0,
            status = "ACTIVE"
        )
        val account = BankAccountRecord(
            id = "acc1",
            userId = "u1",
            balance = 20000.0,
            interestRate = 0.05,
            active = true
        )
        val bond = BondPosition(
            id = "bond1",
            userId = "u1",
            issuerName = "US Treasury",
            principal = 10000.0,
            couponRate = 0.06,
            ticksRemaining = 2L,
            status = "ACTIVE"
        )
        val contract = TradeContract(
            id = "c1",
            userId = "u1",
            commodity = "Copper Ore",
            contractValue = 5000.0,
            ticksRemaining = 2L,
            status = "IN_TRANSIT"
        )
        val holding = PortfolioHolding(
            id = "h1",
            userId = "u1",
            assetClass = "STOCK",
            symbol = "APX",
            quantity = 100.0,
            currentPrice = 150.0,
            dividendYield = 0.04
        )
        val asset = PhysicalAsset(
            id = "a1",
            userId = "u1",
            name = "Manhattan Tower",
            currentValue = 50000.0,
            maintenancePerTick = 50.0,
            yieldPerTick = 400.0,
            conditionPct = 100L
        )
        val deriv = DerivativePosition(
            id = "d1",
            userId = "u1",
            underlyingSymbol = "BTCX",
            contractType = "FUTURE",
            direction = "LONG",
            strikePrice = 60000.0,
            entryPrice = 60000.0,
            notionalUnits = 1.0,
            marginLocked = 5000.0,
            ticksToExpiry = 2L,
            status = "OPEN"
        )

        val outcome = SimulationEngine.simulatePlayerTicks(
            ticks = 3L,
            elapsedMinutes = 5L,
            profile = profile,
            country = usa,
            businesses = listOf(biz),
            accounts = listOf(account),
            holdings = listOf(holding),
            bonds = listOf(bond),
            loans = emptyList(),
            assets = listOf(asset),
            contracts = listOf(contract),
            derivatives = listOf(deriv),
            activeEvents = emptyList(),
            quotePriceLookup = { sym -> if (sym == "BTCX") 63000.0 else null }
        )

        assertEquals(3L, outcome.summary.ticksProcessed)
        assertTrue(outcome.summary.salaryEarned > 0.0)
        assertTrue(outcome.summary.businessNetProfit > 0.0)
        assertTrue(outcome.summary.dividendsAndYield > 0.0)
        assertTrue(outcome.summary.taxesAssessed > 0.0)
        assertTrue(outcome.summary.miningRewardsValue > 0.0)
        assertEquals(1, outcome.summary.contractsDelivered)
        assertEquals("DELIVERED", outcome.updatedContracts.first().status)
        assertEquals("MATURED", outcome.updatedBonds.first().status)
        assertEquals("SETTLED", outcome.updatedDerivatives.first().status)
        assertEquals(3000.0, outcome.updatedDerivatives.first().realizedPnl, 0.01)
        assertTrue(outcome.updatedProfile.cashBalance > profile.cashBalance)
        assertFalse(outcome.updatedProfile.bankrupt)
        assertEquals(3L, outcome.updatedProfile.totalTicksSimulated)
    }

    @Test
    fun simulatePlayerTicks_detectsBankruptcyWhenDebtExceedsEquity() {
        val profile = PlayerProfile(
            userId = "u2",
            cashBalance = 0.0,
            salary = 0.0,
            health = 80L,
            energy = 80L,
            hunger = 80L
        )
        val loan = LoanRecord(
            id = "l1",
            userId = "u2",
            principal = 100000.0,
            remainingBalance = 100000.0,
            interestRate = 0.12,
            status = "ACTIVE"
        )

        val outcome = SimulationEngine.simulatePlayerTicks(
            ticks = 1L,
            elapsedMinutes = 1L,
            profile = profile,
            country = null,
            businesses = emptyList(),
            accounts = emptyList(),
            holdings = emptyList(),
            bonds = emptyList(),
            loans = listOf(loan),
            assets = emptyList(),
            contracts = emptyList(),
            derivatives = emptyList(),
            activeEvents = emptyList(),
            quotePriceLookup = { null }
        )

        assertTrue(outcome.updatedProfile.netWorth < -5000.0)
        assertTrue(outcome.updatedProfile.bankrupt)
    }

    @Test
    fun simulateMarketQuotes_andNpcCompanies_updatePricesAndHistories() {
        val countries = WorldSeedCatalog.seedCountries().values.toList()
        val companies = WorldSeedCatalog.seedCompanies().values.toList()
        val events = WorldSeedCatalog.seedWorldEvents().values.toList()

        val (cryptos, commodities, indices) = SimulationEngine.simulateMarketQuotes(
            WorldSeedCatalog.initialCryptos(),
            WorldSeedCatalog.initialCommodities(),
            WorldSeedCatalog.initialIndices(),
            events,
            seed = 42L
        )
        assertEquals(5, cryptos.size)
        assertTrue(cryptos.all { it.priceUsd >= 1.0 && it.history.size <= 16 })
        assertTrue(commodities.all { it.priceUsd >= 0.5 })
        assertTrue(indices.all { it.points >= 250.0 })

        val nextCompanies = SimulationEngine.simulateNpcCompanies(companies, countries, events, seed = 42L)
        assertEquals(companies.size, nextCompanies.size)
        assertTrue(nextCompanies.all { it.sharePrice > 0.0 && it.valuation > 0.0 })

        val generatedEvent = SimulationEngine.generateRandomWorldEvent(seed = 99L, countries = countries)
        assertTrue(generatedEvent.id.startsWith("evt_99_"))
        assertTrue(generatedEvent.active)
    }
}
