package `in`.co.dnk.hindacc.data

import `in`.co.dnk.hindacc.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/**
 * OkHttp + org.json client matching the exact PHP/MySQL api.php contract.
 * Keeps the Bearer token strictly in memory for the active session.
 */
class ApiClient(private val prefs: PrefsManager) {
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    @Volatile
    var authToken: String? = null

    private fun isPreview() = prefs.apiMode == ApiMode.PREVIEW

    private suspend fun execute(
        action: String,
        method: String = "GET",
        params: Map<String, String> = emptyMap(),
        body: JSONObject? = null
    ): JSONObject = withContext(Dispatchers.IO) {
        val base = prefs.apiUrl.trim().ifBlank { PrefsManager.DEFAULT_API_URL }
        val urlBuilder = base.toHttpUrlOrNull()?.newBuilder()
            ?: throw IllegalStateException("Invalid API URL: $base")
        urlBuilder.addQueryParameter("action", action)
        params.forEach { (k, v) -> urlBuilder.addQueryParameter(k, v) }

        val reqBuilder = Request.Builder()
            .url(urlBuilder.build())
            .header("Accept", "application/json")
        authToken?.takeIf { it.isNotBlank() }?.let {
            reqBuilder.header("Authorization", "Bearer $it")
        }

        if (method == "POST") {
            reqBuilder.post((body ?: JSONObject()).toString().toRequestBody(jsonType))
        } else {
            reqBuilder.get()
        }

        client.newCall(reqBuilder.build()).execute().use { res ->
            val raw = res.body?.string().orEmpty()
            val trimmed = raw.trim()
            val obj = when {
                trimmed.startsWith("[") -> JSONObject().put("data", JSONArray(trimmed))
                trimmed.startsWith("{") -> JSONObject(trimmed)
                else -> throw IllegalStateException("Invalid server response (HTTP ${res.code}).")
            }
            if (!res.isSuccessful || obj.optBoolean("success", true).not() || obj.optString("status") == "error" || (obj.has("error") && !obj.has("data"))) {
                val msg = obj.optString("error").ifBlank { obj.optString("message") }
                    .ifBlank { "Request failed (HTTP ${res.code})." }
                throw IllegalStateException(msg)
            }
            obj
        }
    }

    suspend fun login(cmpname: String, password: String): LoginResult {
        if (isPreview()) return MockApi.login(cmpname, password).also { authToken = it.token }
        val payload = JSONObject().put("cmpname", cmpname.trim()).put("password", password)
        val obj = execute("company_login", method = "POST", body = payload)
        val token = obj.optString("token").takeIf { it.isNotBlank() }
        authToken = token
        val arr = obj.optJSONArray("years") ?: obj.optJSONArray("data") ?: JSONArray()
        val years = mutableListOf<CompanyYear>()
        for (i in 0 until arr.length()) {
            val y = arr.getJSONObject(i)
            val id = y.optInt("cmpid", 0)
            if (id > 0) {
                years.add(
                    CompanyYear(
                        cmpid = id,
                        cmpname = y.optString("cmpname", obj.optString("cmpname", cmpname)),
                        yearname = y.optString("yearname", ""),
                        fystart = y.optString("fystart", "").take(10)
                    )
                )
            }
        }
        if (years.isEmpty()) throw IllegalStateException("No matching financial years found.")
        return LoginResult(years.first().cmpname, token, years)
    }

