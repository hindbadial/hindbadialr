package `in`.co.dnk.hindacc.data

import `in`.co.dnk.hindacc.model.*
import `in`.co.dnk.hindacc.util.FormatUtils
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * In-memory Preview Mode backend mirroring the exact PHP/MySQL schema and accounting rules.
 * Demo login: Shree Ganesh Traders / 1234
 */
object MockApi {
    private data class MockAccount(
        var accid: Int,
        val cmpid: Int,
        var accname: String,
        var cityname: String,
        var description: String
    )

    private data class MockTrans(
        val transid: Int,
        val cmpid: Int,
        val accid: Int,
        var transdate: String,
        var vouchno: String,
        var description: String,
        var amount: Double,
        val isopening: Int,
        var vouchtype: Int
    )

    private val companies = listOf(
        CompanyYear(101, "Shree Ganesh Traders", "FY 2025-26", "2025-04-01"),
        CompanyYear(102, "Shree Ganesh Traders", "FY 2024-25", "2024-04-01"),
        CompanyYear(201, "Bharat Steel Works", "FY 2025-26", "2025-04-01")
    )

    private val accounts = mutableListOf(
        MockAccount(1, 101, "Mahavir Hardware Store", "Ahmedabad", "Regular wholesale buyer"),
        MockAccount(2, 101, "Kiran Electricals", "Surat", "Switchgear & wiring dealer"),
        MockAccount(3, 101, "Patel Cement Depot", "Vadodara", "Bulk supplier — 30 day credit"),
        MockAccount(4, 101, "Sunrise Paints & Co.", "Rajkot", "Enamel & emulsion distributor"),
        MockAccount(5, 101, "Sharma Freight Logistics", "Indore", "Road transport & freight"),
        MockAccount(6, 101, "Apex Pipes & Fittings", "Jaipur", "PVC & GI pipe supplier"),
        MockAccount(7, 101, "HDFC Bank Current A/c", "Ahmedabad", "Primary current account"),
        MockAccount(8, 101, "Cash in Hand", "Ahmedabad", "Daily counter cash book"),
        MockAccount(21, 102, "Mahavir Hardware Store", "Ahmedabad", "Previous year ledger"),
        MockAccount(22, 102, "Patel Cement Depot", "Vadodara", "Previous year supplier"),
        MockAccount(41, 201, "National Builders Pvt Ltd", "Mumbai", "TMT bar project client")
    )

    private val trans = mutableListOf(
        MockTrans(1, 101, 1, "2025-04-01", "OP-01", "Opening Balance", 48500.0, 1, 1),
        MockTrans(2, 101, 2, "2025-04-01", "OP-02", "Opening Balance", 22750.0, 1, 1),
        MockTrans(3, 101, 3, "2025-04-01", "OP-03", "Opening Balance", -65400.0, 1, 1),
        MockTrans(4, 101, 4, "2025-04-01", "OP-04", "Opening Balance", 18200.0, 1, 1),
        MockTrans(5, 101, 5, "2025-04-01", "OP-05", "Opening Balance", -14800.0, 1, 1),
        MockTrans(6, 101, 6, "2025-04-01", "OP-06", "Opening Balance", -32000.0, 1, 1),
        MockTrans(7, 101, 7, "2025-04-01", "OP-07", "Opening Balance", 245000.0, 1, 1),
        MockTrans(8, 101, 8, "2025-04-01", "OP-08", "Opening Balance", 38400.0, 1, 1),
        MockTrans(101, 101, 1, "2025-04-06", "SL-101", "Inv #101 Brass fittings & locks", 86450.0, 0, 4),
        MockTrans(102, 101, 1, "2025-04-14", "BK-204", "NEFT received against Inv #101", -50000.0, 0, 3),
        MockTrans(103, 101, 1, "2025-04-28", "SL-118", "Inv #118 Door hinges & fasteners", 38506.0, 0, 4),
        MockTrans(104, 101, 2, "2025-04-09", "SL-104", "Inv #104 LED panels & MCB boxes", 54000.0, 0, 4),
        MockTrans(105, 101, 2, "2025-04-21", "CS-309", "Cash received on account", -20000.0, 0, 2),
        MockTrans(106, 101, 3, "2025-04-08", "PR-401", "Bill #401 OPC 53 grade cement", -76000.0, 0, 5),
        MockTrans(107, 101, 3, "2025-04-20", "BK-211", "RTGS part payment to supplier", 40000.0, 0, 3),
        MockTrans(108, 101, 4, "2025-04-16", "SL-112", "Inv #112 Exterior primer drums", 31800.0, 0, 4),
        MockTrans(109, 101, 5, "2025-04-12", "PR-408", "LR #8841 Ahmedabad-Indore freight", -19500.0, 0, 5),
        MockTrans(110, 101, 6, "2025-04-25", "PR-419", "Bill #419 CPVC pipes bundle", -44250.0, 0, 5),
        MockTrans(201, 102, 21, "2024-04-01", "OP-01", "Opening Balance", 31200.0, 1, 1),
        MockTrans(202, 102, 22, "2024-04-01", "OP-02", "Opening Balance", -65400.0, 1, 1),
        MockTrans(301, 201, 41, "2025-04-01", "OP-01", "Opening Balance", 145000.0, 1, 1)
    )

