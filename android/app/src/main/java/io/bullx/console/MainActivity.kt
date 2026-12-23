package io.bullx.console

import android.content.Intent
import android.content.ClipData
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lan
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val Night = Color(0xFF070B16)
private val Panel = Color(0xFF10182A)
private val PanelRaised = Color(0xFF19243A)
private val Mint = Color(0xFF42E8F4)
private val Violet = Color(0xFF9B8CFF)
private val TextMain = Color(0xFFF3F6FF)
private val TextMuted = Color(0xFFA0AEC6)
private val Good = Color(0xFF46D9A6)
private val Warn = Color(0xFFFFC56E)
private val Bad = Color(0xFFFF6B8A)
private val Stroke = Color(0xFF2B3954)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 11, 22)
        window.navigationBarColor = android.graphics.Color.rgb(7, 11, 22)
        setContent { BullxTheme { BullxApp() } }
    }
}

@Composable
private fun BullxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Mint,
            onPrimary = Night,
            secondary = Violet,
            onSecondary = Night,
            tertiary = Color(0xFF78A9FF),
            background = Night,
            surface = Panel,
            surfaceVariant = PanelRaised,
            onBackground = TextMain,
            onSurface = TextMain,
            onSurfaceVariant = TextMuted,
            outline = Stroke,
            outlineVariant = Stroke,
            error = Bad
        ),
        content = content
    )
}

private enum class Page(val title: String) {
    HOME("داشبورد"), NETWORKS("شبکه‌ها"), SCAN("اسکن"), MARKET("بازار"), FINANCE("Finance · وام"), AI("دستیار AI"), SETTINGS("تنظیمات")
}

