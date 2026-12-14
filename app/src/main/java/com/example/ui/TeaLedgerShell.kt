package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.ui.components.DockDestination
import com.example.ui.components.GenjutsuButton
import com.example.ui.components.GenjutsuFloatingDock
import com.example.ui.components.GenjutsuIconButton
import com.example.ui.components.GenjutsuModalCard
import com.example.ui.components.TactileBentoCard
import com.example.ui.components.springPressScale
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

private enum class ShellDestination {
    HOME,
    DETAIL,
    SETTINGS
}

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
    val haptic = LocalHapticFeedback.current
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
    val activeDestination = when {
        showSettingsScreen -> ShellDestination.SETTINGS
        selectedCreditorId != null && currentSummary != null -> ShellDestination.DETAIL
        else -> ShellDestination.HOME
    }

    AnimatedContent(
        targetState = activeDestination,
        transitionSpec = {
            when {
                targetState == ShellDestination.SETTINGS -> {
                    (slideInVertically(
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                    ) { it / 6 } + fadeIn(tween(200))) togetherWith fadeOut(tween(150))
                }
                initialState == ShellDestination.SETTINGS -> {
                    fadeIn(tween(180)) togetherWith (slideOutVertically(tween(180)) { it / 6 } + fadeOut(tween(160)))
                }
                targetState == ShellDestination.DETAIL -> {
                    (slideInHorizontally(
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
                    ) { it / 4 } + fadeIn(tween(200))) togetherWith (slideOutHorizontally(tween(180)) { -it / 8 } + fadeOut(tween(150)))
                }
                initialState == ShellDestination.DETAIL -> {
                    (slideInHorizontally(
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow)
                    ) { -it / 8 } + fadeIn(tween(200))) togetherWith (slideOutHorizontally(tween(180)) { it / 4 } + fadeOut(tween(150)))
                }
                else -> fadeIn(tween(160)) togetherWith fadeOut(tween(140))
            }
        },
        label = "shell_route_transition"
    ) { destination ->
        when (destination) {
            ShellDestination.SETTINGS -> {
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
            }
            ShellDestination.DETAIL -> {
                val summary = selectedCreditorSummary
                if (summary != null) {
                    val currentTeaItems = (dashboardState as? UiState.Success)?.data?.teaItems.orEmpty()
                    CreditorDetailScreen(
                        summary = summary,
                        breakdown = selectedCreditorBreakdown,
                        transactions = selectedCreditorTransactions,
                        teaItems = currentTeaItems,
                        companySettings = companySettings,
                        snackbarHostState = snackbarHostState,
                        onBack = { viewModel.openCreditor(null) },
                        onEditCreditor = { creditor -> editingCreditor = creditor },
                        onDeleteCreditor = { id -> viewModel.deleteCreditor(id) },
                        onAssignTea = { tea, bags, bagSizeKg, looseKg, ratePerKg, note ->
                            viewModel.assignTea(summary.id, tea, bags, bagSizeKg, looseKg, ratePerKg, note)
                        },
                        onRecordPayment = { amount, note ->
                            viewModel.recordPayment(summary.id, amount, note)
                        },
                        onDeleteTransaction = { tx -> viewModel.deleteTransaction(tx) }
                    )
                }
            }
            ShellDestination.HOME -> {
                val ledgerColors = LocalLedgerColors.current
                val dockDestinations = remember {
                    listOf(
                        DockDestination("Creditors", Icons.Filled.People, Icons.Outlined.People, "nav_tab_creditors"),
                        DockDestination("Stock", Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_tab_tea_stock"),
                        DockDestination("Map", Icons.Filled.Map, Icons.Outlined.Map, "nav_tab_delivery_map")
                    )
                }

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
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                                                    val forward = targetState > initialState
                                                    (slideInHorizontally(
                                                        animationSpec = spring(
                                                            dampingRatio = 0.88f,
                                                            stiffness = Spring.StiffnessMedium
                                                        )
                                                    ) { if (forward) it / 10 else -it / 10 } + fadeIn(tween(180))) togetherWith
                                                        (slideOutHorizontally(tween(150)) {
                                                            if (forward) -it / 12 else it / 12
                                                        } + fadeOut(tween(130)))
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
                                Row(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .navigationBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    GenjutsuFloatingDock(
                                        destinations = dockDestinations,
                                        selectedIndex = selectedTab,
                                        onSelect = { selectedTab = it },
                                        modifier = Modifier.weight(1f, fill = false)
                                    )

                                    AnimatedVisibility(
                                        visible = selectedTab == 0 || selectedTab == 1,
                                        enter = scaleIn(
                                            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                                        ) + fadeIn(tween(160)),
                                        exit = scaleOut(tween(140)) + fadeOut(tween(120))
                                    ) {
                                        val addInteraction = remember { MutableInteractionSource() }
                                        val isPressed by addInteraction.collectIsPressedAsState()
                                        Surface(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                if (selectedTab == 0) showAddCreditorDialog = true
                                                else showAddTeaDialog = true
                                            },
                                            interactionSource = addInteraction,
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                            shadowElevation = 8.dp,
                                            modifier = Modifier
                                                .size(52.dp)
                                                .minimumInteractiveComponentSize()
                                                .springPressScale(pressed = isPressed, pressedScale = 0.92f)
                                                .testTag("home_fab")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Add,
                                                    contentDescription = if (selectedTab == 0) "Add creditor" else "Add tea variety",
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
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
        GenjutsuModalCard(
            title = "Account",
            subtitle = "Synced Google Cloud Ledger",
            onDismiss = { showProfileDialog = false },
            scrollable = false,
            footer = {
                GenjutsuButton(
                    onClick = { showProfileDialog = false },
                    primary = false,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Close")
                }
                GenjutsuButton(
                    onClick = {
                        showProfileDialog = false
                        signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
                    },
                    containerColor = dueColor,
                    contentColor = Color.White,
                    borderColor = dueColor,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("confirm_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.sign_out))
                }
            }
        ) {
            Text(user?.displayName ?: "Signed-in Merchant", style = MaterialTheme.typography.titleMedium)
            user?.email?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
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
                    AnimatedContent(
                        targetState = sectionLabel,
                        transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(120)) },
                        label = "section_pill"
                    ) { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GenjutsuIconButton(
                    onClick = onOpenTheme,
                    icon = Icons.Default.Palette,
                    contentDescription = "Change app theme",
                    modifier = Modifier.testTag("theme_switcher_button")
                )

                GenjutsuIconButton(
                    onClick = onOpenSettings,
                    icon = Icons.Default.Settings,
                    contentDescription = "Company & receipt settings",
                    modifier = Modifier.testTag("open_settings_button")
                )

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
private fun ThemePickerDialog(
    currentTheme: AppThemeOption,
    onSelect: (AppThemeOption) -> Unit,
    onDismiss: () -> Unit
) {
    GenjutsuModalCard(
        title = "Choose Theme",
        subtitle = "Switch studio surface & contrast preset",
        onDismiss = onDismiss,
        scrollable = false,
        footer = {
            GenjutsuButton(
                onClick = onDismiss,
                primary = true,
                modifier = Modifier.weight(1f)
            ) {
                Text("Done")
            }
        }
    ) {
        AppThemeOption.entries.forEach { option ->
            val isSelected = option == currentTheme
            val (bgSwatch, accentSwatch) = when (option) {
                AppThemeOption.NORMAL -> ZincCanvas to ZincInk
                AppThemeOption.DARK -> CarbonCanvas to CarbonEmerald
                AppThemeOption.ADVANCE -> TeaParchmentBg to ForestTeaPrimary
            }
            TactileBentoCard(
                onClick = { onSelect(option) },
                shape = MaterialTheme.shapes.medium,
                containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("theme_option_${option.name.lowercase()}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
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
}
