package com.example.engine

import com.example.model.CommodityQuote
import com.example.model.CryptoQuote
import com.example.model.FinancialInstitution
import com.example.model.MarketIndexQuote
import com.example.model.PublicCompany
import com.example.model.TradeOffer
import com.example.model.WorldCountry
import com.example.model.WorldEvent

object WorldSeedCatalog {

    val allIndustries = listOf(
        "Technology", "Finance", "Retail", "Wholesale", "Manufacturing",
        "Transportation", "Construction", "Agriculture", "Energy",
        "Mining", "Services", "Logistics"
    )

    val educationTiers = listOf(
        Triple("High School", 0.0, 0L),
        Triple("Bachelor of Commerce", 2500.0, 8L),
        Triple("Master of Finance (MBA)", 8500.0, 18L),
        Triple("PhD Macroeconomic Policy", 22000.0, 32L)
    )

    val assetCatalog = listOf(
        AssetTemplate("VEHICLE", "Executive Fleet Sedan", 42000.0, 40.0, 110.0),
        AssetTemplate("TRUCK", "Heavy Freight Convoy", 145000.0, 120.0, 420.0),
        AssetTemplate("SHIP", "Panamax Cargo Vessel", 2800000.0, 1800.0, 7400.0),
        AssetTemplate("AIRCRAFT", "Transcontinental Cargo Jet", 9500000.0, 5200.0, 24000.0),
        AssetTemplate("WAREHOUSE", "Automated Logistics Hub", 380000.0, 260.0, 1150.0),
        AssetTemplate("FACTORY", "Precision Manufacturing Plant", 1250000.0, 850.0, 3900.0),
        AssetTemplate("LAND", "Prime Commercial Plot", 210000.0, 45.0, 480.0),
        AssetTemplate("BUILDING", "Financial District Tower", 4600000.0, 2100.0, 11800.0),
        AssetTemplate("PORT", "Deepwater Container Terminal", 18000000.0, 7800.0, 46000.0),
        AssetTemplate("AIRPORT", "Regional Cargo Airfield", 24000000.0, 9500.0, 62000.0),
        AssetTemplate("EQUIPMENT", "Industrial Robotics Line", 95000.0, 85.0, 310.0),
        AssetTemplate("INFRASTRUCTURE", "Solar Microgrid Station", 750000.0, 320.0, 2150.0)
    )

    data class AssetTemplate(
        val category: String,
        val name: String,
        val price: Double,
        val maintenancePerTick: Double,
        val yieldPerTick: Double
    )

