package io.bullx.console

import org.json.JSONArray
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.web3j.crypto.Credentials
import org.web3j.crypto.RawTransaction
import org.web3j.crypto.TransactionEncoder
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * User-confirmed ERC-20 exact-input swaps through configured Uniswap V3 and PancakeSwap V3 routers.
 * The private key is supplied by the caller from Android Keystore-backed local storage,
 * is used only in this process, and is never included in an RPC request.
 */
data class TradeQuote(
    val network: String,
    val chainId: Long,
    val dexName: String,
    val tokenInSymbol: String,
    val tokenOutSymbol: String,
    val tokenIn: String,
    val tokenOut: String,
    val tokenInDecimals: Int,
    val tokenOutDecimals: Int,
    val amountInRaw: BigInteger,
    val amountOutRaw: BigInteger,
    val minimumOutRaw: BigInteger,
    val fee: Int,
    val slippageBps: Int,
    val router: String,
    val blockNumber: Long,
    val createdAtMillis: Long
) {
    val amountIn: String get() = TradeExecutionEngine.formatUnits(amountInRaw, tokenInDecimals)
    val expectedOut: String get() = TradeExecutionEngine.formatUnits(amountOutRaw, tokenOutDecimals)
    val minimumOut: String get() = TradeExecutionEngine.formatUnits(minimumOutRaw, tokenOutDecimals)
}

data class TradeExecutionResult(
    val approvalTransaction: String?,
    val swapTransaction: String,
    val explorerUrl: String,
    val receivedMinimum: String,
    val feeTier: Int
)

object TradeExecutionEngine {
    private data class Token(val symbol: String, val address: String)
    private data class Dex(val name: String, val quoter: String, val router: String)
    private data class Network(
        val key: String,
        val chainId: Long,
        val rpc: List<String>,
        val dexes: List<Dex>,
        val explorer: String,
        val tokens: List<Token>
    )

    private data class RpcError(val message: String)