    private fun nextAccId() = (accounts.maxOfOrNull { it.accid } ?: 0) + 1
    private fun nextTransId() = (trans.maxOfOrNull { it.transid } ?: 0) + 1
    private fun fyStart(cmpid: Int) = companies.firstOrNull { it.cmpid == cmpid }?.fystart ?: "2025-04-01"

    suspend fun login(cmpname: String, password: String): LoginResult {
        delay(150)
        val matched = companies.filter {
            it.cmpname.equals(cmpname.trim(), ignoreCase = true) && password == "1234"
        }
        if (matched.isEmpty()) {
            throw IllegalArgumentException("Invalid login. In Preview Mode try \"Shree Ganesh Traders\" / \"1234\".")
        }
        return LoginResult(matched.first().cmpname, "mock-token", matched)
    }

    suspend fun listAccounts(cmpid: Int, search: String): List<AccountRow> {
        delay(90)
        val q = search.trim().lowercase()
        return accounts
            .filter { it.cmpid == cmpid && (q.isEmpty() || it.accname.lowercase().contains(q)) }
            .sortedBy { it.accname.lowercase() }
            .map { a ->
                val op = trans.firstOrNull { it.cmpid == cmpid && it.accid == a.accid && it.isopening == 1 }?.amount ?: 0.0
                AccountRow(a.accid, a.accname, a.cityname, a.description, op)
            }
    }

    suspend fun getAccount(cmpid: Int, accid: Int): AccountDetail {
        delay(70)
        val a = accounts.firstOrNull { it.cmpid == cmpid && it.accid == accid }
            ?: throw IllegalArgumentException("Account not found.")
        val signed = trans.firstOrNull { it.cmpid == cmpid && it.accid == accid && it.isopening == 1 }?.amount ?: 0.0
        return AccountDetail(a.accid, a.accname, a.cityname, a.description, abs(signed), if (signed < 0) "Cr" else "Dr")
    }

    suspend fun saveAccount(cmpid: Int, mode: String, accid: Int, accname: String, cityname: String, description: String, amount: Double, drcr: String) {
        delay(100)
        val cleanName = accname.trim()
        if (cleanName.isEmpty()) throw IllegalArgumentException("Account name is required.")
        val signed = if (abs(amount) < 0.005) 0.0 else if (drcr == "Cr") -abs(amount) else abs(amount)

        val targetId = if (mode == "add") {
            val id = nextAccId()
            accounts.add(MockAccount(id, cmpid, cleanName, cityname.trim(), description.trim()))
            id
        } else {
            val a = accounts.firstOrNull { it.cmpid == cmpid && it.accid == accid }
                ?: throw IllegalArgumentException("Account not found.")
            a.accname = cleanName
            a.cityname = cityname.trim()
            a.description = description.trim()
            accid
        }

        val existingOp = trans.firstOrNull { it.cmpid == cmpid && it.accid == targetId && it.isopening == 1 }
        if (existingOp != null) {
            if (abs(signed) < 0.005) trans.remove(existingOp) else existingOp.amount = signed
        } else if (abs(signed) >= 0.005) {
            trans.add(MockTrans(nextTransId(), cmpid, targetId, fyStart(cmpid), "OP-$targetId", "Opening Balance", signed, 1, 1))
        }
    }

