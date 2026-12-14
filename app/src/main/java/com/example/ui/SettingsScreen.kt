package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CompanySettings
import com.example.data.CompanySettingsStore
import com.example.data.Creditor
import com.example.data.CreditorSummary
import com.example.data.LedgerTransaction
import com.example.data.TeaBreakdown
import com.example.data.TransactionType
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.CarbonCanvas
import com.example.ui.theme.CarbonEmerald
import com.example.ui.theme.ForestTeaPrimary
import com.example.ui.theme.LocalLedgerColors
import com.example.ui.theme.TabularAmountStyle
import com.example.ui.theme.TeaParchmentBg
import com.example.ui.theme.ZincCanvas
import com.example.ui.theme.ZincInk
import com.example.ui.theme.studioDotGrid
import com.example.util.LedgerExporter
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeOption: AppThemeOption,
    onSelectTheme: (AppThemeOption) -> Unit,
    companySettings: CompanySettings,
    onUpdateCompanySettings: (CompanySettings) -> Unit,
    onSignOut: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    val context = LocalContext.current
    val ledgerColors = LocalLedgerColors.current

    var companyNameInput by remember(companySettings.companyName) {
        mutableStateOf(companySettings.companyName)
    }
    var watermarkTextInput by remember(companySettings.watermarkText) {
        mutableStateOf(companySettings.watermarkText)
    }

    val logoBitmap = remember(companySettings.logoPath) {
        CompanySettingsStore.loadLogoBitmap(companySettings.logoPath)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val savedPath = CompanySettingsStore.importLogoFromUri(context, uri)
            if (savedPath != null) {
                onUpdateCompanySettings(companySettings.copy(logoPath = savedPath))
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .studioDotGrid(ledgerColors.gridDot)
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                Column {
                    TopAppBar(
                        title = { Text("Settings") },
                        navigationIcon = {
                            IconButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("settings_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        },
                        actions = {
                            TextButton(
                                onClick = onClose,
                                modifier = Modifier.testTag("settings_done_button")
                            ) {
                                Text("Done", fontWeight = FontWeight.SemiBold)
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
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(top = 14.dp, bottom = 36.dp)
                ) {
                    // 1. Theme Presets: Normal, Dark, Advance
                    item {
                        SettingsSectionCard(title = "APPEARANCE THEME") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppThemeOption.entries.forEach { option ->
                                    val selected = option == themeOption
                                    val (bgSwatch, accentSwatch) = when (option) {
                                        AppThemeOption.NORMAL -> ZincCanvas to ZincInk
                                        AppThemeOption.DARK -> CarbonCanvas to CarbonEmerald
                                        AppThemeOption.ADVANCE -> TeaParchmentBg to ForestTeaPrimary
                                    }
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        },
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            }
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("theme_option_${option.name.lowercase()}")
                                            .clickable { onSelectTheme(option) }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(bgSwatch)
                                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(13.dp)
                                                        .clip(CircleShape)
                                                        .background(accentSwatch)
                                                )
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = option.displayName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (selected) {
                                                    Icon(
                                                        Icons.Default.CheckCircle,
                                                        contentDescription = "Selected",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 2. Company Name & Logo Branding
                    item {
                        SettingsSectionCard(title = "COMPANY BRANDING") {
                            OutlinedTextField(
                                value = companyNameInput,
                                onValueChange = { raw ->
                                    if (raw.length <= 40) {
                                        companyNameInput = raw
                                        onUpdateCompanySettings(
                                            companySettings.copy(
                                                companyName = raw.trim().ifBlank { CompanySettings.DEFAULT_COMPANY_NAME }
                                            )
                                        )
                                    }
                                },
                                label = { Text("Company / Business Name") },
                                placeholder = { Text("e.g. Jyoti Tea") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_company_name_input")
                            )

                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Shown in the app header, WhatsApp reminders, and PDF receipts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(Modifier.height(14.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.size(60.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (logoBitmap != null) {
                                            Image(
                                                bitmap = logoBitmap.asImageBitmap(),
                                                contentDescription = "Company logo",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(6.dp)
                                            )
                                        } else {
                                            Icon(
                                                Icons.Default.Business,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Company Logo",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (logoBitmap != null) {
                                            "Logo added to header & PDF receipts"
                                        } else {
                                            "Upload a logo for receipts & header"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("upload_logo_button")
                                ) {
                                    Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (logoBitmap != null) "Change Logo" else "Upload Logo")
                                }

                                if (logoBitmap != null) {
                                    OutlinedButton(
                                        onClick = {
                                            CompanySettingsStore.clearLogo(context)
                                            onUpdateCompanySettings(companySettings.copy(logoPath = null))
                                        },
                                        shape = MaterialTheme.shapes.medium,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("remove_logo_button")
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteOutline,
                                            contentDescription = "Remove logo",
                                            tint = ledgerColors.due,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Remove", color = ledgerColors.due)
                                    }
                                }
                            }
                        }
                    }

                    // 3. Receipt / PDF Watermark
                    item {
                        SettingsSectionCard(title = "RECEIPT & PDF WATERMARK") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Watermark Behind PDF", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Stamp a faint watermark behind every receipt page",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = companySettings.watermarkEnabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateCompanySettings(companySettings.copy(watermarkEnabled = enabled))
                                    },
                                    modifier = Modifier.testTag("watermark_enabled_switch")
                                )
                            }

                            if (companySettings.watermarkEnabled) {
                                Spacer(Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = watermarkTextInput,
                                    onValueChange = { raw ->
                                        if (raw.length <= 36) {
                                            watermarkTextInput = raw
                                            onUpdateCompanySettings(companySettings.copy(watermarkText = raw))
                                        }
                                    },
                                    label = { Text("Watermark Text") },
                                    placeholder = { Text("Defaults to ${companySettings.effectiveCompanyName}") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("watermark_text_input")
                                )

                                if (logoBitmap != null) {
                                    Spacer(Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Logo Watermark", style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "Also place faint company logo behind receipt",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Switch(
                                            checked = companySettings.useLogoAsWatermark,
                                            onCheckedChange = { useLogo ->
                                                onUpdateCompanySettings(
                                                    companySettings.copy(useLogoAsWatermark = useLogo)
                                                )
                                            },
                                            modifier = Modifier.testTag("watermark_logo_switch")
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            Text(
                                text = "RECEIPT PREVIEW",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))

                            // Live paper receipt preview
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = Color.White,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    // Behind-receipt watermark layer
                                    if (companySettings.watermarkEnabled) {
                                        Box(
                                            modifier = Modifier.matchParentSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (companySettings.useLogoAsWatermark && logoBitmap != null) {
                                                Image(
                                                    bitmap = logoBitmap.asImageBitmap(),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .size(96.dp)
                                                        .alpha(0.11f)
                                                )
                                            }
                                            Text(
                                                text = companySettings.effectiveWatermarkText.uppercase(),
                                                style = MaterialTheme.typography.headlineSmall.copy(
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 1.5.sp
                                                ),
                                                color = Color(0xFF18181B).copy(alpha = 0.13f),
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.rotate(-18f)
                                            )
                                        }
                                    }

                                    // Foreground receipt content
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            if (logoBitmap != null) {
                                                Image(
                                                    bitmap = logoBitmap.asImageBitmap(),
                                                    contentDescription = null,
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.size(30.dp)
                                                )
                                            }
                                            Column {
                                                Text(
                                                    text = companySettings.effectiveCompanyName.uppercase(),
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = Color(0xFF09090B)
                                                )
                                                Text(
                                                    text = "TEA LEDGER & CREDIT RECEIPT",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                    color = Color(0xFF71717A)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        HorizontalDivider(color = Color(0xFFE4E4E7))
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Ilam Orthodox • 50 kg",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = Color(0xFF27272A)
                                            )
                                            Text(
                                                text = "Rs. 42,500",
                                                style = TabularAmountStyle.copy(fontSize = 12.sp),
                                                color = Color(0xFF09090B)
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Balance Due",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF71717A)
                                            )
                                            Text(
                                                text = "Rs. 42,500",
                                                style = TabularAmountStyle.copy(fontSize = 12.sp),
                                                color = Color(0xFFE11D48)
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    val sampleCreditor = Creditor(
                                        id = "sample",
                                        name = "Sample Tea Buyer",
                                        phone = "9800000000",
                                        address = "Kathmandu"
                                    )
                                    val sampleSummary = CreditorSummary(
                                        creditor = sampleCreditor,
                                        totalAssignedKg = 50.0,
                                        totalBilledAmount = 42500.0,
                                        totalPaidAmount = 12500.0,
                                        lastActivityAt = Timestamp.now()
                                    )
                                    val sampleBreakdown = listOf(
                                        TeaBreakdown("Ilam Orthodox", 50.0, 42500.0)
                                    )
                                    val sampleTxs = listOf(
                                        LedgerTransaction(
                                            id = "s1",
                                            creditorId = "sample",
                                            teaNameSnapshot = "Ilam Orthodox",
                                            bags = 2.0,
                                            bagSizeKg = 25.0,
                                            quantityKg = 50.0,
                                            ratePerKg = 850.0,
                                            amount = 42500.0,
                                            type = TransactionType.ASSIGN_TEA.name,
                                            createdAt = Timestamp.now()
                                        ),
                                        LedgerTransaction(
                                            id = "s2",
                                            creditorId = "sample",
                                            amount = 12500.0,
                                            note = "Cash",
                                            type = TransactionType.PAYMENT.name,
                                            createdAt = Timestamp.now()
                                        )
                                    )
                                    LedgerExporter.shareCreditorStatementPdf(
                                        context = context,
                                        summary = sampleSummary,
                                        breakdown = sampleBreakdown,
                                        transactions = sampleTxs,
                                        companySettings = companySettings
                                    )
                                },
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("test_sample_pdf_button")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Export Sample Receipt PDF")
                            }
                        }
                    }

                    // 4. Account Info & Sign Out
                    item {
                        val user = Firebase.auth.currentUser
                        SettingsSectionCard(title = "ACCOUNT") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user?.displayName ?: "Signed-in Merchant",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    user?.email?.let {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = it,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = onSignOut,
                                    shape = MaterialTheme.shapes.medium,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("settings_sign_out_button")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = null,
                                        tint = ledgerColors.due,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.sign_out), color = ledgerColors.due)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}