    private val networks = listOf(
        Network(
            "bsc", 56,
            listOf("https://bsc-dataseed.binance.org/", "https://bsc-rpc.publicnode.com"),
            listOf(
                Dex("Uniswap V3", "0x78D78E420Da98ad378D7799bE8f4AF69033EB077", "0xB971eF87ede563556b2ED4b1C0b0019111Dd85d2"),
                Dex("PancakeSwap V3", "0xB048Bbc1Ee6b733FFfCFb9e9CeF7375518e25997", "0x1b81D678ffb9C0263b24A97847620C99d213eB14")
            ),
            "https://bscscan.com/tx/",
            listOf(
                Token("USDT", "0x55d398326f99059fF775485246999027B3197955"),
                Token("USDC", "0x8AC76a51cc950d9822D68b83fE1Ad97B32Cd580d"),
                Token("WBNB", "0xbb4CdB9CBd36B01bD1cBaEBF2De08d9173bc095c"),
                Token("BTCB", "0x7130d2A12B9BCbFAe4f2634d864A1Ee1Ce3Ead9c"),
                Token("ETH", "0x2170Ed0880ac9A755fd29B2688956BD959F933F8")
            )
        ),
        Network(
            "ethereum", 1,
            listOf("https://ethereum-rpc.publicnode.com", "https://cloudflare-eth.com"),
            listOf(
                Dex("Uniswap V3", "0x61fFE014bA17989E743c5F6cB21bF9697530B21e", "0x68b3465833fb72A70ecDF485E0e4C7bD8665Fc45"),
                Dex("PancakeSwap V3", "0xB048Bbc1Ee6b733FFfCFb9e9CeF7375518e25997", "0x1b81D678ffb9C0263b24A97847620C99d213eB14")
            ),
            "https://etherscan.io/tx/",
            listOf(
                Token("USDC", "0xA0b86991c6218b36c1d19D4a2e9Eb0cE3606eB48"),
                Token("WETH", "0xC02aaA39b223FE8D0A0e5C4F27eAD9083C756Cc2")
            )
        ),
        Network(
            "polygon", 137,
            listOf("https://polygon-bor-rpc.publicnode.com", "https://polygon-rpc.com"),
            listOf(Dex("Uniswap V3", "0x61fFE014bA17989E743c5F6cB21bF9697530B21e", "0x68b3465833fb72A70ecDF485E0e4C7bD8665Fc45")),
            "https://polygonscan.com/tx/",
            listOf(
                Token("USDC", "0x3c499c542cEF5E3811e1192ce70d8cC03d5c3359"),
                Token("WPOL", "0x0d500B1d8E8eF31E21C99d1Db9A6444d3ADf1270")
            )
        ),
        Network(
            "arbitrum", 42161,
            listOf("https://arbitrum-one-rpc.publicnode.com", "https://arb1.arbitrum.io/rpc"),
            listOf(
                Dex("Uniswap V3", "0x61fFE014bA17989E743c5F6cB21bF9697530B21e", "0x68b3465833fb72A70ecDF485E0e4C7bD8665Fc45"),
                Dex("PancakeSwap V3", "0xB048Bbc1Ee6b733FFfCFb9e9CeF7375518e25997", "0x1b81D678ffb9C0263b24A97847620C99d213eB14")
            ),
            "https://arbiscan.io/tx/",
            listOf(
                Token("USDC", "0xaf88d065e77c8cC2239327C5EDb3A432268e5831"),
                Token("WETH", "0x82aF49447D8a07e3bd95BD0d56f35241523fBab1")
            )
        ),
        Network(
            "optimism", 10,
            listOf("https://optimism-rpc.publicnode.com", "https://mainnet.optimism.io"),
            listOf(Dex("Uniswap V3", "0x61fFE014bA17989E743c5F6cB21bF9697530B21e", "0x68b3465833fb72A70ecDF485E0e4C7bD8665Fc45")),
            "https://optimistic.etherscan.io/tx/",
            listOf(
                Token("USDC", "0x0b2C639c533813f4Aa9D7837CAf62653d097Ff85"),
                Token("WETH", "0x4200000000000000000000000000000000000006")
            )
        ),
        Network(
            "base", 8453,
            listOf("https://base-rpc.publicnode.com", "https://mainnet.base.org"),
            listOf(
                Dex("Uniswap V3", "0x3d4e44Eb1374240CE5F1B871ab261CD16335B76a", "0x2626664c2603336E57B271c5C0b26F421741e481"),
                Dex("PancakeSwap V3", "0xB048Bbc1Ee6b733FFfCFb9e9CeF7375518e25997", "0x1b81D678ffb9C0263b24A97847620C99d213eB14")
            ),
            "https://basescan.org/tx/",
            listOf(
                Token("USDC", "0x833589fCD6eDb6E08f4c7C32D4f71b54bdA02913"),
                Token("WETH", "0x4200000000000000000000000000000000000006")
            )
        )
    )

    fun supportedTokens(chain: String): List<String> =
        networks.firstOrNull { it.key == chain.lowercase(Locale.ROOT) }?.tokens?.map { it.symbol }.orEmpty()

    fun supportedDexes(chain: String): List<String> =
        networks.firstOrNull { it.key == chain.lowercase(Locale.ROOT) }?.dexes?.map { it.name }.orEmpty()