    suspend fun listAccounts(cmpid: Int, accname: String): List<AccountRow> {
        if (isPreview()) return MockApi.listAccounts(cmpid, accname)
        val obj = execute("list", params = mapOf("cmpid" to cmpid.toString(), "accname" to accname))
        val arr = obj.optJSONArray("data") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val r = arr.getJSONObject(i)
                add(
                    AccountRow(
                        accid = r.optInt("accid"),
                        accname = r.optString("accname"),
                        cityname = r.optString("cityname"),
                        description = r.optString("description"),
                        openingAmount = r.optDouble("opening_amount", 0.0)
                    )
                )
            }
        }
    }

    suspend fun getAccount(cmpid: Int, accid: Int): AccountDetail {
        if (isPreview()) return MockApi.getAccount(cmpid, accid)
        val r = execute("get", params = mapOf("cmpid" to cmpid.toString(), "accid" to accid.toString()))
        val signed = r.optDouble("amount", 0.0)
        val drcr = r.optString("drcr").takeIf { it == "Dr" || it == "Cr" } ?: if (signed < 0) "Cr" else "Dr"
        return AccountDetail(
            accid = r.optInt("accid", accid),
            accname = r.optString("accname"),
            cityname = r.optString("cityname"),
            description = r.optString("description"),
            amount = abs(signed),
            drcr = drcr
        )
    }

    suspend fun saveAccount(
        cmpid: Int,
        mode: String,
        accid: Int,
        accname: String,
        cityname: String,
        description: String,
        amount: Double,
        drcr: String
    ) {
        if (isPreview()) {
            MockApi.saveAccount(cmpid, mode, accid, accname, cityname, description, amount, drcr)
            return
        }
        val body = JSONObject()
            .put("cmpid", cmpid)
            .put("mode", mode)
            .put("accid", accid)
            .put("accname", accname.trim())
            .put("cityname", cityname.trim())
            .put("description", description.trim())
            .put("amount", abs(amount))
            .put("drcr", drcr)
        execute("save", method = "POST", body = body)
    }

    suspend fun deleteAccount(cmpid: Int, accid: Int) {
        if (isPreview()) {
            MockApi.deleteAccount(cmpid, accid)
            return
        }
        execute("delete", method = "POST", body = JSONObject().put("cmpid", cmpid).put("accid", accid))
    }

    suspend fun saveVoucher(
        cmpid: Int,
        accid: Int,
        transdate: String,
        vouchtype: Int,
        vouchno: String,
        description: String,
        amount: Double
    ) {
        if (isPreview()) {
            MockApi.saveVoucher(cmpid, accid, transdate, vouchtype, vouchno, description, amount)
            return
        }
        val body = JSONObject()
            .put("cmpid", cmpid)
            .put("accid", accid)
            .put("transdate", transdate)
            .put("vouchtype", vouchtype)
            .put("vouchno", vouchno.trim())
            .put("description", description.trim())
            .put("amount", amount)
        execute("save_voucher", method = "POST", body = body)
    }

    suspend fun getVoucher(cmpid: Int, accid: Int, transid: Int): VoucherDetail {
        if (isPreview()) return MockApi.getVoucher(cmpid, accid, transid)
        val r = execute(
            "get_voucher",
            params = mapOf("cmpid" to cmpid.toString(), "accid" to accid.toString(), "transid" to transid.toString())
        )
        return VoucherDetail(
            transid = r.optInt("transid", transid),
            accid = r.optInt("accid", accid),
            transdate = r.optString("transdate").take(10),
            vouchno = r.optString("vouchno"),
            vouchtype = r.optInt("vouchtype", 1),
            description = r.optString("description"),
            amount = r.optDouble("amount", 0.0),
            isopening = r.optInt("isopening", 0)
        )
    }

    suspend fun updateVoucher(
        cmpid: Int,
        accid: Int,
        transid: Int,
        transdate: String,
        vouchtype: Int,
        vouchno: String,
        description: String,
        amount: Double
    ) {
        if (isPreview()) {
            MockApi.updateVoucher(cmpid, accid, transid, transdate, vouchtype, vouchno, description, amount)
            return
        }
        val body = JSONObject()
            .put("cmpid", cmpid)
            .put("accid", accid)
            .put("transid", transid)
            .put("transdate", transdate)
            .put("vouchtype", vouchtype)
            .put("vouchno", vouchno.trim())
            .put("description", description.trim())
            .put("amount", amount)
        execute("update_voucher", method = "POST", body = body)
    }

    suspend fun deleteVoucher(cmpid: Int, accid: Int, transid: Int) {
        if (isPreview()) {
            MockApi.deleteVoucher(cmpid, accid, transid)
            return
        }
        execute(
            "delete_voucher",
            method = "POST",
            body = JSONObject().put("cmpid", cmpid).put("accid", accid).put("transid", transid)
        )
    }

    suspend fun reportLedger(cmpid: Int, accid: Int): LedgerResponse {
        if (isPreview()) return MockApi.reportLedger(cmpid, accid)
        val obj = execute("report_ledger", params = mapOf("cmpid" to cmpid.toString(), "accid" to accid.toString()))
        val arr = obj.optJSONArray("entries") ?: JSONArray()
        val entries = buildList {
            for (i in 0 until arr.length()) {
                val e = arr.getJSONObject(i)
                add(
                    LedgerEntry(
                        transid = e.optInt("transid"),
                        isopening = e.optInt("isopening", 0),
                        transdate = e.optString("transdate").take(10),
                        vouchno = e.optString("vouchno"),
                        vouchtype = e.optInt("vouchtype", 1),
                        description = e.optString("description"),
                        amount = e.optDouble("amount", 0.0)
                    )
                )
            }
        }
        val closing = if (obj.has("closing_balance")) obj.optDouble("closing_balance", 0.0) else entries.sumOf { it.amount }
        return LedgerResponse(closing, entries)
    }

    suspend fun reportSummary(cmpid: Int, receivable: Boolean): List<SummaryBalanceRow> {
        if (isPreview()) return MockApi.reportSummary(cmpid, receivable)
        val action = if (receivable) "report_receivable" else "report_payables"
        val obj = execute(action, params = mapOf("cmpid" to cmpid.toString()))
        val arr = obj.optJSONArray("data") ?: JSONArray()
        return buildList {
            for (i in 0 until arr.length()) {
                val r = arr.getJSONObject(i)
                val bal = when {
                    r.has("balance") -> r.optDouble("balance", 0.0)
                    r.has("closing_balance") -> r.optDouble("closing_balance", 0.0)
                    else -> r.optDouble("amount", 0.0)
                }
                add(
                    SummaryBalanceRow(
                        accid = r.optInt("accid"),
                        accname = r.optString("accname"),
                        cityname = r.optString("cityname"),
                        balance = abs(bal)
                    )
                )
            }
        }
    }
}
