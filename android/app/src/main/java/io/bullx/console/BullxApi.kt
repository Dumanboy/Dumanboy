package io.bullx.console

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class NetworkItem(
    val id: String,
    val label: String,
    val family: String,
    val status: String,
    val chainId: Long? = null,
    val blockNumber: Long? = null,
    val capability: String? = null,
    val message: String? = null
)

data class ServiceStatus(
    val service: String,
    val version: String,
    val aiAvailable: Boolean,
    val model: String,
    val mode: String
)

data class DashboardData(
    val networks: List<NetworkItem>,
    val service: ServiceStatus?,
    val generatedAt: String,
    val healthError: String? = null,
    val statusError: String? = null
)

data class ChatMessage(val role: String, val content: String)

data class ImportedReport(
    val name: String,
    val chain: String,
    val mode: String,
    val opportunityCount: Int,
    val detail: String,
    val context: JSONObject
)

object BullxApi {
    // Customer activation keys are validated by the BULLX API service.
    private const val CONNECT_TIMEOUT = 12_000
    private const val READ_TIMEOUT = 24_000

    fun validateBaseUrl(raw: String): String {
        val clean = raw.trim().trimEnd('/')
        require(clean.isNotEmpty() && clean.length <= 240) { "آدرس سرور خالی یا بیش از حد طولانی است." }
        val uri = try { URI(clean).normalize() } catch (_: Exception) {
            throw IllegalArgumentException("آدرس سرور معتبر نیست.")
        }
        require(uri.scheme.equals("https", true)) { "فقط آدرس HTTPS مجاز است." }
        require(!uri.host.isNullOrBlank()) { "دامنهٔ سرور معتبر نیست." }
        require(uri.userInfo == null) { "قرار دادن نام کاربری یا رمز در URL مجاز نیست." }
        require(uri.rawQuery == null && uri.rawFragment == null) { "آدرس سرور نباید Query یا Fragment داشته باشد." }
        require(uri.port == -1 || uri.port == 443) { "فقط پورت استاندارد HTTPS مجاز است." }
        require(uri.rawPath.isNullOrEmpty() || uri.rawPath == "/") { "آدرس پایه نباید شامل مسیر API باشد." }
        return "https://${uri.rawAuthority}"
    }

    fun fetchDashboard(baseUrl: String): DashboardData {
        var networks = emptyList<NetworkItem>()
        var service: ServiceStatus? = null
        var generatedAt = ""
        var healthError: String? = null
        var statusError: String? = null

        try {
            val health = requestJson(baseUrl, "/api/health")
            generatedAt = health.optString("generatedAt", "")
            val list = health.optJSONArray("results") ?: JSONArray()
            networks = buildList {
                for (index in 0 until list.length()) {
                    val item = list.optJSONObject(index) ?: continue
                    add(
                        NetworkItem(
                            id = item.optString("id"),
                            label = item.optString("label", item.optString("id")),
                            family = item.optString("family", "Unknown"),
                            status = item.optString("status", "UNKNOWN"),
                            chainId = item.optLongOrNull("chainId"),
                            blockNumber = item.optLongOrNull("blockNumber"),
                            capability = item.optString("capability").takeIf { it.isNotBlank() },
                            message = item.optString("message").takeIf { it.isNotBlank() }
                        )
                    )
                }
            }
        } catch (error: Exception) {
            healthError = error.message ?: "خطا در دریافت سلامت شبکه‌ها"
        }

        try {
            val status = requestJson(baseUrl, "/api/status")
            service = ServiceStatus(
                service = status.optString("service", "BULLX AI"),
                version = status.optString("version", "—"),
                aiAvailable = status.optBoolean("aiAvailable", false),
                model = status.optString("model", "—"),
                mode = status.optString("mode", "READ_ONLY")
            )
        } catch (error: Exception) {
            statusError = error.message ?: "خطا در دریافت وضعیت سرویس"
        }
        return DashboardData(networks, service, generatedAt, healthError, statusError)
    }