    fun seedCountries(): Map<String, WorldCountry> = mapOf(
        "usa" to WorldCountry(
            id = "usa", name = "United States", code = "US", capital = "Washington, D.C.",
            currencyCode = "USD", fxToUsd = 1.0, populationMillions = 335.0, gdpBillions = 27360.0,
            inflationRate = 0.028, centralBankRate = 0.0475, incomeTaxRate = 0.22, corporateTaxRate = 0.21,
            salesTaxRate = 0.07, importTariffRate = 0.05, exportTariffRate = 0.02,
            publicDebtBillions = 33100.0, treasuryBalanceBillions = 4900.0, infrastructureScore = 88L,
            portsCount = 42L, airportsCount = 135L,
            resources = listOf("Crude Oil", "Natural Gas", "Wheat", "Copper"),
            industries = listOf("Technology", "Finance", "Energy", "Manufacturing"),
            cities = listOf("New York", "San Francisco", "Chicago", "Houston"),
            tradeAgreementWith = listOf("uk", "canada", "japan", "germany"),
            cabinetSummary = "Treasury: M. Chen | Commerce: E. Thorne | Fed: R. Vance",
            activeLaw = "Capital Markets & Innovation Act"
        ),
        "germany" to WorldCountry(
            id = "germany", name = "Germany", code = "DE", capital = "Berlin",
            currencyCode = "EUR", fxToUsd = 1.08, populationMillions = 84.4, gdpBillions = 4456.0,
            inflationRate = 0.024, centralBankRate = 0.0375, incomeTaxRate = 0.28, corporateTaxRate = 0.25,
            salesTaxRate = 0.19, importTariffRate = 0.04, exportTariffRate = 0.01,
            publicDebtBillions = 2850.0, treasuryBalanceBillions = 1650.0, infrastructureScore = 91L,
            portsCount = 14L, airportsCount = 38L,
            resources = listOf("Coal", "Potash", "Timber", "Precision Steel"),
            industries = listOf("Manufacturing", "Transportation", "Logistics", "Energy"),
            cities = listOf("Berlin", "Frankfurt", "Munich", "Hamburg"),
            tradeAgreementWith = listOf("france", "usa", "uk", "switzerland"),
            cabinetSummary = "Finance: K. Weber | Industry: H. Lindemann",
            activeLaw = "European Industrial Corridor Charter"
        ),
        "japan" to WorldCountry(
            id = "japan", name = "Japan", code = "JP", capital = "Tokyo",
            currencyCode = "JPY", fxToUsd = 0.0067, populationMillions = 124.5, gdpBillions = 4213.0,
            inflationRate = 0.019, centralBankRate = 0.0075, incomeTaxRate = 0.25, corporateTaxRate = 0.23,
            salesTaxRate = 0.10, importTariffRate = 0.04, exportTariffRate = 0.01,
            publicDebtBillions = 9800.0, treasuryBalanceBillions = 1420.0, infrastructureScore = 96L,
            portsCount = 34L, airportsCount = 52L,
            resources = listOf("Silicon", "Fisheries", "Robotics", "Geothermal"),
            industries = listOf("Technology", "Manufacturing", "Logistics", "Finance"),
            cities = listOf("Tokyo", "Osaka", "Yokohama", "Nagoya"),
            tradeAgreementWith = listOf("usa", "singapore", "australia", "south_korea"),
            cabinetSummary = "Finance: K. Sato | Tech: Y. Takahashi",
            activeLaw = "Automation & Maritime Export Mandate"
        ),
        "uk" to WorldCountry(
            id = "uk", name = "United Kingdom", code = "GB", capital = "London",
            currencyCode = "GBP", fxToUsd = 1.27, populationMillions = 67.7, gdpBillions = 3340.0,
            inflationRate = 0.031, centralBankRate = 0.0475, incomeTaxRate = 0.24, corporateTaxRate = 0.25,
            salesTaxRate = 0.20, importTariffRate = 0.04, exportTariffRate = 0.01,
            publicDebtBillions = 3100.0, treasuryBalanceBillions = 1150.0, infrastructureScore = 89L,
            portsCount = 26L, airportsCount = 44L,
            resources = listOf("North Sea Oil", "Natural Gas", "FinTech"),
            industries = listOf("Finance", "Services", "Technology", "Logistics"),
            cities = listOf("London", "Manchester", "Edinburgh", "Birmingham"),
            tradeAgreementWith = listOf("usa", "canada", "singapore", "australia"),
            cabinetSummary = "Exchequer: A. Sterling | Trade: C. Kensington",
            activeLaw = "City of London Clearinghouse Accord"
        ),
        "china" to WorldCountry(
            id = "china", name = "China", code = "CN", capital = "Beijing",
            currencyCode = "CNY", fxToUsd = 0.138, populationMillions = 1410.0, gdpBillions = 17795.0,
            inflationRate = 0.016, centralBankRate = 0.031, incomeTaxRate = 0.20, corporateTaxRate = 0.25,
            salesTaxRate = 0.13, importTariffRate = 0.07, exportTariffRate = 0.03,
            publicDebtBillions = 14200.0, treasuryBalanceBillions = 3850.0, infrastructureScore = 92L,
            portsCount = 54L, airportsCount = 110L,
            resources = listOf("Rare Earths", "Lithium", "Coal", "Steel"),
            industries = listOf("Manufacturing", "Mining", "Wholesale", "Logistics"),
            cities = listOf("Shanghai", "Beijing", "Shenzhen", "Guangzhou"),
            tradeAgreementWith = listOf("singapore", "brazil", "saudi_arabia"),
            cabinetSummary = "Treasury: L. Wei | Industry: Z. Ming",
            activeLaw = "Global Supply Chain & Port Expansion"
        ),
        "switzerland" to WorldCountry(
            id = "switzerland", name = "Switzerland", code = "CH", capital = "Bern",
            currencyCode = "CHF", fxToUsd = 1.13, populationMillions = 8.9, gdpBillions = 885.0,
            inflationRate = 0.014, centralBankRate = 0.015, incomeTaxRate = 0.14, corporateTaxRate = 0.14,
            salesTaxRate = 0.08, importTariffRate = 0.02, exportTariffRate = 0.005,
            publicDebtBillions = 310.0, treasuryBalanceBillions = 420.0, infrastructureScore = 97L,
            portsCount = 2L, airportsCount = 12L,
            resources = listOf("Hydro Power", "Gold Refining", "Pharma"),
            industries = listOf("Finance", "Services", "Technology", "Manufacturing"),
            cities = listOf("Zurich", "Geneva", "Basel", "Bern"),
            tradeAgreementWith = listOf("germany", "france", "uk", "singapore"),
            cabinetSummary = "Treasury: L. Keller | Central Bank: M. Brunner",
            activeLaw = "Neutral Reserve & Bullion Act"
        ),
        "uae" to WorldCountry(
            id = "uae", name = "United Arab Emirates", code = "AE", capital = "Abu Dhabi",
            currencyCode = "AED", fxToUsd = 0.272, populationMillions = 9.9, gdpBillions = 509.0,
            inflationRate = 0.022, centralBankRate = 0.049, incomeTaxRate = 0.02, corporateTaxRate = 0.09,
            salesTaxRate = 0.05, importTariffRate = 0.04, exportTariffRate = 0.01,
            publicDebtBillions = 160.0, treasuryBalanceBillions = 980.0, infrastructureScore = 95L,
            portsCount = 12L, airportsCount = 18L,
            resources = listOf("Crude Oil", "Natural Gas", "Solar"),
            industries = listOf("Energy", "Logistics", "Finance", "Construction"),
            cities = listOf("Dubai", "Abu Dhabi", "Sharjah"),
            tradeAgreementWith = listOf("india", "singapore", "uk", "saudi_arabia"),
            cabinetSummary = "Economy: A. Al-Maktoum | Energy: S. Al-Nahyan",
            activeLaw = "Free Trade Hub & Sovereign Fund Decree"
        ),
        "singapore" to WorldCountry(
            id = "singapore", name = "Singapore", code = "SG", capital = "Singapore",
            currencyCode = "SGD", fxToUsd = 0.745, populationMillions = 5.9, gdpBillions = 501.0,
            inflationRate = 0.021, centralBankRate = 0.035, incomeTaxRate = 0.15, corporateTaxRate = 0.17,
            salesTaxRate = 0.09, importTariffRate = 0.01, exportTariffRate = 0.005,
            publicDebtBillions = 840.0, treasuryBalanceBillions = 690.0, infrastructureScore = 98L,
            portsCount = 6L, airportsCount = 4L,
            resources = listOf("Maritime Strait", "FinTech", "Semiconductors"),
            industries = listOf("Logistics", "Finance", "Wholesale", "Technology"),
            cities = listOf("Marina Bay", "Jurong", "Changi"),
            tradeAgreementWith = listOf("usa", "japan", "uk", "china", "uae"),
            cabinetSummary = "Monetary Authority: T. Lim | Trade: W. Tan",
            activeLaw = "Zero-Friction Maritime Clearing Act"
        ),
        "france" to WorldCountry(
            id = "france", name = "France", code = "FR", capital = "Paris",
            currencyCode = "EUR", fxToUsd = 1.08, populationMillions = 68.2, gdpBillions = 3031.0,
            inflationRate = 0.025, centralBankRate = 0.0375, incomeTaxRate = 0.29, corporateTaxRate = 0.25,
            salesTaxRate = 0.20, importTariffRate = 0.04, exportTariffRate = 0.01,
            publicDebtBillions = 3350.0, treasuryBalanceBillions = 1100.0, infrastructureScore = 90L,
            portsCount = 18L, airportsCount = 42L,
            resources = listOf("Nuclear Energy", "Wheat", "Aerospace"),
            industries = listOf("Energy", "Retail", "Agriculture", "Transportation"),
            cities = listOf("Paris", "Lyon", "Marseille", "Toulouse"),
            tradeAgreementWith = listOf("germany", "switzerland", "uk"),
            cabinetSummary = "Economy: C. Moreau | Industry: J. Laurent",
            activeLaw = "Clean Nuclear & Aerospace Accord"
        ),
        "south_korea" to WorldCountry(
            id = "south_korea", name = "South Korea", code = "KR", capital = "Seoul",
            currencyCode = "KRW", fxToUsd = 0.00074, populationMillions = 51.7, gdpBillions = 1713.0,
            inflationRate = 0.023, centralBankRate = 0.0325, incomeTaxRate = 0.24, corporateTaxRate = 0.24,
            salesTaxRate = 0.10, importTariffRate = 0.05, exportTariffRate = 0.01,
            publicDebtBillions = 890.0, treasuryBalanceBillions = 580.0, infrastructureScore = 94L,
            portsCount = 16L, airportsCount = 15L,
            resources = listOf("Semiconductors", "Shipbuilding", "Battery Tech"),
            industries = listOf("Technology", "Manufacturing", "Transportation", "Logistics"),
            cities = listOf("Seoul", "Busan", "Incheon"),
            tradeAgreementWith = listOf("usa", "japan", "singapore"),
            cabinetSummary = "Finance: J. Park | Trade: H. Kim",
            activeLaw = "Next-Gen Semiconductor Export Act"
        ),
        "brazil" to WorldCountry(
            id = "brazil", name = "Brazil", code = "BR", capital = "Brasilia",
            currencyCode = "BRL", fxToUsd = 0.195, populationMillions = 216.0, gdpBillions = 2174.0,
            inflationRate = 0.044, centralBankRate = 0.105, incomeTaxRate = 0.22, corporateTaxRate = 0.25,
            salesTaxRate = 0.17, importTariffRate = 0.11, exportTariffRate = 0.03,
            publicDebtBillions = 1780.0, treasuryBalanceBillions = 540.0, infrastructureScore = 71L,
            portsCount = 24L, airportsCount = 65L,
            resources = listOf("Coffee", "Iron Ore", "Crude Oil", "Timber"),
            industries = listOf("Agriculture", "Mining", "Energy", "Construction"),
            cities = listOf("Sao Paulo", "Rio de Janeiro", "Brasilia", "Santos"),
            tradeAgreementWith = listOf("china", "usa"),
            cabinetSummary = "Treasury: R. Silva | Agriculture: M. Costa",
            activeLaw = "Agri-Mining Export Expansion"
        ),
        "india" to WorldCountry(
            id = "india", name = "India", code = "IN", capital = "New Delhi",
            currencyCode = "INR", fxToUsd = 0.012, populationMillions = 1428.0, gdpBillions = 3550.0,
            inflationRate = 0.048, centralBankRate = 0.065, incomeTaxRate = 0.20, corporateTaxRate = 0.22,
            salesTaxRate = 0.12, importTariffRate = 0.09, exportTariffRate = 0.02,
            publicDebtBillions = 2900.0, treasuryBalanceBillions = 890.0, infrastructureScore = 76L,
            portsCount = 22L, airportsCount = 85L,
            resources = listOf("IT Talent", "Iron Ore", "Wheat", "Solar"),
            industries = listOf("Technology", "Services", "Manufacturing", "Agriculture"),
            cities = listOf("Mumbai", "Bengaluru", "New Delhi", "Chennai"),
            tradeAgreementWith = listOf("uae", "singapore", "japan"),
            cabinetSummary = "Finance: A. Patel | Digital: R. Sharma",
            activeLaw = "Digital Infrastructure & Manufacturing Push"
        ),
        "canada" to WorldCountry(
            id = "canada", name = "Canada", code = "CA", capital = "Ottawa",
            currencyCode = "CAD", fxToUsd = 0.73, populationMillions = 40.1, gdpBillions = 2140.0,
            inflationRate = 0.026, centralBankRate = 0.0425, incomeTaxRate = 0.26, corporateTaxRate = 0.21,
            salesTaxRate = 0.13, importTariffRate = 0.04, exportTariffRate = 0.01,
            publicDebtBillions = 1950.0, treasuryBalanceBillions = 640.0, infrastructureScore = 87L,
            portsCount = 19L, airportsCount = 58L,
            resources = listOf("Crude Oil", "Gold", "Wheat", "Timber"),
            industries = listOf("Mining", "Energy", "Agriculture", "Finance"),
            cities = listOf("Toronto", "Vancouver", "Montreal", "Calgary"),
            tradeAgreementWith = listOf("usa", "uk"),
            cabinetSummary = "Finance: D. Mercer | Resources: S. Tremblay",
            activeLaw = "Northern Critical Minerals Pact"
        ),
        "australia" to WorldCountry(
            id = "australia", name = "Australia", code = "AU", capital = "Canberra",
            currencyCode = "AUD", fxToUsd = 0.66, populationMillions = 26.6, gdpBillions = 1724.0,
            inflationRate = 0.032, centralBankRate = 0.0435, incomeTaxRate = 0.25, corporateTaxRate = 0.25,
            salesTaxRate = 0.10, importTariffRate = 0.03, exportTariffRate = 0.01,
            publicDebtBillions = 920.0, treasuryBalanceBillions = 480.0, infrastructureScore = 88L,
            portsCount = 21L, airportsCount = 46L,
            resources = listOf("Lithium", "Iron Ore", "Gold", "Natural Gas"),
            industries = listOf("Mining", "Agriculture", "Energy", "Finance"),
            cities = listOf("Sydney", "Melbourne", "Perth", "Brisbane"),
            tradeAgreementWith = listOf("usa", "uk", "japan", "singapore"),
            cabinetSummary = "Treasury: L. Mitchell | Mining: B. Cooper",
            activeLaw = "Pacific Lithium & LNG Corridor"
        ),
        "saudi_arabia" to WorldCountry(
            id = "saudi_arabia", name = "Saudi Arabia", code = "SA", capital = "Riyadh",
            currencyCode = "SAR", fxToUsd = 0.267, populationMillions = 36.9, gdpBillions = 1068.0,
            inflationRate = 0.020, centralBankRate = 0.0525, incomeTaxRate = 0.05, corporateTaxRate = 0.15,
            salesTaxRate = 0.15, importTariffRate = 0.05, exportTariffRate = 0.02,
            publicDebtBillions = 290.0, treasuryBalanceBillions = 1120.0, infrastructureScore = 86L,
            portsCount = 11L, airportsCount = 28L,
            resources = listOf("Crude Oil", "Natural Gas", "Solar"),
            industries = listOf("Energy", "Construction", "Logistics", "Finance"),
            cities = listOf("Riyadh", "Jeddah", "Dammam"),
            tradeAgreementWith = listOf("uae", "china"),
            cabinetSummary = "Finance: F. Al-Saud | Energy: K. Al-Harbi",
            activeLaw = "Vision Sovereign Diversification Fund"
        ),
        "nigeria" to WorldCountry(
            id = "nigeria", name = "Nigeria", code = "NG", capital = "Abuja",
            currencyCode = "NGN", fxToUsd = 0.0007, populationMillions = 223.8, gdpBillions = 477.0,
            inflationRate = 0.145, centralBankRate = 0.185, incomeTaxRate = 0.18, corporateTaxRate = 0.24,
            salesTaxRate = 0.075, importTariffRate = 0.12, exportTariffRate = 0.03,
            publicDebtBillions = 120.0, treasuryBalanceBillions = 65.0, infrastructureScore = 54L,
            portsCount = 8L, airportsCount = 22L,
            resources = listOf("Crude Oil", "Natural Gas", "Agriculture"),
            industries = listOf("Energy", "Agriculture", "Retail", "Construction"),
            cities = listOf("Lagos", "Abuja", "Port Harcourt"),
            tradeAgreementWith = listOf("uk", "brazil"),
            cabinetSummary = "Finance: O. Adeyemi | Commerce: C. Okafor",
            activeLaw = "West African Port Modernization Plan"
        )
    )

