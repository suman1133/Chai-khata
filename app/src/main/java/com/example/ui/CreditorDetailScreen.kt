package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CompanySettings
import com.example.data.Creditor
import com.example.data.CreditorSummary
import com.example.data.LedgerTransaction
import com.example.data.TeaBreakdown
import com.example.data.TeaItem
import com.example.data.TransactionType
import com.example.ui.theme.LocalLedgerColors
import com.example.ui.theme.TabularAmountStyle
import com.example.ui.theme.studioDotGrid
import com.example.util.LedgerExporter
import com.example.util.formatCompactNumber
import com.example.util.formatKg
import com.example.util.formatNepaliRupees
import com.example.util.formatTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreditorDetailScreen(
    summary: CreditorSummary,
    breakdown: List<TeaBreakdown>,
    transactions: List<LedgerTransaction>,
    teaItems: List<TeaItem>,
    companySettings: CompanySettings = CompanySettings(),
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onEditCreditor: (Creditor) -> Unit,
    onDeleteCreditor: (String) -> Unit,
    onAssignTea: (teaItem: TeaItem, bags: Double, bagSizeKg: Double, looseKg: Double, ratePerKg: Double, note: String) -> Unit,
    onRecordPayment: (amount: Double, note: String) -> Unit,
    onDeleteTransaction: (LedgerTransaction) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val ledgerColors = LocalLedgerColors.current
    var showAssignDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var showDeleteCreditorConfirm by remember { mutableStateOf(false) }
    var txPendingDelete by remember { mutableStateOf<LedgerTransaction?>(null) }

    val hasDue = summary.balanceDue > 0.01

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .studioDotGrid(ledgerColors.gridDot)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Text(
                                text = summary.name,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1
                            )
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("detail_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        },
                        actions = {
                            if (summary.creditor.hasLocation) {
                                IconButton(
                                    onClick = {
                                        val lat = summary.creditor.latitude!!
                                        val lng = summary.creditor.longitude!!
                                        LedgerExporter.launchGoogleMapsNavigation(context, lat, lng, summary.name)
                                    },
                                    modifier = Modifier.testTag("detail_navigate_button")
                                ) {
                                    Icon(Icons.Default.Directions, contentDescription = "Navigate to creditor")
                                }
                            }
                            IconButton(
                                onClick = { onEditCreditor(summary.creditor) },
                                modifier = Modifier.testTag("detail_edit_creditor_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit creditor")
                            }
                            IconButton(
                                onClick = { showDeleteCreditorConfirm = true },
                                modifier = Modifier.testTag("detail_delete_creditor_button")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete creditor")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.94f)
                        )
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 36.dp)
                ) {
                    // 21st.dev Editorial Ledger Bento Card
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                val meta = listOfNotNull(
                                    summary.phone.takeIf { it.isNotBlank() },
                                    summary.address.takeIf { it.isNotBlank() }
                                ).joinToString(" • ")
                                if (meta.isNotBlank()) {
                                    Text(
                                        text = meta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                }
                                if (summary.creditor.hasLocation) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = ledgerColors.accent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = summary.creditor.locationLabel?.takeIf { it.isNotBlank() }
                                                ?: "Shop pinned (${String.format("%.4f", summary.creditor.latitude)}, ${String.format("%.4f", summary.creditor.longitude)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ledgerColors.accent
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "MONEY TO BE RECEIVED",
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Surface(
                                        color = if (hasDue) ledgerColors.dueContainer else ledgerColors.settledContainer,
                                        shape = MaterialTheme.shapes.small
                                    ) {
                                        Text(
                                            text = if (hasDue) "Pending" else "Settled",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (hasDue) ledgerColors.due else ledgerColors.settled,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = formatNepaliRupees(summary.balanceDue),
                                    style = TabularAmountStyle.copy(fontSize = 28.sp),
                                    color = if (hasDue) ledgerColors.due else ledgerColors.settled
                                )

                                Spacer(Modifier.height(14.dp))

                                // 3-Cell Hairline Bento Stat Strip
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        StatColumn(label = "TEA ASSIGNED", value = formatKg(summary.totalAssignedKg))
                                        StatColumn(label = "TOTAL BILLED", value = formatNepaliRupees(summary.totalBilledAmount))
                                        StatColumn(label = "RECEIVED", value = formatNepaliRupees(summary.totalPaidAmount))
                                    }
                                }
                            }
                        }
                    }

                    // Primary Actions: Assign Tea & Receive Cash
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { showAssignDialog = true },
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("assign_tea_button")
                            ) {
                                Icon(Icons.Default.LocalCafe, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_assign_tea))
                            }
                            OutlinedButton(
                                onClick = { showPaymentDialog = true },
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("receive_cash_button")
                            ) {
                                Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_receive_cash))
                            }
                        }
                    }

                    // Share & Export Dock: WhatsApp, PDF, CSV
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    LedgerExporter.shareWhatsAppReminder(context, summary, breakdown, companySettings)
                                },
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("share_whatsapp_button"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.action_whatsapp), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    LedgerExporter.shareCreditorStatementPdf(
                                        context,
                                        summary,
                                        breakdown,
                                        transactions,
                                        companySettings
                                    )
                                },
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_pdf_button"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.action_pdf), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    LedgerExporter.shareCreditorCsv(context, summary, transactions, companySettings)
                                },
                                shape = MaterialTheme.shapes.medium,
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("export_csv_button"),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Icon(Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(R.string.action_csv), maxLines = 1)
                            }
                        }
                    }

                    // Assigned Tea Breakdown Card
                    if (breakdown.isNotEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = "ASSIGNED TEA BREAKDOWN",
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    breakdown.forEachIndexed { idx, item ->
                                        if (idx > 0) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(item.teaName, style = MaterialTheme.typography.bodyMedium)
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text(
                                                    text = formatKg(item.totalKg),
                                                    style = TabularAmountStyle.copy(fontSize = 14.sp),
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = formatNepaliRupees(item.totalAmount),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "LEDGER HISTORY",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (transactions.isEmpty()) {
                        item {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "No entries yet. Tap Assign Tea to record tea delivered on credit.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(transactions, key = { it.id }) { tx ->
                            TransactionRowCard(
                                tx = tx,
                                onDeleteClick = { txPendingDelete = tx }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAssignDialog) {
        AssignTeaDialog(
            teaItems = teaItems,
            onDismiss = { showAssignDialog = false },
            onConfirm = { tea, bags, bagSizeKg, looseKg, ratePerKg, note ->
                onAssignTea(tea, bags, bagSizeKg, looseKg, ratePerKg, note)
                showAssignDialog = false
            }
        )
    }

    if (showPaymentDialog) {
        RecordPaymentDialog(
            suggestedAmount = summary.balanceDue,
            onDismiss = { showPaymentDialog = false },
            onConfirm = { amount, note ->
                onRecordPayment(amount, note)
                showPaymentDialog = false
            }
        )
    }

    if (showDeleteCreditorConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteCreditorConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete ${summary.name}?") },
            text = { Text("This removes the creditor and all of their ledger entries.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteCreditorConfirm = false
                        onDeleteCreditor(summary.id)
                    }
                ) {
                    Text("Delete", color = ledgerColors.due)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCreditorConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    txPendingDelete?.let { tx ->
        val isAssign = tx.transactionType == TransactionType.ASSIGN_TEA
        AlertDialog(
            onDismissRequest = { txPendingDelete = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Delete Ledger Entry?") },
            text = {
                Text(
                    if (isAssign) {
                        "Deleting this entry will restore ${formatKg(tx.quantityKg)} of ${tx.teaNameSnapshot} back to your warehouse stock."
                    } else {
                        "Remove this ${formatNepaliRupees(tx.amount)} payment record?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(tx)
                        txPendingDelete = null
                    }
                ) {
                    Text("Delete", color = ledgerColors.due)
                }
            },
            dismissButton = {
                TextButton(onClick = { txPendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun StatColumn(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.6.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = TabularAmountStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun TransactionRowCard(
    tx: LedgerTransaction,
    onDeleteClick: () -> Unit
) {
    val isAssign = tx.transactionType == TransactionType.ASSIGN_TEA
    val ledgerColors = LocalLedgerColors.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tx_card_${tx.id}"),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (isAssign) ledgerColors.due else ledgerColors.settled)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAssign) "${tx.teaNameSnapshot} • ${formatKg(tx.quantityKg)}" else "Payment Received",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (isAssign) {
                        val bagPart = if (tx.bags > 0) {
                            "${formatCompactNumber(tx.bags)} bags × ${formatCompactNumber(tx.bagSizeKg)}kg"
                        } else ""
                        val loosePart = if (tx.looseKg > 0) "${formatCompactNumber(tx.looseKg)}kg loose" else ""
                        val qtyDetail = listOf(bagPart, loosePart).filter { it.isNotEmpty() }.joinToString(" + ")
                        Text(
                            text = buildString {
                                if (qtyDetail.isNotEmpty()) append("$qtyDetail • ")
                                append("@ ${formatNepaliRupees(tx.ratePerKg)}/kg")
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (tx.note.isNotBlank()) {
                        Text(
                            text = tx.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = ledgerColors.accent
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = formatTimestamp(tx.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (isAssign) ledgerColors.dueContainer else ledgerColors.settledContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = (if (isAssign) "+ " else "- ") + formatNepaliRupees(tx.amount),
                        style = TabularAmountStyle.copy(fontSize = 13.sp),
                        color = if (isAssign) ledgerColors.due else ledgerColors.settled,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.testTag("delete_tx_${tx.id}")
                ) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = "Delete ledger entry",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