    fun quote(
        chain: String,
        dexName: String,
        tokenInSymbol: String,
        tokenOutSymbol: String,
        amount: String,
        slippageBps: Int
    ): TradeQuote {
        require(slippageBps in 10..300) { "لغزش مجاز باید بین ۰٫۱٪ تا ۳٪ باشد." }
        val net = network(chain)
        val dex = net.dexes.firstOrNull { it.name == dexName }
            ?: throw IllegalArgumentException("این DEX روی شبکه انتخابی پشتیبانی نمی‌شود.")
        val tokenIn = token(net, tokenInSymbol)
        val tokenOut = token(net, tokenOutSymbol)
        require(tokenIn.address != tokenOut.address) { "ارز مبدأ و مقصد باید متفاوت باشند." }
        val chainId = parseHex(rpc(net, "eth_chainId", JSONArray()))
        require(chainId == BigInteger.valueOf(net.chainId)) { "شناسه شبکه RPC با شبکه انتخاب‌شده مطابقت ندارد." }
        val block = parseHex(rpc(net, "eth_blockNumber", JSONArray())).toLong()
        require(hasCode(net, tokenIn.address) && hasCode(net, tokenOut.address)) { "قرارداد یکی از توکن‌ها روی این شبکه در دسترس نیست." }
        require(hasCode(net, dex.quoter) && hasCode(net, dex.router)) { "قرارداد مسیریاب یا Quoter این DEX روی شبکه در دسترس نیست." }
        val decimalsIn = tokenDecimals(net, tokenIn.address)
        val decimalsOut = tokenDecimals(net, tokenOut.address)
        val amountIn = parseUnits(amount, decimalsIn)
        require(amountIn > BigInteger.ZERO) { "مقدار معامله باید بزرگ‌تر از صفر باشد." }

        val validFees = if (dex.name.contains("PancakeSwap", true)) listOf(100, 500, 2500, 10000) else listOf(100, 500, 3000, 10000)
        val candidates = validFees.mapNotNull { fee ->
            runCatching {
                val data = "0xc6a5026a" +
                    wordAddress(tokenIn.address) +
                    wordAddress(tokenOut.address) +
                    word(amountIn) +
                    word(BigInteger.valueOf(fee.toLong())) +
                    word(BigInteger.ZERO)
                val response = ethCall(net, dex.quoter, data)
                require(response.length >= 2 + 64) { "پاسخ Quoter ناقص است." }
                val out = BigInteger(response.substring(2, 66), 16)
                require(out > BigInteger.ZERO) { "حاصل Quote صفر است." }
                fee to out
            }.getOrNull()
        }
        val best = candidates.maxByOrNull { it.second }
            ?: throw IllegalStateException("برای این جفت‌ارز در ${dex.name} نقدینگی قابل قیمت‌گذاری پیدا نشد.")
        val minimumOut = best.second.multiply(BigInteger.valueOf((10_000 - slippageBps).toLong()))
            .divide(BigInteger.valueOf(10_000))
        require(minimumOut > BigInteger.ZERO) { "حداقل دریافتی محاسبه‌شده معتبر نیست." }
        return TradeQuote(
            net.key, net.chainId, dex.name, tokenIn.symbol, tokenOut.symbol, tokenIn.address, tokenOut.address,
            decimalsIn, decimalsOut, amountIn, best.second, minimumOut, best.first, slippageBps,
            dex.router, block, System.currentTimeMillis()
        )
    }

