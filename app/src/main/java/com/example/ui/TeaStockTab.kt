package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.TeaItem
import com.example.ui.components.AnimatedMetricBar
import com.example.ui.components.AnimatedNumericText
import com.example.ui.components.GenjutsuButton
import com.example.ui.components.TactileBentoCard
import com.example.ui.theme.LocalLedgerColors
import com.example.ui.theme.TabularAmountStyle
import com.example.util.formatCompactNumber
import com.example.util.formatKg
import com.example.util.formatNepaliRupees

@Composable
fun TeaStockTab(
    dashboard: LedgerDashboardData,
    onRestockTea: (teaItemId: String, addedKg: Double) -> Unit,
    onEditTea: (TeaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var restockTarget by remember { mutableStateOf<TeaItem?>(null) }
    val ledgerColors = LocalLedgerColors.current
    val totalInventoryValue = dashboard.teaItems.sumOf { it.stockKg * it.defaultRatePerKg }
    val lowStockCount = dashboard.teaItems.count { it.stockKg <= it.defaultBagSizeKg }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(12.dp))

            // Split Bento Warehouse Header with animated numeric KPIs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1.25f)
                        .fillMaxHeight(),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "WAREHOUSE STOCK",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.72f)
                        )
                        Spacer(Modifier.height(6.dp))
                        AnimatedNumericText(
                            targetValue = dashboard.totalStockKg,
                            formatter = ::formatKg,
                            style = TabularAmountStyle.copy(fontSize = 23.sp),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "${dashboard.teaItems.size} varieties active",
                            style = MaterialTheme.typography.labelSmall,
                            color = ledgerColors.settled
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "STOCK VALUE",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        AnimatedNumericText(
                            targetValue = totalInventoryValue,
                            formatter = ::formatNepaliRupees,
                            style = TabularAmountStyle.copy(fontSize = 17.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (lowStockCount > 0) "$lowStockCount low alert" else "Levels healthy",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lowStockCount > 0) ledgerColors.lowStock else ledgerColors.settled
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            if (dashboard.teaItems.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 88.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(28.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Inventory2,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            Text(stringResource(R.string.no_tea_title), style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                stringResource(R.string.no_tea_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 104.dp)
                ) {
                    items(dashboard.teaItems, key = { it.id }) { tea ->
                        TeaStockCard(
                            tea = tea,
                            onRestockClick = { restockTarget = tea },
                            onEditClick = { onEditTea(tea) },
                            modifier = Modifier.animateItem()
                        )
                    }
                }
            }
        }
    }

    restockTarget?.let { tea ->
        RestockTeaDialog(
            tea = tea,
            onDismiss = { restockTarget = null },
            onConfirm = { addedKg ->
                onRestockTea(tea.id, addedKg)
                restockTarget = null
            }
        )
    }
}

@Composable
private fun TeaStockCard(
    tea: TeaItem,
    onRestockClick: () -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isLowStock = tea.stockKg <= tea.defaultBagSizeKg
    val approxBags = if (tea.defaultBagSizeKg > 0.0) tea.stockKg / tea.defaultBagSizeKg else 0.0
    val stockFill = (approxBags / 6.0).toFloat().coerceIn(0.05f, 1f)
    val ledgerColors = LocalLedgerColors.current

    TactileBentoCard(
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .testTag("tea_card_${tea.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = tea.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = tea.grade,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "${formatNepaliRupees(tea.defaultRatePerKg)} / kg  •  ${formatCompactNumber(tea.defaultBagSizeKg)} kg/bag",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatKg(tea.stockKg),
                        style = TabularAmountStyle.copy(fontSize = 18.sp),
                        color = if (isLowStock) ledgerColors.lowStock else ledgerColors.settled
                    )
                    Text(
                        text = "~${formatCompactNumber(approxBags)} bags",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            AnimatedMetricBar(
                progress = stockFill,
                fillColor = if (isLowStock) ledgerColors.lowStock else ledgerColors.settled,
                height = 4.dp
            )

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isLowStock) "Low stock — restock soon" else "In warehouse",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLowStock) ledgerColors.lowStock else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GenjutsuButton(
                        onClick = onEditClick,
                        primary = false,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("edit_tea_${tea.id}")
                    ) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit ${tea.name}",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Edit")
                    }
                    GenjutsuButton(
                        onClick = onRestockClick,
                        primary = true,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("restock_tea_${tea.id}")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Restock")
                    }
                }
            }
        }
    }
}
