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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import `in`.co.dnk.hindacc.model.AccountDetail
import `in`.co.dnk.hindacc.model.AccountRow
import `in`.co.dnk.hindacc.model.VoucherType
import `in`.co.dnk.hindacc.ui.HindAccViewModel
import `in`.co.dnk.hindacc.ui.components.*
import `in`.co.dnk.hindacc.ui.theme.LocalHindColors
import `in`.co.dnk.hindacc.ui.theme.MonoFont
import `in`.co.dnk.hindacc.util.FormatUtils
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun AddVoucherScreen(vm: HindAccViewModel) {
    val c = LocalHindColors.current
    var selectedAcc by remember { mutableStateOf<AccountRow?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var dateIso by remember(vm.fystart) { mutableStateOf(FormatUtils.defaultVoucherDate(vm.fystart)) }
    var vouchType by remember { mutableStateOf(VoucherType.SALE) }
    var vouchNo by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var drCr by remember { mutableStateOf("Dr") }
    var description by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val activeSide = vouchType.lockedDrCr ?: drCr
    val parsedAmt = abs(amountText.toDoubleOrNull() ?: 0.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Add Voucher", fontWeight = FontWeight.Bold, fontSize = 22.sp)
        Text("${vm.yearname} · Dates must be on or after ${FormatUtils.formatDateDisplay(vm.fystart)}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ErrorBanner(errorMsg)

                OutlinedCard(
                    onClick = { showPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Account *", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                selectedAcc?.accname ?: "Tap to choose account...",
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.Default.Search, contentDescription = "Pick account")
                    }
                }

                Text("Voucher Type", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                VoucherTypeSelector(selected = vouchType, onSelect = {
                    vouchType = it
                    it.lockedDrCr?.let { lock -> drCr = lock }
                })

                OutlinedCard(onClick = { showDatePicker = true }, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Date * (Min: ${FormatUtils.formatDateDisplay(vm.fystart)})", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(FormatUtils.formatDateDisplay(dateIso), fontFamily = MonoFont, fontWeight = FontWeight.SemiBold)
                        }
                        Icon(Icons.Default.CalendarToday, contentDescription = "Pick date")
                    }
                }

                OutlinedTextField(
                    value = vouchNo,
                    onValueChange = { vouchNo = it },
                    label = { Text("Voucher No. (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    supportingText = {
                        Text(
                            "${FormatUtils.formatINR(parsedAmt)} $activeSide",
                            fontFamily = MonoFont,
                            color = if (activeSide == "Cr") c.crText else c.drText
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Dr / Cr", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    if (vouchType.lockedDrCr != null) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Locked to ${vouchType.lockedDrCr}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                DrCrSegmented(selected = activeSide, lockedTo = vouchType.lockedDrCr, onSelect = { drCr = it })

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description / Narration") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            busy = true
                            errorMsg = ""
                            vm.saveVoucher(
                                accid = selectedAcc?.accid ?: 0,
                                date = dateIso,
                                vouchType = vouchType,
                                vouchNo = vouchNo,
                                desc = description,
                                amountAbs = parsedAmt,
                                drCr = activeSide,
                                onDone = {
                                    busy = false
                                    vouchNo = ""
                                    amountText = ""
                                    description = ""
                                },
                                onError = {
                                    busy = false
                                    errorMsg = it
                                }
                            )
                        },
                        enabled = !busy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (busy) "Saving..." else "Save Voucher")
                    }
                    OutlinedButton(
                        onClick = {
                            vouchNo = ""
                            amountText = ""
                            description = ""
                            errorMsg = ""
                            dateIso = FormatUtils.defaultVoucherDate(vm.fystart)
                        },
                        modifier = Modifier.height(48.dp)
                    ) { Text("Clear") }
                }
            }
        }
    }

    if (showPicker) {
        AccountPickerDialog(accounts = vm.accounts, onSelect = { selectedAcc = it }, onDismiss = { showPicker = false })
    }
    if (showDatePicker) {
        FyDatePickerDialog(initialIso = dateIso, fyStartIso = vm.fystart, onDismiss = { showDatePicker = false }, onSelected = { dateIso = it })
    }
}

