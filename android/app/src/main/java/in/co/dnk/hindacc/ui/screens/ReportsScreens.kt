package `in`.co.dnk.hindacc.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import `in`.co.dnk.hindacc.model.*
import `in`.co.dnk.hindacc.ui.HindAccViewModel
import `in`.co.dnk.hindacc.ui.components.*
import `in`.co.dnk.hindacc.ui.theme.LocalHindColors
import `in`.co.dnk.hindacc.ui.theme.MonoFont
import `in`.co.dnk.hindacc.util.FormatUtils
import `in`.co.dnk.hindacc.util.PdfExporter
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun ReportsHubScreen(vm: HindAccViewModel) {
    val c = LocalHindColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Financial Reports", fontWeight = FontWeight.Bold, fontSize = 22.sp)
        Text("${vm.cmpname} · ${vm.yearname}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        ModuleCard(
            title = "Account Ledger",
            description = "Entries, running balance switch, quick edit/delete, and A4 PDF export.",
            icon = Icons.Default.MenuBook,
            iconBg = c.drBg,
            iconTint = c.drText,
            onClick = { vm.navigate(AppScreen.LEDGER) }
        )
        ModuleCard(
            title = "Receivable",
            description = "Total dues from parties (Dr). Tap any row to open its ledger.",
            icon = Icons.Default.SouthWest,
            iconBg = c.tealBg,
            iconTint = c.tealText,
            onClick = { vm.navigate(AppScreen.RECEIVABLE) }
        )
        ModuleCard(
            title = "Payables",
            description = "Total dues to suppliers (Cr). Tap any row to open its ledger.",
            icon = Icons.Default.NorthEast,
            iconBg = c.crBg,
            iconTint = c.crText,
            onClick = { vm.navigate(AppScreen.PAYABLES) }
        )
    }
}