    fun execute(
        quote: TradeQuote,
        privateKey: String,
        expectedWalletAddress: String
    ): TradeExecutionResult {
        require(System.currentTimeMillis() - quote.createdAtMillis <= 120_000L) {
            "Quote منقضی شده است؛ ابتدا دوباره قیمت بگیر."
        }
        val net = network(quote.network)
        val dex = net.dexes.firstOrNull { it.name == quote.dexName }
            ?: throw IllegalStateException("DEX ذخیره‌شده در Quote دیگر پشتیبانی نمی‌شود.")
        require(net.chainId == quote.chainId && dex.router.equals(quote.router, true)) {
            "شبکه یا قرارداد مسیریاب Quote معتبر نیست."
        }
        val credentials = Credentials.create(LocalWallet.normalizePrivateKey(privateKey))
        val owner = credentials.address
        require(owner.equals(expectedWalletAddress, true)) { "کلید ذخیره‌شده با آدرس کیف پول متصل مطابقت ندارد." }
        val liveChainId = parseHex(rpc(net, "eth_chainId", JSONArray()))
        require(liveChainId == BigInteger.valueOf(net.chainId)) { "RPC به شبکه دیگری متصل است." }
        val freshBlock = parseHex(rpc(net, "eth_blockNumber", JSONArray())).toLong()
        val decimalsIn = tokenDecimals(net, quote.tokenIn)
        val decimalsOut = tokenDecimals(net, quote.tokenOut)
        require(decimalsIn == quote.tokenInDecimals && decimalsOut == quote.tokenOutDecimals) {
            "مشخصات توکن نسبت به Quote تغییر کرده است؛ دوباره قیمت بگیر."
        }
        val freshQuote = quoteAtFee(net, dex, quote.tokenIn, quote.tokenOut, quote.amountInRaw, quote.fee)
        require(freshQuote >= quote.minimumOutRaw) {
            "قیمت تغییر کرده و حداقل دریافتی دیگر تأمین نمی‌شود؛ معامله لغو شد."
        }
        require(balanceOf(net, quote.tokenIn, owner) >= quote.amountInRaw) { "موجودی توکن مبدأ برای این معامله کافی نیست." }

        val currentAllowance = allowance(net, quote.tokenIn, owner, dex.router)
        var approvalHash: String? = null
        if (currentAllowance != quote.amountInRaw) {
            // ERC-20 tokens such as USDT may require setting an existing allowance to zero first.
            if (currentAllowance > BigInteger.ZERO) {
                val resetData = "0x095ea7b3" + wordAddress(dex.router) + word(BigInteger.ZERO)
                simulate(net, quote.tokenIn, owner, resetData)
                approvalHash = submitAndWait(net, credentials, owner, quote.tokenIn, resetData)
            }
            val approveData = "0x095ea7b3" + wordAddress(dex.router) + word(quote.amountInRaw)
            simulate(net, quote.tokenIn, owner, approveData)
            approvalHash = submitAndWait(net, credentials, owner, quote.tokenIn, approveData)
        }

        val swapData = "0x04e45aaf" +
            wordAddress(quote.tokenIn) +
            wordAddress(quote.tokenOut) +
            word(BigInteger.valueOf(quote.fee.toLong())) +
            wordAddress(owner) +
            word(quote.amountInRaw) +
            word(quote.minimumOutRaw) +
            word(BigInteger.ZERO)

        // Simulate the exact calldata before signing or broadcasting.
        simulate(net, dex.router, owner, swapData)
        val swapHash = submitAndWait(net, credentials, owner, dex.router, swapData)
        // The router receives only an exact-amount allowance, never an unlimited approval.
        return TradeExecutionResult(
            approvalHash,
            swapHash,
            net.explorer + swapHash,
            formatUnits(quote.minimumOutRaw, decimalsOut),
            quote.fee
        )
    }

    private fun quoteAtFee(
        net: Network,
        dex: Dex,
        tokenIn: String,
        tokenOut: String,
        amountIn: BigInteger,
        fee: Int
    ): BigInteger {
        val data = "0xc6a5026a" +
            wordAddress(tokenIn) +
            wordAddress(tokenOut) +
            word(amountIn) +
            word(BigInteger.valueOf(fee.toLong())) +
            word(BigInteger.ZERO)
        val result = ethCall(net, dex.quoter, data)
        require(result.length >= 66) { "پاسخ Quoter ناقص است." }
        return BigInteger(result.substring(2, 66), 16)
    }

    private fun submitAndWait(
        net: Network,
        credentials: Credentials,
        owner: String,
        to: String,
        data: String
    ): String {
        val request = JSONObject()
            .put("from", owner)
            .put("to", to)
            .put("value", "0x0")
            .put("data", data)
        val estimateHex = rpc(net, "eth_estimateGas", JSONArray().put(request))
        val estimated = parseHex(estimateHex)
        require(estimated > BigInteger.ZERO) { "برآورد Gas نامعتبر است." }
        val gasLimit = estimated.multiply(BigInteger.valueOf(130)).divide(BigInteger.valueOf(100))
            .add(BigInteger.valueOf(10_000))
        val gasPrice = parseHex(rpc(net, "eth_gasPrice", JSONArray()))
        require(gasPrice > BigInteger.ZERO) { "قیمت Gas از RPC دریافت نشد." }
        val nativeBalance = parseHex(rpc(net, "eth_getBalance", JSONArray().put(owner).put("latest")))
        require(nativeBalance >= gasLimit.multiply(gasPrice)) { "موجودی ارز بومی شبکه برای پرداخت Gas کافی نیست." }
        val nonce = parseHex(rpc(net, "eth_getTransactionCount", JSONArray().put(owner).put("pending")))
        val raw = RawTransaction.createTransaction(
            nonce, gasPrice, gasLimit, to, BigInteger.ZERO, data
        )
        val signed = TransactionEncoder.signMessage(raw, net.chainId, credentials)
        val signedHex = "0x" + signed.joinToString("") { byte -> String.format(Locale.ROOT, "%02x", byte.toInt() and 0xff) }
        val hash = rpc(net, "eth_sendRawTransaction", JSONArray().put(signedHex))
        require(hash.matches(Regex("0x[a-fA-F0-9]{64}"))) { "RPC هش تراکنش معتبری برنگرداند." }
        val receipt = waitForReceipt(net, hash)
            ?: throw IllegalStateException("تراکنش هنوز نهایی نشده است. هش: $hash")
        val status = receipt.optString("status")
        require(status == "0x1" || status == "0x01") {
            "تراکنش روی شبکه Revert شد. هش: $hash"
        }
        return hash
    }