    fun verifyUsdtPayment(baseUrl: String, transactionId: String, deviceId: String): JSONObject {
        val tx = transactionId.trim().removePrefix("0x").removePrefix("0X").lowercase()
        require(tx.matches(Regex("[a-f0-9]{64}"))) { "هش تراکنش TRON باید ۶۴ رقم هگزادسیمال باشد." }
        require(deviceId.matches(Regex("[a-fA-F0-9]{32}"))) { "شناسه دستگاه معتبر نیست." }
        val payload = JSONObject().put("transactionId", tx)
        return requestJson(
            baseUrl,
            "/api/payments/verify",
            method = "POST",
            body = payload.toString(),
            extraHeaders = mapOf("x-bullx-device-id" to deviceId)
        )
    }

    fun activateLicense(baseUrl: String, licenseKey: String, deviceId: String): JSONObject {
        require(licenseKey.startsWith("BX1_") && licenseKey.length == 47) { "کد فعال‌سازی معتبر نیست." }
        require(deviceId.matches(Regex("[a-fA-F0-9]{32}"))) { "شناسه دستگاه معتبر نیست." }
        return requestJson(baseUrl, "/api/license/activate", method = "POST", body = JSONObject().toString(), extraHeaders = mapOf("x-bullx-access-code" to licenseKey, "x-bullx-device-id" to deviceId))
    }

    fun checkBorrowability(baseUrl: String, accessCode: String, chain: String, token: String, deviceId: String): JSONObject {
        require(accessCode.startsWith("BX1_") && accessCode.length == 47) { "ابتدا کد فعال‌سازی معتبر را وارد کن." }
        require(token.trim().isNotEmpty()) { "نماد یا آدرس قرارداد ارز را وارد کن." }
        val query = "chain=" + java.net.URLEncoder.encode(chain.trim().lowercase(), "UTF-8") +
            "&token=" + java.net.URLEncoder.encode(token.trim(), "UTF-8")
        return requestJson(
            baseUrl,
            "/api/borrowability/check?$query",
            extraHeaders = mapOf("x-bullx-access-code" to accessCode, "x-bullx-device-id" to deviceId)
        )
    }

    fun fetchScanOptions(baseUrl: String, accessCode: String, deviceId: String): JSONObject {
        require(accessCode.length >= 24) { "کد دسترسی باید حداقل ۲۴ نویسه داشته باشد." }
        return requestJson(
            baseUrl, "/api/scan-options",
            extraHeaders = mapOf("x-bullx-access-code" to accessCode, "x-bullx-device-id" to deviceId)
        )
    }

    fun runCloudScan(
        baseUrl: String,
        accessCode: String,
        chain: String,
        tokenIn: String,
        tokenOut: String,
        amount: String,
        deviceId: String
    ): JSONObject {
        require(accessCode.length >= 24) { "ابتدا کد دسترسی را ذخیره کن." }
        val body = JSONObject().apply {
            put("chain", chain.trim().lowercase())
            put("tokenIn", tokenIn.trim().uppercase())
            put("tokenOut", tokenOut.trim().uppercase())
            put("amount", amount.trim())
        }
        return requestJson(
            baseUrl, "/api/scan", method = "POST", body = body.toString(),
            extraHeaders = mapOf("x-bullx-access-code" to accessCode, "x-bullx-device-id" to deviceId)
        )
    }


    fun fetchFlashLoanLiquidity(baseUrl: String, chain: String): JSONObject {
        val key = chain.trim().lowercase()
        require(key in setOf("bsc", "ethereum", "polygon", "arbitrum", "optimism", "base")) {
            "بازار Aave V3 برای این شبکه در اپ پیکربندی نشده است."
        }
        return requestJson(baseUrl, "/api/flash-loans/liquidity?chain=$key")
    }

