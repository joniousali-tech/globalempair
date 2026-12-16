package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.CurrencyExchange
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.ui.graphics.vector.ImageVector

enum class EmpireDestination(
    val route: String,
    val label: String,
    val category: String,
    val icon: ImageVector
) {
    DASHBOARD("dashboard", "Dashboard", "Command", Icons.Filled.Dashboard),
    CHARACTER("character", "Character", "Command", Icons.Filled.Person),
    BUSINESS("business", "Business", "Operations", Icons.Filled.Business),
    TRADE_MARKET("trade_market", "Trade Market", "Operations", Icons.Filled.LocalShipping),
    INVESTMENT("investment", "Investment", "Markets", Icons.AutoMirrored.Filled.TrendingUp),
    BANKING("banking", "Banking", "Finance", Icons.Filled.AccountBalance),
    STOCK_MARKET("stock_market", "Stock Market", "Markets", Icons.AutoMirrored.Filled.ShowChart),
    CRYPTOCURRENCY("cryptocurrency", "Cryptocurrency", "Markets", Icons.Filled.CurrencyBitcoin),
    FOREX("forex", "Forex", "Markets", Icons.Filled.CurrencyExchange),
    COMMODITIES("commodities", "Commodities", "Markets", Icons.Filled.CandlestickChart),
    COUNTRIES("countries", "Countries", "World", Icons.Filled.Public),
    POLITICS("politics", "Politics", "World", Icons.Filled.Gavel),
    TAXES("taxes", "Taxes", "Finance", Icons.AutoMirrored.Filled.ReceiptLong),
    ASSETS("assets", "Assets", "Operations", Icons.Filled.Apartment),
    LEADERBOARDS("leaderboards", "Leaderboards", "World", Icons.Filled.Leaderboard)
}