private fun pageEducation(page: Page): Pair<String, String> = when (page) {
    Page.HOME -> "راهنمای داشبورد" to "در داشبورد وضعیت سرویس و دسترسی سریع به شبکه‌ها، اسکن، وام و هوش مصنوعی را می‌بینی. اعداد شبکه فقط وضعیت RPC و آخرین داده‌های دریافت‌شده را نشان می‌دهند."
    Page.NETWORKS -> "راهنمای شبکه‌ها" to "این صفحه پاسخ RPC و ارتفاع بلاک شبکه‌های پیکربندی‌شده را نشان می‌دهد. وضعیت OK به معنی تأیید نقدینگی استخر، امنیت توکن یا فعال بودن بازار وام نیست."
    Page.SCAN -> "راهنمای اسکن" to "شبکه، جفت ارز و مقدار را انتخاب کن تا Quote و برآورد هزینه دریافت شود. برای انجام معامله Spot، از بخش وام و کیف پول وارد پنل معامله مستقیم V3 شو؛ قیمت دوباره بررسی می‌شود و ارسال فقط با تأیید جداگانه تو انجام می‌گیرد. هزینه‌های شبکه‌های لایه دوم ممکن است تغییر کنند."
    Page.MARKET -> "راهنمای بازار و DEX" to "در این بخش رتبه‌بندی CoinMarketCap و جست‌وجوی توکن و استخرهای صرافی‌های غیرمتمرکز را می‌بینی. داده‌های قیمت و نقدینگی لحظه‌ای‌اند و پیش از هر معامله باید دوباره از منبع بررسی شوند."
    Page.FINANCE -> "راهنمای وام و کیف پول" to "در این بخش ظرفیت بازارهای وام و موجودی Gas را می‌بینی و می‌توانی از پنل معامله مستقیم V3 برای Swap توکن‌ها استفاده کنی. هر سفارش قبل از ارسال دوباره قیمت‌گذاری می‌شود، حداقل دریافتی مشخص دارد و فقط پس از تأیید تو امضا می‌شود. کلید خصوصی با Android Keystore روی دستگاه رمزنگاری می‌شود. اجرای خودکار Flash Loan هنوز به قرارداد اجرایی مستقل و ممیزی‌شده نیاز دارد."
    Page.AI -> "راهنمای دستیار AI" to "دستیار می‌تواند داده‌های بازار و وضعیت فنی را توضیح دهد، اما ممکن است اشتباه کند و تضمین‌کننده سود یا امنیت نیست. کلید خصوصی، عبارت بازیابی، رمز یا اطلاعات محرمانه را در چت نفرست."
    Page.SETTINGS -> "راهنمای تنظیمات" to "در این بخش زبان و آدرس API را تنظیم و کد فعال‌سازی را ثبت می‌کنی. هر مجوز به یک شناسه دستگاه متصل است. اگر برنامه را حذف یا گوشی را عوض کردی، برای انتقال مجوز با پشتیبانی تماس بگیر."
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BullxApp() {
    val context = LocalContext.current
    var selectedLanguage by remember { mutableStateOf(AppLanguage.initialize(context)) }
    val scope = rememberCoroutineScope()
    val deviceId = remember { SecurePrefs.deviceId(context) }
    var page by remember { mutableStateOf(Page.HOME) }
    var showWelcome by remember { mutableStateOf(!SecurePrefs.hasSeenWelcome(context)) }
    var guidePage by remember { mutableStateOf<Page?>(null) }
    var serverUrl by remember { mutableStateOf(SecurePrefs.serverUrl(context)) }
    var accessCode by remember { mutableStateOf(SecurePrefs.accessCode(context)) }
    var licenseActive by remember { mutableStateOf(false) }
    var activationError by remember { mutableStateOf<String?>(null) }
    var draftUrl by remember { mutableStateOf(serverUrl) }
    var draftCode by remember { mutableStateOf("") }
    var paymentTxHash by remember { mutableStateOf("") }
    var dashboard by remember { mutableStateOf<DashboardData?>(null) }
    var loading by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var scanOptions by remember { mutableStateOf<JSONObject?>(null) }
    var scanResult by remember { mutableStateOf<JSONObject?>(null) }
    var scanChain by remember { mutableStateOf("bsc") }
    var scanTokenIn by remember { mutableStateOf("USDT") }
    var scanTokenOut by remember { mutableStateOf("USDC") }
    var scanAmount by remember { mutableStateOf("100") }
    var scanDexes by remember { mutableStateOf(setOf("uniswap", "pancakeswap")) }
    var scanning by remember { mutableStateOf(false) }
    var marketData by remember { mutableStateOf<JSONObject?>(null) }
    var marketLoading by remember { mutableStateOf(false) }
    var marketError by remember { mutableStateOf<String?>(null) }
    var dexSearchQuery by remember { mutableStateOf("") }
    var dexPlatform by remember { mutableStateOf("ethereum") }
    var dexSearchData by remember { mutableStateOf<JSONObject?>(null) }
    var dexSearchLoading by remember { mutableStateOf(false) }
    var dexSearchError by remember { mutableStateOf<String?>(null) }
    var dexPoolsData by remember { mutableStateOf<JSONObject?>(null) }
    var dexPoolsLoading by remember { mutableStateOf(false) }
    var dexPoolsError by remember { mutableStateOf<String?>(null) }
    var loanChain by remember { mutableStateOf("bsc") }
    var loanData by remember { mutableStateOf<JSONObject?>(null) }
    var loanLoading by remember { mutableStateOf(false) }
    var loanError by remember { mutableStateOf<String?>(null) }
    var flashProviderData by remember { mutableStateOf<JSONObject?>(null) }
    var flashProviderError by remember { mutableStateOf<String?>(null) }
    var borrowTokenInput by remember { mutableStateOf("") }
    var borrowabilityData by remember { mutableStateOf<JSONObject?>(null) }
    var borrowabilityLoading by remember { mutableStateOf(false) }
    var borrowabilityError by remember { mutableStateOf<String?>(null) }
    var selectedLoanAsset by remember { mutableStateOf("") }
    var loanUsdTarget by remember { mutableStateOf("100") }
    var walletKeyInput by remember { mutableStateOf("") }
    var walletAddress by remember { mutableStateOf("") }
    var walletSaving by remember { mutableStateOf(false) }
    var gasBalance by remember { mutableStateOf<String?>(null) }
    var gasBalanceError by remember { mutableStateOf<String?>(null) }
    var gasBalanceLoading by remember { mutableStateOf(false) }
    val messages = remember { mutableStateListOf<ChatMessage>() }
    var chatInput by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var toastText by remember { mutableStateOf<String?>(null) }

    val refresh: () -> Unit = {
        if (!loading) {
            scope.launch {
                loading = true
                refreshing = true
                errorMessage = null
                val result = withContext(Dispatchers.IO) {
                    runCatching { BullxApi.fetchDashboard(serverUrl) }
                }
                result.onSuccess {
                    dashboard = it
                    if (it.networks.isEmpty() && it.healthError != null) errorMessage = it.healthError
                }.onFailure { errorMessage = it.message ?: AppLanguage.t("اتصال به سرور ناموفق بود.") }
                loading = false
                refreshing = false
            }
        }
    }

    LaunchedEffect(Unit) {
        val storedKey = withContext(Dispatchers.IO) { SecurePrefs.walletPrivateKey(context) }
        if (storedKey.isNotBlank()) {
            runCatching { LocalWallet.address(storedKey) }.onSuccess { walletAddress = it }
        }
    }

    val refreshFinance: () -> Unit = {
        if (!loanLoading) scope.launch {
            loanLoading = true
            loanError = null
            flashProviderError = null
            flashProviderData = null
            gasBalanceError = null
            val capacity = withContext(Dispatchers.IO) { runCatching { BullxApi.fetchFlashLoanLiquidity(serverUrl, loanChain) } }
            capacity.onSuccess { data ->
                loanData = data
                val assets = data.optJSONArray("assets")
                if (assets != null && (selectedLoanAsset.isBlank() || (0 until assets.length()).none { assets.optJSONObject(it)?.optString("symbol") == selectedLoanAsset })) {
                    selectedLoanAsset = (0 until assets.length()).mapNotNull { assets.optJSONObject(it) }.firstOrNull { it.optBoolean("eligible") }?.optString("symbol").orEmpty()
                }
            }.onFailure { loanError = it.message ?: AppLanguage.t("دریافت ظرفیت وام ناموفق بود."); loanData = null }
            val sources = withContext(Dispatchers.IO) { runCatching { BullxApi.fetchFlashLoanProviders(serverUrl, loanChain) } }
            sources.onSuccess { data ->
                flashProviderData = data
                val errors = data.optJSONArray("errors")
                flashProviderError = if (errors == null || errors.length() == 0) null
                    else (0 until errors.length()).map { errors.optString(it) }.filter { it.isNotBlank() }.joinToString("\n")
            }.onFailure { flashProviderError = it.message ?: AppLanguage.t("دریافت منابع دیگر Flash Loan ناموفق بود.") }
            if (walletAddress.isNotBlank()) {
                gasBalanceLoading = true
                val balance = withContext(Dispatchers.IO) { runCatching { BullxApi.fetchNativeBalance(loanChain, walletAddress) } }
                balance.onSuccess { gasBalance = it }.onFailure { gasBalanceError = it.message ?: AppLanguage.t("موجودی گس دریافت نشد."); gasBalance = null }
                gasBalanceLoading = false
            } else {
                gasBalance = null
                gasBalanceError = null
            }
            loanLoading = false
        }
    }

    val refreshBorrowability: () -> Unit = {
        val token = borrowTokenInput.trim()
        if (token.isBlank()) {
            borrowabilityError = AppLanguage.t("نماد یا آدرس قرارداد ارز را وارد کن.")
        } else if (accessCode.length < 24) {
            borrowabilityError = AppLanguage.t("ابتدا کد فعال‌سازی را در تنظیمات وارد کن.")
            page = Page.SETTINGS
        } else if (!borrowabilityLoading) {
            scope.launch {
                borrowabilityLoading = true
                borrowabilityError = null
                borrowabilityData = null
                val result = withContext(Dispatchers.IO) {
                    runCatching { BullxApi.checkBorrowability(serverUrl, accessCode, loanChain, token, deviceId) }
                }
                result.onSuccess { borrowabilityData = it }
                    .onFailure { borrowabilityError = it.message ?: AppLanguage.t("بررسی بازارهای وام ناموفق بود.") }
                borrowabilityLoading = false
            }
        }
    }

    val refreshCoinMarketCap: () -> Unit = {
        if (accessCode.length < 24) {
            marketError = AppLanguage.t("برای دریافت داده بازار، ابتدا کد دسترسی را در تنظیمات ثبت کن.")
            page = Page.SETTINGS
        } else if (!marketLoading) {
            scope.launch {
                marketLoading = true
                marketError = null
                val result = withContext(Dispatchers.IO) {
                    runCatching { BullxApi.fetchCoinMarketCapListings(serverUrl, accessCode, deviceId, 100) }
                }
                result.onSuccess { marketData = it }
                    .onFailure { marketError = it.message ?: AppLanguage.t("داده CoinMarketCap دریافت نشد.") }
                marketLoading = false
            }
        }
    }

    val searchDexMarket: () -> Unit = {
        if (accessCode.length < 24) {
            dexSearchError = AppLanguage.t("برای جست‌وجوی DEX ابتدا کد دسترسی را در تنظیمات ثبت کن.")
            page = Page.SETTINGS
        } else if (dexSearchQuery.trim().length < 2) {
            dexSearchError = AppLanguage.t("حداقل دو نویسه برای جست‌وجوی توکن وارد کن.")
        } else if (!dexSearchLoading) {
            scope.launch {
                dexSearchLoading = true
                dexSearchError = null
                dexSearchData = null
                dexPoolsData = null
                val result = withContext(Dispatchers.IO) {
                    runCatching { BullxApi.searchCoinMarketCapDex(serverUrl, accessCode, deviceId, dexSearchQuery, dexPlatform) }
                }
                result.onSuccess { dexSearchData = it }
                    .onFailure { dexSearchError = it.message ?: AppLanguage.t("جست‌وجوی صرافی‌های DEX ناموفق بود.") }
                dexSearchLoading = false
            }
        }
    }

    val loadDexPools: (String, String) -> Unit = { platform, address ->
        if (!dexPoolsLoading) scope.launch {
            dexPoolsLoading = true
            dexPoolsError = null
            dexPoolsData = null
            val result = withContext(Dispatchers.IO) {
                runCatching { BullxApi.fetchCoinMarketCapDexPools(serverUrl, accessCode, deviceId, platform, address) }
            }
            result.onSuccess { dexPoolsData = it }
                .onFailure { dexPoolsError = it.message ?: AppLanguage.t("استخرهای توکن دریافت نشدند.") }
            dexPoolsLoading = false
        }
    }

    LaunchedEffect(page, serverUrl, accessCode) {
        if (page == Page.MARKET && marketData == null && !marketLoading) refreshCoinMarketCap()
    }
    LaunchedEffect(page, serverUrl, loanChain, walletAddress) {
        if (page == Page.FINANCE) refreshFinance()
    }

    LaunchedEffect(serverUrl, accessCode, showWelcome) {
        refresh()
        if (showWelcome) return@LaunchedEffect
        if (serverUrl.isNotBlank() && accessCode.startsWith("BX1_") && accessCode.length == 47) {
            val validation = withContext(Dispatchers.IO) {
                runCatching { BullxApi.activateLicense(serverUrl, accessCode, deviceId) }
            }
            validation.onSuccess {
                licenseActive = true
                activationError = null
                val options = withContext(Dispatchers.IO) {
                    runCatching { BullxApi.fetchScanOptions(serverUrl, accessCode, deviceId) }
                }
                options.onSuccess { scanOptions = it }
                    .onFailure { scanOptions = null; errorMessage = it.message }
            }.onFailure { error ->
                licenseActive = false
                scanOptions = null
                val rawMessage = error.message ?: ""
                val messageKey = when {
                    rawMessage.contains("already bound to another device", ignoreCase = true) ->
                        "این کد قبلاً به دستگاه دیگری متصل شده است. برای انتقال مجوز با پشتیبانی @teltel تماس بگیر."
                    rawMessage.contains("invalid or revoked", ignoreCase = true) ||
                        rawMessage.contains("Invalid activation code", ignoreCase = true) ->
                        "کد فعال‌سازی نامعتبر یا لغوشده است."
                    rawMessage.contains("has expired", ignoreCase = true) ||
                        rawMessage.contains("Activation code has expired", ignoreCase = true) ->
                        "کد فعال‌سازی منقضی شده است."
                    rawMessage.isBlank() -> "اعتبارسنجی مجدد کد فعال‌سازی انجام نشد."
                    else -> rawMessage
                }
                activationError = messageKey
                draftCode = accessCode
                val permanentFailure = rawMessage.contains("invalid or revoked", ignoreCase = true) ||
                    rawMessage.contains("has expired", ignoreCase = true) ||
                    rawMessage.contains("Invalid activation code", ignoreCase = true)
                if (permanentFailure) {
                    SecurePrefs.clearAccessCode(context)
                    accessCode = ""
                    draftCode = ""
                }
            }
        } else {
            licenseActive = false
            scanOptions = null
        }
    }

    LaunchedEffect(page, showWelcome) {
        if (!showWelcome && !SecurePrefs.hasSeenPageGuide(context, page.name)) {
            guidePage = page
        } else if (SecurePrefs.hasSeenPageGuide(context, page.name)) {
            guidePage = null
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides if (selectedLanguage == "fa") LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Scaffold(
            containerColor = Night,
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Night, titleContentColor = TextMain, actionIconContentColor = Mint),
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("BULLX", fontWeight = FontWeight.Black, letterSpacing = 2.sp, color = TextMain)
                            Text("WEB3 INTELLIGENCE · 1.10.4", fontSize = 9.sp, color = TextMuted, letterSpacing = 1.4.sp)
                        }
                    },
                    actions = {
                        IconButton(onClick = { page = Page.FINANCE }) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = AppLanguage.t("Finance · وام و کیف پول"), tint = Mint)
                        }
                        IconButton(onClick = refresh, enabled = !loading) {
                            if (loading) CircularProgressIndicator(Modifier.size(20.dp), color = Mint, strokeWidth = 2.dp)
                            else Icon(Icons.Filled.Refresh, contentDescription = AppLanguage.t("به‌روزرسانی"), tint = Mint)
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = TextMain, tonalElevation = 10.dp) {
                    Page.entries.forEach { item ->
                        val icon = when (item) {
                            Page.HOME -> Icons.Filled.Dashboard
                            Page.NETWORKS -> Icons.Filled.Lan
                            Page.SCAN -> Icons.Filled.Search
                            Page.MARKET -> Icons.Filled.TrendingUp
                            Page.FINANCE -> Icons.Filled.AccountBalanceWallet
                            Page.AI -> Icons.Filled.SmartToy
                            Page.SETTINGS -> Icons.Filled.Settings
                        }
                        NavigationBarItem(
                            selected = page == item,
                            onClick = { page = item },
                            icon = { Icon(icon, contentDescription = AppLanguage.t(item.title)) },
                            label = { Text(AppLanguage.t(item.title), fontSize = 9.sp, fontWeight = if (page == item) FontWeight.Bold else FontWeight.Medium, maxLines = 1) },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Night,
                                selectedTextColor = Mint,
                                indicatorColor = Mint,
                                unselectedIconColor = TextMuted,
                                unselectedTextColor = TextMuted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Night, Color(0xFF0B1324), Night))).padding(padding)) {
                when (page) {
                    Page.HOME -> HomeScreen(
                        dashboard = dashboard,
                        loading = refreshing,
                        error = errorMessage,
                        onRefresh = refresh,
                        onOpenWebsite = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(serverUrl))) }
                        },
                        onGo = { page = it }
                    )
                    Page.NETWORKS -> NetworksScreen(dashboard, loading, onRefresh = refresh)
                    Page.SCAN -> ScanScreen(
                        options = scanOptions, result = scanResult, chain = scanChain,
                        tokenIn = scanTokenIn, tokenOut = scanTokenOut, amount = scanAmount,
                        selectedDexes = scanDexes,
                        onDexes = { scanDexes = it },
                        loading = scanning,
                        onChain = { scanChain = it }, onTokenIn = { scanTokenIn = it },
                        onTokenOut = { scanTokenOut = it }, onAmount = { scanAmount = it },
                        onScan = {
                            if (accessCode.length < 24) { toastText = AppLanguage.t("ابتدا کد دسترسی را در تنظیمات ذخیره کن."); page = Page.SETTINGS }
                            else if (!scanning) scope.launch {
                                scanning = true; scanResult = null
                                try {
                                    scanResult = withContext(Dispatchers.IO) {
                                        BullxApi.runCloudScan(serverUrl, accessCode, scanChain, scanTokenIn, scanTokenOut, scanAmount, scanDexes, deviceId)
                                    }
                                } catch (error: Exception) { scanResult = JSONObject().put("error", error.message ?: AppLanguage.t("اسکن ناموفق بود")) }
                                finally { scanning = false }
                            }
                        }
                    )
                    Page.MARKET -> MarketScreen(
                        marketData = marketData,
                        marketLoading = marketLoading,
                        marketError = marketError,
                        dexQuery = dexSearchQuery,
                        dexPlatform = dexPlatform,
                        dexSearchData = dexSearchData,
                        dexSearchLoading = dexSearchLoading,
                        dexSearchError = dexSearchError,
                        dexPoolsData = dexPoolsData,
                        dexPoolsLoading = dexPoolsLoading,
                        dexPoolsError = dexPoolsError,
                        onRefreshMarket = refreshCoinMarketCap,
                        onDexQuery = { dexSearchQuery = it },
                        onDexPlatform = { dexPlatform = it },
                        onSearchDex = searchDexMarket,
                        onLoadPools = loadDexPools
                    )
                    Page.FINANCE -> FinanceScreen(
                        licenseActive = licenseActive,
                        chain = loanChain, loanData = loanData, loanLoading = loanLoading, loanError = loanError, walletSaving = walletSaving,
                        flashProviderData = flashProviderData, flashProviderError = flashProviderError,
                        borrowTokenInput = borrowTokenInput, borrowabilityData = borrowabilityData,
                        borrowabilityLoading = borrowabilityLoading, borrowabilityError = borrowabilityError,
                        onBorrowToken = { borrowTokenInput = it }, onCheckBorrowability = refreshBorrowability,
                        selectedAsset = selectedLoanAsset, loanUsdTarget = loanUsdTarget,
                        walletKeyInput = walletKeyInput, walletAddress = walletAddress,
                        gasBalance = gasBalance, gasBalanceError = gasBalanceError, gasBalanceLoading = gasBalanceLoading,
                        onChain = { loanChain = it }, onSelectAsset = { selectedLoanAsset = it },
                        onLoanUsd = { loanUsdTarget = it }, onRefresh = refreshFinance,
                        onWalletKey = { walletKeyInput = it },
                        onSaveWallet = {
                            if (!walletSaving) scope.launch {
                                walletSaving = true
                                val result = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val clean = LocalWallet.normalizePrivateKey(walletKeyInput)
                                        val address = LocalWallet.address(clean)
                                        SecurePrefs.saveWalletPrivateKey(context, clean)
                                        address
                                    }
                                }
                                result.onSuccess { address ->
                                    walletAddress = address
                                    walletKeyInput = ""
                                    toastText = AppLanguage.t("کیف پول روی همین گوشی به‌صورت رمزنگاری‌شده ذخیره شد.")
                                }.onFailure { toastText = it.message ?: AppLanguage.t("ذخیره کیف پول ناموفق بود.") }
                                walletSaving = false
                            }
                        },
                        onClearWallet = {
                            SecurePrefs.clearWalletPrivateKey(context)
                            walletAddress = ""
                            gasBalance = null
                            walletKeyInput = ""
                            toastText = AppLanguage.t("کلید خصوصی از حافظهٔ رمزنگاری‌شدهٔ اپ پاک شد.")
                        }
                    )
                    Page.AI -> AiScreen(
                        messages = messages,
                        input = chatInput,
                        sending = sending,
                        hasCode = accessCode.isNotBlank(),
                        aiAvailable = dashboard?.service?.aiAvailable == true,
                        onInput = { chatInput = it },
                        onSend = {
                            val prompt = chatInput.trim()
                            if (prompt.isNotEmpty() && !sending) {
                                if (accessCode.length < 24) {
                                    toastText = AppLanguage.t("ابتدا کد دسترسی را در تنظیمات ذخیره کن.")
                                    page = Page.SETTINGS
                                } else {
                                    val next = messages.toList() + ChatMessage("user", prompt)
                                    messages.clear()
                                    messages.addAll(next.takeLast(8))
                                    chatInput = ""
                                    sending = true
                                    scope.launch {
                                        try {
                                            val answer = withContext(Dispatchers.IO) {
                                                BullxApi.askAi(serverUrl, accessCode, messages.toList(), deviceId)
                                            }
                                            messages.add(ChatMessage("assistant", answer))
                                            while (messages.size > 8) messages.removeAt(0)
                                        } catch (error: Exception) {
                                messages.add(ChatMessage("assistant", AppLanguage.t("خطا: ") + (error.message ?: AppLanguage.t("سرویس AI پاسخ نداد."))))
                                        } finally {
                                            sending = false
                                        }
                                    }
                                }
                            }
                        },
                        onSettings = { page = Page.SETTINGS }
                    )
                    Page.SETTINGS -> SettingsScreen(
                        currentUrl = draftUrl,
                        codeLength = if (licenseActive) accessCode.length else 0,
                        licenseActive = licenseActive,
                        activationError = activationError,
                        codeInput = draftCode,
                        deviceId = deviceId,
                        paymentTxHash = paymentTxHash,
                        language = selectedLanguage,
                        onUrl = { draftUrl = it },
                        onCode = { draftCode = it },
                        onPaymentTxHash = { paymentTxHash = it },
                        onLanguage = { code ->
                            selectedLanguage = code
                            AppLanguage.set(context, code)
                        },
                        onPasteCode = {
                            val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                            val raw = runCatching { clipboard?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty() }.getOrDefault("")
                            draftCode = raw.trim().filter { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '_' || it == '-' }.take(47)
                            toastText = if (draftCode.isNotBlank()) AppLanguage.t("کد از حافظه کپی شد.") else AppLanguage.t("کد فعال‌سازی معتبری در حافظه پیدا نشد.")
                        },
                        onCopyPaymentWallet = {
                            val clipboard = context.getSystemService(android.content.ClipboardManager::class.java)
                            clipboard?.setPrimaryClip(ClipData.newPlainText("BULLX TRON USDT wallet", "TTSUzPQ5z17KPk9pPHrWUHFu4cJTo62W1m"))
                            toastText = AppLanguage.t("آدرس کیف پول پرداخت کپی شد.")
                        },
                        onVerifyPayment = {
                            val tx = paymentTxHash.trim().removePrefix("0x").removePrefix("0X").lowercase()
                            if (!tx.matches(Regex("[a-f0-9]{64}"))) {
                                toastText = AppLanguage.t("هش تراکنش TRON معتبر نیست؛ ۶۴ رقم هگزادسیمال وارد کن.")
                            } else {
                                scope.launch {
                                    try {
                                        val validated = BullxApi.validateBaseUrl(draftUrl)
                                        toastText = AppLanguage.t("در حال بررسی تراکنش روی شبکه TRON…")
                                        val payment = withContext(Dispatchers.IO) { BullxApi.verifyUsdtPayment(validated, tx, deviceId) }
                                        require(payment.optBoolean("paid")) { payment.optString("error").ifBlank { AppLanguage.t("پرداخت هنوز تأیید نشده است؛ بعداً دوباره بررسی کن.") } }
                                        val issuedKey = payment.optString("licenseKey")
                                        require(issuedKey.startsWith("BX1_") && issuedKey.length == 47) { AppLanguage.t("کد فعال‌سازی از سرور دریافت نشد؛ با پشتیبانی تماس بگیر.") }
                                        withContext(Dispatchers.IO) { BullxApi.activateLicense(validated, issuedKey, deviceId) }
                                        SecurePrefs.saveSettings(context, validated, issuedKey)
                                        serverUrl = validated
                                        draftUrl = validated
                                        accessCode = issuedKey
                                        licenseActive = true
                                        activationError = null
                                        draftCode = ""
                                        paymentTxHash = ""
                                        toastText = AppLanguage.t("پرداخت تأیید شد و اشتراک BULLX برای این دستگاه فعال شد.")
                                        refresh()
                                    } catch (error: Exception) {
                                        toastText = error.message ?: AppLanguage.t("بررسی پرداخت ناموفق بود.")
                                    }
                                }
                            }
                        },
                        onSendPaymentHashTelegram = {
                            val tx = paymentTxHash.trim().removePrefix("0x").removePrefix("0X").lowercase()
                            val message = AppLanguage.purchaseMessage(deviceId) + "\nTRON USDT TXID: " + tx + "\nPayment wallet: TTSUzPQ5z17KPk9pPHrWUHFu4cJTo62W1m"
                            val telegram = "https://t.me/teltel?text=" + Uri.encode(message)
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(telegram))) }
                        },
                        onSave = {
                            try {
                                val validated = BullxApi.validateBaseUrl(draftUrl)
                                val cleanCode = draftCode.trim()
                                require(cleanCode.isEmpty() || (cleanCode.startsWith("BX1_") && cleanCode.length == 47)) {
                                    AppLanguage.t("کد فعال‌سازی BULLX معتبر نیست.")
                                }
                                if (cleanCode.isNotEmpty()) {
                                    scope.launch {
                                        try {
                                            val activation = withContext(Dispatchers.IO) { BullxApi.activateLicense(validated, cleanCode, deviceId) }
                                            SecurePrefs.saveSettings(context, validated, cleanCode)
                                            serverUrl = validated
                                            draftUrl = validated
                                            accessCode = cleanCode
                                            licenseActive = true
                                            activationError = null
                                            draftCode = ""
                                            toastText = AppLanguage.t("کد فعال‌سازی شما با موفقیت تأیید شد. اشتراک برای این دستگاه فعال است · پلن ") + activation.optString("plan", "BULLX")
                                            refresh()
                                        } catch (error: Exception) {
                                            toastText = error.message ?: AppLanguage.t("فعال‌سازی کد ناموفق بود.")
                                        }
                                    }
                                } else {
                                    SecurePrefs.saveSettings(context, validated, null)
                                    serverUrl = validated
                                    draftUrl = validated
                                    toastText = AppLanguage.t("آدرس سرور ذخیره شد.")
                                    refresh()
                                }
                            } catch (error: Exception) {
                                toastText = error.message ?: AppLanguage.t("ذخیره تنظیمات ناموفق بود.")
                            }
                        },
                        onClearCode = {
                            SecurePrefs.clearAccessCode(context)
                            accessCode = ""
                            licenseActive = false
                            activationError = null
                            draftCode = ""
                            toastText = AppLanguage.t("کد فعال‌سازی پاک شد.")
                        },
                        onRequestActivation = {
                            val message = AppLanguage.purchaseMessage(deviceId)
                            val telegram = "https://t.me/teltel?text=" + Uri.encode(message)
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(telegram))) }
                        },
                        onOpenSupport = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/teltel"))) }
                        },
                        onOpenWebsite = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(serverUrl))) }
                        }
                    )
                }
                if (showWelcome) {
                    AlertDialog(
                        onDismissRequest = {},
                        title = { Text(AppLanguage.t("آشنایی با BULLX"), color = Mint, fontWeight = FontWeight.Bold) },
                        text = {
                            Column(
                                Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(AppLanguage.t("BULLX چیست؟"), color = TextMain, fontWeight = FontWeight.Bold)
                                Text(AppLanguage.t("BULLX یک کنسول چندزنجیره‌ای برای بررسی بازارها و Quoteهای DEX، انجام معاملات مستقیم Spot با تأیید کاربر، بررسی ظرفیت وام و استفاده از دستیار AI است."), color = TextMuted, fontSize = 12.sp, lineHeight = 18.sp)
                                Divider(color = Color(0xFF293C4F))
                                Divider(color = Color(0xFF293C4F))
                                Text(AppLanguage.t("توان عملی و سنجش عملکرد"), color = TextMain, fontWeight = FontWeight.Bold)
                                Text(AppLanguage.t("قدرت BULLX بر پایه داده‌های قابل‌بررسی است: وضعیت پاسخ RPC شبکه‌های پیکربندی‌شده، Quote از استخرهای V3، ظرفیت بازارهای Flash Loan و بررسی چند پروتکل. این داده‌ها سلامت مسیر دریافت اطلاعات را نشان می‌دهند؛ نه تضمین نقدینگی، امنیت قرارداد، اجرای معامله یا سود. سرعت و تازگی داده به RPC، DEX و وضعیت شبکه وابسته است."), color = TextMuted, fontSize = 12.sp, lineHeight = 18.sp)
                                Text(AppLanguage.t("Flash Loan چیست؟"), color = TextMain, fontWeight = FontWeight.Bold)
                                Text(AppLanguage.t("Flash Loan وامی بدون وثیقهٔ اولیه است که باید در همان تراکنش بلاک‌چینی همراه کارمزد بازپرداخت شود؛ اگر بازپرداخت کامل انجام نشود، تراکنش بازگردانده می‌شود. این قابلیت وام رایگان یا سود تضمینی نیست."), color = TextMuted, fontSize = 12.sp, lineHeight = 18.sp)
                                Divider(color = Color(0xFF293C4F))
                                Text(AppLanguage.t("معامله و کنترل ریسک"), color = TextMain, fontWeight = FontWeight.Bold)
                                Text(AppLanguage.t("پنل معامله مستقیم V3 سفارش Spot را پس از دریافت Quote تازه، شبیه‌سازی، تعیین حداقل دریافتی و تأیید نهایی تو ارسال می‌کند. کلید خصوصی فقط روی دستگاه امضا می‌کند و به سرور ارسال نمی‌شود؛ مجوز خرج نیز فقط به‌اندازه همان سفارش است. اجرای خودکار Flash Loan و آربیتراژ تا زمان استقرار و ممیزی قرارداد Executor فعال نیست."), color = TextMuted, fontSize = 12.sp, lineHeight = 18.sp)
                                Divider(color = Color(0xFF293C4F))
                                Text(AppLanguage.t("امنیت و بلاک‌چین"), color = TextMain, fontWeight = FontWeight.Bold)
                                Text(AppLanguage.t("بلاک‌چین ثبت تراکنش‌ها و وضعیت قراردادهای روی زنجیره را با اجماع و رمزنگاری قابل بررسی می‌کند؛ اما به‌تنهایی امنیت خود برنامه، سایت، کیف پول یا قرارداد هوشمند را تضمین نمی‌کند. ارتباط سرویس با HTTPS انجام می‌شود و کلید کیف پول اختیاری فقط در فضای رمزنگاری‌شدهٔ دستگاه ذخیره می‌شود. هیچ‌وقت عبارت بازیابی را وارد یا برای کسی ارسال نکنید."), color = TextMuted, fontSize = 12.sp, lineHeight = 18.sp)
                                Text(AppLanguage.t("هیچ سودی تضمین‌شده نیست. کارمزد شبکه، لغزش، نقدینگی، MEV و ریسک قرارداد می‌تواند نتیجه را تغییر دهد. قبل از هر تراکنش واقعی اطلاعات را بررسی کنید."), color = Warn, fontSize = 11.sp, lineHeight = 17.sp)
                            }
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    SecurePrefs.markWelcomeSeen(context)
                                    showWelcome = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Mint)
                            ) { Text(AppLanguage.t("تأیید و ورود به برنامه"), color = Night, fontWeight = FontWeight.Bold) }
                        },
                        containerColor = Panel
                    )
                } else if (guidePage != null) {
                    val currentGuide = guidePage!!
                    val (guideTitle, guideText) = pageEducation(currentGuide)
                    AlertDialog(
                        onDismissRequest = {},
                        title = { Text(AppLanguage.t(guideTitle), color = Mint, fontWeight = FontWeight.Bold) },
                        text = {
                            Text(
                                AppLanguage.t(guideText),
                                color = TextMuted,
                                fontSize = 13.sp,
                                lineHeight = 20.sp
                            )
                        },
                        confirmButton = {
                            Button(
                                onClick = {
                                    SecurePrefs.markPageGuideSeen(context, currentGuide.name)
                                    guidePage = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Mint)
                            ) { Text(AppLanguage.t("متوجه شدم"), color = Night, fontWeight = FontWeight.Bold) }
                        },
                        containerColor = Panel
                    )
                }
                if (toastText != null) {
                    AlertDialog(
                        onDismissRequest = { toastText = null },
                        confirmButton = { TextButton(onClick = { toastText = null }) { Text(AppLanguage.t("متوجه شدم")) } },
                        text = { Text(toastText ?: "") },
                        containerColor = Panel
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    dashboard: DashboardData?,
    loading: Boolean,
    error: String?,
    onRefresh: () -> Unit,
    onOpenWebsite: () -> Unit,
    onGo: (Page) -> Unit
) {
    val online = dashboard?.networks?.count { it.status == "OK" } ?: 0
    val total = dashboard?.networks?.size ?: 9
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Night, Color(0xFF0A1426), Night))).padding(horizontal = 16.dp, vertical = 10.dp)) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 20.dp)) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, Color(0xFF344A6A))
                ) {
                    Column(
                        Modifier.fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFF1A2C4A), Color(0xFF142D42), Color(0xFF12343A))), shape = RoundedCornerShape(24.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(AppLanguage.t("مرکز فرمان چندزنجیره‌ای"), fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextMain)
                                Text(AppLanguage.t("پایش بازار · اسکن هوشمند · دستیار تحلیلی"), color = TextMuted, fontSize = 11.sp)
                            }
                            Surface(color = Color(0xFF163B43), shape = CircleShape) {
                                Text("SPOT TRADING", color = Mint, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                        Divider(color = Color(0xFF24384B))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile(AppLanguage.t("شبکه آنلاین"), "$online / $total", Good, Modifier.weight(1f))
                            MetricTile(AppLanguage.t("اسکنر EVM"), AppLanguage.t("06 شبکه"), Mint, Modifier.weight(1f))
                            MetricTile(AppLanguage.t("مدل AI"), if (dashboard?.service?.aiAvailable == true) AppLanguage.t("آماده") else AppLanguage.t("تنظیم"), if (dashboard?.service?.aiAvailable == true) Good else Warn, Modifier.weight(1f))
                        }
                        Button(onClick = onRefresh, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Mint), enabled = !loading) {
                            if (loading) CircularProgressIndicator(Modifier.size(17.dp), color = Night, strokeWidth = 2.dp)
                            else Icon(Icons.Filled.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (loading) AppLanguage.t("در حال دریافت داده...") else AppLanguage.t("بررسی زنده و همگام‌سازی"), color = Night, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onGo(Page.FINANCE) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF153D4A))
                        ) {
                            Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = Mint, modifier = Modifier.size(19.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                AppLanguage.t("Finance · وام، کیف پول و فهرست Flash Loan"),
                                color = TextMain,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
            if (error != null) item { InfoBanner(error, Warn) }
            item { SectionTitle(AppLanguage.t("دسترسی سریع"), AppLanguage.t("امکانات متصل به سرویس")) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAction(AppLanguage.t("وضعیت شبکه‌ها"), AppLanguage.t("۶ شبکه EVM"), Icons.Filled.Lan, Modifier.weight(1f)) { onGo(Page.NETWORKS) }
                    QuickAction(AppLanguage.t("اسکن ابری"), AppLanguage.t("V3 · Quote زنده"), Icons.Filled.Search, Modifier.weight(1f)) { onGo(Page.SCAN) }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAction(AppLanguage.t("دستیار هوشمند"), AppLanguage.t("تحلیل ریسک"), Icons.Filled.AutoAwesome, Modifier.weight(1f)) { onGo(Page.AI) }
                    QuickAction(AppLanguage.t("وب‌سایت پروژه"), AppLanguage.t("باز کردن داشبورد"), Icons.Filled.Language, Modifier.weight(1f), onOpenWebsite)
                }
            }
            item { SectionTitle(AppLanguage.t("سطح دسترسی فعلی"), AppLanguage.t("تفکیک قابلیت واقعی از موارد غیرفعال")) }
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CapabilityRow("EVM · BNB / ETH / Polygon / Arbitrum / Optimism / Base", "Quote scanner", Good)
                        CapabilityRow("Solana", "Jupiter quote-only", Good)
                        CapabilityRow("TRON / TON", "RPC health only", Warn)
                        CapabilityRow(AppLanguage.t("اسکن ابری V3"), AppLanguage.t("Quote زنده در ۶ شبکه EVM"), Good)
                        CapabilityRow(AppLanguage.t("امضای معاملات Spot"), AppLanguage.t("فعال با تأیید کاربر"), Good)
                        CapabilityRow(AppLanguage.t("Flash Loan و آربیتراژ خودکار"), AppLanguage.t("نیازمند قرارداد Executor ممیزی‌شده"), Warn)
                    }
                }
            }
            item {
                InfoBanner(AppLanguage.t("اسکن Quote و سود احتمالی را تخمین می‌زند؛ معامله Spot از پنل وام و کیف پول و فقط پس از تأیید جداگانه ارسال می‌شود. کارمزد Gas، لغزش و ریسک MEV را پیش از امضا بررسی کن."), TextMuted)
            }
        }
    }
}