@Composable
fun VoucherTypeSelector(selected: VoucherType, onSelect: (VoucherType) -> Unit) {
    val c = LocalHindColors.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val rows = listOf(
            listOf(VoucherType.ADJUSTMENT, VoucherType.CASH, VoucherType.BANK),
            listOf(VoucherType.SALE, VoucherType.PURCHASE)
        )
        rows.forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                row.forEach { vt ->
                    val active = selected == vt
                    val bg = when {
                        active && vt == VoucherType.SALE -> c.drBg
                        active && vt == VoucherType.PURCHASE -> c.crBg
                        active -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    val fg = when {
                        active && vt == VoucherType.SALE -> c.drText
                        active && vt == VoucherType.PURCHASE -> c.crText
                        active -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .clickable { onSelect(vt) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(vt.displayName, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1)
                            vt.lockedDrCr?.let {
                                Text("$it only", fontSize = 9.sp, color = fg.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountsScreen(vm: HindAccViewModel) {
    val c = LocalHindColors.current
    val scope = rememberCoroutineScope()
    var editDetail by remember { mutableStateOf<AccountDetail?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<AccountRow?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Accounts", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                Text("Tap a name to open its ledger", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(onClick = { showAddDialog = true }, shape = RoundedCornerShape(10.dp)) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add")
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = vm.accountsSearch,
            onValueChange = { vm.loadAccounts(it) },
            placeholder = { Text("Live search by account name...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))

        when {
            vm.accountsLoading -> Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            vm.accountsError.isNotBlank() -> ErrorBanner(vm.accountsError)
            vm.accounts.isEmpty() -> Box(Modifier.fillMaxWidth().padding(36.dp), contentAlignment = Alignment.Center) {
                Text("No accounts found.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            else -> Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                LazyColumn(contentPadding = PaddingValues(bottom = 84.dp)) {
                    items(vm.accounts, key = { it.accid }) { acc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.openAccountLedger(acc.accid) }
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(acc.accname, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                val meta = listOf(acc.cityname, acc.description).filter { it.isNotBlank() }.joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Text(meta, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    FormatUtils.formatINR(acc.openingAmount),
                                    fontFamily = MonoFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    color = if (acc.openingAmount < -0.004) c.crText else c.drText
                                )
                                if (abs(acc.openingAmount) >= 0.005) DrCrBadge(FormatUtils.drCrLabel(acc.openingAmount))
                            }
                            IconButton(onClick = {
                                scope.launch { editDetail = vm.getAccountDetail(acc.accid) }
                            }) { Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp)) }
                            IconButton(onClick = { deleteTarget = acc }) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AccountEditDialog(vm = vm, initial = null, onDismiss = { showAddDialog = false })
    }
    editDetail?.let { detail ->
        AccountEditDialog(vm = vm, initial = detail, onDismiss = { editDetail = null })
    }
    deleteTarget?.let { acc ->
        ConfirmDialog(
            title = "Delete Account?",
            message = "Remove \"${acc.accname}\" and its transactions from ${vm.yearname}?",
            onConfirm = { vm.deleteAccount(acc.accid) },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun AccountEditDialog(
    vm: HindAccViewModel,
    initial: AccountDetail?,
    onDismiss: () -> Unit
) {
    val isEdit = initial != null
    var name by remember { mutableStateOf(initial?.accname ?: "") }
    var city by remember { mutableStateOf(initial?.cityname ?: "") }
    var desc by remember { mutableStateOf(initial?.description ?: "") }
    var amtText by remember { mutableStateOf(initial?.amount?.takeIf { it > 0 }?.toString() ?: "") }
    var drcr by remember { mutableStateOf(initial?.drcr ?: "Dr") }
    var err by remember { mutableStateOf("") }
    var showDelConfirm by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(if (isEdit) "Edit Account" else "Add Account", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }
                ErrorBanner(err)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Account Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description / Notes") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = amtText,
                    onValueChange = { amtText = it },
                    label = { Text("Opening Balance") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DrCrSegmented(selected = drcr, lockedTo = null, onSelect = { drcr = it })
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    if (isEdit && initial != null) {
                        TextButton(onClick = { showDelConfirm = true }) {
                            Text("Delete", color = MaterialTheme.colorScheme.error)
                        }
                    } else Spacer(Modifier.width(1.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Button(onClick = {
                            vm.saveAccount(
                                mode = if (isEdit) "edit" else "add",
                                accid = initial?.accid ?: 0,
                                name = name,
                                city = city,
                                desc = desc,
                                amount = abs(amtText.toDoubleOrNull() ?: 0.0),
                                drcr = drcr,
                                onDone = onDismiss,
                                onError = { err = it }
                            )
                        }) { Text(if (isEdit) "Update" else "Save") }
                    }
                }
            }
        }
    }

    if (showDelConfirm && initial != null) {
        ConfirmDialog(
            title = "Delete Account?",
            message = "Delete \"${initial.accname}\" and all its transactions?",
            onConfirm = { vm.deleteAccount(initial.accid) { onDismiss() } },
            onDismiss = { showDelConfirm = false }
        )
    }
}