    fun seedCompanies(): Map<String, PublicCompany> = mapOf(
        "comp_apex" to PublicCompany(
            id = "comp_apex", ownerId = "npc_system", name = "Apex Meridian Tech", ticker = "APEX",
            industry = "Technology", countryId = "usa", cityId = "San Francisco",
            sharePrice = 184.50, totalShares = 500000L, availableShares = 220000L, dividendYield = 0.015,
            valuation = 92250000.0, revenuePerTick = 420000.0, profitMargin = 0.26,
            employeeCount = 1400L, openJobsCount = 45L, salaryOffered = 6400.0,
            creditRating = "AAA", status = "ACTIVE", publiclyTraded = true, npcControlled = true
        ),
        "comp_helios" to PublicCompany(
            id = "comp_helios", ownerId = "npc_system", name = "Helios Global Energy", ticker = "HLOS",
            industry = "Energy", countryId = "saudi_arabia", cityId = "Riyadh",
            sharePrice = 92.40, totalShares = 800000L, availableShares = 350000L, dividendYield = 0.048,
            valuation = 73920000.0, revenuePerTick = 510000.0, profitMargin = 0.22,
            employeeCount = 2100L, openJobsCount = 60L, salaryOffered = 5200.0,
            creditRating = "AA", status = "ACTIVE", publiclyTraded = true, npcControlled = true
        ),
        "comp_rhein" to PublicCompany(
            id = "comp_rhein", ownerId = "npc_system", name = "RheinWerk Manufacturing", ticker = "RHEIN",
            industry = "Manufacturing", countryId = "germany", cityId = "Munich",
            sharePrice = 138.20, totalShares = 400000L, availableShares = 160000L, dividendYield = 0.032,
            valuation = 55280000.0, revenuePerTick = 290000.0, profitMargin = 0.16,
            employeeCount = 1800L, openJobsCount = 50L, salaryOffered = 4800.0,
            creditRating = "AA", status = "ACTIVE", publiclyTraded = true, npcControlled = true
        ),
        "comp_pacific" to PublicCompany(
            id = "comp_pacific", ownerId = "npc_system", name = "Pacific Maritime Logistics", ticker = "PML",
            industry = "Logistics", countryId = "singapore", cityId = "Marina Bay",
            sharePrice = 64.80, totalShares = 600000L, availableShares = 280000L, dividendYield = 0.036,
            valuation = 38880000.0, revenuePerTick = 215000.0, profitMargin = 0.15,
            employeeCount = 950L, openJobsCount = 35L, salaryOffered = 4100.0,
            creditRating = "A", status = "ACTIVE", publiclyTraded = true, npcControlled = true
        ),
        "comp_zurich" to PublicCompany(
            id = "comp_zurich", ownerId = "npc_system", name = "Helvetia Sovereign Bancorp", ticker = "HSB",
            industry = "Finance", countryId = "switzerland", cityId = "Zurich",
            sharePrice = 212.00, totalShares = 350000L, availableShares = 120000L, dividendYield = 0.041,
            valuation = 74200000.0, revenuePerTick = 380000.0, profitMargin = 0.29,
            employeeCount = 720L, openJobsCount = 20L, salaryOffered = 7200.0,
            creditRating = "AAA", status = "ACTIVE", publiclyTraded = true, npcControlled = true
        ),
        "comp_tokyo" to PublicCompany(
            id = "comp_tokyo", ownerId = "npc_system", name = "Kurogane Robotics Corp", ticker = "KRG",
            industry = "Technology", countryId = "japan", cityId = "Tokyo",
            sharePrice = 156.30, totalShares = 450000L, availableShares = 190000L, dividendYield = 0.018,
            valuation = 70335000.0, revenuePerTick = 340000.0, profitMargin = 0.21,
            employeeCount = 1250L, openJobsCount = 30L, salaryOffered = 5600.0,
            creditRating = "AA", status = "ACTIVE", publiclyTraded = true, npcControlled = true
        ),
        "comp_andes" to PublicCompany(
            id = "comp_andes", ownerId = "npc_system", name = "Southern Cross Mining", ticker = "SCM",
            industry = "Mining", countryId = "australia", cityId = "Perth",
            sharePrice = 48.75, totalShares = 700000L, availableShares = 310000L, dividendYield = 0.052,
            valuation = 34125000.0, revenuePerTick = 195000.0, profitMargin = 0.19,
            employeeCount = 1100L, openJobsCount = 40L, salaryOffered = 4500.0,
            creditRating = "A", status = "ACTIVE", publiclyTraded = true, npcControlled = true
        ),
        "comp_metro" to PublicCompany(
            id = "comp_metro", ownerId = "npc_system", name = "Crown Retail Holdings", ticker = "CRWN",
            industry = "Retail", countryId = "uk", cityId = "London",
            sharePrice = 37.90, totalShares = 500000L, availableShares = 260000L, dividendYield = 0.028,
            valuation = 18950000.0, revenuePerTick = 160000.0, profitMargin = 0.11,
            employeeCount = 2400L, openJobsCount = 85L, salaryOffered = 2900.0,
            creditRating = "BBB", status = "ACTIVE", publiclyTraded = true, npcControlled = true
        ),
        "comp_skyline" to PublicCompany(
            id = "comp_skyline", ownerId = "npc_system", name = "Vanguard Constructors", ticker = "VGDC",
            industry = "Construction", countryId = "uae", cityId = "Dubai",
            sharePrice = 79.10, totalShares = 420000L, availableShares = 175000L, dividendYield = 0.030,
            valuation = 33222000.0, revenuePerTick = 220000.0, profitMargin = 0.17,
            employeeCount = 1650L, openJobsCount = 70L, salaryOffered = 3800.0,
            creditRating = "A", status = "ACTIVE", publiclyTraded = true, npcControlled = true
        ),
        "comp_verde" to PublicCompany(
            id = "comp_verde", ownerId = "npc_system", name = "Verde Harvest Exports", ticker = "VRDE",
            industry = "Agriculture", countryId = "brazil", cityId = "Sao Paulo",
            sharePrice = 24.60, totalShares = 650000L, availableShares = 330000L, dividendYield = 0.044,
            valuation = 15990000.0, revenuePerTick = 140000.0, profitMargin = 0.14,
            employeeCount = 1900L, openJobsCount = 90L, salaryOffered = 2200.0,
            creditRating = "BBB", status = "ACTIVE", publiclyTraded = true, npcControlled = true
        )
    )