@Composable
private fun ReportTabBar(active: AppScreen, onSelect: (AppScreen) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        listOf(
            AppScreen.LEDGER to "Ledger",
            AppScreen.RECEIVABLE to "Receivable",
            AppScreen.PAYABLES to "Payables"
        ).forEach { (scr, label) ->
            FilterChip(
                selected = active == scr,
                onClick = { onSelect(scr) },
                label = { Text(label, maxLines = 1) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun LedgerScreen(vm: HindAccViewModel) {
    val c = LocalHindColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showAccPicker by remember { mutableStateOf(false) }
    var showNewVoucher by remember { mutableStateOf(false) }
    var editVoucher by remember { mutableStateOf<VoucherDetail?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val selectedAcc = vm.accounts.firstOrNull { it.accid == vm.selectedLedgerAccId }
    val selectedEntry = vm.ledgerEntries.firstOrNull { it.transid == vm.selectedTransId }
    val canModify = selectedEntry != null && selectedEntry.isopening != 1

    val computedRows = remember(vm.ledgerEntries) {
        var run = 0.0
        vm.ledgerEntries.map { e ->
            run += e.amount
            e to run
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
                .padding(top = 10.dp)
        ) {
            ReportTabBar(AppScreen.LEDGER) { vm.navigate(it) }
            Spacer(Modifier.height(6.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedCard(onClick = { showAccPicker = true }, modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    selectedAcc?.accname ?: "Select account...",
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                            }
                        }
                        IconButton(onClick = { showNewVoucher = true }, enabled = selectedAcc != null) {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = "New voucher", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                            onClick = {
                                val accid = selectedAcc?.accid ?: return@IconButton
                                val tid = vm.selectedTransId ?: return@IconButton
                                scope.launch { editVoucher = vm.getVoucherDetail(accid, tid) }
                            },
                            enabled = canModify
                        ) { Icon(Icons.Default.Edit, contentDescription = "Edit voucher") }
                        IconButton(onClick = { showDeleteConfirm = true }, enabled = canModify) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete voucher", tint = if (canModify) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Switch(checked = vm.runningBalance, onCheckedChange = { vm.toggleRunningBalance() })
                            Text("Running balance", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        }
                        Text("${computedRows.size} entries", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            when {
                vm.ledgerLoading -> Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                vm.ledgerError.isNotBlank() -> ErrorBanner(vm.ledgerError)
                computedRows.isEmpty() -> Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                    Text("No entries for this account yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    LazyColumn(contentPadding = PaddingValues(bottom = 92.dp)) {
                        items(computedRows, key = { it.first.transid }) { (entry, running) ->
                            val isOp = entry.isopening == 1
                            val isSel = !isOp && vm.selectedTransId == entry.transid
                            val rowBg = when {
                                isSel -> MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                                isOp -> c.surfaceMuted
                                else -> MaterialTheme.colorScheme.surface
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(rowBg)
                                    .clickable {
                                        if (isOp) vm.notify("Opening balance rows are locked. Edit from Accounts.")
                                        else vm.selectedTransId = if (vm.selectedTransId == entry.transid) null else entry.transid
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(FormatUtils.formatDateDisplay(entry.transdate), fontFamily = MonoFont, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (isOp) {
                                            Icon(Icons.Default.Lock, contentDescription = "Locked", modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("Opening", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        } else {
                                            Text(
                                                VoucherType.fromId(entry.vouchtype).displayName + if (entry.vouchno.isNotBlank()) " (${entry.vouchno})" else "",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(entry.description.ifBlank { if (isOp) "Opening Balance" else "—" }, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            FormatUtils.formatINR(entry.amount),
                                            fontFamily = MonoFont,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            color = if (entry.amount < 0) c.crText else c.drText
                                        )
                                        DrCrBadge(FormatUtils.drCrLabel(entry.amount))
                                    }
                                    if (vm.runningBalance) {
                                        Text(
                                            "Bal ${FormatUtils.formatINR(running, true)}",
                                            fontFamily = MonoFont,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }

        // Bottom-left A4 PDF icon-only button
        FloatingPdfButton(
            onClick = {
                val acc = selectedAcc ?: run { vm.notify("Select an account first."); return@FloatingPdfButton }
                runCatching {
                    PdfExporter.exportAndShareLedger(
                        context = context,
                        cmpname = vm.cmpname,
                        yearname = vm.yearname,
                        fystart = vm.fystart,
                        account = acc,
                        entries = vm.ledgerEntries,
                        closingBalance = vm.ledgerClosing,
                        showRunning = vm.runningBalance
                    )
                }.onFailure { vm.notify("Could not export PDF: ${it.message}") }
            },
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 16.dp)
        )

        // Centered bottom closing balance pill
        if (selectedAcc != null && !vm.ledgerLoading) {
            ClosingBalancePill(
                amount = vm.ledgerClosing,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp, start = 76.dp, end = 76.dp)
            )
        }
    }

    if (showAccPicker) {
        AccountPickerDialog(accounts = vm.accounts, onSelect = { vm.loadLedger(it.accid) }, onDismiss = { showAccPicker = false })
    }
    if (showNewVoucher && selectedAcc != null) {
        VoucherModalDialog(vm = vm, account = selectedAcc, initial = null, onDismiss = { showNewVoucher = false })
    }
    editVoucher?.let { detail ->
        selectedAcc?.let { acc ->
            VoucherModalDialog(vm = vm, account = acc, initial = detail, onDismiss = { editVoucher = null })
        }
    }
    if (showDeleteConfirm && selectedAcc != null && selectedEntry != null) {
        ConfirmDialog(
            title = "Delete Voucher?",
            message = "Delete ${VoucherType.fromId(selectedEntry.vouchtype).displayName} entry of ${FormatUtils.formatINR(selectedEntry.amount, true)}?",
            onConfirm = { vm.deleteVoucher(selectedAcc.accid, selectedEntry.transid) },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@Composable
fun SummaryReportScreen(vm: HindAccViewModel, isReceivable: Boolean) {
    val c = LocalHindColors.current
    val context = LocalContext.current
    var search by remember { mutableStateOf("") }
    val rawRows = if (isReceivable) vm.receivableRows else vm.payableRows
    val filtered = remember(rawRows, search) {
        val q = search.trim().lowercase()
        rawRows.filter { q.isEmpty() || it.accname.lowercase().contains(q) || it.cityname.lowercase().contains(q) }
    }
    val total = filtered.sumOf { it.balance }
    val side = if (isReceivable) "Dr" else "Cr"

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
                .padding(top = 10.dp)
        ) {
            ReportTabBar(if (isReceivable) AppScreen.RECEIVABLE else AppScreen.PAYABLES) { vm.navigate(it) }
            Spacer(Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isReceivable) c.drBg else c.crBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Total ${if (isReceivable) "Receivable" else "Payables"} ($side)", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (isReceivable) c.drText else c.crText)
                        Text("${filtered.size} account(s)", fontSize = 12.sp, color = (if (isReceivable) c.drText else c.crText).copy(alpha = 0.8f))
                    }
                    Text(
                        "${FormatUtils.formatINR(total)} $side",
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = if (isReceivable) c.drText else c.crText
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Filter by account or city...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))

            when {
                vm.reportLoading -> Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                vm.reportError.isNotBlank() -> ErrorBanner(vm.reportError)
                filtered.isEmpty() -> Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                    Text("No ${if (isReceivable) "receivable" else "payable"} balances found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                else -> Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    LazyColumn(contentPadding = PaddingValues(bottom = 92.dp)) {
                        items(filtered, key = { it.accid }) { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { vm.openAccountLedger(row.accid) }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(row.accname, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (row.cityname.isNotBlank()) {
                                        Text(row.cityname, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(FormatUtils.formatINR(row.balance), fontFamily = MonoFont, fontWeight = FontWeight.SemiBold, color = if (isReceivable) c.drText else c.crText)
                                    DrCrBadge(side)
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }

        FloatingPdfButton(
            onClick = {
                runCatching {
                    PdfExporter.exportAndShareSummary(context, vm.cmpname, vm.yearname, isReceivable, filtered)
                }.onFailure { vm.notify("Could not export PDF: ${it.message}") }
            },
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 16.dp)
        )
    }
}

@Composable
private fun VoucherModalDialog(
    vm: HindAccViewModel,
    account: AccountRow,
    initial: VoucherDetail?,
    onDismiss: () -> Unit
) {
    val isEdit = initial != null
    var vouchType by remember { mutableStateOf(VoucherType.fromId(initial?.vouchtype ?: 4)) }
    var dateIso by remember { mutableStateOf(initial?.transdate ?: FormatUtils.defaultVoucherDate(vm.fystart)) }
    var vouchNo by remember { mutableStateOf(initial?.vouchno ?: "") }
    var amtText by remember { mutableStateOf(initial?.let { abs(it.amount).toString() } ?: "") }
    var drCr by remember {
        mutableStateOf(
            vouchType.lockedDrCr ?: if ((initial?.amount ?: 1.0) < 0) "Cr" else "Dr"
        )
    }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var err by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    val activeSide = vouchType.lockedDrCr ?: drCr

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(if (isEdit) "Edit Voucher" else "New Voucher", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text(account.accname, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                ErrorBanner(err)
                VoucherTypeSelector(selected = vouchType, onSelect = {
                    vouchType = it
                    it.lockedDrCr?.let { lock -> drCr = lock }
                })
                OutlinedCard(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Date * (Min ${FormatUtils.formatDateDisplay(vm.fystart)})", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(FormatUtils.formatDateDisplay(dateIso), fontFamily = MonoFont, fontWeight = FontWeight.SemiBold)
                        }
                        Icon(Icons.Default.CalendarToday, contentDescription = null)
                    }
                }
                OutlinedTextField(value = vouchNo, onValueChange = { vouchNo = it }, label = { Text("Voucher No.") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = amtText,
                    onValueChange = { amtText = it },
                    label = { Text("Amount *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DrCrSegmented(selected = activeSide, lockedTo = vouchType.lockedDrCr, onSelect = { drCr = it })
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val absAmt = abs(amtText.toDoubleOrNull() ?: 0.0)
                        if (isEdit && initial != null) {
                            vm.updateVoucher(account.accid, initial.transid, dateIso, vouchType, vouchNo, desc, absAmt, activeSide, onDone = onDismiss, onError = { err = it })
                        } else {
                            vm.saveVoucher(account.accid, dateIso, vouchType, vouchNo, desc, absAmt, activeSide, onDone = onDismiss, onError = { err = it })
                        }
                    }) { Text(if (isEdit) "Update" else "Save") }
                }
            }
        }
    }
    if (showDatePicker) {
        FyDatePickerDialog(initialIso = dateIso, fyStartIso = vm.fystart, onDismiss = { showDatePicker = false }, onSelected = { dateIso = it })
    }
}