    suspend fun deleteAccount(cmpid: Int, accid: Int) {
        delay(100)
        accounts.removeAll { it.cmpid == cmpid && it.accid == accid }
        trans.removeAll { it.cmpid == cmpid && it.accid == accid }
    }

    suspend fun saveVoucher(cmpid: Int, accid: Int, transdate: String, vouchtype: Int, vouchno: String, description: String, amount: Double) {
        delay(100)
        val start = fyStart(cmpid)
        if (transdate < start) throw IllegalArgumentException("Date cannot be before ${FormatUtils.formatDateDisplay(start)}.")
        val enforced = when (vouchtype) { 4 -> abs(amount); 5 -> -abs(amount); else -> amount }
        val id = nextTransId()
        trans.add(MockTrans(id, cmpid, accid, transdate, vouchno.ifBlank { "${VoucherType.fromId(vouchtype).shortName.uppercase()}-$id" }, description.trim(), enforced, 0, vouchtype))
    }

    suspend fun getVoucher(cmpid: Int, accid: Int, transid: Int): VoucherDetail {
        delay(60)
        val t = trans.firstOrNull { it.cmpid == cmpid && it.accid == accid && it.transid == transid }
            ?: throw IllegalArgumentException("Voucher not found.")
        return VoucherDetail(t.transid, t.accid, t.transdate, t.vouchno, t.vouchtype, t.description, t.amount, t.isopening)
    }

    suspend fun updateVoucher(cmpid: Int, accid: Int, transid: Int, transdate: String, vouchtype: Int, vouchno: String, description: String, amount: Double) {
        delay(100)
        val start = fyStart(cmpid)
        if (transdate < start) throw IllegalArgumentException("Date cannot be before ${FormatUtils.formatDateDisplay(start)}.")
        val t = trans.firstOrNull { it.cmpid == cmpid && it.accid == accid && it.transid == transid }
            ?: throw IllegalArgumentException("Voucher not found.")
        if (t.isopening == 1) throw IllegalArgumentException("Opening balance rows are locked.")
        t.transdate = transdate
        t.vouchtype = vouchtype
        t.vouchno = vouchno.trim()
        t.description = description.trim()
        t.amount = when (vouchtype) { 4 -> abs(amount); 5 -> -abs(amount); else -> amount }
    }

    suspend fun deleteVoucher(cmpid: Int, accid: Int, transid: Int) {
        delay(100)
        val t = trans.firstOrNull { it.cmpid == cmpid && it.accid == accid && it.transid == transid }
            ?: throw IllegalArgumentException("Voucher not found.")
        if (t.isopening == 1) throw IllegalArgumentException("Opening balance rows are locked.")
        trans.remove(t)
    }

    suspend fun reportLedger(cmpid: Int, accid: Int): LedgerResponse {
        delay(90)
        val rows = trans
            .filter { it.cmpid == cmpid && it.accid == accid }
            .sortedWith(compareByDescending<MockTrans> { it.isopening }.thenBy { it.transdate }.thenBy { it.transid })
            .map { LedgerEntry(it.transid, it.isopening, it.transdate, it.vouchno, it.vouchtype, it.description, it.amount) }
        return LedgerResponse(rows.sumOf { it.amount }, rows)
    }

    suspend fun reportSummary(cmpid: Int, receivable: Boolean): List<SummaryBalanceRow> {
        delay(90)
        val bals = trans.filter { it.cmpid == cmpid }.groupBy { it.accid }.mapValues { (_, list) -> list.sumOf { it.amount } }
        return accounts
            .filter { it.cmpid == cmpid }
            .map { SummaryBalanceRow(it.accid, it.accname, it.cityname, abs(bals[it.accid] ?: 0.0)) to (bals[it.accid] ?: 0.0) }
            .filter { (_, signed) -> if (receivable) signed > 0.004 else signed < -0.004 }
            .sortedByDescending { (row, _) -> row.balance }
            .map { it.first }
    }
}