    fun seedBanks(): Map<String, FinancialInstitution> = mapOf(
        "bank_fed" to FinancialInstitution(
            id = "bank_fed", ownerId = "npc_system", name = "Federal Reserve Clearing",
            institutionType = "CENTRAL_BANK", countryId = "usa",
            depositRate = 0.042, loanRate = 0.052, reserveRatio = 0.25,
            capitalBillions = 420.0, creditRating = "AAA", npcControlled = true
        ),
        "bank_helvetia" to FinancialInstitution(
            id = "bank_helvetia", ownerId = "npc_system", name = "Helvetia Private Bank",
            institutionType = "COMMERCIAL_BANK", countryId = "switzerland",
            depositRate = 0.038, loanRate = 0.068, reserveRatio = 0.20,
            capitalBillions = 185.0, creditRating = "AAA", npcControlled = true
        ),
        "bank_meridian" to FinancialInstitution(
            id = "bank_meridian", ownerId = "npc_system", name = "Meridian Investment Bank",
            institutionType = "INVESTMENT_BANK", countryId = "uk",
            depositRate = 0.045, loanRate = 0.082, reserveRatio = 0.16,
            capitalBillions = 210.0, creditRating = "AA", npcControlled = true
        ),
        "bank_marina" to FinancialInstitution(
            id = "bank_marina", ownerId = "npc_system", name = "Marina Bay Sovereign Fund",
            institutionType = "INVESTMENT_FUND", countryId = "singapore",
            depositRate = 0.051, loanRate = 0.089, reserveRatio = 0.18,
            capitalBillions = 140.0, creditRating = "AA", npcControlled = true
        ),
        "bank_aegis" to FinancialInstitution(
            id = "bank_aegis", ownerId = "npc_system", name = "Aegis Global Insurance",
            institutionType = "INSURANCE", countryId = "germany",
            depositRate = 0.032, loanRate = 0.075, reserveRatio = 0.30,
            capitalBillions = 95.0, creditRating = "AA", npcControlled = true
        ),
        "bank_nexus_fx" to FinancialInstitution(
            id = "bank_nexus_fx", ownerId = "npc_system", name = "Nexus FX & Crypto Exchange",
            institutionType = "CRYPTO_EXCHANGE", countryId = "uae",
            depositRate = 0.025, loanRate = 0.095, reserveRatio = 0.22,
            capitalBillions = 62.0, creditRating = "A", npcControlled = true
        )
    )

