package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.OfflineEmpireActions
import com.example.data.OfflineEmpireRepository
import com.example.data.UiState
import com.example.engine.WorldSeedCatalog
import com.example.model.PlayerBusiness
import com.example.model.PlayerProfile
import com.example.ui.AuthScreen
import com.example.ui.EmpireDestination
import com.example.ui.EmpireFormatters
import com.example.ui.screens.CryptoScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.theme.GlobalEmpireTheme
import com.google.firebase.FirebaseApp
import java.io.File
import java.util.Locale
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app resources and firestore database id are configured`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Global Empire", context.getString(R.string.app_name))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
    }

    @Test
    fun `persian digits and locale formatting normalize to clean ascii numbers`() {
        val prevLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("fa-IR"))
            assertEquals("123.45", EmpireFormatters.normalizeAsciiDigits("۱۲۳٫۴۵", allowDecimal = true))
            assertEquals("9870.5", EmpireFormatters.normalizeAsciiDigits("۹٬۸۷۰.۵", allowDecimal = true))
            assertEquals("428", EmpireFormatters.normalizeAsciiDigits("۴۲.۸", allowDecimal = false))
            assertEquals("123.45", EmpireFormatters.decimal(123.45, 2))
            assertEquals("+2.50%", EmpireFormatters.signedPct(2.5))
            assertEquals("$1.50M", EmpireFormatters.money(1_500_000.0))
        } finally {
            Locale.setDefault(prevLocale)
        }
    }

    @Test
    fun `offline repository persists local trades and businesses across reloads`() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        File(context.filesDir, "offline_empire_state_v1.json").delete()

        val repo1 = OfflineEmpireRepository(context)
        assertTrue(repo1.ensureSeeded("Offline Strategist").isSuccess)
        val actions = OfflineEmpireActions(repo1)

        assertTrue(actions.buySecurityOrAsset("CRYPTO", "AURUM", "Aurum Gold Token", 1.0, 4000.0).isSuccess)
        assertTrue(actions.foundBusiness("Tehran Logistics", "Logistics", "usa", "New York", 6000.0).isSuccess)

        val repo2 = OfflineEmpireRepository(context)
        assertTrue(repo2.ensureSeeded("Offline Strategist").isSuccess)
        val reloadedProfile = (repo2.profileState.value as UiState.Success).data!!
        assertTrue(reloadedProfile.cashBalance < 5000.0)
        assertEquals(1, repo2.holdings.value.size)
        assertEquals("AURUM", repo2.holdings.value.first().symbol)
        assertEquals(1, repo2.businesses.value.size)
        assertEquals("Tehran Logistics", repo2.businesses.value.first().name)
    }

    @Test
    fun `dashboard screen displays empire state and triggers cycle and navigation actions`() {
        var cycleClicked = false
        var navigatedDest: EmpireDestination? = null

        val profile = PlayerProfile(
            userId = "test_uid",
            displayName = "Aurelius Vance",
            empireTitle = "Magnate",
            countryId = "usa",
            cityId = "New York",
            cashBalance = 125000.0,
            bankBalance = 50000.0,
            netWorth = 750000.0,
            monthlyIncome = 18500.0,
            creditScore = 790L,
            energy = 94L,
            health = 96L,
            hunger = 90L
        )
        val biz = PlayerBusiness(
            id = "biz_1",
            userId = "test_uid",
            name = "Vance Capital",
            status = "ACTIVE"
        )

        composeTestRule.setContent {
            GlobalEmpireTheme(darkTheme = true) {
                DashboardScreen(
                    profile = profile,
                    businesses = listOf(biz),
                    holdings = emptyList(),
                    indices = WorldSeedCatalog.initialIndices(),
                    events = WorldSeedCatalog.seedWorldEvents().values.toList(),
                    notifications = emptyList(),
                    busy = false,
                    onNavigate = { navigatedDest = it },
                    onAdvanceCycle = { cycleClicked = true },
                    onRestructurePersonal = {}
                )
            }
        }

        composeTestRule.onNodeWithText("TOTAL NET WORTH").assertIsDisplayed()
        composeTestRule.onNodeWithTag("advance_cycle_button").assertIsDisplayed().performClick()
        assertTrue(cycleClicked)

        composeTestRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("quick_nav_stock_market"))
        composeTestRule.onNodeWithTag("quick_nav_stock_market").performClick()
        assertEquals(EmpireDestination.STOCK_MARKET, navigatedDest)
    }

    @Test
    fun `crypto exchange terminal renders order book and executes spot buy via percentage chip`() {
        var boughtSymbol: String? = null
        var boughtQty = 0.0
        val profile = PlayerProfile(
            userId = "trader_uid",
            displayName = "Satoshi",
            cashBalance = 10025.0
        )
        val cryptos = WorldSeedCatalog.initialCryptos()

        composeTestRule.setContent {
            GlobalEmpireTheme(darkTheme = true, isPersian = false) {
                CryptoScreen(
                    profile = profile,
                    cryptos = cryptos,
                    holdings = emptyList(),
                    busy = false,
                    onBuyCrypto = { coin, qty ->
                        boughtSymbol = coin.symbol
                        boughtQty = qty
                    },
                    onSellHolding = { _, _, _ -> },
                    onUpgradeMining = { _, _ -> }
                )
            }
        }

        composeTestRule.onNodeWithTag("crypto_list")
            .performScrollToNode(hasTestTag("order_book_card"))
        composeTestRule.onNodeWithText("Live Order Book (${cryptos.first().symbol}/USD)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("crypto_list")
            .performScrollToNode(hasTestTag("spot_order_submit_button"))
        composeTestRule.onNodeWithText("25%").performClick()
        composeTestRule.onNodeWithTag("spot_order_submit_button").performClick()

        assertEquals(cryptos.first().symbol, boughtSymbol)
        assertTrue(boughtQty > 0.0)
    }

    @Test
    fun `auth screen renders Google Sign-In and Offline Play button cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        var offlineClicked = false
        composeTestRule.setContent {
            GlobalEmpireTheme(darkTheme = true) {
                AuthScreen(
                    onAuthSuccess = {},
                    onPlayOffline = { offlineClicked = true }
                )
            }
        }
        composeTestRule.onNodeWithText("GLOBAL EMPIRE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("google_sign_in_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("offline_play_button").performScrollTo().performClick()
        assertTrue(offlineClicked)
    }

    @Test
    fun `app navigation enters offline game shell cleanly without firebase auth`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        composeTestRule.setContent {
            GlobalEmpireTheme(darkTheme = true, isPersian = false) {
                AppNavigation(
                    isDarkTheme = true,
                    isPersian = false,
                    isOfflineMode = true,
                    onToggleTheme = {},
                    onToggleLanguage = {}
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5000L) {
            composeTestRule.onAllNodes(hasTestTag("dashboard_list")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("OFFLINE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_list")
            .performScrollToNode(hasTestTag("advance_cycle_button"))
        composeTestRule.onNodeWithTag("advance_cycle_button").assertIsDisplayed().performClick()
    }

    @Test
    fun `persian rtl theme renders persian auth and dashboard UI`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val profile = PlayerProfile(
            userId = "fa_uid",
            displayName = "آرش کمانگیر",
            empireTitle = "Magnate",
            countryId = "usa",
            cityId = "New York",
            cashBalance = 125000.0,
            bankBalance = 50000.0,
            netWorth = 750000.0,
            monthlyIncome = 18500.0,
            creditScore = 790L,
            energy = 94L,
            health = 96L,
            hunger = 90L
        )
        composeTestRule.setContent {
            GlobalEmpireTheme(darkTheme = true, isPersian = true) {
                DashboardScreen(
                    profile = profile,
                    businesses = emptyList(),
                    holdings = emptyList(),
                    indices = WorldSeedCatalog.initialIndices(),
                    events = WorldSeedCatalog.seedWorldEvents().values.toList(),
                    notifications = emptyList(),
                    busy = false,
                    onNavigate = {},
                    onAdvanceCycle = {},
                    onRestructurePersonal = {}
                )
            }
        }
        composeTestRule.onNodeWithText("ارزش خالص کل").assertIsDisplayed()
        composeTestRule.onNodeWithTag("advance_cycle_button").assertIsDisplayed()
    }

    @Test
    fun `main activity launches without crashing`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val activity = controller.get()
        assertNotNull(activity)
        controller.pause().stop().destroy()
    }
}
