package `in`.co.dnk.hindacc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import `in`.co.dnk.hindacc.model.AccountRow
import `in`.co.dnk.hindacc.model.ApiMode
import `in`.co.dnk.hindacc.model.AppFontScale
import `in`.co.dnk.hindacc.ui.theme.LocalHindColors
import `in`.co.dnk.hindacc.ui.theme.MonoFont
import `in`.co.dnk.hindacc.util.FormatUtils

@Composable
fun BrandMark(sizeDp: Int = 36) {
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp * 0.28f).dp))
            .background(Brush.linearGradient(listOf(Color(0xFF1D4ED8), Color(0xFF0F766E)))),
        contentAlignment = Alignment.Center
    ) {
        Text("HA", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (sizeDp * 0.39f).sp)
    }
}

@Composable
fun DrCrBadge(label: String) {
    val c = LocalHindColors.current
    val isCr = label == "Cr"
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isCr) c.crBg else c.drBg)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isCr) c.crText else c.drText,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
    }
}

@Composable
fun DrCrSegmented(
    selected: String,
    lockedTo: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = LocalHindColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf("Dr", "Cr").forEach { side ->
            val enabled = lockedTo == null || lockedTo == side
            val active = selected == side
            val bg = when {
                active && side == "Dr" -> c.drBg
                active && side == "Cr" -> c.crBg
                else -> Color.Transparent
            }
            val fg = when {
                !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                active && side == "Dr" -> c.drText
                active && side == "Cr" -> c.crText
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(bg)
                    .clickable(enabled = enabled) { onSelect(side) },
                contentAlignment = Alignment.Center
            ) {
                Text(side, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun ErrorBanner(message: String) {
    if (message.isBlank()) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f))
            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
        Text(message, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
    }
}

@Composable
fun ModuleCard(
    title: String,
    description: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 1.dp,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(2.dp))
                Text(description, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun FloatingBackButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = MaterialTheme.colorScheme.onBackground,
        contentColor = MaterialTheme.colorScheme.background,
        modifier = modifier.size(52.dp)
    ) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
    }
}

@Composable
fun FloatingPdfButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = Color(0xFFBE123C),
        contentColor = Color.White,
        modifier = modifier.size(52.dp)
    ) {
        Icon(Icons.Default.Download, contentDescription = "Export A4 PDF")
    }
}

@Composable
fun ClosingBalancePill(amount: Double, modifier: Modifier = Modifier) {
    val c = LocalHindColors.current
    val isCr = amount < -0.004
    Surface(
        modifier = modifier.heightIn(min = 48.dp),
        shape = CircleShape,
        color = if (isCr) c.crBg else c.drBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, (if (isCr) c.crText else c.drText).copy(alpha = 0.25f)),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Closing", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (isCr) c.crText else c.drText)
            Text(
                FormatUtils.formatINR(amount, true),
                fontFamily = MonoFont,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (isCr) c.crText else c.drText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FyDatePickerDialog(
    initialIso: String,
    fyStartIso: String,
    onDismiss: () -> Unit,
    onSelected: (String) -> Unit
) {
    val minMillis = remember(fyStartIso) { FormatUtils.isoToMillis(fyStartIso) ?: 0L }
    val initMillis = remember(initialIso, minMillis) {
        val m = FormatUtils.isoToMillis(initialIso) ?: minMillis
        maxOf(m, minMillis)
    }
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= minMillis
        }
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                pickerState.selectedDateMillis?.let { onSelected(FormatUtils.millisToIso(it)) }
                onDismiss()
            }) { Text("OK") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    ) {
        DatePicker(state = pickerState)
    }
}

@Composable
fun AccountPickerDialog(
    accounts: List<AccountRow>,
    onSelect: (AccountRow) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(accounts, query) {
        val q = query.trim().lowercase()
        accounts.filter { q.isEmpty() || it.accname.lowercase().contains(q) || it.cityname.lowercase().contains(q) }
    }
    Dialog(onDismissRequest = onDismiss) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Select Account", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search account...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    )
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        items(filtered, key = { it.accid }) { acc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelect(acc)
                                        onDismiss()
                                    }
                                    .padding(vertical = 12.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(acc.accname, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (acc.cityname.isNotBlank() || acc.description.isNotBlank()) {
                                        Text(
                                            listOf(acc.cityname, acc.description).filter { it.isNotBlank() }.joinToString(" · "),
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    darkTheme: Boolean,
    fontScale: AppFontScale,
    apiMode: ApiMode,
    apiUrl: String,
    onDarkThemeChange: (Boolean) -> Unit,
    onFontScaleChange: (AppFontScale) -> Unit,
    onApplyConnection: (ApiMode, String) -> Unit,
    onDismiss: () -> Unit
) {
    var draftMode by remember { mutableStateOf(apiMode) }
    var draftUrl by remember { mutableStateOf(apiUrl) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Display & Connection", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close") }
                }

                Text("Theme", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(selected = !darkTheme, onClick = { onDarkThemeChange(false) }, label = { Text("Light") }, modifier = Modifier.weight(1f))
                    FilterChip(selected = darkTheme, onClick = { onDarkThemeChange(true) }, label = { Text("Dark") }, modifier = Modifier.weight(1f))
                }

                Text("Text Size", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    AppFontScale.entries.forEach { s ->
                        FilterChip(
                            selected = fontScale == s,
                            onClick = { onFontScaleChange(s) },
                            label = { Text(s.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Text("Backend Mode", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(selected = draftMode == ApiMode.PREVIEW, onClick = { draftMode = ApiMode.PREVIEW }, label = { Text("Preview") }, modifier = Modifier.weight(1f))
                    FilterChip(selected = draftMode == ApiMode.LIVE, onClick = { draftMode = ApiMode.LIVE }, label = { Text("Live API") }, modifier = Modifier.weight(1f))
                }

                if (draftMode == ApiMode.LIVE) {
                    OutlinedTextField(
                        value = draftUrl,
                        onValueChange = { draftUrl = it },
                        label = { Text("PHP API Endpoint") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss) { Text("Close") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        onApplyConnection(draftMode, draftUrl)
                        onDismiss()
                    }) { Text("Apply") }
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String = "Delete",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onConfirm()
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) { Text(confirmText) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
