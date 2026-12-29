package `in`.co.dnk.hindacc.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.co.dnk.hindacc.model.AppScreen
import `in`.co.dnk.hindacc.ui.HindAccViewModel
import `in`.co.dnk.hindacc.ui.components.DrCrBadge
import `in`.co.dnk.hindacc.ui.components.ModuleCard
import `in`.co.dnk.hindacc.ui.theme.LocalHindColors
import `in`.co.dnk.hindacc.ui.theme.MonoFont
import `in`.co.dnk.hindacc.util.FormatUtils

@Composable
fun YearSelectionScreen(vm: HindAccViewModel) {
    val c = LocalHindColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Select Financial Year", fontWeight = FontWeight.Bold, fontSize = 22.sp)
                Text("${vm.cmpname} · ${vm.availableYears.size} matching year(s)", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = { vm.logout() }) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sign Out")
            }
        }
        Spacer(Modifier.height(4.dp))
        vm.availableYears.forEach { yr ->
            ModuleCard(
                title = yr.yearname.ifBlank { "Year #${yr.cmpid}" },
                description = "Starts ${FormatUtils.formatDateDisplay(yr.fystart)} · Company ID ${yr.cmpid}",
                icon = Icons.Default.CalendarMonth,
                iconBg = c.indigoBg,
                iconTint = c.indigoText,
                onClick = { vm.selectYear(yr) }
            )
        }
    }
}

@Composable
fun MainMenuScreen(vm: HindAccViewModel) {
    val c = LocalHindColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .padding(bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column {
            Text(vm.cmpname, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Text(
                "${vm.yearname} · Starts ${FormatUtils.formatDateDisplay(vm.fystart)}",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (vm.availableYears.size > 1) {
                OutlinedButton(onClick = { vm.navigate(AppScreen.YEARS) }) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Switch Year")
                }
            }
            OutlinedButton(onClick = { vm.logout() }) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Logout")
            }
        }

        // Clickable Receivable / Payables summary cards
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { vm.navigate(AppScreen.RECEIVABLE) }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Receivable", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        DrCrBadge("Dr")
                    }
                    Text(
                        vm.kpiReceivable?.let { FormatUtils.formatINR(it) } ?: "—",
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = c.drText
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).clickable { vm.navigate(AppScreen.PAYABLES) }
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Payables", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        DrCrBadge("Cr")
                    }
                    Text(
                        vm.kpiPayable?.let { FormatUtils.formatINR(it) } ?: "—",
                        fontFamily = MonoFont,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = c.crText
                    )
                }
            }
        }

        // Three main cards
        ModuleCard(
            title = "Add Voucher",
            description = "Record Adjustment, Cash, Bank, Sale, or Purchase entries.",
            icon = Icons.Default.AddCircle,
            iconBg = c.indigoBg,
            iconTint = c.indigoText,
            onClick = { vm.navigate(AppScreen.ADD_VOUCHER) }
        )
        ModuleCard(
            title = "Accounts",
            description = "Search, create, edit, or delete party ledgers and opening balances.",
            icon = Icons.Default.Groups,
            iconBg = c.emeraldBg,
            iconTint = c.emeraldText,
            onClick = { vm.navigate(AppScreen.ACCOUNTS) }
        )
        ModuleCard(
            title = "Financial Reports",
            description = "Account Ledger with A4 PDF export, Receivable, and Payables.",
            icon = Icons.Default.BarChart,
            iconBg = c.amberBg,
            iconTint = c.amberText,
            onClick = { vm.navigate(AppScreen.REPORTS) }
        )
    }
}