    fun seedTradeOffers(): Map<String, TradeOffer> = mapOf(
        "offer_lithium" to TradeOffer(
            id = "offer_lithium", sellerId = "npc_system", sellerName = "Southern Cross Mining",
            marketTier = "WHOLESALE", commodity = "Lithium Carbonate", category = "RAW_MATERIAL",
            countryId = "australia", unitsAvailable = 2500L, unitPrice = 140.0,
            tariffRate = 0.03, transportCost = 350.0, status = "OPEN"
        ),
        "offer_semis" to TradeOffer(
            id = "offer_semis", sellerId = "npc_system", sellerName = "Kurogane Robotics Corp",
            marketTier = "IMPORT_EXPORT", commodity = "7nm Logic Chips", category = "FINISHED_GOOD",
            countryId = "japan", unitsAvailable = 1800L, unitPrice = 420.0,
            tariffRate = 0.04, transportCost = 480.0, status = "OPEN"
        ),
        "offer_crude" to TradeOffer(
            id = "offer_crude", sellerId = "npc_system", sellerName = "Helios Global Energy",
            marketTier = "WHOLESALE", commodity = "Brent Crude Barrels", category = "RAW_MATERIAL",
            countryId = "saudi_arabia", unitsAvailable = 5000L, unitPrice = 78.0,
            tariffRate = 0.02, transportCost = 290.0, status = "OPEN"
        ),
        "offer_steel" to TradeOffer(
            id = "offer_steel", sellerId = "npc_system", sellerName = "RheinWerk Manufacturing",
            marketTier = "LOCAL", commodity = "Structural Steel Coils", category = "RAW_MATERIAL",
            countryId = "germany", unitsAvailable = 3200L, unitPrice = 95.0,
            tariffRate = 0.02, transportCost = 180.0, status = "OPEN"
        ),
        "offer_retail_elec" to TradeOffer(
            id = "offer_retail_elec", sellerId = "npc_system", sellerName = "Crown Retail Holdings",
            marketTier = "RETAIL", commodity = "Consumer Workstations", category = "FINISHED_GOOD",
            countryId = "uk", unitsAvailable = 900L, unitPrice = 860.0,
            tariffRate = 0.05, transportCost = 140.0, status = "OPEN"
        ),
        "offer_coffee" to TradeOffer(
            id = "offer_coffee", sellerId = "npc_system", sellerName = "Verde Harvest Exports",
            marketTier = "AUCTION", commodity = "Arabica Export Lot", category = "RAW_MATERIAL",
            countryId = "brazil", unitsAvailable = 1400L, unitPrice = 64.0,
            tariffRate = 0.04, transportCost = 220.0, status = "OPEN"
        ),
        "offer_maritime_tender" to TradeOffer(
            id = "offer_maritime_tender", sellerId = "npc_system", sellerName = "Pacific Maritime Logistics",
            marketTier = "TENDER", commodity = "Container Freight Slots", category = "LOGISTICS",
            countryId = "singapore", unitsAvailable = 400L, unitPrice = 520.0,
            tariffRate = 0.01, transportCost = 90.0, status = "OPEN"
        )
    )