    fun fetchFlashLoanProviders(baseUrl: String, chain: String): JSONObject {
        val key = chain.trim().lowercase()
        require(key in setOf("bsc", "ethereum", "polygon", "arbitrum", "optimism", "base")) {
            "شبکه در فهرست Flash Loan پیکربندی نشده است."
        }
        val providers = JSONArray()
        val errors = JSONArray()
        var checkedAt = ""
        for (group in listOf("core", "lending", "dex")) {
            try {
                val response = requestJson(
                    baseUrl,
                    "/api/flash-loans/providers?chain=$key&group=$group",
                    readTimeoutOverride = 90_000
                )
                if (checkedAt.isBlank()) checkedAt = response.optString("checkedAt")
                val items = response.optJSONArray("providers") ?: JSONArray()
                for (index in 0 until items.length()) {
                    items.optJSONObject(index)?.let { providers.put(it) }
                }
            } catch (error: Exception) {
                errors.put("$group: " + (error.message ?: "provider group unavailable"))
            }
        }
        return JSONObject()
            .put("mode", "READ_ONLY")
            .put("chain", key)
            .put("checkedAt", checkedAt)
            .put("providers", providers)
            .put("errors", errors)
            .put("partial", errors.length() > 0)
    }

    fun fetchNativeBalance(chain: String, address: String): String {
        require(address.matches(Regex("^0x[0-9a-fA-F]{40}$"))) { "آدرس کیف پول EVM معتبر نیست." }
        val candidates = when (chain.trim().lowercase()) {
            "bsc" -> listOf("https://bsc-dataseed.binance.org/", "https://bsc-rpc.publicnode.com")
            "ethereum" -> listOf("https://ethereum-rpc.publicnode.com", "https://cloudflare-eth.com")
            "polygon" -> listOf("https://polygon-bor-rpc.publicnode.com", "https://polygon-rpc.com")
            "arbitrum" -> listOf("https://arbitrum-one-rpc.publicnode.com", "https://arbitrum.drpc.org", "https://arb1.arbitrum.io/rpc")
            "optimism" -> listOf("https://optimism-rpc.publicnode.com", "https://mainnet.optimism.io")
            "base" -> listOf("https://base-rpc.publicnode.com", "https://mainnet.base.org")
            else -> throw IllegalArgumentException("شبکهٔ EVM پشتیبانی نمی‌شود.")
        }
        var lastError: Exception? = null
        for (endpoint in candidates) {
            try {
                val body = JSONObject().apply {
                    put("jsonrpc", "2.0")
                    put("id", 1)
                    put("method", "eth_getBalance")
                    put("params", JSONArray().put(address).put("latest"))
                }
                val result = postRpc(endpoint, body)
                val hex = result.optString("result")
                require(hex.startsWith("0x")) { "پاسخ RPC موجودی معتبر نیست." }
                val wei = java.math.BigInteger(hex.removePrefix("0x").ifBlank { "0" }, 16)
                return java.math.BigDecimal(wei)
                    .divide(java.math.BigDecimal("1000000000000000000"), 8, java.math.RoundingMode.DOWN)
                    .stripTrailingZeros()
                    .toPlainString()
            } catch (error: Exception) {
                lastError = error
            }
        }
        throw IllegalStateException(lastError?.message ?: "RPC موجودی کیف پول در دسترس نیست.")
    }