    private fun waitForReceipt(net: Network, hash: String): JSONObject? {
        val started = System.currentTimeMillis()
        while (System.currentTimeMillis() - started < 90_000L) {
            val value = runCatching {
                rpcJson(net, "eth_getTransactionReceipt", JSONArray().put(hash))
            }.getOrNull()
            if (value != null && !value.isNull("result")) return value.optJSONObject("result")
            Thread.sleep(1_500L)
        }
        return null
    }

    private fun simulate(net: Network, to: String, from: String, data: String) {
        val request = JSONObject()
            .put("from", from)
            .put("to", to)
            .put("value", "0x0")
            .put("data", data)
        rpc(net, "eth_call", JSONArray().put(request).put("latest"))
    }

    private fun balanceOf(net: Network, token: String, owner: String): BigInteger {
        val data = "0x70a08231" + wordAddress(owner)
        return parseHex(ethCall(net, token, data))
    }

    private fun allowance(net: Network, token: String, owner: String, spender: String): BigInteger {
        val data = "0xdd62ed3e" + wordAddress(owner) + wordAddress(spender)
        return parseHex(ethCall(net, token, data))
    }

    private fun tokenDecimals(net: Network, token: String): Int {
        val value = parseHex(ethCall(net, token, "0x313ce567"))
        require(value <= BigInteger.valueOf(36)) { "تعداد اعشار توکن معتبر نیست." }
        return value.toInt()
    }

    private fun hasCode(net: Network, address: String): Boolean {
        val code = rpc(net, "eth_getCode", JSONArray().put(address).put("latest"))
        return code.length > 2 && !code.drop(2).all { it == '0' }
    }

    private fun ethCall(net: Network, to: String, data: String): String {
        val request = JSONObject().put("to", to).put("data", data)
        return rpc(net, "eth_call", JSONArray().put(request).put("latest"))
    }

    private fun rpc(net: Network, method: String, params: JSONArray): String {
        var last: Exception? = null
        for (endpoint in net.rpc) {
            try {
                val result = rpcJson(endpoint, method, params)
                if (result.has("error")) {
                    val error = result.optJSONObject("error")
                    throw IllegalStateException(error?.optString("message") ?: "RPC error")
                }
                val value = result.opt("result")
                require(value is String) { "پاسخ RPC برای $method معتبر نیست." }
                return value
            } catch (error: Exception) {
                last = error
            }
        }
        throw IllegalStateException(last?.message ?: "RPC شبکه در دسترس نیست.")
    }

    private fun rpcJson(net: Network, method: String, params: JSONArray): JSONObject {
        var last: Exception? = null
        for (endpoint in net.rpc) {
            try {
                return rpcJson(endpoint, method, params)
            } catch (error: Exception) {
                last = error
            }
        }
        throw IllegalStateException(last?.message ?: "RPC شبکه در دسترس نیست.")
    }

