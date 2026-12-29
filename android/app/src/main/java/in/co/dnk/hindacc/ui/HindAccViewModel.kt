package `in`.co.dnk.hindacc.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import `in`.co.dnk.hindacc.data.ApiClient
import `in`.co.dnk.hindacc.data.PrefsManager
import `in`.co.dnk.hindacc.model.*
import `in`.co.dnk.hindacc.util.FormatUtils
import kotlinx.coroutines.launch

class HindAccViewModel(application: Application) : AndroidViewModel(application) {
    val prefs = PrefsManager(application)
    private val api = ApiClient(prefs)

    var darkTheme by mutableStateOf(prefs.isDarkTheme)
    var fontScale by mutableStateOf(prefs.fontScale)
    var apiMode by mutableStateOf(prefs.apiMode)
    var apiUrl by mutableStateOf(prefs.apiUrl)
    var runningBalance by mutableStateOf(prefs.runningBalance)

    var screen by mutableStateOf(AppScreen.LOGIN)
    private val backStack = ArrayDeque<AppScreen>()

    // Active session
    var cmpid by mutableStateOf<Int?>(null)
    var cmpname by mutableStateOf("")
    var yearname by mutableStateOf("")
    var fystart by mutableStateOf("")
    var availableYears by mutableStateOf<List<CompanyYear>>(emptyList())

    // Global feedback
    var snackMessage by mutableStateOf<String?>(null)
    var showSettings by mutableStateOf(false)

    // Login state
    var loginBusy by mutableStateOf(false)
    var loginError by mutableStateOf("")

    // Menu KPIs
    var kpiReceivable by mutableStateOf<Double?>(null)
    var kpiPayable by mutableStateOf<Double?>(null)

    // Accounts
    var accounts by mutableStateOf<List<AccountRow>>(emptyList())
    var accountsSearch by mutableStateOf("")
    var accountsLoading by mutableStateOf(false)
    var accountsError by mutableStateOf("")

    // Ledger
    var selectedLedgerAccId by mutableStateOf<Int?>(null)
    var ledgerEntries by mutableStateOf<List<LedgerEntry>>(emptyList())
    var ledgerClosing by mutableStateOf(0.0)
    var ledgerLoading by mutableStateOf(false)
    var ledgerError by mutableStateOf("")
    var selectedTransId by mutableStateOf<Int?>(null)

    // Summary reports
    var receivableRows by mutableStateOf<List<SummaryBalanceRow>>(emptyList())
    var payableRows by mutableStateOf<List<SummaryBalanceRow>>(emptyList())
    var reportLoading by mutableStateOf(false)
    var reportError by mutableStateOf("")

    fun notify(msg: String) {
        snackMessage = msg
    }

    fun clearSnack() {
        snackMessage = null
    }

    fun setDark(dark: Boolean) {
        darkTheme = dark
        prefs.isDarkTheme = dark
    }

    fun setScale(scale: AppFontScale) {
        fontScale = scale
        prefs.fontScale = scale
    }

    fun applyConnection(mode: ApiMode, url: String) {
        val cleanUrl = url.trim().ifBlank { PrefsManager.DEFAULT_API_URL }
        if (mode == ApiMode.LIVE && !cleanUrl.startsWith("https://", ignoreCase = true)) {
            notify("API URL must start with https://")
            return
        }
        val modeChanged = mode != apiMode
        apiMode = mode
        apiUrl = cleanUrl
        prefs.apiMode = mode
        prefs.apiUrl = cleanUrl
        if (modeChanged && screen != AppScreen.LOGIN) {
            logout()
            notify("Switched mode. Please sign in again.")
        } else {
            notify("Connection settings saved.")
        }
    }

    fun toggleRunningBalance() {
        runningBalance = !runningBalance
        prefs.runningBalance = runningBalance
    }

    fun navigate(target: AppScreen, resetStack: Boolean = false) {
        if (resetStack) backStack.clear()
        else if (screen != target && screen != AppScreen.LOGIN) backStack.addLast(screen)
        screen = target
        onEnter(target)
    }