    fun seedWorldEvents(): Map<String, WorldEvent> = mapOf(
        "evt_ai_capex" to WorldEvent(
            id = "evt_ai_capex",
            title = "Global Semiconductor & Cloud Expansion",
            description = "Surging enterprise compute demand boosts Technology & Mining margins globally.",
            category = "TECH_BREAKTHROUGH", scope = "GLOBAL", countryId = "",
            affectedIndustry = "Technology", severity = 3L, priceMultiplier = 1.09,
            growthImpact = 0.035, durationTicks = 18L, active = true
        ),
        "evt_red_sea_routing" to WorldEvent(
            id = "evt_red_sea_routing",
            title = "Maritime Strait Freight Rerouting",
            description = "Longer ocean transit corridors raise global shipping rates and Energy demand.",
            category = "TRANSPORT_DISRUPTION", scope = "REGIONAL", countryId = "singapore",
            affectedIndustry = "Logistics", severity = 2L, priceMultiplier = 1.07,
            growthImpact = -0.01, durationTicks = 14L, active = true
        )
    )

    fun initialCryptos(): List<CryptoQuote> = listOf(
        CryptoQuote("AURUM", "Aurum Gold Token", 4280.0, 1.8, 0.025, listOf(4120.0, 4165.0, 4210.0, 4195.0, 4240.0, 4280.0)),
        CryptoQuote("NEXUS", "Nexus Settlement Coin", 184.50, 3.2, 0.045, listOf(174.0, 178.0, 176.5, 181.0, 182.2, 184.5)),
        CryptoQuote("TITANX", "Titan Compute Chain", 62.40, -1.4, 0.055, listOf(64.8, 64.0, 63.1, 63.9, 62.8, 62.4)),
        CryptoQuote("VERITAS", "Veritas Sovereign Ledger", 14.20, 0.9, 0.032, listOf(13.8, 13.95, 14.0, 14.1, 14.05, 14.2)),
        CryptoQuote("QUANT", "Quant Treasury Protocol", 912.0, 4.1, 0.050, listOf(855.0, 870.0, 882.0, 895.0, 901.0, 912.0))
    )

