package `in`.co.dnk.hindacc.model

enum class AppScreen {
    LOGIN,
    YEARS,
    MENU,
    ADD_VOUCHER,
    ACCOUNTS,
    REPORTS,
    LEDGER,
    RECEIVABLE,
    PAYABLES
}

enum class AppFontScale(val label: String, val scale: Float) {
    S("S", 0.875f),
    M("M", 1.0f),
    L("L", 1.125f),
    XL("XL", 1.25f);

    companion object {
        fun fromName(name: String?): AppFontScale =
            entries.firstOrNull { it.name == name } ?: M
    }
}

enum class ApiMode {
    PREVIEW,
    LIVE;

    companion object {
        fun fromName(name: String?): ApiMode =
            entries.firstOrNull { it.name == name } ?: PREVIEW
    }
}

enum class VoucherType(val id: Int, val displayName: String, val shortName: String, val lockedDrCr: String?) {
    ADJUSTMENT(1, "Adjustment", "Adj", null),
    CASH(2, "Cash", "Cash", null),
    BANK(3, "Bank", "Bank", null),
    SALE(4, "Sale", "Sale", "Dr"),
    PURCHASE(5, "Purchase", "Pur", "Cr");

    companion object {
        fun fromId(id: Int): VoucherType =
            entries.firstOrNull { it.id == id } ?: ADJUSTMENT
    }
}

data class CompanyYear(
    val cmpid: Int,
    val cmpname: String,
    val yearname: String,
    val fystart: String
)

data class AccountRow(
    val accid: Int,
    val accname: String,
    val cityname: String,
    val description: String,
    val openingAmount: Double
)

data class AccountDetail(
    val accid: Int,
    val accname: String,
    val cityname: String,
    val description: String,
    val amount: Double,
    val drcr: String
)

data class LedgerEntry(
    val transid: Int,
    val isopening: Int,
    val transdate: String,
    val vouchno: String,
    val vouchtype: Int,
    val description: String,
    val amount: Double
)

data class LedgerResponse(
    val closingBalance: Double,
    val entries: List<LedgerEntry>
)

data class SummaryBalanceRow(
    val accid: Int,
    val accname: String,
    val cityname: String,
    val balance: Double
)

data class VoucherDetail(
    val transid: Int,
    val accid: Int,
    val transdate: String,
    val vouchno: String,
    val vouchtype: Int,
    val description: String,
    val amount: Double,
    val isopening: Int
)

data class LoginResult(
    val cmpname: String,
    val token: String?,
    val years: List<CompanyYear>
)