    fun goBack(): Boolean {
        if (showSettings) {
            showSettings = false
            return true
        }
        if (backStack.isNotEmpty()) {
            screen = backStack.removeLast()
            onEnter(screen)
            return true
        }
        return when (screen) {
            AppScreen.LOGIN -> false
            AppScreen.YEARS -> { logout(); true }
            AppScreen.MENU -> { if (availableYears.size > 1) navigate(AppScreen.YEARS, resetStack = true) else logout(); true }
            AppScreen.ADD_VOUCHER, AppScreen.ACCOUNTS, AppScreen.REPORTS -> { screen = AppScreen.MENU; onEnter(AppScreen.MENU); true }
            AppScreen.LEDGER, AppScreen.RECEIVABLE, AppScreen.PAYABLES -> { screen = AppScreen.REPORTS; true }
        }
    }

    fun login(company: String, password: String) {
        val clean = company.trim()
        if (clean.isEmpty() || password.isEmpty()) {
            loginError = "Please enter both company name and password."
            return
        }
        viewModelScope.launch {
            loginBusy = true
            loginError = ""
            try {
                val res = api.login(clean, password)
                cmpname = res.cmpname
                availableYears = res.years
                loginBusy = false
                navigate(AppScreen.YEARS, resetStack = true)
            } catch (e: Exception) {
                loginBusy = false
                loginError = e.message ?: "Sign in failed."
            }
        }
    }

    fun selectYear(year: CompanyYear) {
        cmpid = year.cmpid
        cmpname = year.cmpname.ifBlank { cmpname }
        yearname = year.yearname
        fystart = year.fystart
        selectedLedgerAccId = null
        kpiReceivable = null
        kpiPayable = null
        navigate(AppScreen.MENU, resetStack = true)
    }

    fun logout() {
        api.authToken = null
        cmpid = null
        cmpname = ""
        yearname = ""
        fystart = ""
        availableYears = emptyList()
        selectedLedgerAccId = null
        accounts = emptyList()
        ledgerEntries = emptyList()
        backStack.clear()
        screen = AppScreen.LOGIN
    }

    private fun onEnter(target: AppScreen) {
        when (target) {
            AppScreen.MENU -> loadKpis()
            AppScreen.ADD_VOUCHER -> loadAccounts("")
            AppScreen.ACCOUNTS -> loadAccounts(accountsSearch)
            AppScreen.LEDGER -> loadAccountsAndLedger()
            AppScreen.RECEIVABLE -> loadSummary(receivable = true)
            AppScreen.PAYABLES -> loadSummary(receivable = false)
            else -> Unit
        }
    }

    fun loadKpis() {
        val cid = cmpid ?: return
        viewModelScope.launch {
            runCatching {
                val rec = api.reportSummary(cid, receivable = true)
                val pay = api.reportSummary(cid, receivable = false)
                kpiReceivable = rec.sumOf { it.balance }
                kpiPayable = pay.sumOf { it.balance }
            }
        }
    }

    fun loadAccounts(query: String) {
        val cid = cmpid ?: return
        accountsSearch = query
        viewModelScope.launch {
            accountsLoading = true
            accountsError = ""
            try {
                accounts = api.listAccounts(cid, query)
            } catch (e: Exception) {
                accountsError = e.message ?: "Failed to load accounts."
            } finally {
                accountsLoading = false
            }
        }
    }

    suspend fun getAccountDetail(accid: Int): AccountDetail? {
        val cid = cmpid ?: return null
        return try {
            api.getAccount(cid, accid)
        } catch (e: Exception) {
            notify(e.message ?: "Could not load account.")
            null
        }
    }

    fun saveAccount(mode: String, accid: Int, name: String, city: String, desc: String, amount: Double, drcr: String, onDone: () -> Unit, onError: (String) -> Unit) {
        val cid = cmpid ?: return
        if (name.isBlank()) {
            onError("Account name is required.")
            return
        }
        viewModelScope.launch {
            try {
                api.saveAccount(cid, mode, accid, name, city, desc, amount, drcr)
                notify(if (mode == "edit") "Account updated." else "Account added.")
                loadAccounts(accountsSearch)
                onDone()
            } catch (e: Exception) {
                onError(e.message ?: "Could not save account.")
            }
        }
    }

    fun deleteAccount(accid: Int, onDone: () -> Unit = {}) {
        val cid = cmpid ?: return
        viewModelScope.launch {
            try {
                api.deleteAccount(cid, accid)
                if (selectedLedgerAccId == accid) selectedLedgerAccId = null
                notify("Account deleted.")
                loadAccounts(accountsSearch)
                onDone()
            } catch (e: Exception) {
                notify(e.message ?: "Delete failed.")
            }
        }
    }

