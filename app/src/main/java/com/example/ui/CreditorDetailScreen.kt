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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import com.example.R
import com.example.data.CompanySettings
import com.example.data.Creditor
import com.example.data.CreditorSummary
import com.example.data.LedgerTransaction
import com.example.data.TeaBreakdown
import com.example.data.TeaItem
import com.example.data.TransactionType
import com.example.ui.components.AnimatedNumericText
import com.example.ui.components.GenjutsuButton
import com.example.ui.components.GenjutsuIconButton
import com.example.ui.components.GenjutsuModalCard
import com.example.ui.components.StatusDotBadge
import com.example.ui.components.TactileBentoCard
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
                            GenjutsuIconButton(
                                onClick = onBack,
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .testTag("detail_back_button")
                            )
                        },
                        actions = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(end = 10.dp)
                            ) {
                                if (summary.creditor.hasLocation) {
                                    GenjutsuIconButton(
                                        onClick = {
                                            val lat = summary.creditor.latitude!!
                                            val lng = summary.creditor.longitude!!
                                            LedgerExporter.launchGoogleMapsNavigation(context, lat, lng, summary.name)
                                        },
                                        icon = Icons.Default.Directions,
                                        contentDescription = "Navigate to creditor",
                                        modifier = Modifier.testTag("detail_navigate_button")
                                    )
                                }
                                GenjutsuIconButton(
                                    onClick = { onEditCreditor(summary.creditor) },
                                    icon = Icons.Default.Edit,
                                    contentDescription = "Edit creditor",
                                    modifier = Modifier.testTag("detail_edit_creditor_button")
                                )
                                GenjutsuIconButton(
                                    onClick = { showDeleteCreditorConfirm = true },
                                    icon = Icons.Default.Delete,
                                    contentDescription = "Delete creditor",
                                    contentColor = ledgerColors.due,
                                    modifier = Modifier.testTag("detail_delete_creditor_button")
                                )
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
                    // High-Contrast Inverted Ink Ledger Statement Card
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.large,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            color = MaterialTheme.colorScheme.primary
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
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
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
                                            tint = ledgerColors.settled,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = summary.creditor.locationLabel?.takeIf { it.isNotBlank() }
                                                ?: "Shop pinned (${String.format(Locale.US, "%.4f", summary.creditor.latitude)}, ${String.format(Locale.US, "%.4f", summary.creditor.longitude)})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ledgerColors.settled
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
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                                    )
                                    StatusDotBadge(
                                        label = if (hasDue) "Pending" else "Settled",
                                        color = if (hasDue) ledgerColors.due else ledgerColors.settled,
                                        containerColor = if (hasDue) ledgerColors.dueContainer else ledgerColors.settledContainer
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                AnimatedNumericText(
                                    targetValue = summary.balanceDue,
                                    formatter = ::formatNepaliRupees,
                                    style = TabularAmountStyle.copy(fontSize = 28.sp),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )

                                Spacer(Modifier.height(14.dp))

                                // 3-Cell Inner Bento Stat Strip
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.1f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        StatColumn(
                                            label = "TEA ASSIGNED",
                                            value = formatKg(summary.totalAssignedKg),
                                            labelColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                                            valueColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                        StatColumn(
                                            label = "TOTAL BILLED",
                                            value = formatNepaliRupees(summary.totalBilledAmount),
                                            labelColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                                            valueColor = MaterialTheme.colorScheme.onPrimary
                                        )
                                        StatColumn(
                                            label = "RECEIVED",
                                            value = formatNepaliRupees(summary.totalPaidAmount),
                                            labelColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
                                            valueColor = ledgerColors.settled
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Primary Actions: Assign Tea & Receive Cash with Genjutsu keycap physics
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GenjutsuButton(
                                onClick = { showAssignDialog = true },
                                primary = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("assign_tea_button")
                            ) {
                                Icon(Icons.Default.LocalCafe, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.action_assign_tea))
                            }
                            GenjutsuButton(
                                onClick = { showPaymentDialog = true },
                                primary = false,
                                modifier = Modifier
                                    .weight(1f)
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
                            GenjutsuButton(
                                onClick = {
                                    LedgerExporter.shareWhatsAppReminder(context, summary, breakdown, companySettings)
                                },
                                primary = false,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("share_whatsapp_button")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    stringResource(R.string.action_whatsapp),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            GenjutsuButton(
                                onClick = {
                                    LedgerExporter.shareCreditorStatementPdf(
                                        context,
                                        summary,
                                        breakdown,
                                        transactions,
                                        companySettings
                                    )
                                },
                                primary = false,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_pdf_button")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    stringResource(R.string.action_pdf),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            GenjutsuButton(
                                onClick = {
                                    LedgerExporter.shareCreditorCsv(context, summary, transactions, companySettings)
                                },
                                primary = false,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("export_csv_button")
                            ) {
                                Icon(Icons.Default.TableView, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    stringResource(R.string.action_csv),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Assigned Tea Breakdown Card
                    if (breakdown.isNotEmpty()) {
                        item {
                            TactileBentoCard(
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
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
                                onDeleteClick = { txPendingDelete = tx },
                                modifier = Modifier.animateItem()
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
        GenjutsuModalCard(
            title = "Delete ${summary.name}?",
            subtitle = "This action cannot be undone",
            onDismiss = { showDeleteCreditorConfirm = false },
            scrollable = false,
            footer = {
                GenjutsuButton(
                    onClick = { showDeleteCreditorConfirm = false },
                    primary = false,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                GenjutsuButton(
                    onClick = {
                        showDeleteCreditorConfirm = false
                        onDeleteCreditor(summary.id)
                    },
                    containerColor = ledgerColors.due,
                    contentColor = Color.White,
                    borderColor = ledgerColors.due,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Delete")
                }
            }
        ) {
            Text(
                text = "This permanently removes the creditor and all of their ledger entries.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    txPendingDelete?.let { tx ->
        val isAssign = tx.transactionType == TransactionType.ASSIGN_TEA
        GenjutsuModalCard(
            title = "Delete Ledger Entry?",
            subtitle = if (isAssign) "Warehouse stock will be restored" else "Payment record removal",
            onDismiss = { txPendingDelete = null },
            scrollable = false,
            footer = {
                GenjutsuButton(
                    onClick = { txPendingDelete = null },
                    primary = false,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                GenjutsuButton(
                    onClick = {
                        onDeleteTransaction(tx)
                        txPendingDelete = null
                    },
                    containerColor = ledgerColors.due,
                    contentColor = Color.White,
                    borderColor = ledgerColors.due,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Delete")
                }
            }
        ) {
            Text(
                text = if (isAssign) {
                    "Deleting this entry will restore ${formatKg(tx.quantityKg)} of ${tx.teaNameSnapshot} back to your warehouse stock."
                } else {
                    "Remove this ${formatNepaliRupees(tx.amount)} payment record?"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatColumn(
    label: String,
    value: String,
    labelColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.6.sp),
            color = labelColor
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = TabularAmountStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            color = valueColor
        )
    }
}

@Composable
private fun TransactionRowCard(
    tx: LedgerTransaction,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isAssign = tx.transactionType == TransactionType.ASSIGN_TEA
    val ledgerColors = LocalLedgerColors.current
    TactileBentoCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tx_card_${tx.id}"),
        shape = MaterialTheme.shapes.medium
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

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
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
                GenjutsuIconButton(
                    onClick = onDeleteClick,
                    icon = Icons.Default.DeleteOutline,
                    contentDescription = "Delete ledger entry",
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("delete_tx_${tx.id}")
                )
            }
        }
    }
}