    fun initialCommodities(): List<CommodityQuote> = listOf(
        CommodityQuote("gold", "Gold Bullion", "oz", "Precious Metals", 2645.0, 0.8, 92.0, 108.0, listOf(2605.0, 2612.0, 2624.0, 2631.0, 2640.0, 2645.0)),
        CommodityQuote("silver", "Silver Bullion", "oz", "Precious Metals", 31.80, 1.4, 96.0, 104.0, listOf(30.9, 31.1, 31.3, 31.5, 31.6, 31.8)),
        CommodityQuote("oil", "Brent Crude Oil", "bbl", "Energy", 78.40, -0.6, 104.0, 101.0, listOf(79.5, 79.1, 78.8, 78.9, 78.5, 78.4)),
        CommodityQuote("gas", "Natural Gas", "MMBtu", "Energy", 3.42, 2.3, 89.0, 110.0, listOf(3.25, 3.28, 3.34, 3.36, 3.39, 3.42)),
        CommodityQuote("copper", "Industrial Copper", "MT", "Metals", 9420.0, 1.1, 91.0, 107.0, listOf(9210.0, 9260.0, 9310.0, 9345.0, 9390.0, 9420.0)),
        CommodityQuote("lithium", "Battery Lithium", "MT", "Metals", 14200.0, 2.7, 84.0, 118.0, listOf(13650.0, 13780.0, 13900.0, 14010.0, 14120.0, 14200.0)),
        CommodityQuote("wheat", "Global Wheat", "bushel", "Agriculture", 6.18, -0.4, 106.0, 99.0, listOf(6.24, 6.22, 6.21, 6.20, 6.19, 6.18)),
        CommodityQuote("coffee", "Arabica Coffee", "lb", "Agriculture", 2.48, 1.9, 90.0, 105.0, listOf(2.39, 2.41, 2.43, 2.44, 2.46, 2.48))
    )

    fun initialIndices(): List<MarketIndexQuote> = listOf(
        MarketIndexQuote("EMPIRE-100", "Global Empire Composite", 5842.4, 1.12, listOf(5740.0, 5765.0, 5790.0, 5810.0, 5825.0, 5842.4)),
        MarketIndexQuote("TECH-30", "Global Silicon & AI 30", 18420.0, 1.85, listOf(17950.0, 18080.0, 18190.0, 18240.0, 18350.0, 18420.0)),
        MarketIndexQuote("ENERGY-20", "Sovereign Energy 20", 3120.6, 0.42, listOf(3095.0, 3102.0, 3110.0, 3108.0, 3115.0, 3120.6)),
        MarketIndexQuote("FINANCE-25", "Global Clearing & Banks", 4410.8, 0.74, listOf(4360.0, 4372.0, 4385.0, 4390.0, 4401.0, 4410.8))
    )
}
