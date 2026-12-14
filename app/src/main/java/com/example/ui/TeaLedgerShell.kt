package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.signOutUser
import com.example.data.CompanySettings
import com.example.data.CompanySettingsStore
import com.example.data.Creditor
import com.example.data.TeaItem
import com.example.data.UiState
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.CarbonCanvas
import com.example.ui.theme.CarbonEmerald
import com.example.ui.theme.ForestTeaPrimary
import com.example.ui.theme.LocalLedgerColors
import com.example.ui.theme.TeaParchmentBg
import com.example.ui.theme.ZincCanvas
import com.example.ui.theme.ZincInk
import com.example.ui.theme.studioDotGrid
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun TeaLedgerShell(
    viewModel: TeaLedgerViewModel,
    themeOption: AppThemeOption,
    onSelectTheme: (AppThemeOption) -> Unit,
    companySettings: CompanySettings,
    onUpdateCompanySettings: (CompanySettings) -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val pendingOnly by viewModel.pendingOnly.collectAsStateWithLifecycle()
    val selectedCreditorId by viewModel.selectedCreditorId.collectAsStateWithLifecycle()
    val selectedCreditorSummary by viewModel.selectedCreditorSummary.collectAsStateWithLifecycle()
    val selectedCreditorBreakdown by viewModel.selectedCreditorBreakdown.collectAsStateWithLifecycle()
    val selectedCreditorTransactions by viewModel.selectedCreditorTransactions.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingCreditor by remember { mutableStateOf<Creditor?>(null) }
    var showAddCreditorDialog by remember { mutableStateOf(false) }
    var editingTea by remember { mutableStateOf<TeaItem?>(null) }
    var showAddTeaDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showSettingsScreen by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val currentSummary = selectedCreditorSummary
    if (showSettingsScreen) {
        SettingsScreen(
            themeOption = themeOption,
            onSelectTheme = onSelectTheme,
            companySettings = companySettings,
            onUpdateCompanySettings = onUpdateCompanySettings,
            onSignOut = {
                showSettingsScreen = false
                signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
            },
            onClose = { showSettingsScreen = false }
        )
    } else if (selectedCreditorId != null && currentSummary != null) {
        val currentTeaItems = (dashboardState as? UiState.Success)?.data?.teaItems.orEmpty()
        CreditorDetailScreen(
            summary = currentSummary,
            breakdown = selectedCreditorBreakdown,
            transactions = selectedCreditorTransactions,
            teaItems = currentTeaItems,
            companySettings = companySettings,
            snackbarHostState = snackbarHostState,
            onBack = { viewModel.openCreditor(null) },
            onEditCreditor = { creditor -> editingCreditor = creditor },
            onDeleteCreditor = { id -> viewModel.deleteCreditor(id) },
            onAssignTea = { tea, bags, bagSizeKg, looseKg, ratePerKg, note ->
                viewModel.assignTea(currentSummary.id, tea, bags, bagSizeKg, looseKg, ratePerKg, note)
            },
            onRecordPayment = { amount, note ->
                viewModel.recordPayment(currentSummary.id, amount, note)
            },
            onDeleteTransaction = { tx -> viewModel.deleteTransaction(tx) }
        )
    } else {
        val ledgerColors = LocalLedgerColors.current
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .studioDotGrid(ledgerColors.gridDot)
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    StudioHeaderBar(
                        selectedTab = selectedTab,
                        companySettings = companySettings,
                        onOpenTheme = { showThemeDialog = true },
                        onOpenSettings = { showSettingsScreen = true },
                        onOpenProfile = { showProfileDialog = true }
                    )
                },
                floatingActionButton = {
                    if (useRail && (selectedTab == 0 || selectedTab == 1)) {
                        FloatingActionButton(
                            onClick = {
                                if (selectedTab == 0) showAddCreditorDialog = true
                                else showAddTeaDialog = true
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            shape = CircleShape,
                            modifier = Modifier.testTag("home_fab")
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = if (selectedTab == 0) "Add creditor" else "Add tea variety"
                            )
                        }
                    }
                }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Spacer(Modifier.height(12.dp))
                                NavigationRailItem(
                                    selected = selectedTab == 0,
                                    onClick = { selectedTab = 0 },
                                    icon = {
                                        Icon(
                                            if (selectedTab == 0) Icons.Filled.People else Icons.Outlined.People,
                                            contentDescription = null
                                        )
                                    },
                                    label = { Text(stringResource(R.string.tab_creditors)) }
                                )
                                NavigationRailItem(
                                    selected = selectedTab == 1,
                                    onClick = { selectedTab = 1 },
                                    icon = {
                                        Icon(
                                            if (selectedTab == 1) Icons.Filled.Inventory2 else Icons.Outlined.Inventory2,
                                            contentDescription = null
                                        )
                                    },
                                    label = { Text(stringResource(R.string.tab_tea_stock)) }
                                )
                                NavigationRailItem(
                                    selected = selectedTab == 2,
                                    onClick = { selectedTab = 2 },
                                    icon = {
                                        Icon(
                                            if (selectedTab == 2) Icons.Filled.Map else Icons.Outlined.Map,
                                            contentDescription = null
                                        )
                                    },
                                    label = { Text(stringResource(R.string.tab_delivery_map)) }
                                )
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (val state = dashboardState) {
                                is UiState.Loading -> {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(
                                            color = MaterialTheme.colorScheme.primary,
                                            strokeWidth = 2.5.dp
                                        )
                                    }
                                }
                                is UiState.Error -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = state.message,
                                            color = ledgerColors.due,
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                    }
                                }
                                is UiState.Success -> {
                                    AnimatedContent(
                                        targetState = selectedTab,
                                        transitionSpec = {
                                            fadeIn(tween(180)) togetherWith fadeOut(tween(150))
                                        },
                                        label = "tab_transition"
                                    ) { tab ->
                                        when (tab) {
                                            0 -> CreditorsTab(
                                                dashboard = state.data,
                                                searchQuery = searchQuery,
                                                pendingOnly = pendingOnly,
                                                onSearchChange = viewModel::setSearchQuery,
                                                onTogglePendingOnly = viewModel::togglePendingOnly,
                                                onOpenCreditor = viewModel::openCreditor
                                            )
                                            1 -> TeaStockTab(
                                                dashboard = state.data,
                                                onRestockTea = viewModel::restockTea,
                                                onEditTea = { tea -> editingTea = tea }
                                            )
                                            else -> CreditorMapTab(
                                                dashboard = state.data,
                                                onOpenCreditor = viewModel::openCreditor
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!useRail) {
                        FloatingStudioDock(
                            selectedTab = selectedTab,
                            onSelectTab = { selectedTab = it },
                            showAddAction = selectedTab == 0 || selectedTab == 1,
                            addContentDescription = if (selectedTab == 0) "Add creditor" else "Add tea variety",
                            onAddClick = {
                                if (selectedTab == 0) showAddCreditorDialog = true
                                else showAddTeaDialog = true
                            },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }

    if (showAddCreditorDialog || editingCreditor != null) {
        val target = editingCreditor
        AddOrEditCreditorDialog(
            initial = target,
            onDismiss = {
                showAddCreditorDialog = false
                editingCreditor = null
            },
            onConfirm = { name, phone, address, lat, lng, label ->
                viewModel.saveCreditor(
                    creditorId = target?.id,
                    name = name,
                    phone = phone,
                    address = address,
                    latitude = lat,
                    longitude = lng,
                    locationLabel = label
                )
                showAddCreditorDialog = false
                editingCreditor = null
            }
        )
    }

    if (showAddTeaDialog || editingTea != null) {
        val target = editingTea
        AddOrEditTeaDialog(
            initial = target,
            onDismiss = {
                showAddTeaDialog = false
                editingTea = null
            },
            onConfirm = { name, grade, stockKg, ratePerKg, bagSizeKg ->
                viewModel.saveTeaItem(
                    teaItemId = target?.id,
                    name = name,
                    grade = grade,
                    stockKg = stockKg,
                    ratePerKg = ratePerKg,
                    bagSizeKg = bagSizeKg
                )
                showAddTeaDialog = false
                editingTea = null
            }
        )
    }

    if (showThemeDialog) {
        ThemePickerDialog(
            currentTheme = themeOption,
            onSelect = { selected ->
                onSelectTheme(selected)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showProfileDialog) {
        val user = Firebase.auth.currentUser
        val dueColor = LocalLedgerColors.current.due
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Account") },
            text = {
                Column {
                    Text(user?.displayName ?: "Signed-in Merchant", style = MaterialTheme.typography.titleMedium)
                    user?.email?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showProfileDialog = false
                        signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
                    },
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = dueColor)
                    Text(" ${stringResource(R.string.sign_out)}", color = dueColor)
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun StudioHeaderBar(
    selectedTab: Int,
    companySettings: CompanySettings,
    onOpenTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val ledgerColors = LocalLedgerColors.current
    val logoBitmap = remember(companySettings.logoPath) {
        CompanySettingsStore.loadLogoBitmap(companySettings.logoPath)
    }
    val sectionLabel = when (selectedTab) {
        0 -> stringResource(R.string.tab_creditors)
        1 -> "Stock"
        else -> "Map"
    }
    val userInitial = Firebase.auth.currentUser?.displayName
        ?.trim()
        ?.firstOrNull()
        ?.uppercaseChar()
        ?.toString() ?: "C"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.94f))
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (logoBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Image(
                            bitmap = logoBitmap.asImageBitmap(),
                            contentDescription = companySettings.effectiveCompanyName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(ledgerColors.accent)
                    )
                }

                Text(
                    text = companySettings.effectiveCompanyName,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = sectionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onOpenTheme,
                    modifier = Modifier.testTag("theme_switcher_button")
                ) {
                    Icon(
                        Icons.Default.Palette,
                        contentDescription = "Change app theme",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("open_settings_button")
                ) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Company & receipt settings",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Surface(
                    onClick = onOpenProfile,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(38.dp)
                        .minimumInteractiveComponentSize()
                        .testTag("account_profile_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = userInitial,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun FloatingStudioDock(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    showAddAction: Boolean,
    addContentDescription: String,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockTabItem(
                    selected = selectedTab == 0,
                    label = stringResource(R.string.tab_creditors),
                    selectedIcon = Icons.Filled.People,
                    unselectedIcon = Icons.Outlined.People,
                    onClick = { onSelectTab(0) },
                    modifier = Modifier.testTag("nav_tab_creditors")
                )
                DockTabItem(
                    selected = selectedTab == 1,
                    label = "Stock",
                    selectedIcon = Icons.Filled.Inventory2,
                    unselectedIcon = Icons.Outlined.Inventory2,
                    onClick = { onSelectTab(1) },
                    modifier = Modifier.testTag("nav_tab_tea_stock")
                )
                DockTabItem(
                    selected = selectedTab == 2,
                    label = "Map",
                    selectedIcon = Icons.Filled.Map,
                    unselectedIcon = Icons.Outlined.Map,
                    onClick = { onSelectTab(2) },
                    modifier = Modifier.testTag("nav_tab_delivery_map")
                )
            }
        }

        if (showAddAction) {
            Surface(
                onClick = onAddClick,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(52.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("home_fab")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = addContentDescription,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DockTabItem(
    selected: Boolean,
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = tween(180),
        label = "dock_pill_bg"
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "dock_pill_fg"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = pillColor,
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ThemePickerDialog(
    currentTheme: AppThemeOption,
    onSelect: (AppThemeOption) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Choose Theme") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AppThemeOption.entries.forEach { option ->
                    val isSelected = option == currentTheme
                    val (bgSwatch, accentSwatch) = when (option) {
                        AppThemeOption.NORMAL -> ZincCanvas to ZincInk
                        AppThemeOption.DARK -> CarbonCanvas to CarbonEmerald
                        AppThemeOption.ADVANCE -> TeaParchmentBg to ForestTeaPrimary
                    }
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_option_${option.name.lowercase()}")
                            .clickable { onSelect(option) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(bgSwatch)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clip(CircleShape)
                                        .background(accentSwatch)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(option.displayName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    option.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
