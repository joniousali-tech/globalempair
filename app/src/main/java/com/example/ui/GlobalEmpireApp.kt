package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.UiState
import com.example.model.PlayerProfile
import com.example.ui.components.ExchangeTickerStrip
import com.example.ui.components.OfflineReportDialog
import com.example.ui.components.StatusPill
import com.example.ui.components.TickerStripItem
import com.example.ui.screens.AssetsScreen
import com.example.ui.screens.BankingScreen
import com.example.ui.screens.BusinessScreen
import com.example.ui.screens.CharacterAndCareerScreen
import com.example.ui.screens.CommoditiesScreen
import com.example.ui.screens.CountriesScreen
import com.example.ui.screens.CryptoScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ForexScreen
import com.example.ui.screens.InvestmentScreen
import com.example.ui.screens.LeaderboardsScreen
import com.example.ui.screens.PoliticsScreen
import com.example.ui.screens.StockMarketScreen
import com.example.ui.screens.TaxesAndAccountingScreen
import com.example.ui.screens.TradeMarketScreen
import com.example.ui.theme.LocalEmpireColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalEmpireShell(
    viewModel: GlobalEmpireViewModel,
    currentUserId: String,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit = {},
    onExitOfflineToLogin: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: EmpireDestination.DASHBOARD.route

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val accounts by viewModel.accounts.collectAsStateWithLifecycle()
    val businesses by viewModel.businesses.collectAsStateWithLifecycle()
    val holdings by viewModel.holdings.collectAsStateWithLifecycle()
    val bonds by viewModel.bonds.collectAsStateWithLifecycle()
    val derivatives by viewModel.derivatives.collectAsStateWithLifecycle()
    val loans by viewModel.loans.collectAsStateWithLifecycle()
    val assets by viewModel.assets.collectAsStateWithLifecycle()
    val contracts by viewModel.contracts.collectAsStateWithLifecycle()
    val ledger by viewModel.ledger.collectAsStateWithLifecycle()
    val taxRecords by viewModel.taxRecords.collectAsStateWithLifecycle()
    val relationships by viewModel.relationships.collectAsStateWithLifecycle()
    val workHistory by viewModel.workHistory.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    val countries by viewModel.countries.collectAsStateWithLifecycle()
    val companies by viewModel.companies.collectAsStateWithLifecycle()
    val banks by viewModel.banks.collectAsStateWithLifecycle()
    val tradeOffers by viewModel.tradeOffers.collectAsStateWithLifecycle()
    val worldEvents by viewModel.worldEvents.collectAsStateWithLifecycle()
    val leaderboard by viewModel.leaderboard.collectAsStateWithLifecycle()

    val cryptos by viewModel.cryptos.collectAsStateWithLifecycle()
    val commodities by viewModel.commodities.collectAsStateWithLifecycle()
    val indices by viewModel.indices.collectAsStateWithLifecycle()
    val offlineReport by viewModel.offlineReport.collectAsStateWithLifecycle()
    val busy by viewModel.actionBusy.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val initError by viewModel.initError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showModuleDrawer by remember { mutableStateOf(false) }
    val empireColors = LocalEmpireColors.current
    val strings = LocalEmpireStrings.current

    LaunchedEffect(feedback) {
        val msg = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg.text)
        viewModel.clearFeedback()
    }

    val navigateTo: (EmpireDestination) -> Unit = { dest ->
        showModuleDrawer = false
        if (currentRoute != dest.route) {
            navController.navigate(dest.route) {
                popUpTo(EmpireDestination.DASHBOARD.route) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val currentDest = EmpireDestination.entries.firstOrNull { it.route == currentRoute } ?: EmpireDestination.DASHBOARD

    val liveTickerItems = remember(cryptos, indices, commodities) {
        val cItems = cryptos.map { c ->
            TickerStripItem(
                symbol = "${c.symbol}/USD",
                priceText = EmpireFormatters.money(c.priceUsd),
                changePct = c.changePct,
                onClick = { navigateTo(EmpireDestination.CRYPTOCURRENCY) }
            )
        }
        val iItems = indices.take(2).map { idx ->
            TickerStripItem(
                symbol = idx.symbol,
                priceText = EmpireFormatters.money(idx.points, ""),
                changePct = idx.changePct,
                onClick = { navigateTo(EmpireDestination.STOCK_MARKET) }
            )
        }
        val comItems = commodities.take(2).map { item ->
            TickerStripItem(
                symbol = item.id.uppercase(),
                priceText = EmpireFormatters.money(item.priceUsd),
                changePct = item.changePct,
                onClick = { navigateTo(EmpireDestination.COMMODITIES) }
            )
        }
        cItems + iItems + comItems
    }

    if (offlineReport != null) {
        OfflineReportDialog(
            report = offlineReport!!,
            onDismiss = { viewModel.dismissOfflineReport() }
        )
    }

    if (showModuleDrawer) {
        ModalBottomSheet(onDismissRequest = { showModuleDrawer = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.allModulesTitle, style = MaterialTheme.typography.titleLarge, color = empireColors.gold)
                LazyColumn(
                    modifier = Modifier.height(420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(EmpireDestination.entries.chunked(2)) { pair ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { dest ->
                                val selected = dest.route == currentRoute
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) empireColors.gold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface)
                                        .border(
                                            1.dp,
                                            if (selected) empireColors.gold else MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .clickable { navigateTo(dest) }
                                        .padding(12.dp)
                                        .testTag("drawer_nav_${dest.route}"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(dest.icon, contentDescription = dest.localizedLabel(strings), tint = empireColors.gold, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text(dest.localizedLabel(strings), style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(dest.localizedCategory(strings), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        title = {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = currentDest.localizedLabel(strings),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (viewModel.isOfflineMode) {
                                        StatusPill(
                                            text = if (strings.isPersian) "آفلاین" else "OFFLINE",
                                            color = empireColors.warning
                                        )
                                    }
                                }
                                val prof = (profileState as? UiState.Success)?.data
                                if (prof != null) {
                                    Text(
                                        text = "${strings.cashShort} ${EmpireFormatters.money(prof.cashBalance)} • ${strings.netWorthShort} ${EmpireFormatters.money(prof.netWorth)}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = empireColors.gold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        actions = {
                            TextButton(
                                onClick = onToggleLanguage,
                                modifier = Modifier.testTag("language_toggle_button")
                            ) {
                                Text(strings.languageToggleLabel, color = empireColors.gold, fontWeight = FontWeight.Bold)
                            }
                            if (!isWide) {
                                IconButton(
                                    onClick = { showModuleDrawer = true },
                                    modifier = Modifier.testTag("all_modules_button")
                                ) {
                                    Icon(Icons.Filled.Apps, contentDescription = strings.allModulesTitle)
                                }
                            }
                            IconButton(
                                onClick = onToggleTheme,
                                modifier = Modifier.testTag("theme_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = "Toggle Light or Dark Theme"
                                )
                            }
                            if (viewModel.isOfflineMode && onExitOfflineToLogin != null) {
                                IconButton(
                                    onClick = onExitOfflineToLogin,
                                    modifier = Modifier.testTag("sign_out_button")
                                ) {
                                    Icon(
                                        Icons.Filled.CloudQueue,
                                        contentDescription = if (strings.isPersian) "اتصال به حساب گوگل" else "Switch to Online Login",
                                        tint = empireColors.gold
                                    )
                                }
                            } else {
                                IconButton(
                                    onClick = { signOutEmpire(credentialManager, scope) },
                                    modifier = Modifier.testTag("sign_out_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign Out")
                                }
                            }
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            },
            bottomBar = {
                if (!isWide) {
                    val primaryTabs = listOf(
                        EmpireDestination.DASHBOARD,
                        EmpireDestination.CRYPTOCURRENCY,
                        EmpireDestination.STOCK_MARKET,
                        EmpireDestination.BANKING
                    )
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            primaryTabs.forEach { dest ->
                                NavigationBarItem(
                                    selected = currentRoute == dest.route,
                                    onClick = { navigateTo(dest) },
                                    icon = { Icon(dest.icon, contentDescription = dest.localizedLabel(strings)) },
                                    label = { Text(dest.localizedLabel(strings), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                            NavigationBarItem(
                                selected = currentDest !in primaryTabs,
                                onClick = { showModuleDrawer = true },
                                icon = { Icon(Icons.Filled.Apps, contentDescription = strings.modulesTab) },
                                label = { Text(strings.modulesTab, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWide) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier.verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            EmpireDestination.entries.forEach { dest ->
                                NavigationRailItem(
                                    selected = currentRoute == dest.route,
                                    onClick = { navigateTo(dest) },
                                    icon = { Icon(dest.icon, contentDescription = dest.localizedLabel(strings)) },
                                    label = { Text(dest.localizedLabel(strings), maxLines = 1) }
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (val state = profileState) {
                        is UiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    CircularProgressIndicator(color = empireColors.gold)
                                    Text(strings.synchronizingWorld, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        is UiState.Error -> {
                            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.border(1.dp, empireColors.loss.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(state.message, color = empireColors.loss, textAlign = TextAlign.Center)
                                        Button(
                                            onClick = { viewModel.retryInitialization() },
                                            colors = ButtonDefaults.buttonColors(containerColor = empireColors.gold, contentColor = Color(0xFF0B0E11))
                                        ) {
                                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (strings.isPersian) "تلاش مجدد" else "Retry")
                                        }
                                    }
                                }
                            }
                        }
                        is UiState.Success -> {
                            val profile: PlayerProfile? = state.data
                            if (profile == null) {
                                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (initError == null) {
                                            CircularProgressIndicator(color = empireColors.gold)
                                            Text(strings.initializingProfile, style = MaterialTheme.typography.bodyMedium)
                                        } else {
                                            Text(
                                                text = initError!!,
                                                color = empireColors.loss,
                                                style = MaterialTheme.typography.bodyMedium,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = if (strings.isPersian) {
                                                    "در صورت اختلال اینترنت، VPN یا DNS 1.1.1.1 را بررسی کنید و مجدد تلاش نمایید."
                                                } else {
                                                    "If connectivity is restricted, verify VPN or 1.1.1.1 DNS and retry."
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                            Button(
                                                onClick = { viewModel.retryInitialization() },
                                                modifier = Modifier.testTag("retry_init_button"),
                                                colors = ButtonDefaults.buttonColors(containerColor = empireColors.gold, contentColor = Color(0xFF0B0E11))
                                            ) {
                                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(if (strings.isPersian) "تلاش مجدد اتصال" else "Retry Connection")
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(modifier = Modifier.widthIn(max = 900.dp).fillMaxSize()) {
                                    ExchangeTickerStrip(items = liveTickerItems)
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        NavHost(
                                            navController = navController,
                                            startDestination = EmpireDestination.DASHBOARD.route
                                        ) {
                                            composable(EmpireDestination.DASHBOARD.route) {
                                                DashboardScreen(
                                                    profile = profile,
                                                    businesses = businesses,
                                                    holdings = holdings,
                                                    indices = indices,
                                                    events = worldEvents,
                                                    notifications = notifications,
                                                    busy = busy,
                                                    onNavigate = navigateTo,
                                                    onAdvanceCycle = { viewModel.advanceSimulationCycleManually() },
                                                    onRestructurePersonal = { viewModel.declarePersonalRestructuring() },
                                                    cryptos = cryptos
                                                )
                                            }
                                            composable(EmpireDestination.CHARACTER.route) {
                                                CharacterAndCareerScreen(
                                                    profile = profile,
                                                    countries = countries,
                                                    companies = companies,
                                                    workHistory = workHistory,
                                                    relationships = relationships,
                                                    busy = busy,
                                                    onUpdateIdentity = { n, c, city -> viewModel.updateIdentity(n, c, city) },
                                                    onSatisfyNeed = { t, cost, h, e, hu -> viewModel.satisfyLifeNeed(t, cost, h, e, hu) },
                                                    onStudyOrTrain = { t, cost, sf, g, edu, spec -> viewModel.studyOrTrain(t, cost, sf, g, edu, spec) },
                                                    onAcceptJob = { co, role -> viewModel.acceptJob(co, role) },
                                                    onAddRelationship = { n, rel -> viewModel.addRelationship(n, rel) }
                                                )
                                            }
                                            composable(EmpireDestination.BUSINESS.route) {
                                                BusinessScreen(
                                                    profile = profile,
                                                    businesses = businesses,
                                                    companies = companies,
                                                    countries = countries,
                                                    busy = busy,
                                                    onFoundBusiness = { n, ind, cid, city, cap -> viewModel.foundBusiness(n, ind, cid, city, cap) },
                                                    onAcquireCompany = { co, price -> viewModel.acquireCompany(co, price) },
                                                    onManageBusiness = { b, act -> viewModel.manageBusiness(b, act) },
                                                    onLaunchIpo = { co, sh -> viewModel.launchIpo(co, sh) }
                                                )
                                            }
                                            composable(EmpireDestination.TRADE_MARKET.route) {
                                                TradeMarketScreen(
                                                    profile = profile,
                                                    offers = tradeOffers,
                                                    contracts = contracts,
                                                    busy = busy,
                                                    onAcceptOffer = { off, u, m, d -> viewModel.acceptTradeOffer(off, u, m, d) },
                                                    onPostOffer = { sn, t, com, cat, cid, u, p -> viewModel.postTradeOffer(sn, t, com, cat, cid, u, p) }
                                                )
                                            }
                                            composable(EmpireDestination.INVESTMENT.route) {
                                                InvestmentScreen(
                                                    profile = profile,
                                                    holdings = holdings,
                                                    bonds = bonds,
                                                    derivatives = derivatives,
                                                    countries = countries,
                                                    companies = companies,
                                                    busy = busy,
                                                    onBuyProject = { cls, sym, n, q, p -> viewModel.buySecurity(cls, sym, n, q, p, 0.075) },
                                                    onBuyBond = { iss, t, pr, r, dur -> viewModel.buyBond(iss, t, pr, r, dur) },
                                                    onOpenDerivative = { sym, t, dir, spot, u, m -> viewModel.openDerivative(sym, t, dir, spot, u, m) }
                                                )
                                            }
                                            composable(EmpireDestination.BANKING.route) {
                                                BankingScreen(
                                                    profile = profile,
                                                    accounts = accounts,
                                                    loans = loans,
                                                    banks = banks,
                                                    busy = busy,
                                                    onOpenAccount = { b, t -> viewModel.openBankAccount(b, t) },
                                                    onTransfer = { acc, amt, dep -> viewModel.transferBank(acc, amt, dep) },
                                                    onTakeLoan = { b, t, amt -> viewModel.takeLoan(b, t, amt) },
                                                    onRepayLoan = { l, amt -> viewModel.repayLoan(l, amt) },
                                                    onCharterBank = { n, t, cid, cap, dr, lr -> viewModel.charterInstitution(n, t, cid, cap, dr, lr) },
                                                    onRestructurePersonal = { viewModel.declarePersonalRestructuring() }
                                                )
                                            }
                                            composable(EmpireDestination.STOCK_MARKET.route) {
                                                StockMarketScreen(
                                                    profile = profile,
                                                    companies = companies,
                                                    indices = indices,
                                                    holdings = holdings,
                                                    busy = busy,
                                                    onBuyShare = { co, qty ->
                                                        viewModel.buySecurity("STOCK", co.ticker, co.name, qty, co.sharePrice, co.dividendYield, co.id)
                                                    },
                                                    onSellHolding = { h, q, p, cid -> viewModel.sellHolding(h, q, p, cid) }
                                                )
                                            }
                                            composable(EmpireDestination.CRYPTOCURRENCY.route) {
                                                CryptoScreen(
                                                    profile = profile,
                                                    cryptos = cryptos,
                                                    holdings = holdings,
                                                    busy = busy,
                                                    onBuyCrypto = { coin, q ->
                                                        viewModel.buySecurity("CRYPTO", coin.symbol, coin.name, q, coin.priceUsd)
                                                    },
                                                    onSellHolding = { h, q, p -> viewModel.sellHolding(h, q, p) },
                                                    onUpgradeMining = { cost, gain -> viewModel.upgradeMiningRig(cost, gain) }
                                                )
                                            }
                                            composable(EmpireDestination.FOREX.route) {
                                                ForexScreen(
                                                    profile = profile,
                                                    countries = countries,
                                                    holdings = holdings,
                                                    busy = busy,
                                                    onBuyCurrency = { c, units ->
                                                        viewModel.buySecurity("FOREX", c.currencyCode, "${c.name} Reserve", units, c.fxToUsd)
                                                    },
                                                    onSellHolding = { h, q, p -> viewModel.sellHolding(h, q, p) }
                                                )
                                            }
                                            composable(EmpireDestination.COMMODITIES.route) {
                                                CommoditiesScreen(
                                                    profile = profile,
                                                    commodities = commodities,
                                                    holdings = holdings,
                                                    busy = busy,
                                                    onBuyCommodity = { item, lot ->
                                                        viewModel.buySecurity("COMMODITY", item.id.uppercase(), item.name, lot, item.priceUsd)
                                                    },
                                                    onSellHolding = { h, q, p -> viewModel.sellHolding(h, q, p) }
                                                )
                                            }
                                            composable(EmpireDestination.COUNTRIES.route) {
                                                CountriesScreen(
                                                    countries = countries,
                                                    profile = profile,
                                                    busy = busy,
                                                    onRelocate = { n, c, city -> viewModel.updateIdentity(n, c, city) }
                                                )
                                            }
                                            composable(EmpireDestination.POLITICS.route) {
                                                PoliticsScreen(
                                                    profile = profile,
                                                    countries = countries,
                                                    busy = busy,
                                                    onRunForGovernor = { c, name -> viewModel.runForGovernor(c, name) },
                                                    onEnactPolicy = { c, inc, corp, sal, tar, cb, inf, law ->
                                                        viewModel.enactPolicy(c, inc, corp, sal, tar, cb, inf, law)
                                                    }
                                                )
                                            }
                                            composable(EmpireDestination.TAXES.route) {
                                                TaxesAndAccountingScreen(
                                                    profile = profile,
                                                    businesses = businesses,
                                                    accounts = accounts,
                                                    holdings = holdings,
                                                    assets = assets,
                                                    loans = loans,
                                                    taxRecords = taxRecords,
                                                    ledger = ledger
                                                )
                                            }
                                            composable(EmpireDestination.ASSETS.route) {
                                                AssetsScreen(
                                                    profile = profile,
                                                    assets = assets,
                                                    busy = busy,
                                                    onBuyAsset = { tpl, cid -> viewModel.buyPhysicalAsset(tpl, cid) },
                                                    onMaintainAsset = { a -> viewModel.maintainAsset(a) },
                                                    onSellAsset = { a -> viewModel.sellAsset(a) }
                                                )
                                            }
                                            composable(EmpireDestination.LEADERBOARDS.route) {
                                                LeaderboardsScreen(
                                                    entries = leaderboard,
                                                    countries = countries,
                                                    banks = banks,
                                                    currentUserId = currentUserId
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