    fun saveVoucher(accid: Int, date: String, vouchType: VoucherType, vouchNo: String, desc: String, amountAbs: Double, drCr: String, onDone: () -> Unit, onError: (String) -> Unit) {
        val cid = cmpid ?: return
        if (accid <= 0) { onError("Please select an account."); return }
        if (date < fystart) {
            val msg = "Date must be on or after ${FormatUtils.formatDateDisplay(fystart)}."
            onError(msg); notify(msg); return
        }
        if (amountAbs < 0.005) { onError("Enter a valid non-zero amount."); return }
        val side = vouchType.lockedDrCr ?: drCr
        val signed = if (side == "Cr") -amountAbs else amountAbs
        viewModelScope.launch {
            try {
                api.saveVoucher(cid, accid, date, vouchType.id, vouchNo, desc, signed)
                notify("Voucher saved (${FormatUtils.formatINR(signed, true)}).")
                if (screen == AppScreen.LEDGER) loadLedger(accid)
                onDone()
            } catch (e: Exception) {
                onError(e.message ?: "Failed to save voucher.")
            }
        }
    }

    suspend fun getVoucherDetail(accid: Int, transid: Int): VoucherDetail? {
        val cid = cmpid ?: return null
        return try {
            api.getVoucher(cid, accid, transid)
        } catch (e: Exception) {
            notify(e.message ?: "Failed to load voucher.")
            null
        }
    }

    fun updateVoucher(accid: Int, transid: Int, date: String, vouchType: VoucherType, vouchNo: String, desc: String, amountAbs: Double, drCr: String, onDone: () -> Unit, onError: (String) -> Unit) {
        val cid = cmpid ?: return
        if (date < fystart) {
            val msg = "Date must be on or after ${FormatUtils.formatDateDisplay(fystart)}."
            onError(msg); notify(msg); return
        }
        if (amountAbs < 0.005) { onError("Enter a valid non-zero amount."); return }
        val side = vouchType.lockedDrCr ?: drCr
        val signed = if (side == "Cr") -amountAbs else amountAbs
        viewModelScope.launch {
            try {
                api.updateVoucher(cid, accid, transid, date, vouchType.id, vouchNo, desc, signed)
                notify("Voucher updated.")
                loadLedger(accid)
                onDone()
            } catch (e: Exception) {
                onError(e.message ?: "Failed to update voucher.")
            }
        }
    }

    fun deleteVoucher(accid: Int, transid: Int) {
        val cid = cmpid ?: return
        viewModelScope.launch {
            try {
                api.deleteVoucher(cid, accid, transid)
                selectedTransId = null
                notify("Voucher deleted.")
                loadLedger(accid)
            } catch (e: Exception) {
                notify(e.message ?: "Delete failed.")
            }
        }
    }

    private fun loadAccountsAndLedger() {
        val cid = cmpid ?: return
        viewModelScope.launch {
            ledgerLoading = true
            ledgerError = ""
            try {
                accounts = api.listAccounts(cid, "")
                val target = selectedLedgerAccId ?: accounts.firstOrNull()?.accid
                selectedLedgerAccId = target
                if (target != null) {
                    val res = api.reportLedger(cid, target)
                    ledgerEntries = res.entries
                    ledgerClosing = res.closingBalance
                } else {
                    ledgerEntries = emptyList()
                    ledgerClosing = 0.0
                }
            } catch (e: Exception) {
                ledgerError = e.message ?: "Failed to load ledger."
            } finally {
                ledgerLoading = false
            }
        }
    }

    fun loadLedger(accid: Int) {
        val cid = cmpid ?: return
        selectedLedgerAccId = accid
        selectedTransId = null
        viewModelScope.launch {
            ledgerLoading = true
            ledgerError = ""
            try {
                val res = api.reportLedger(cid, accid)
                ledgerEntries = res.entries
                ledgerClosing = res.closingBalance
            } catch (e: Exception) {
                ledgerError = e.message ?: "Failed to load ledger."
            } finally {
                ledgerLoading = false
            }
        }
    }

    fun openAccountLedger(accid: Int) {
        selectedLedgerAccId = accid
        navigate(AppScreen.LEDGER)
    }

    fun loadSummary(receivable: Boolean) {
        val cid = cmpid ?: return
        viewModelScope.launch {
            reportLoading = true
            reportError = ""
            try {
                val rows = api.reportSummary(cid, receivable)
                if (receivable) receivableRows = rows else payableRows = rows
            } catch (e: Exception) {
                reportError = e.message ?: "Failed to load report."
            } finally {
                reportLoading = false
            }
        }
    }
}