@Composable
private fun NetworksScreen(dashboard: DashboardData?, loading: Boolean, onRefresh: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        SectionTitle(AppLanguage.t("سلامت زندهٔ شبکه‌ها"), AppLanguage.t("پاسخ RPC و ارتفاع بلاک؛ نه تأیید نقدینگی یا قرارداد"))
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onRefresh, modifier = Modifier.fillMaxWidth(), enabled = !loading) {
            Icon(Icons.Filled.Refresh, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(AppLanguage.t("بررسی مجدد"))
        }
        Spacer(Modifier.height(12.dp))
        val networks = dashboard?.networks.orEmpty()
        if (networks.isEmpty()) {
            EmptyState(AppLanguage.t("دادهٔ شبکه دریافت نشده"), dashboard?.healthError ?: AppLanguage.t("آدرس وب‌سایت را در تنظیمات وارد کن و اتصال را بررسی کن."))
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(networks, key = { it.id }) { network -> NetworkCard(network) }
            }
        }
    }
}


@Composable
private fun ScanScreen(
    options: JSONObject?,
    result: JSONObject?,
    chain: String,
    tokenIn: String,
    tokenOut: String,
    amount: String,
    selectedDexes: Set<String>,
    onDexes: (Set<String>) -> Unit,
    loading: Boolean,
    onChain: (String) -> Unit,
    onTokenIn: (String) -> Unit,
    onTokenOut: (String) -> Unit,
    onAmount: (String) -> Unit,
    onScan: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle(AppLanguage.t("اسکن زنده V3"), AppLanguage.t("استعلام Quote از استخرهای واقعی · بدون ارسال تراکنش"))
        val chains = options?.optJSONArray("chains")
        val available = buildList {
            if (chains != null) for (i in 0 until chains.length()) {
                val c = chains.optJSONObject(i) ?: continue
                add("${c.optString("id")} — ${c.optString("label")}")
            }
        }
        val activeChain = if (chains == null) null else (0 until chains.length())
            .mapNotNull { chains.optJSONObject(it) }
            .firstOrNull { it.optString("id").equals(chain.trim(), true) }
        val dexArray = activeChain?.optJSONArray("dexes")
        val dexOptions = buildList {
            if (dexArray != null) for (i in 0 until dexArray.length()) {
                val name = dexArray.optJSONObject(i)?.optString("name").orEmpty()
                val key = when {
                    name.contains("pancake", true) -> "pancakeswap"
                    name.contains("uniswap", true) -> "uniswap"
                    else -> ""
                }
                if (key.isNotBlank()) add(key to name)
            }
        }
        Text(if (options == null) AppLanguage.t("ابتدا آدرس سرور و کد دسترسی را در تنظیمات ذخیره کن.") else AppLanguage.t("شبکه‌های فعال: ") + available.joinToString(" · "), color = TextMuted, fontSize = 10.sp)
        OutlinedTextField(value = chain, onValueChange = onChain, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(AppLanguage.t("شناسه شبکه (bsc / ethereum / polygon / arbitrum / optimism / base)")) })
        Text(AppLanguage.t("انتخاب صرافی‌های مورد بررسی"), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            dexOptions.forEach { (key, name) ->
                if (selectedDexes.contains(key)) {
                    Button(onClick = { onDexes(selectedDexes - key) }, colors = ButtonDefaults.buttonColors(containerColor = Mint), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(name, color = Night, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(onClick = { onDexes(selectedDexes + key) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)) {
                        Text(name, color = TextMuted, fontSize = 10.sp)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = tokenIn, onValueChange = onTokenIn, modifier = Modifier.weight(1f), singleLine = true, label = { Text(AppLanguage.t("توکن ورودی")) })
            OutlinedTextField(value = tokenOut, onValueChange = onTokenOut, modifier = Modifier.weight(1f), singleLine = true, label = { Text(AppLanguage.t("توکن خروجی")) })
        }
        OutlinedTextField(value = amount, onValueChange = onAmount, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text(AppLanguage.t("مقدار ورودی")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
        Button(onClick = onScan, modifier = Modifier.fillMaxWidth(), enabled = !loading && options != null && selectedDexes.isNotEmpty() && dexOptions.any { selectedDexes.contains(it.first) }, colors = ButtonDefaults.buttonColors(containerColor = Mint)) {
            if (loading) CircularProgressIndicator(Modifier.size(17.dp), color = Night, strokeWidth = 2.dp)
            else Icon(Icons.Filled.Search, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (loading) AppLanguage.t("در حال استعلام از RPC و DEX...") else AppLanguage.t("اجرای اسکن واقعی"), color = Night, fontWeight = FontWeight.Bold)
        }
        if (result != null) {
            val routeRows = result.optJSONArray("opportunities")
            if (routeRows != null && routeRows.length() > 0) {
                SectionTitle(AppLanguage.t("سود و زیان تخمینی مسیرها"), AppLanguage.t("هزینه‌های گس، کارمزد وام، لغزش و MEV در برآورد لحاظ شده‌اند"))
                Text(
                    AppLanguage.t("مسیرهای بررسی‌شده: ") + result.optInt("routeCount", routeRows.length()) +
                        AppLanguage.t(" · سود خالص مثبت: ") + result.optInt("opportunityCount", 0),
                    color = Mint, fontSize = 11.sp, fontWeight = FontWeight.Bold
                )
                for (index in 0 until minOf(routeRows.length(), 8)) {
                    val route = routeRows.optJSONObject(index) ?: continue
                    val status = route.optString("profitability", "NOT_EVALUABLE")
                    val net = route.optString("netProfitUsd").takeIf { it.isNotBlank() && it != "null" }
                    val statusText = when (status) {
                        "ESTIMATED_NET_PROFIT" -> AppLanguage.t("سود خالص تخمینی")
                        "ESTIMATED_NET_LOSS" -> AppLanguage.t("زیان خالص تخمینی")
                        "BREAK_EVEN_ESTIMATE" -> AppLanguage.t("نقطه سربه‌سر تخمینی")
                        "NOT_EVALUABLE" -> AppLanguage.t("غیرقابل ارزیابی")
                        else -> AppLanguage.t("سود خالص در این شبکه کامل نیست")
                    }
                    val statusColor = if (status == "ESTIMATED_NET_PROFIT") Good else Warn
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(route.optString("pair", "Route"), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            val buyDex = route.optJSONObject("buy")?.optString("dex").orEmpty()
                            val sellDex = route.optJSONObject("sell")?.optString("dex").orEmpty()
                            Text(AppLanguage.t("مسیر DEX: ") + buyDex + " → " + sellDex, color = Color(0xFF42E8F4), fontSize = 9.sp)
                            Text(statusText, color = statusColor, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text(AppLanguage.t("سود ناخالص: ") + route.optString("grossProfit") + " " + route.optString("inputToken") +
                                " · " + AppLanguage.t("معادل دلاری: ") + route.optString("grossProfitUsd", "—") + " USD",
                                color = TextMuted, fontSize = 10.sp)
                            Text(AppLanguage.t("سود خالص تخمینی: ") + (net ?: "—") + " USD" +
                                (route.optString("netProfit").takeIf { it.isNotBlank() && it != "null" }?.let { " · $it " + route.optString("inputToken") } ?: ""),
                                color = if (status == "ESTIMATED_NET_PROFIT") Good else Warn, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(AppLanguage.t("هزینه گس: ") + route.optString("gasCostUsd", "—") + " USD" +
                                " · " + AppLanguage.t("کارمزد وام: ") + route.optString("flashLoanFeeUsd", "—") + " USD",
                                color = TextMuted, fontSize = 9.sp)
                            Text(AppLanguage.t("هزینه کل تخمینی: ") + route.optString("totalCostsUsd", "—") + " USD",
                                color = TextMuted, fontSize = 9.sp)
                            if (route.optString("notEvaluableReason").isNotBlank()) Text(route.optString("notEvaluableReason"), color = Warn, fontSize = 9.sp)
                        }
                    }
                }
            } else if (result.optInt("routeCount", 0) == 0) {
                InfoBanner(AppLanguage.t("مسیر قابل ارزیابی پیدا نشد؛ نبود نتیجه به معنی نبود فرصت در همه بازارها نیست."), Warn)
            }
            if (result.optString("profitability").contains("L1_FEE_MISSING")) {
                InfoBanner(AppLanguage.t("هزینه L1 شبکه در این برآورد وارد نشده؛ سود خالص این مسیرها نمایش داده نمی‌شود."), Warn)
            }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (result.has("error")) AppLanguage.t("خطای اسکن") else AppLanguage.t("جزئیات فنی اسکن"), color = if (result.has("error")) Warn else Mint, fontWeight = FontWeight.Bold)
                    Text(result.toString(2), color = TextMain, fontSize = 10.sp, lineHeight = 15.sp)
                }
            }
        }
        InfoBanner(AppLanguage.t("Quote و سود برآوردی تضمین نیستند. معامله Spot از پنل وام و کیف پول و فقط پس از تأیید جداگانه تو ارسال می‌شود؛ هزینه‌های Gas و ریسک لغزش را پیش از امضا بررسی کن."), Warn)
    }
}


@Composable
private fun FinanceScreen(
    licenseActive: Boolean,
    chain: String,
    loanData: JSONObject?,
    loanLoading: Boolean,
    loanError: String?,
    flashProviderData: JSONObject?,
    flashProviderError: String?,
    borrowTokenInput: String,
    borrowabilityData: JSONObject?,
    borrowabilityLoading: Boolean,
    borrowabilityError: String?,
    onBorrowToken: (String) -> Unit,
    onCheckBorrowability: () -> Unit,
    walletSaving: Boolean,
    selectedAsset: String,
    loanUsdTarget: String,
    walletKeyInput: String,
    walletAddress: String,
    gasBalance: String?,
    gasBalanceError: String?,
    gasBalanceLoading: Boolean,
    onChain: (String) -> Unit,
    onSelectAsset: (String) -> Unit,
    onLoanUsd: (String) -> Unit,
    onRefresh: () -> Unit,
    onWalletKey: (String) -> Unit,
    onSaveWallet: () -> Unit,
    onClearWallet: () -> Unit
) {
    val networkKeys = listOf("bsc", "ethereum", "polygon", "arbitrum", "optimism", "base")
    val assets = loanData?.optJSONArray("assets")
    val rows = buildList {
        if (assets != null) for (index in 0 until assets.length()) {
            val item = assets.optJSONObject(index) ?: continue
            if (item.optBoolean("eligible") && item.optString("availableLiquidityRaw") != "0") add(item)
        }
    }
    val selected = rows.firstOrNull { it.optString("symbol") == selectedAsset }
        ?: rows.firstOrNull { it.optBoolean("eligible") }
    val usd = loanUsdTarget.trim().toBigDecimalOrNull()
    val maxUsd = selected?.optString("maxLoanUsd")?.toBigDecimalOrNull()
    val price = selected?.optString("priceUsd")?.toBigDecimalOrNull()
    val decimals = selected?.optInt("decimals", 18)?.coerceIn(0, 36) ?: 18
    val isLoanRangeValid = usd != null && usd >= java.math.BigDecimal("100") && maxUsd != null && usd <= maxUsd
    val estimatedTokenAmount = if (isLoanRangeValid && price != null && price > java.math.BigDecimal.ZERO) {
        runCatching { usd!!.divide(price, decimals, java.math.RoundingMode.DOWN).stripTrailingZeros().toPlainString() }.getOrNull()
    } else null

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle(AppLanguage.t("وام فلش و کیف پول"), AppLanguage.t("ظرفیت زنده Aave V3 · کلید خصوصی فقط روی دستگاه"))
        Text(AppLanguage.t("شبکهٔ بازار و موجودی گس"), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            networkKeys.forEach { key ->
                if (key == chain) {
                    Button(onClick = { onChain(key) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp), colors = ButtonDefaults.buttonColors(containerColor = Mint)) {
                        Text(key.uppercase(Locale.ROOT), color = Night, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    TextButton(onClick = { onChain(key) }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 7.dp)) {
                        Text(key.uppercase(Locale.ROOT), color = TextMuted, fontSize = 10.sp)
                    }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(AppLanguage.t("ظرفیت فلش‌لون در Aave V3"), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(AppLanguage.t("حداقل ۱۰۰ دلار تا موجودی لحظه‌ای هر دارایی"), color = TextMuted, fontSize = 10.sp)
            }
            IconButton(onClick = onRefresh, enabled = !loanLoading) {
                if (loanLoading) CircularProgressIndicator(Modifier.size(19.dp), strokeWidth = 2.dp, color = Mint)
                else Icon(Icons.Filled.Refresh, contentDescription = AppLanguage.t("به‌روزرسانی ظرفیت"), tint = Mint)
            }
        }
        if (loanError != null) InfoBanner(loanError, Warn)
        if (loanData == null && loanLoading) {
            Box(Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Mint)
            }
        }
        if (rows.isEmpty() && loanData != null) {
            EmptyState(AppLanguage.t("دارایی قابل وام پیدا نشد"), AppLanguage.t("در این لحظه دارایی فعال و واجد شرایط با حداقل ۱۰۰ دلار در بازار انتخابی پیدا نشد."))
        }
        Divider(color = Color(0xFF293C4F))
        SectionTitle(AppLanguage.t("بررسی ارز در چند پروتکل"), "Aave V3 · Morpho Blue · Euler V2 · Compound III")
        OutlinedTextField(
            value = borrowTokenInput,
            onValueChange = onBorrowToken,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text(AppLanguage.t("نماد یا آدرس قرارداد ارز")) },
            placeholder = { Text(AppLanguage.t("مثلاً USDC یا 0x…")) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
        )
        Button(onClick = onCheckBorrowability, modifier = Modifier.fillMaxWidth(), enabled = !borrowabilityLoading && borrowTokenInput.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = Mint)) {
            if (borrowabilityLoading) CircularProgressIndicator(Modifier.size(16.dp), color = Night, strokeWidth = 2.dp)
            else Icon(Icons.Filled.Search, contentDescription = null, tint = Night)
            Spacer(Modifier.width(8.dp))
            Text(AppLanguage.t("بررسی قابلیت وام و وثیقه"), color = Night, fontWeight = FontWeight.Bold)
        }
        if (borrowabilityError != null) InfoBanner(borrowabilityError, Warn)
        val resolutionStatus = borrowabilityData?.optString("resolutionStatus")
        if (resolutionStatus == "AMBIGUOUS_TOKEN") {
            InfoBanner(AppLanguage.t("قراردادهای هم‌نام روی این شبکه پیدا شد؛ آدرس صحیح را انتخاب کن و دوباره بررسی را بزن."), Warn)
            val candidates = borrowabilityData?.optJSONArray("candidates")
            if (candidates != null) for (candidateIndex in 0 until minOf(candidates.length(), 8)) {
                val candidate = candidates.optJSONObject(candidateIndex) ?: continue
                val address = candidate.optString("address")
                Card(
                    onClick = { if (address.matches(Regex("^0x[a-fA-F0-9]{40}$"))) onBorrowToken(address) },
                    colors = CardDefaults.cardColors(containerColor = Panel),
                    shape = RoundedCornerShape(13.dp),
                    border = BorderStroke(1.dp, Color(0xFF293C4F))
                ) {
                    Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(candidate.optString("symbol") + " · " + candidate.optString("name"), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(address, color = Mint, fontSize = 9.sp)
                        Text(AppLanguage.t("نقدینگی جفت‌ارز در DexScreener: ") + String.format(Locale.US, "%.2f", candidate.optDouble("liquidityUsd", 0.0)) + " USD", color = TextMuted, fontSize = 9.sp)
                        Text(AppLanguage.t("انتخاب این قرارداد"), color = Mint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else if (resolutionStatus == "TOKEN_NOT_FOUND") {
            InfoBanner(borrowabilityData?.optString("error") ?: AppLanguage.t("توکن در این شبکه پیدا نشد؛ شبکه را تغییر بده یا آدرس قرارداد دقیق را وارد کن."), Warn)
        }
        val providers = borrowabilityData?.optJSONArray("providers")
        if (providers != null) {
            val summary = borrowabilityData?.optJSONObject("summary")
            Text(AppLanguage.t("ارز: ${borrowabilityData?.optJSONObject("token")?.optString("symbol").orEmpty()} · شبکه: ${borrowabilityData?.optString("chain")?.uppercase(Locale.ROOT).orEmpty()}"), color = Mint, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(AppLanguage.t("منبع تشخیص توکن: ") + borrowabilityData?.optString("resolvedFrom").orEmpty(), color = TextMuted, fontSize = 9.sp)
            Text(AppLanguage.t("قابل وام در: ${summary?.optJSONArray("borrowableOn")?.let { arr -> (0 until arr.length()).joinToString(", ") { arr.optString(it) } } ?: AppLanguage.t("هیچ بازار تأییدشده‌ای پیدا نشد")}"), color = TextMuted, fontSize = 10.sp)
            for (providerIndex in 0 until providers.length()) {
                val provider = providers.optJSONObject(providerIndex) ?: continue
                val protocol = provider.optString("protocol", "Protocol")
                val canBorrow = provider.optBoolean("borrowable")
                val collateral = provider.optBoolean("collateralEligible")
                val flash = provider.optBoolean("flashLoan")
                val status = provider.optString("status", "UNKNOWN")
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(protocol, color = TextMain, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(when { canBorrow -> AppLanguage.t("قابل وام"); collateral -> AppLanguage.t("فقط وثیقه"); status == "NOT_DEPLOYED_ON_CHAIN" -> AppLanguage.t("در این شبکه فعال نیست"); else -> status }, color = if (canBorrow || collateral) Good else Warn, fontSize = 10.sp)
                        }
                        Text(AppLanguage.t("وام: ${if (canBorrow) "بله" else "خیر/تأییدنشده"}   ·   وثیقه: ${if (collateral) "بله" else "خیر/تأییدنشده"}   ·   Flash Loan: ${if (flash) "بله" else "خیر"}"), color = TextMuted, fontSize = 10.sp)
                        val aaveAsset = provider.optJSONObject("asset")
                        if (aaveAsset != null) {
                            Text(AppLanguage.t("نقدینگی: ${aaveAsset.optString("availableLiquidity")} ${aaveAsset.optString("symbol")} · سقف تقریبی: ${aaveAsset.optString("maxLoanUsd")}"), color = Mint, fontSize = 10.sp)
                            Text(AppLanguage.t("کارمزد Flash Loan: ${aaveAsset.optString("feePercent")}%"), color = TextMuted, fontSize = 9.sp)
                        }
                        val base = provider.optJSONObject("borrowAsset")
                        if (base != null) Text(AppLanguage.t("دارایی قابل وام Compound: ${base.optString("symbol")} · نقدینگی: ${provider.optString("availableLiquidity")}"), color = Mint, fontSize = 10.sp)
                        val markets = provider.optJSONArray("loanMarkets") ?: provider.optJSONArray("markets")
                        if (markets != null) for (marketIndex in 0 until minOf(markets.length(), 3)) {
                            val market = markets.optJSONObject(marketIndex) ?: continue
                            val label = market.optString("loanSymbol", market.optString("symbol", market.optString("vaultName", "Market")))
                            val liquidity = market.optString("marketLiquidity", market.optString("availableLiquidity", "—"))
                            Text(AppLanguage.t("بازار: $label · نقدینگی: $liquidity · LTV: ${market.optString("lltvPercent", "—")}%"), color = TextMuted, fontSize = 9.sp)
                        }
                        val collateralMarkets = provider.optJSONArray("collateralMarkets")
                        if (collateralMarkets != null && collateralMarkets.length() > 0) {
                            Text(AppLanguage.t("در Morpho به‌عنوان وثیقه در ") + collateralMarkets.length() + AppLanguage.t(" بازار پیدا شد."), color = Mint, fontSize = 9.sp)
                        }
                        if (provider.optString("error").isNotBlank()) Text(provider.optString("error"), color = Warn, fontSize = 9.sp)
                    }
                }
            }
            Text(AppLanguage.t("این گزارش فقط بازارهای پیکربندی‌شده و دادهٔ شاخص‌گذارهای پروتکل را پوشش می‌دهد؛ قابلیت وام برای هر توکن در همهٔ شبکه‌ها تضمین نمی‌شود."), color = Warn, fontSize = 9.sp)
        }


        Divider(color = Color(0xFF293C4F))
        SectionTitle(AppLanguage.t("سایر منابع واقعی Flash Loan و Flash Swap"), AppLanguage.t("Morpho · DODO · Spark · GHO · Curve · Uniswap V3 · PancakeSwap V3"))
        if (flashProviderError != null) InfoBanner(flashProviderError, Warn)
        val externalProviders = flashProviderData?.optJSONArray("providers")
        if (externalProviders == null && loanLoading) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CircularProgressIndicator(Modifier.size(16.dp), color = Mint, strokeWidth = 2.dp)
                Text(AppLanguage.t("در حال بررسی منابع مستقل Flash Loan..."), color = TextMuted, fontSize = 10.sp)
            }
        }
        if (externalProviders != null) {
            for (providerIndex in 0 until externalProviders.length()) {
                val provider = externalProviders.optJSONObject(providerIndex) ?: continue
                val protocol = provider.optString("protocol", "Flash Loan Provider")
                val status = provider.optString("status", "UNKNOWN")
                val providerAssets = provider.optJSONArray("assets") ?: JSONArray()
                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(15.dp), border = BorderStroke(1.dp, Color(0xFF293C4F))) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(protocol, color = TextMain, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(
                                when (status) {
                                    "AVAILABLE" -> AppLanguage.t("منبع فعال")
                                    "NO_LIQUIDITY" -> AppLanguage.t("بدون نقدینگی فعلی")
                                    "NOT_DEPLOYED_ON_CHAIN" -> AppLanguage.t("روی این شبکه مستقر نیست")
                                    else -> status
                                },
                                color = if (status == "AVAILABLE") Good else Warn,
                                fontSize = 9.sp
                            )
                        }
                        if (provider.optString("feePercent").isNotBlank() && provider.optString("feePercent") != "null") {
                            Text(AppLanguage.t("کارمزد اعلام‌شده: ") + provider.optString("feePercent") + "%", color = TextMuted, fontSize = 9.sp)
                        } else if (provider.optString("feeModel") == "POOL_PREVIEW") {
                            Text(AppLanguage.t("کارمزد: متغیر و وابسته به پیش‌نمایش همان Pool"), color = TextMuted, fontSize = 9.sp)
                        }
                        if (providerAssets.length() == 0) {
                            Text(AppLanguage.t("در این شبکه دارایی با موجودی مثبت از این منبع شناسایی نشد."), color = TextMuted, fontSize = 10.sp)
                        } else {
                            for (assetIndex in 0 until providerAssets.length()) {
                                val asset = providerAssets.optJSONObject(assetIndex) ?: continue
                                val symbol = asset.optString("symbol", "UNKNOWN")
                                val amount = asset.optString("availableLiquidity", asset.optString("maxLoanAmount", "—"))
                                val label = if (protocol == "DODO V2") asset.optString("poolType", "DODO V2") else if (asset.optString("borrowType") == "AMM_FLASH_SWAP") asset.optString("pair", protocol) else protocol
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(symbol, color = Mint, fontWeight = FontWeight.Bold, fontSize = 11.sp, modifier = Modifier.weight(1f))
                                        Text(amount + " " + symbol, color = TextMain, fontSize = 10.sp)
                                    }
                                    Text(label + " · " + asset.optString("address") + if (asset.optString("pool").isNotBlank()) " · Pool " + asset.optString("pool") else "", color = TextMuted, fontSize = 8.sp)
                                    if (asset.optString("feeModel") == "POOL_PREVIEW") {
                                        Text(AppLanguage.t("مقدار گزارش‌شده توسط منبع Pool؛ هزینهٔ نهایی نیازمند شبیه‌سازی تراکنش است."), color = Warn, fontSize = 8.sp)
                                    }
                                }
                                if (assetIndex < minOf(providerAssets.length(), 40) - 1) Divider(color = Color(0xFF293C4F))
                            }
                        }
                        if (provider.optBoolean("truncated")) Text(AppLanguage.t("فهرست این منبع به سقف نتایج فعلی رسیده و ممکن است دارایی‌های بیشتری وجود داشته باشد."), color = Warn, fontSize = 8.sp)
                        if (provider.optString("feeNote").isNotBlank()) Text(provider.optString("feeNote"), color = TextMuted, fontSize = 8.sp)
                        if (provider.optString("note").isNotBlank()) Text(provider.optString("note"), color = TextMuted, fontSize = 8.sp, lineHeight = 12.sp)
                        if (provider.optString("error").isNotBlank()) Text(provider.optString("error"), color = Warn, fontSize = 9.sp)
                    }
                }
            }
        }
        Text(AppLanguage.t("فهرست منابع شامل قراردادهای شناخته‌شده و توکن‌های پیکربندی‌شدهٔ BULLX است، نه رجیستری جهانی تمام قراردادهای DeFi. وجود موجودی به‌تنهایی تضمین اجرای موفق تراکنش یا سود نیست."), color = Warn, fontSize = 9.sp)

        rows.forEach { item ->
            val symbol = item.optString("symbol")
            val eligible = item.optBoolean("eligible")
            Card(
                onClick = { if (eligible) onSelectAsset(symbol) },
                colors = CardDefaults.cardColors(containerColor = if (symbol == selected?.optString("symbol")) Color(0xFF173B3D) else Panel),
                border = BorderStroke(1.dp, if (symbol == selected?.optString("symbol")) Mint.copy(alpha = 0.65f) else Color(0xFF293C4F)),
                shape = RoundedCornerShape(15.dp)
            ) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(symbol, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(AppLanguage.t("موجودی قابل وام: ${item.optString("availableLiquidity")} $symbol"), color = TextMuted, fontSize = 10.sp)
                        Text(AppLanguage.t("سقف تقریبی: ${item.optString("maxLoanUsd")}"), color = Mint, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(if (eligible) AppLanguage.t("قابل وام") else item.optString("status"), color = if (eligible) Good else Warn, fontSize = 9.sp)
                        Text(AppLanguage.t("کارمزد ${item.optString("feePercent")}% "), color = TextMuted, fontSize = 9.sp)
                    }
                }
            }
        }
        if (selected != null) {
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(AppLanguage.t("برنامه‌ریزی مبلغ وام · ${selected.optString("symbol")}"), color = Mint, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = loanUsdTarget,
                        onValueChange = { onLoanUsd(it.filter { c -> c.isDigit() || c == '.' }.take(18)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(AppLanguage.t("مبلغ موردنظر به دلار آمریکا")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                    if (maxUsd != null && maxUsd < java.math.BigDecimal("100")) {
                        Text(AppLanguage.t("نقدینگی این دارایی مثبت است اما کمتر از حداقل پیش‌نمایش ۱۰۰ دلار است."), color = Warn, fontSize = 10.sp)
                    } else {
                        Text(AppLanguage.t("محدوده مجاز: ") + "USD 100 – " + selected.optString("maxLoanUsd") + " USD", color = TextMuted, fontSize = 10.sp)
                    }
                    if (estimatedTokenAmount != null) {
                        Text(AppLanguage.t("مقدار تقریبی: $estimatedTokenAmount ${selected.optString("symbol")}"), color = Mint, fontWeight = FontWeight.Bold)
                    } else if (usd != null) {
                        Text(AppLanguage.t("مبلغ باید حداقل ۱۰۰ دلار و حداکثر برابر ظرفیت فعلی استخر باشد."), color = Warn, fontSize = 10.sp)
                    }
                    Text(AppLanguage.t("حداقل توکن برای ۱۰۰ دلار: ${selected.optString("minLoanAmount")} ${selected.optString("symbol")}"), color = TextMuted, fontSize = 10.sp)
                    Text(AppLanguage.t("کارمزد اعلام‌شدهٔ Aave: ") + selected.optString("feePercent") + "% · پیش از گس و هزینه‌های دیگر", color = TextMuted, fontSize = 10.sp)
                    Text(AppLanguage.t("این محاسبه فقط پیش‌نمایش است. رزرو یا دریافت وام انجام نمی‌شود و ظرفیت هنگام تراکنش ممکن است تغییر کند."), color = Warn, fontSize = 10.sp)
                }
            }
        }
        val block = loanData?.optLong("blockNumber") ?: 0L
        if (block > 0) Text(AppLanguage.t("بلاک مبنای خواندن ظرفیت: $block · ${loanData?.optString("observedAt").orEmpty()}"), color = TextMuted, fontSize = 9.sp)

        Divider(color = Color(0xFF293C4F))
        SectionTitle(AppLanguage.t("کیف پول معامله و پرداخت Gas"), AppLanguage.t("امضای محلی روی گوشی؛ کلید خصوصی به سرور ارسال نمی‌شود"))
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(15.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (walletAddress.isBlank()) {
                    OutlinedTextField(
                        value = walletKeyInput,
                        onValueChange = onWalletKey,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        label = { Text(AppLanguage.t("کلید خصوصی EVM")) },
                        placeholder = { Text(AppLanguage.t("۶۴ رقم هگزادسیمال؛ با یا بدون 0x")) }
                    )
                    Button(onClick = onSaveWallet, modifier = Modifier.fillMaxWidth(), enabled = walletKeyInput.isNotBlank(), colors = ButtonDefaults.buttonColors(containerColor = Mint)) {
                        if (walletSaving) CircularProgressIndicator(Modifier.size(16.dp), color = Night, strokeWidth = 2.dp)
                        else Icon(Icons.Filled.Security, contentDescription = null, tint = Night)
                        Spacer(Modifier.width(8.dp))
                        Text(AppLanguage.t("ذخیره امن کیف پول"), color = Night, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(AppLanguage.t("کیف پول متصل روی دستگاه"), color = Good, fontWeight = FontWeight.Bold)
                    Text(walletAddress, color = TextMain, fontSize = 11.sp)
                    Text(AppLanguage.t("این آدرس کیف پول مبدأ و مقصد خروجی معاملات Spot است. تراکنش‌ها فقط پس از تأیید جداگانه تو امضا و ارسال می‌شوند."), color = TextMuted, fontSize = 10.sp)
                    Divider(color = Color(0xFF293C4F))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(AppLanguage.t("موجودی گس در ${chain.uppercase(Locale.ROOT)}"), color = TextMuted, fontSize = 10.sp)
                            Text(gasBalance?.let { "$it ${when(chain){"bsc"->"BNB";"polygon"->"POL";else->"ETH"}}" } ?: if (gasBalanceLoading) AppLanguage.t("در حال بررسی…") else "—", color = Mint, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        if (gasBalanceLoading) CircularProgressIndicator(Modifier.size(18.dp), color = Mint, strokeWidth = 2.dp)
                    }
                    if (gasBalanceError != null) Text(gasBalanceError, color = Warn, fontSize = 10.sp)
                    OutlinedButton(onClick = onClearWallet, modifier = Modifier.fillMaxWidth()) { Text(AppLanguage.t("حذف کیف پول از این دستگاه")) }
                }
            }
        }
        TradeExecutionPanel(chain = chain, walletAddress = walletAddress, licenseActive = licenseActive)
        InfoBanner(
            AppLanguage.t("امنیت: کلید خصوصی با AES/GCM و Android Keystore فقط در حافظهٔ خصوصی همین اپ رمزنگاری می‌شود. عبارت بازیابی را وارد نکن و قبل از معامله شبکه، آدرس قرارداد توکن و حداقل دریافتی را بررسی کن."),
            Warn
        )
        InfoBanner(
            AppLanguage.t("محدودیت Flash Loan: معامله مستقیم Spot فعال است؛ اما وام اتمیک و آربیتراژ خودکار تنها پس از ساخت، ممیزی امنیتی و استقرار قرارداد مستقل Flash Loan Receiver/Executor قابل فعال‌سازی است."),
            TextMuted
        )
    }
}

@Composable
private fun MarketScreen(
    marketData: JSONObject?,
    marketLoading: Boolean,
    marketError: String?,
    dexQuery: String,
    dexPlatform: String,
    dexSearchData: JSONObject?,
    dexSearchLoading: Boolean,
    dexSearchError: String?,
    dexPoolsData: JSONObject?,
    dexPoolsLoading: Boolean,
    dexPoolsError: String?,
    onRefreshMarket: () -> Unit,
    onDexQuery: (String) -> Unit,
    onDexPlatform: (String) -> Unit,
    onSearchDex: () -> Unit,
    onLoadPools: (String, String) -> Unit
) {
    var selectedTab by remember { mutableStateOf("cmc") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionTitle(AppLanguage.t("بازار ارزهای دیجیتال"), AppLanguage.t("CoinMarketCap · رتبه‌بندی بازار و جست‌وجوی DEX"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { selectedTab = "cmc" },
                colors = ButtonDefaults.buttonColors(containerColor = if (selectedTab == "cmc") Mint else PanelRaised),
                modifier = Modifier.weight(1f)
            ) { Text(AppLanguage.t("CoinMarketCap · Top 100"), color = if (selectedTab == "cmc") Night else TextMain, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
            Button(
                onClick = { selectedTab = "dex" },
                colors = ButtonDefaults.buttonColors(containerColor = if (selectedTab == "dex") Mint else PanelRaised),
                modifier = Modifier.weight(1f)
            ) { Text(AppLanguage.t("DEX Explorer"), color = if (selectedTab == "dex") Night else TextMain, fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        }
        if (selectedTab == "cmc") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(AppLanguage.t("رتبه‌بندی CoinMarketCap"), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text(AppLanguage.t("۱۰۰ رمزارز برتر بر اساس ارزش بازار · USD"), color = TextMuted, fontSize = 10.sp)
                }
                IconButton(onClick = onRefreshMarket, enabled = !marketLoading) {
                    if (marketLoading) CircularProgressIndicator(Modifier.size(18.dp), color = Mint, strokeWidth = 2.dp)
                    else Icon(Icons.Filled.Refresh, contentDescription = AppLanguage.t("به‌روزرسانی بازار"), tint = Mint)
                }
            }
            if (marketError != null) InfoBanner(marketError, Warn)
            val coins = marketData?.optJSONArray("data")
                ?: marketData?.optJSONObject("data")?.optJSONArray("data")
            if (coins == null && marketLoading) {
                Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Mint)
                }
            } else if (coins == null) {
                EmptyState(AppLanguage.t("داده بازار دریافت نشده"), AppLanguage.t("برای دریافت رتبه‌بندی CoinMarketCap دکمه به‌روزرسانی را بزن."))
            } else {
                Text(AppLanguage.t("تعداد دارایی‌های دریافتی: ") + coins.length(), color = Mint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                for (index in 0 until coins.length()) {
                    val coin = coins.optJSONObject(index) ?: continue
                    val quote = when (val quoteValue = coin.opt("quote")) {
                        is JSONArray -> (0 until quoteValue.length())
                            .mapNotNull { quoteValue.optJSONObject(it) }
                            .firstOrNull { it.optString("symbol") == "USD" }
                            ?: quoteValue.optJSONObject(0)
                        is JSONObject -> quoteValue.optJSONObject("USD") ?: quoteValue
                        else -> null
                    }
                    val symbol = coin.optString("symbol", "—")
                    val name = coin.optString("name", symbol)
                    val rank = coin.optInt("cmc_rank", index + 1)
                    val price = quote?.optDouble("price", Double.NaN) ?: Double.NaN
                    val marketCap = quote?.optDouble("market_cap", Double.NaN) ?: Double.NaN
                    val volume = quote?.optDouble("volume_24h", Double.NaN) ?: Double.NaN
                    val change = quote?.optDouble("percent_change_24h", Double.NaN) ?: Double.NaN
                    val changeColor = if (change >= 0.0) Good else Bad
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Panel),
                        shape = RoundedCornerShape(15.dp),
                        border = BorderStroke(1.dp, Stroke)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(color = PanelRaised, shape = RoundedCornerShape(9.dp)) {
                                    Text("#$rank", color = Violet, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                                }
                                Spacer(Modifier.width(9.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(name, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text(symbol, color = TextMuted, fontSize = 10.sp)
                                }
                                Text(if (price.isFinite()) "$" + formatMarketPrice(price) else "—", color = Mint, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column(Modifier.weight(1f)) {
                                    Text(AppLanguage.t("ارزش بازار"), color = TextMuted, fontSize = 9.sp)
                                    Text(if (marketCap.isFinite()) "$" + compactUsd(marketCap) else "—", color = TextMain, fontSize = 10.sp)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(AppLanguage.t("حجم ۲۴ساعته"), color = TextMuted, fontSize = 9.sp)
                                    Text(if (volume.isFinite()) "$" + compactUsd(volume) else "—", color = TextMain, fontSize = 10.sp)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(AppLanguage.t("تغییر ۲۴ساعته"), color = TextMuted, fontSize = 9.sp)
                                    Text(if (change.isFinite()) String.format(Locale.US, "%+.2f%%", change) else "—", color = changeColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
            Text(AppLanguage.t("داده‌ها از CoinMarketCap دریافت می‌شوند؛ قیمت و رتبه لحظه‌ای‌اند و توصیه سرمایه‌گذاری نیستند."), color = Warn, fontSize = 9.sp)
        } else {
            SectionTitle(AppLanguage.t("جست‌وجوی توکن و استخرهای DEX"), AppLanguage.t("Uniswap · PancakeSwap · و دیگر DEXهای فهرست‌شده در CoinMarketCap"))
            OutlinedTextField(
                value = dexQuery,
                onValueChange = onDexQuery,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(AppLanguage.t("نام یا نماد توکن؛ مثل ETH یا PEPE")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
            )
            OutlinedTextField(
                value = dexPlatform,
                onValueChange = onDexPlatform,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(AppLanguage.t("شبکه · ethereum / bsc / polygon / arbitrum / optimism / base")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
            )
            Button(
                onClick = onSearchDex,
                enabled = !dexSearchLoading && dexQuery.trim().length >= 2,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Mint)
            ) {
                if (dexSearchLoading) CircularProgressIndicator(Modifier.size(16.dp), color = Night, strokeWidth = 2.dp)
                else Icon(Icons.Filled.Search, contentDescription = null, tint = Night)
                Spacer(Modifier.width(8.dp))
                Text(AppLanguage.t("جست‌وجو در صرافی‌های غیرمتمرکز"), color = Night, fontWeight = FontWeight.Bold)
            }
            if (dexSearchError != null) InfoBanner(dexSearchError, Warn)
            val tokenRows = dexSearchData?.optJSONObject("data")?.optJSONArray("tks")
                ?: dexSearchData?.optJSONArray("tks")
                ?: dexSearchData?.optJSONArray("data")
            if (tokenRows != null) {
                Text(AppLanguage.t("نتایج توکن: ") + tokenRows.length(), color = Mint, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                for (index in 0 until tokenRows.length()) {
                    val token = tokenRows.optJSONObject(index) ?: continue
                    val symbol = token.optString("s", token.optString("symbol", "—"))
                    val name = token.optString("n", token.optString("name", symbol))
                    val address = token.optString("addr", token.optString("address", ""))
                    val rawPlatform = token.optString("plt", dexPlatform).trim().lowercase(Locale.ROOT)
                    val platform = when (rawPlatform) {
                        "bnb chain", "bnb smart chain", "binance smart chain" -> "bsc"
                        else -> rawPlatform
                    }
                    val exchange = token.optString("pdex", token.optString("dex", "CMC DEX index"))
                    val liquidity = token.optDouble("liq", token.optDouble("liquidityUsd", Double.NaN))
                    val volume = token.optDouble("v24h", token.optDouble("volume24h", Double.NaN))
                    Card(
                        onClick = { if (address.matches(Regex("^0x[a-fA-F0-9]{40}$"))) onLoadPools(platform, address) },
                        colors = CardDefaults.cardColors(containerColor = Panel),
                        shape = RoundedCornerShape(15.dp),
                        border = BorderStroke(1.dp, Stroke)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("$name · $symbol", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                    Text("$exchange · ${platform.uppercase(Locale.ROOT)}", color = Violet, fontSize = 9.sp)
                                }
                                Text(if (liquidity.isFinite()) "$" + compactUsd(liquidity) else "—", color = Mint, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                            Text(address, color = TextMuted, fontSize = 8.sp)
                            if (volume.isFinite()) Text(AppLanguage.t("حجم ۲۴ساعته: ") + "$" + compactUsd(volume), color = TextMuted, fontSize = 9.sp)
                            Text(AppLanguage.t("برای مشاهده استخرها انتخاب کن"), color = Mint, fontSize = 9.sp)
                        }
                    }
                }
            } else if (!dexSearchLoading) {
                EmptyState(AppLanguage.t("جست‌وجوی DEX آماده است"), AppLanguage.t("نماد یا نام توکن را وارد کن تا جفت‌ارزها و نقدینگی در صرافی‌های غیرمتمرکز نمایش داده شوند."))
            }
            if (dexPoolsError != null) InfoBanner(dexPoolsError, Warn)
            if (dexPoolsLoading) Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(17.dp), color = Mint)
                Text(AppLanguage.t("در حال دریافت استخرهای توکن..."), color = TextMuted, fontSize = 10.sp)
            }
            val poolData = dexPoolsData?.opt("data")
            val pools = when (poolData) {
                is JSONArray -> poolData
                is JSONObject -> poolData.optJSONArray("pls") ?: poolData.optJSONArray("pools") ?: JSONArray()
                else -> dexPoolsData?.optJSONArray("pools") ?: JSONArray()
            }
            if (pools.length() > 0) {
                SectionTitle(AppLanguage.t("استخرهای نقدینگی توکن"), AppLanguage.t("داده‌های CoinMarketCap DEX"))
                for (index in 0 until pools.length()) {
                    val pool = pools.optJSONObject(index) ?: continue
                    val token0 = pool.optJSONObject("t0")?.optString("s") ?: pool.optString("t0", "TOKEN")
                    val token1 = pool.optJSONObject("t1")?.optString("s") ?: pool.optString("t1", "")
                    val pair = pool.optString("pair", "$token0 / $token1")
                    val exchange = pool.optString("exn", pool.optString("exchange", "DEX"))
                    val address = pool.optString("addr", pool.optString("address", ""))
                    val liquidity = pool.optDouble("liqUsd", pool.optDouble("liquidityUsd", Double.NaN))
                    val volume = pool.optDouble("v24", pool.optDouble("volume24h", Double.NaN))
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Stroke)) {
                        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(exchange, color = Mint, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text(pair, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(AppLanguage.t("نقدینگی: ") + if (liquidity.isFinite()) "$" + compactUsd(liquidity) else "—", color = TextMuted, fontSize = 10.sp)
                            Text(AppLanguage.t("حجم ۲۴ساعته: ") + if (volume.isFinite()) "$" + compactUsd(volume) else "—", color = TextMuted, fontSize = 10.sp)
                            if (address.isNotBlank()) Text(address, color = TextMuted, fontSize = 8.sp)
                        }
                    }
                }
            }
            Text(AppLanguage.t("قیمت، حجم و نقدینگی از منبع DEX خوانده می‌شوند؛ استخرهای کم‌عمق، توکن جعلی و تفاوت قراردادها را پیش از معامله بررسی کن."), color = Warn, fontSize = 9.sp)
        }
    }
}

private fun compactUsd(value: Double): String = when {
    !value.isFinite() -> "—"
    value >= 1_000_000_000 -> String.format(Locale.US, "%.2fB", value / 1_000_000_000)
    value >= 1_000_000 -> String.format(Locale.US, "%.2fM", value / 1_000_000)
    value >= 1_000 -> String.format(Locale.US, "%.2fK", value / 1_000)
    else -> String.format(Locale.US, "%.2f", value)
}

private fun formatMarketPrice(value: Double): String = when {
    !value.isFinite() -> "—"
    value >= 1 -> String.format(Locale.US, "%,.4f", value)
    value >= 0.01 -> String.format(Locale.US, "%.6f", value)
    value >= 0.0001 -> String.format(Locale.US, "%.8f", value)
    else -> String.format(Locale.US, "%.4e", value)
}

@Composable
private fun AiScreen(
    messages: List<ChatMessage>,
    input: String,
    sending: Boolean,
    hasCode: Boolean,
    aiAvailable: Boolean,
    onInput: (String) -> Unit,
    onSend: () -> Unit,
    onSettings: () -> Unit
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("BULLX QUANT ASSISTANT", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Gemma · Cloud AI · Read-only", color = TextMuted, fontSize = 10.sp)
            }
            Surface(color = if (aiAvailable) Color(0xFF12352F) else Color(0xFF3B3020), shape = CircleShape) {
                Text(if (aiAvailable) "AI ONLINE" else "AI SETUP", color = if (aiAvailable) Good else Warn, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
            }
        }
        Spacer(Modifier.height(8.dp))
        if (!hasCode || !aiAvailable) {
            InfoBanner(if (!hasCode) AppLanguage.t("برای گفت‌وگو، کد دسترسی خصوصی AI را در تنظیمات ثبت کن.") else AppLanguage.t("سرویس AI در سرور آماده نیست؛ Binding و Secret را بررسی کن."), Warn)
            TextButton(onClick = onSettings) { Text(AppLanguage.t("رفتن به تنظیمات")) }
        }
        Card(Modifier.weight(1f).fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            if (messages.isEmpty()) {
                EmptyState(AppLanguage.t("سلام، من BULLX AI هستم"), AppLanguage.t("دربارهٔ بازارها، Flash Loan، گس، اسلیپیج، MEV، سلامت RPC یا ریسک قرارداد سؤال بپرس."))
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(12.dp), reverseLayout = false, verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(messages) { message ->
                        val user = message.role == "user"
                        Surface(color = if (user) Color(0xFF17384A) else PanelRaised, shape = RoundedCornerShape(14.dp)) {
                            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(if (user) AppLanguage.t("شما") else "BULLX AI", color = if (user) Mint else Warn, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                Spacer(Modifier.height(4.dp))
                                Text(message.content, color = TextMain, fontSize = 13.sp, lineHeight = 19.sp)
                            }
                        }
                    }
                    if (sending) item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(17.dp), color = Mint, strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(AppLanguage.t("در حال دریافت پاسخ از مدل ابری..."), color = TextMuted, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = input,
            onValueChange = onInput,
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text(AppLanguage.t("سؤال خود را بنویس…"), color = TextMuted) },
            maxLines = 4,
            enabled = !sending,
            trailingIcon = {
                TextButton(onClick = onSend, enabled = !sending && input.isNotBlank()) { Text(AppLanguage.t("ارسال ↑"), color = Mint, fontWeight = FontWeight.Bold) }
            }
        )
        Text(AppLanguage.t("حداکثر ۱۶۰۰ نویسه · از ارسال کلید خصوصی یا عبارت بازیابی خودداری کن."), color = TextMuted, fontSize = 9.sp, modifier = Modifier.padding(top = 5.dp))
    }
}

@Composable
private fun SettingsScreen(
    currentUrl: String,
    codeLength: Int,
    licenseActive: Boolean,
    activationError: String?,
    codeInput: String,
    deviceId: String,
    language: String,
    paymentTxHash: String,
    onUrl: (String) -> Unit,
    onCode: (String) -> Unit,
    onPaymentTxHash: (String) -> Unit,
    onLanguage: (String) -> Unit,
    onPasteCode: () -> Unit,
    onCopyPaymentWallet: () -> Unit,
    onVerifyPayment: () -> Unit,
    onSendPaymentHashTelegram: () -> Unit,
    onSave: () -> Unit,
    onClearCode: () -> Unit,
    onRequestActivation: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenWebsite: () -> Unit
) {
    var languageExpanded by remember { mutableStateOf(false) }
    if (licenseActive) {
        Column(
            Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(18.dp))
            Text(AppLanguage.t("پشتیبانی BULLX"), color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = onOpenSupport) {
                Text("https://t.me/teltel", color = Mint, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
            Divider(color = Color(0xFF293C4F))
            Text(AppLanguage.t("وب‌سایت BULLX"), color = TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = onOpenWebsite) {
                Text(currentUrl, color = Mint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!activationError.isNullOrBlank()) {
            InfoBanner(AppLanguage.t(activationError), Warn)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(AppLanguage.t("زبان برنامه"), color = TextMain, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Box {
                OutlinedButton(onClick = { languageExpanded = true }) { Text(AppLanguage.label(language), color = Mint) }
                DropdownMenu(expanded = languageExpanded, onDismissRequest = { languageExpanded = false }) {
                    AppLanguage.options.forEach { option ->
                        DropdownMenuItem(text = { Text(option.label) }, onClick = {
                            onLanguage(option.code)
                            languageExpanded = false
                        })
                    }
                }
            }
        }
        SectionTitle(AppLanguage.t("اتصال امن به سرور"), "Cloudflare Worker API · HTTPS")
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(AppLanguage.t("آدرس API وب‌سایت"), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(
                        value = currentUrl,
                        onValueChange = onUrl,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        placeholder = { Text("https://bullx-ai-console.bullx-console.workers.dev") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrect = false)
                    )
                }
                Divider(color = Color(0xFF293C4F))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(AppLanguage.t("کد فعال‌سازی اختصاصی BULLX"), color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(if (codeLength >= 24) AppLanguage.t("کد فعال شده · ") + codeLength + AppLanguage.t(" نویسه") else AppLanguage.t("هنوز کد فعالی وارد نشده"), color = if (codeLength >= 24) Good else Warn, fontSize = 10.sp)
                    }
                    Icon(Icons.Filled.Security, contentDescription = null, tint = Mint)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { value -> onCode(value.filter { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' || it == '_' || it == '-' }.take(47)) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            maxLines = 1,
                            enabled = true,
                            placeholder = { Text("BX1_...") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrect = false),
                            label = { Text(AppLanguage.t("کد فعال‌سازی")) }
                        )
                    }
                    OutlinedButton(onClick = onPasteCode) { Text(AppLanguage.t("Paste")) }
                }
                Text(AppLanguage.t("کد را با قالب BX1_ وارد کن یا از پیام تلگرام کپی و جای‌گذاری کن. کد پس از اولین فعال‌سازی به همین دستگاه قفل می‌شود و روی دستگاه دیگر قابل استفاده نیست."), color = TextMuted, fontSize = 10.sp)
                Text(AppLanguage.t("اشتراک ماهانه: ۱۰۰ USDT · شبکه TRON (TRC20) · ۳۰ روز · هر مجوز فقط برای یک دستگاه"), color = Mint, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(AppLanguage.t("۱) دقیقاً ۱۰۰ تتر TRC20 به آدرس زیر بفرست. ۲) هش تراکنش را وارد کن. ۳) دکمه تأیید خودکار را بزن؛ پس از تأیید شبکه، کد همان دستگاه ساخته و فعال می‌شود."), color = TextMuted, fontSize = 10.sp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(value = "TTSUzPQ5z17KPk9pPHrWUHFu4cJTo62W1m", onValueChange = {}, readOnly = true, singleLine = true, modifier = Modifier.weight(1f), label = { Text(AppLanguage.t("کیف پول USDT روی شبکه TRON")) })
                    }
                    OutlinedButton(onClick = onCopyPaymentWallet) { Text(AppLanguage.t("کپی آدرس")) }
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    OutlinedTextField(value = paymentTxHash, onValueChange = { value -> onPaymentTxHash(value.filter { it in 'a'..'f' || it in 'A'..'F' || it in '0'..'9' }.take(64)) }, modifier = Modifier.fillMaxWidth(), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, autoCorrect = false), placeholder = { Text(AppLanguage.t("هش ۶۴ رقمی تراکنش TRON")) }, label = { Text(AppLanguage.t("هش تراکنش پرداخت")) })
                }
                Button(onClick = onVerifyPayment, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Mint)) {
                    Text(AppLanguage.t("تأیید خودکار پرداخت و فعال‌سازی"), color = Night, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onSendPaymentHashTelegram, modifier = Modifier.fillMaxWidth()) { Text(AppLanguage.t("ارسال هش به تلگرام @teltel")) }
                OutlinedButton(onClick = onRequestActivation, modifier = Modifier.fillMaxWidth()) { Text(AppLanguage.t("گفت‌وگو با پشتیبانی @teltel")) }
                Button(onClick = onSave, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Mint)) {
                    Text(AppLanguage.t(if (codeInput.isBlank()) "ذخیره آدرس سرور" else "فعال‌سازی کد"), color = Night, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onClearCode, modifier = Modifier.fillMaxWidth()) { Text(AppLanguage.t("پاک کردن کد فعال‌سازی")) }
                TextButton(onClick = onOpenWebsite, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Icon(Icons.Filled.Language, contentDescription = null)
                    Spacer(Modifier.width(5.dp))
                    Text(AppLanguage.t("باز کردن وب‌سایت"))
                }
            }
        }
        InfoBanner(AppLanguage.t("آدرس پیش‌فرض سرور ابری BULLX تنظیم شده است. APIهای /api/health، /api/status، /api/scan-options، /api/scan و /api/ai روی HTTPS در دسترس‌اند."), TextMuted)
        InfoBanner(AppLanguage.t("کلید خصوصی اختیاری کیف پول با Android Keystore فقط روی دستگاه رمزگذاری می‌شود و برای امضای معاملات Spot فقط پس از تأیید تو استفاده می‌شود؛ هرگز به سرور ارسال نمی‌شود. عبارت بازیابی را وارد نکن. اجرای خودکار Flash Loan/آربیتراژ تا استقرار قرارداد Executor ممیزی‌شده فعال نیست."), Warn)
    }
}

@Composable
private fun MetricTile(title: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = PanelRaised), shape = RoundedCornerShape(14.dp), border = BorderStroke(1.dp, Stroke)) {
        Column(Modifier.padding(horizontal = 9.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = TextMuted, fontSize = 9.sp)
            Text(value, color = accent, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun SectionTitle(title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.width(3.dp).height(36.dp).background(Brush.verticalGradient(listOf(Mint, Violet)), RoundedCornerShape(3.dp)))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(subtitle, color = TextMuted, fontSize = 10.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun QuickAction(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = modifier, colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Stroke)) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, contentDescription = null, tint = Mint, modifier = Modifier.size(22.dp))
            Text(title, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(subtitle, color = TextMuted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun CapabilityRow(title: String, detail: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(7.dp).background(color, CircleShape))
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = TextMain, fontSize = 10.sp, fontWeight = FontWeight.Medium)
            Text(detail, color = TextMuted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun NetworkCard(network: NetworkItem) {
    val color = when (network.status) {
        "OK" -> Good
        "CHAIN_ID_MISMATCH" -> Warn
        else -> Bad
    }
    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, Stroke)) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = PanelRaised, shape = RoundedCornerShape(10.dp), modifier = Modifier.size(42.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Text(network.id.take(4).uppercase(Locale.ROOT), color = Mint, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(network.label, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                val detail = buildString {
                    if (network.chainId != null) append("Chain ID ${network.chainId} · ")
                    if (network.blockNumber != null) append("Block ${network.blockNumber}")
                    else append(network.capability ?: network.family)
                }
                Text(detail, color = TextMuted, fontSize = 9.sp)
                if (network.message != null) Text(network.message, color = Warn, fontSize = 9.sp)
            }
            Surface(color = color.copy(alpha = 0.13f), shape = CircleShape) {
                Text(network.status, color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun InfoBanner(text: String, accent: Color) {
    Surface(color = accent.copy(alpha = 0.09f), shape = RoundedCornerShape(13.dp), border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.Top) {
            Text("!", color = accent, fontWeight = FontWeight.Black, fontSize = 14.sp)
            Spacer(Modifier.width(8.dp))
            Text(text, color = TextMuted, fontSize = 10.sp, lineHeight = 15.sp)
        }
    }
}

@Composable
private fun EmptyState(title: String, description: String) {
    Column(Modifier.fillMaxWidth().padding(25.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Filled.CloudSync, contentDescription = null, tint = Mint, modifier = Modifier.size(30.dp))
        Text(title, color = TextMain, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center)
        Text(description, color = TextMuted, fontSize = 10.sp, lineHeight = 16.sp, textAlign = TextAlign.Center)
    }
}