    private fun rpcJson(endpoint: String, method: String, params: JSONArray): JSONObject {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 20_000
            useCaches = false
            doOutput = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Cache-Control", "no-store")
        }
        try {
            val body = JSONObject()
                .put("jsonrpc", "2.0")
                .put("id", 1)
                .put("method", method)
                .put("params", params)
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val content = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText().take(200_000) } ?: ""
            if (code !in 200..299) throw IllegalStateException("RPC HTTP $code")
            return JSONObject(content).also {
                if (it.has("error")) {
                    val error = it.optJSONObject("error")
                    throw IllegalStateException(error?.optString("message") ?: "RPC error")
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun network(chain: String): Network =
        networks.firstOrNull { it.key == chain.lowercase(Locale.ROOT) }
            ?: throw IllegalArgumentException("این شبکه برای معامله پشتیبانی نمی‌شود.")

    private fun token(net: Network, symbol: String): Token =
        net.tokens.firstOrNull { it.symbol.equals(symbol.trim(), true) }
            ?: throw IllegalArgumentException("توکن در فهرست مجاز این شبکه نیست.")

    private fun parseHex(value: String): BigInteger {
        require(value.startsWith("0x") && value.length >= 3) { "مقدار Hex از RPC معتبر نیست." }
        return BigInteger(value.drop(2), 16)
    }

    private fun word(value: BigInteger): String {
        require(value >= BigInteger.ZERO && value.bitLength() <= 256) { "عدد ABI خارج از محدوده است." }
        return value.toString(16).padStart(64, '0')
    }

    private fun wordAddress(value: String): String {
        require(value.matches(Regex("0x[a-fA-F0-9]{40}"))) { "آدرس قرارداد EVM معتبر نیست." }
        return value.drop(2).lowercase(Locale.ROOT).padStart(64, '0')
    }

    private fun parseUnits(value: String, decimals: Int): BigInteger {
        val decimal = value.trim().toBigDecimalOrNull()
            ?: throw IllegalArgumentException("مقدار معامله معتبر نیست.")
        require(decimal > BigDecimal.ZERO && decimal.scale() <= decimals) {
            "تعداد اعشار مقدار معامله بیشتر از دقت توکن است."
        }
        return decimal.movePointRight(decimals).setScale(0, RoundingMode.DOWN).toBigIntegerExact()
    }

    fun formatUnits(value: BigInteger, decimals: Int): String =
        BigDecimal(value).movePointLeft(decimals).stripTrailingZeros().toPlainString()
}


@Composable
fun TradeExecutionPanel(
    chain: String,
    walletAddress: String,
    licenseActive: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tokens = remember(chain) { TradeExecutionEngine.supportedTokens(chain) }
    val dexes = remember(chain) { TradeExecutionEngine.supportedDexes(chain) }
    var selectedDex by remember(chain) { mutableStateOf(dexes.firstOrNull().orEmpty()) }
    var tokenIn by remember(chain) { mutableStateOf(tokens.getOrNull(0).orEmpty()) }
    var tokenOut by remember(chain) { mutableStateOf(tokens.getOrNull(1).orEmpty()) }
    var amount by remember(chain) { mutableStateOf("10") }
    var slippagePercent by remember { mutableStateOf("0.5") }
    var quote by remember { mutableStateOf<TradeQuote?>(null) }
    var quoteLoading by remember { mutableStateOf(false) }
    var executing by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<TradeExecutionResult?>(null) }

    fun clearPreview() {
        quote = null
        result = null
        error = null
    }

    // A chain change invalidates every quote from the previous network.
    LaunchedEffect(chain) {
        quote = null
        result = null
        error = null
        showConfirm = false
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101F30)),
        shape = RoundedCornerShape(18.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(AppLanguage.t("معامله مستقیم DEX · Uniswap / PancakeSwap"), color = Color(0xFF45E2CF), fontWeight = FontWeight.Bold)
            Text(
                AppLanguage.t("خرید و فروش لحظه‌ای توکن با امضای محلی و تأیید جداگانه قبل از ارسال"),
                color = Color(0xFF91A6B8),
                fontSize = 11.sp
            )
            if (tokens.size < 2) {
                Text(AppLanguage.t("این شبکه برای معامله مستقیم پیکربندی نشده است."), color = Color(0xFFFF7777))
            } else {
                TokenPicker(
                    label = AppLanguage.t("صرافی غیرمتمرکز"),
                    selected = selectedDex,
                    options = dexes,
                    onSelected = { selectedDex = it; clearPreview() }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TokenPicker(
                        label = AppLanguage.t("پرداخت"),
                        selected = tokenIn,
                        options = tokens,
                        modifier = Modifier.weight(1f),
                        onSelected = { tokenIn = it; clearPreview() }
                    )
                    TokenPicker(
                        label = AppLanguage.t("دریافت"),
                        selected = tokenOut,
                        options = tokens.filterNot { it == tokenIn },
                        modifier = Modifier.weight(1f),
                        onSelected = { tokenOut = it; clearPreview() }
                    )
                }
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it; clearPreview() },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(AppLanguage.t("مقدار ارز پرداختی")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = slippagePercent,
                    onValueChange = { slippagePercent = it; clearPreview() },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(AppLanguage.t("حد لغزش قیمت (درصد، ۰٫۱ تا ۳)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                Button(
                    onClick = {
                        if (quoteLoading || executing) return@Button
                        scope.launch {
                            quoteLoading = true
                            error = null
                            result = null
                            try {
                                val slip = slippagePercent.toBigDecimalOrNull()
                                    ?: throw IllegalArgumentException(AppLanguage.t("مقدار لغزش معتبر نیست."))
                                val bps = slip.multiply(BigDecimal("100"))
                                    .setScale(0, RoundingMode.HALF_UP).toInt()
                                quote = withContext(Dispatchers.IO) {
                                    TradeExecutionEngine.quote(chain, selectedDex, tokenIn, tokenOut, amount, bps)
                                }
                            } catch (e: Exception) {
                                quote = null
                                error = e.message ?: "دریافت قیمت ناموفق بود."
                            } finally {
                                quoteLoading = false
                            }
                        }
                    },
                    enabled = !quoteLoading && !executing && tokenIn.isNotBlank() &&
                        tokenOut.isNotBlank() && tokenIn != tokenOut,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF45E2CF))
                ) {
                    if (quoteLoading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF07111E))
                    else Text(AppLanguage.t("دریافت قیمت و محاسبه حداقل دریافتی"), color = Color(0xFF07111E), fontWeight = FontWeight.Bold)
                }
                quote?.let { q ->
                    Divider(color = Color(0xFF293C4F))
                    Text(AppLanguage.t("پیش‌نمایش معامله"), color = Color(0xFFE9F2F8), fontWeight = FontWeight.Bold)
                    Text(AppLanguage.t("صرافی: ") + q.dexName, color = Color(0xFF45E2CF), fontWeight = FontWeight.Bold)
                    Text(AppLanguage.t("پرداخت: ") + q.amountIn + " " + q.tokenInSymbol, color = Color(0xFFE9F2F8))
                    Text(AppLanguage.t("دریافت تخمینی: ") + q.expectedOut + " " + q.tokenOutSymbol, color = Color(0xFFE9F2F8))
                    Text(AppLanguage.t("حداقل دریافتی پس از لغزش: ") + q.minimumOut + " " + q.tokenOutSymbol, color = Color(0xFF45E2CF), fontWeight = FontWeight.Bold)
                    Text(AppLanguage.t("کارمزد استخر: ") + String.format(Locale.US, "%.2f", q.fee / 100.0) + "% · " + AppLanguage.t("بلاک: ") + q.blockNumber, color = Color(0xFF91A6B8), fontSize = 10.sp)
                    Text(AppLanguage.t("مجوز خرج فقط به‌اندازه همین سفارش صادر می‌شود؛ Gas جداگانه از موجودی ارز بومی کسر خواهد شد."), color = Color(0xFF91A6B8), fontSize = 10.sp)
                    Button(
                        onClick = { showConfirm = true },
                        enabled = licenseActive && walletAddress.isNotBlank() && !executing,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF45E2CF))
                    ) {
                        Text(AppLanguage.t("تأیید نهایی و ارسال معامله"), color = Color(0xFF07111E), fontWeight = FontWeight.Bold)
                    }
                    if (!licenseActive) Text(AppLanguage.t("برای معامله ابتدا مجوز فعال را تأیید کن."), color = Color(0xFFFFBB62), fontSize = 11.sp)
                    if (walletAddress.isBlank()) Text(AppLanguage.t("ابتدا کیف پول را در همین صفحه به‌صورت امن ذخیره کن."), color = Color(0xFFFFBB62), fontSize = 11.sp)
                }
                if (executing) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Color(0xFF45E2CF), strokeWidth = 2.dp)
                        Text(AppLanguage.t("در حال تأیید مجوز، امضای محلی و انتظار برای رسید شبکه…"), color = Color(0xFF91A6B8), fontSize = 11.sp)
                    }
                }
                error?.let { Text(it, color = Color(0xFFFF7777), fontSize = 11.sp) }
                result?.let { submitted ->
                    Divider(color = Color(0xFF293C4F))
                    Text(AppLanguage.t("تراکنش در شبکه تأیید شد."), color = Color(0xFF56D6A0), fontWeight = FontWeight.Bold)
                    Text(AppLanguage.t("حداقل دریافتی ثبت‌شده: ") + submitted.receivedMinimum, color = Color(0xFFE9F2F8), fontSize = 11.sp)
                    Text(AppLanguage.t("هش معامله: ") + submitted.swapTransaction, color = Color(0xFF91A6B8), fontSize = 9.sp)
                    if (submitted.approvalTransaction != null) {
                        Text(AppLanguage.t("هش تأیید خرج: ") + submitted.approvalTransaction, color = Color(0xFF91A6B8), fontSize = 9.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(submitted.explorerUrl)))
                            }.onFailure { error = AppLanguage.t("بازکردن مرورگر ناموفق بود.") }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(AppLanguage.t("مشاهده تراکنش در Explorer")) }
                }
                Text(
                    AppLanguage.t("این بخش معاملات Spot را فقط با تأیید شما انجام می‌دهد. سود تضمین نمی‌شود؛ قرارداد توکن، نقدینگی، کارمزد و لغزش قیمت را پیش از تأیید بررسی کن. اجرای خودکار Flash Loan/آربیتراژ در این ماژول فعال نیست."),
                    color = Color(0xFFFFBB62),
                    fontSize = 10.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }

    if (showConfirm && quote != null) {
        val q = quote!!
        AlertDialog(
            onDismissRequest = { if (!executing) showConfirm = false },
            title = { Text(AppLanguage.t("تأیید نهایی معامله"), color = Color(0xFF45E2CF)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(AppLanguage.t("از کیف پول: ") + walletAddress, color = Color(0xFFE9F2F8), fontSize = 10.sp)
                    Text(AppLanguage.t("صرافی: ") + q.dexName, color = Color(0xFF45E2CF), fontWeight = FontWeight.Bold)
                    Text(AppLanguage.t("پرداخت: ") + q.amountIn + " " + q.tokenInSymbol, color = Color(0xFFE9F2F8))
                    Text(AppLanguage.t("حداقل دریافتی: ") + q.minimumOut + " " + q.tokenOutSymbol, color = Color(0xFFE9F2F8))
                    Text(AppLanguage.t("لغزش مجاز: ") + q.slippageBps + " bps", color = Color(0xFFE9F2F8))
                    Text(AppLanguage.t("پس از تأیید، در صورت نیاز ابتدا مجوز خرج دقیق و سپس معامله امضا و به شبکه ارسال می‌شود. کلید خصوصی از گوشی خارج نمی‌شود."), color = Color(0xFFFFBB62), fontSize = 11.sp)
                }
            },
            confirmButton = {
                Button(
                    enabled = !executing,
                    onClick = {
                        showConfirm = false
                        scope.launch {
                            executing = true
                            error = null
                            result = null
                            try {
                                val key = withContext(Dispatchers.IO) {
                                    SecurePrefs.walletPrivateKey(context)
                                }
                                require(key.isNotBlank()) { "کلید کیف پول در حافظه امن پیدا نشد؛ دوباره کیف پول را ذخیره کن." }
                                result = withContext(Dispatchers.IO) {
                                    TradeExecutionEngine.execute(q, key, walletAddress)
                                }
                            } catch (e: Exception) {
                                error = e.message ?: "ارسال معامله ناموفق بود."
                            } finally {
                                executing = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF45E2CF))
                ) { Text(AppLanguage.t("امضا و ارسال"), color = Color(0xFF07111E)) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }, enabled = !executing) {
                    Text(AppLanguage.t("انصراف"), color = Color(0xFFE9F2F8))
                }
            },
            containerColor = Color(0xFF101F30)
        )
    }
}

@Composable
private fun TokenPicker(
    label: String,
    selected: String,
    options: List<String>,
    modifier: Modifier = Modifier,
    onSelected: (String) -> Unit
) {
    var expanded by remember(label, options) { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(label + ": " + selected, color = Color(0xFFE9F2F8), fontSize = 11.sp)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
