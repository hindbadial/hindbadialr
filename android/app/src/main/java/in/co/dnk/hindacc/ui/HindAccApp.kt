package `in`.co.dnk.hindacc.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.co.dnk.hindacc.model.AppScreen
import `in`.co.dnk.hindacc.ui.components.BrandMark
import `in`.co.dnk.hindacc.ui.components.FloatingBackButton
import `in`.co.dnk.hindacc.ui.components.SettingsDialog
import `in`.co.dnk.hindacc.ui.screens.*
import `in`.co.dnk.hindacc.ui.theme.HindAccTheme

@Composable
fun HindAccApp(vm: HindAccViewModel) {
    val snackHost = remember { SnackbarHostState() }

    LaunchedEffect(vm.snackMessage) {
        vm.snackMessage?.let {
            snackHost.showSnackbar(it)
            vm.clearSnack()
        }
    }

    BackHandler(enabled = vm.screen != AppScreen.LOGIN || vm.showSettings) {
        vm.goBack()
    }

    HindAccTheme(darkTheme = vm.darkTheme, fontScale = vm.fontScale) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackHost) },
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                if (vm.screen != AppScreen.LOGIN) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .height(58.dp)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { if (vm.cmpid != null) vm.navigate(AppScreen.MENU, resetStack = true) },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BrandMark(34)
                                Column {
                                    Text("Hind Acc 10.0", fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
                                    val sub = if (vm.yearname.isNotBlank()) "${vm.cmpname} · ${vm.yearname}" else vm.cmpname
                                    Text(sub, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Row {
                                IconButton(onClick = { vm.setDark(!vm.darkTheme) }) {
                                    Icon(if (vm.darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode, contentDescription = "Toggle theme")
                                }
                                IconButton(onClick = { vm.showSettings = true }) {
                                    Icon(Icons.Default.Settings, contentDescription = "Settings")
                                }
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (vm.screen) {
                    AppScreen.LOGIN -> LoginScreen(vm)
                    AppScreen.YEARS -> YearSelectionScreen(vm)
                    AppScreen.MENU -> MainMenuScreen(vm)
                    AppScreen.ADD_VOUCHER -> AddVoucherScreen(vm)
                    AppScreen.ACCOUNTS -> AccountsScreen(vm)
                    AppScreen.REPORTS -> ReportsHubScreen(vm)
                    AppScreen.LEDGER -> LedgerScreen(vm)
                    AppScreen.RECEIVABLE -> SummaryReportScreen(vm, isReceivable = true)
                    AppScreen.PAYABLES -> SummaryReportScreen(vm, isReceivable = false)
                }

                // Floating icon-only back button pinned bottom-right on all non-login screens
                if (vm.screen != AppScreen.LOGIN) {
                    FloatingBackButton(
                        onClick = { vm.goBack() },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 16.dp)
                    )
                }
            }
        }

        if (vm.showSettings) {
            SettingsDialog(
                darkTheme = vm.darkTheme,
                fontScale = vm.fontScale,
                apiMode = vm.apiMode,
                apiUrl = vm.apiUrl,
                onDarkThemeChange = { vm.setDark(it) },
                onFontScaleChange = { vm.setScale(it) },
                onApplyConnection = { mode, url -> vm.applyConnection(mode, url) },
                onDismiss = { vm.showSettings = false }
            )
        }
    }
}