    private fun postRpc(endpoint: String, body: JSONObject): JSONObject {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            instanceFollowRedirects = false
            connectTimeout = 10_000
            readTimeout = 15_000
            useCaches = false
            doOutput = true
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Cache-Control", "no-store")
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText().take(200_000) } ?: ""
            if (code !in 200..299) throw IllegalStateException("RPC HTTP $code")
            val json = JSONObject(text)
            if (json.has("error")) throw IllegalStateException(json.optJSONObject("error")?.optString("message") ?: "RPC error")
            return json
        } finally {
            connection.disconnect()
        }
    }

    fun askAi(
        baseUrl: String,
        accessCode: String,
        messages: List<ChatMessage>,
        reportContext: JSONObject?,
        deviceId: String
    ): String {
        require(accessCode.length >= 24) { "کد دسترسی باید حداقل ۲۴ نویسه داشته باشد." }
        val body = JSONObject().apply {
            put("messages", JSONArray().apply {
                messages.takeLast(8).forEach { message ->
                    put(JSONObject().put("role", message.role).put("content", message.content.take(1_600)))
                }
            })
            if (reportContext != null) put("context", reportContext)
        }
        val response = requestJson(
            baseUrl,
            "/api/ai",
            method = "POST",
            body = body.toString(),
            extraHeaders = mapOf("x-bullx-access-code" to accessCode, "x-bullx-device-id" to deviceId)
        )
        return response.optString("answer").takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("پاسخ متنی از AI دریافت نشد.")
    }

    private fun requestJson(
        baseUrl: String,
        path: String,
        method: String = "GET",
        body: String? = null,
        extraHeaders: Map<String, String> = emptyMap(),
        readTimeoutOverride: Int = READ_TIMEOUT
    ): JSONObject {
        val safeBase = validateBaseUrl(baseUrl)
        require(path.startsWith("/") && !path.contains("..") && !path.contains("\\")) { "مسیر API نامعتبر است." }
        val connection = (URL(safeBase + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            instanceFollowRedirects = false
            connectTimeout = CONNECT_TIMEOUT
            readTimeout = readTimeoutOverride.coerceIn(1_000, 120_000)
            useCaches = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Cache-Control", "no-store")
            extraHeaders.forEach { (key, value) -> setRequestProperty(key, value) }
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val bytes = stream?.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > 1_000_000) throw IllegalStateException("پاسخ سرور بیش از حد بزرگ است.")
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            } ?: ByteArray(0)
            val text = String(bytes, Charsets.UTF_8)
            val json = try { JSONObject(text) } catch (_: Exception) { JSONObject() }
            if (code !in 200..299) {
                throw IllegalStateException(json.optString("error").ifBlank { "خطای سرور: HTTP $code" })
            }
            return json
        } finally {
            connection.disconnect()
        }
    }

    fun parseReport(name: String, text: String): ImportedReport {
        require(text.toByteArray(Charsets.UTF_8).size <= 2_000_000) { "حداکثر حجم گزارش ۲ مگابایت است." }
        val json = JSONObject(text)
        val results = json.optJSONArray("results")
        val opportunities = json.optJSONArray("opportunities")
        val chainsCount = results?.length() ?: 0
        val count = when {
            json.has("opportunityCount") -> json.optInt("opportunityCount", opportunities?.length() ?: 0)
            opportunities != null -> opportunities.length()
            else -> 0
        }
        val chain = json.optString("chain", json.optString("chainKey", if (chainsCount > 0) "Multi-chain" else name))
        val mode = json.optString("mode", "UNKNOWN")
        val detail = when {
            chainsCount > 0 -> buildString {
                append("$chainsCount وضعیت زنجیره در گزارش ثبت شده است. ")
                for (index in 0 until minOf(chainsCount, 9)) {
                    val item = results?.optJSONObject(index) ?: continue
                    if (isNotEmpty()) append(" · ")
                    append(item.optString("chain", item.optString("label", "Chain")))
                    append(": ")
                    append(item.optString("status", "UNKNOWN"))
                }
            }
            opportunities != null -> "$count مسیر در گزارش این زنجیره یافت شد."
            else -> "فایل JSON معتبر است، اما الگوی شناخته‌شدهٔ گزارش BullX را ندارد."
        }
        val safeContext = JSONObject().apply {
            put("fileName", name.take(100))
            put("chain", chain.take(60))
            put("mode", mode.take(30))
            put("opportunityCount", count.coerceAtLeast(0))
            put("summary", detail.take(1_000))
            if (opportunities != null) {
                val safe = JSONArray()
                for (index in 0 until minOf(opportunities.length(), 12)) {
                    val item = opportunities.optJSONObject(index) ?: continue
                    safe.put(JSONObject().apply {
                        put("pair", item.optString("pair").take(60))
                        put("netProfit", item.optString("netProfit").take(40))
                        put("netProfitPercent", item.optString("netProfitPercent").take(25))
                        put("grossProfitPercent", item.optString("grossProfitPercent").take(25))
                        put("profitability", item.optString("profitability").take(25))
                        put("gasConfidence", item.optString("gasConfidence").take(30))
                    })
                }
                put("opportunities", safe)
            }
        }
        return ImportedReport(name, chain, mode, count.coerceAtLeast(0), detail, safeContext)
    }

    private fun JSONObject.optLongOrNull(key: String): Long? =
        if (has(key) && !isNull(key)) optLong(key).takeIf { it >= 0L } else null
}
