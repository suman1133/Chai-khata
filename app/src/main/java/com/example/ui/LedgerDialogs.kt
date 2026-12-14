package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.Creditor
import com.example.data.TeaItem
import com.example.ui.theme.LocalLedgerColors
import com.example.ui.theme.TabularAmountStyle
import com.example.util.formatCompactNumber
import com.example.util.formatKg
import com.example.util.formatNepaliRupees
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

@Composable
fun AddOrEditCreditorDialog(
    initial: Creditor? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        phone: String,
        address: String,
        latitude: Double?,
        longitude: Double?,
        locationLabel: String?
    ) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var phone by remember(initial) { mutableStateOf(initial?.phone ?: "") }
    var address by remember(initial) { mutableStateOf(initial?.address ?: "") }
    var latitude by remember(initial) { mutableStateOf(initial?.latitude) }
    var longitude by remember(initial) { mutableStateOf(initial?.longitude) }
    var locationLabel by remember(initial) { mutableStateOf(initial?.locationLabel ?: "") }
    var showMapPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Creditor" else "Edit Creditor") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Creditor / Shop Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("creditor_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 24) phone = it },
                    label = { Text("Phone (WhatsApp)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("creditor_phone_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { if (it.length <= 160) address = it },
                    label = { Text("Market / Street Address") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("creditor_address_input")
                )

                Surface(
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (latitude != null && longitude != null) {
                                        locationLabel.ifBlank {
                                            "Pinned (${String.format("%.4f", latitude)}, ${String.format("%.4f", longitude)})"
                                        }
                                    } else {
                                        "No map pin set"
                                    },
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (latitude != null && longitude != null) {
                                TextButton(onClick = {
                                    latitude = null
                                    longitude = null
                                    locationLabel = ""
                                }) {
                                    Text("Clear", color = LocalLedgerColors.current.due)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        FilledTonalButton(
                            onClick = { showMapPicker = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pick_location_on_map_button")
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (latitude != null) "Adjust Map Pin" else "Pick Location on Map")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        name.trim(),
                        phone.trim(),
                        address.trim(),
                        latitude,
                        longitude,
                        locationLabel.trim().takeIf { it.isNotBlank() }
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("save_creditor_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showMapPicker) {
        MapPinPickerDialog(
            initialLat = latitude,
            initialLng = longitude,
            initialLabel = locationLabel,
            onDismiss = { showMapPicker = false },
            onConfirm = { lat, lng, label ->
                latitude = lat
                longitude = lng
                locationLabel = label
                showMapPicker = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapPinPickerDialog(
    initialLat: Double?,
    initialLng: Double?,
    initialLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (lat: Double, lng: Double, label: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val startLatLng = remember(initialLat, initialLng) {
        if (initialLat != null && initialLng != null) LatLng(initialLat, initialLng)
        else LatLng(27.7172, 85.3240)
    }
    var pickedLatLng by remember(initialLat, initialLng) {
        mutableStateOf(
            if (initialLat != null && initialLng != null) LatLng(initialLat, initialLng) else null
        )
    }
    var label by remember(initialLabel) { mutableStateOf(initialLabel) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(startLatLng, if (initialLat != null) 15f else 12f)
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
        if (granted) {
            try {
                LocationServices.getFusedLocationProviderClient(context).lastLocation
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            val current = LatLng(loc.latitude, loc.longitude)
                            pickedLatLng = current
                            scope.launch {
                                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(current, 16f))
                            }
                        }
                    }
            } catch (_: SecurityException) {
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Tap Map to Pin Shop") },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close map picker")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                val pin = pickedLatLng ?: cameraPositionState.position.target
                                onConfirm(pin.latitude, pin.longitude, label)
                            },
                            modifier = Modifier.testTag("confirm_map_pin_button")
                        ) {
                            Text("Confirm")
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
                    uiSettings = MapUiSettings(myLocationButtonEnabled = false),
                    onMapClick = { latLng -> pickedLatLng = latLng }
                ) {
                    pickedLatLng?.let { pin ->
                        Marker(
                            state = MarkerState(position = pin),
                            title = label.ifBlank { "Shop Pin" }
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = {
                        if (hasLocationPermission) {
                            try {
                                LocationServices.getFusedLocationProviderClient(context).lastLocation
                                    .addOnSuccessListener { loc ->
                                        if (loc != null) {
                                            val current = LatLng(loc.latitude, loc.longitude)
                                            pickedLatLng = current
                                            scope.launch {
                                                cameraPositionState.animate(
                                                    CameraUpdateFactory.newLatLngZoom(current, 16f)
                                                )
                                            }
                                        }
                                    }
                            } catch (_: SecurityException) {
                            }
                        } else {
                            locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    Icon(Icons.Default.MyLocation, contentDescription = "Use my current location")
                }

                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = pickedLatLng?.let {
                                "Pinned: ${String.format("%.5f", it.latitude)}, ${String.format("%.5f", it.longitude)}"
                            } ?: "Tap anywhere on the map or use My Location",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = label,
                            onValueChange = { if (it.length <= 160) label = it },
                            label = { Text("Landmark / Pin Label (optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddOrEditTeaDialog(
    initial: TeaItem? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, grade: String, stockKg: Double, ratePerKg: Double, bagSizeKg: Double) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var grade by remember(initial) { mutableStateOf(initial?.grade ?: "CTC") }
    var stockText by remember(initial) {
        mutableStateOf(initial?.let { formatCompactNumber(it.stockKg) } ?: "")
    }
    var rateText by remember(initial) {
        mutableStateOf(initial?.let { formatCompactNumber(it.defaultRatePerKg) } ?: "")
    }
    var bagSizeText by remember(initial) {
        mutableStateOf(initial?.let { formatCompactNumber(it.defaultBagSizeKg) } ?: "25")
    }

    val stock = stockText.toDoubleOrNull() ?: 0.0
    val rate = rateText.toDoubleOrNull() ?: 0.0
    val bagSize = bagSizeText.toDoubleOrNull() ?: 25.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Tea Variety" else "Edit Tea Variety") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Tea Name (e.g., Ilam Orthodox) *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tea_name_input")
                )
                OutlinedTextField(
                    value = grade,
                    onValueChange = { if (it.length <= 40) grade = it },
                    label = { Text("Grade / Type (e.g., CTC, Orthodox)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it },
                    label = { Text("Stock Available (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text("Rate (Rs./kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bagSizeText,
                        onValueChange = { bagSizeText = it },
                        label = { Text("Default Bag (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        name.trim(),
                        grade.trim().ifBlank { "Standard" },
                        stock.coerceAtLeast(0.0),
                        rate.coerceAtLeast(0.0),
                        bagSize.takeIf { it > 0.0 } ?: 25.0
                    )
                },
                enabled = name.isNotBlank() && bagSize > 0.0,
                modifier = Modifier.testTag("save_tea_button")
            ) {
                Text(if (initial == null) "Add" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RestockTeaDialog(
    tea: TeaItem,
    onDismiss: () -> Unit,
    onConfirm: (Double) -> Unit
) {
    var bagsText by remember { mutableStateOf("") }
    var bagSizeText by remember { mutableStateOf(formatCompactNumber(tea.defaultBagSizeKg)) }
    var looseKgText by remember { mutableStateOf("") }

    val bags = bagsText.toDoubleOrNull() ?: 0.0
    val bagSize = bagSizeText.toDoubleOrNull() ?: 0.0
    val looseKg = looseKgText.toDoubleOrNull() ?: 0.0
    val totalAddedKg = (bags.coerceAtLeast(0.0) * bagSize.coerceAtLeast(0.0)) + looseKg.coerceAtLeast(0.0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Restock ${tea.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Current stock: ${formatKg(tea.stockKg)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bagsText,
                        onValueChange = { bagsText = it },
                        label = { Text("Bags / Sacks") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bagSizeText,
                        onValueChange = { bagSizeText = it },
                        label = { Text("Kg / Bag") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = looseKgText,
                    onValueChange = { looseKgText = it },
                    label = { Text("Loose Quantity (kg)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Adding: ${formatKg(totalAddedKg)}",
                    style = TabularAmountStyle,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(totalAddedKg) },
                enabled = totalAddedKg > 0.0,
                modifier = Modifier.testTag("confirm_restock_button")
            ) {
                Text("Add Stock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AssignTeaDialog(
    teaItems: List<TeaItem>,
    onDismiss: () -> Unit,
    onConfirm: (teaItem: TeaItem, bags: Double, bagSizeKg: Double, looseKg: Double, ratePerKg: Double, note: String) -> Unit
) {
    var selectedTea by remember { mutableStateOf(teaItems.firstOrNull()) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    var bagsText by remember { mutableStateOf("") }
    var bagSizeText by remember {
        mutableStateOf(selectedTea?.let { formatCompactNumber(it.defaultBagSizeKg) } ?: "25")
    }
    var looseKgText by remember { mutableStateOf("") }
    var rateText by remember {
        mutableStateOf(
            selectedTea?.takeIf { it.defaultRatePerKg > 0 }?.let { formatCompactNumber(it.defaultRatePerKg) } ?: ""
        )
    }
    var note by remember { mutableStateOf("") }

    val bags = (bagsText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val bagSize = (bagSizeText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val looseKg = (looseKgText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    val totalKg = (bags * bagSize) + looseKg
    val rate = rateText.toDoubleOrNull() ?: -1.0
    val totalReceivable = if (rate >= 0.0) totalKg * rate else 0.0
    val available = selectedTea?.stockKg ?: 0.0
    val exceedsStock = selectedTea != null && totalKg > available + 1e-6

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign Tea Inventory") },
        text = {
            if (teaItems.isEmpty()) {
                Text("Add at least one tea variety in the Tea Stock tab first.")
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Box {
                        OutlinedButton(
                            onClick = { dropdownExpanded = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("select_tea_dropdown")
                        ) {
                            Text(
                                text = selectedTea?.let { "${it.name} (${formatKg(it.stockKg)} avail)" }
                                    ?: "Select Tea",
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false }
                        ) {
                            teaItems.forEach { tea ->
                                DropdownMenuItem(
                                    text = { Text("${tea.name} — ${formatKg(tea.stockKg)} left") },
                                    onClick = {
                                        selectedTea = tea
                                        bagSizeText = formatCompactNumber(tea.defaultBagSizeKg)
                                        rateText = if (tea.defaultRatePerKg > 0) formatCompactNumber(tea.defaultRatePerKg) else ""
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bagsText,
                            onValueChange = { bagsText = it },
                            label = { Text("Bags / Sacks") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("assign_bags_input")
                        )
                        OutlinedTextField(
                            value = bagSizeText,
                            onValueChange = { bagSizeText = it },
                            label = { Text("Kg / Bag") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = looseKgText,
                        onValueChange = { looseKgText = it },
                        label = { Text("Loose Quantity (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("assign_loose_kg_input")
                    )

                    OutlinedTextField(
                        value = rateText,
                        onValueChange = { rateText = it },
                        label = { Text("Rate per kg (Rs.) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("assign_rate_input")
                    )

                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 200) note = it },
                        label = { Text("Note / Bill No. (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    val dueColor = LocalLedgerColors.current.due
                    Text(
                        text = "Total: ${formatKg(totalKg)}  •  ${formatNepaliRupees(totalReceivable)}",
                        style = TabularAmountStyle,
                        color = if (exceedsStock) dueColor else MaterialTheme.colorScheme.primary
                    )

                    if (exceedsStock) {
                        Text(
                            text = "Exceeds available stock (${formatKg(available)}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = dueColor
                        )
                    }
                }
            }
        },
        confirmButton = {
            val tea = selectedTea
            Button(
                onClick = {
                    if (tea != null) {
                        onConfirm(tea, bags, bagSize, looseKg, rate, note.trim())
                    }
                },
                enabled = tea != null && totalKg > 0.0 && rate >= 0.0 && !exceedsStock,
                modifier = Modifier.testTag("confirm_assign_tea_button")
            ) {
                Text("Assign")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun RecordPaymentDialog(
    suggestedAmount: Double,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf("Cash") }
    var note by remember { mutableStateOf("") }
    val modes = listOf("Cash", "eSewa", "Khalti", "Bank")

    val amount = amountText.toDoubleOrNull() ?: 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Receive Payment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (suggestedAmount > 0.01) {
                    TextButton(
                        onClick = { amountText = formatCompactNumber(suggestedAmount) },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                    ) {
                        Text("Fill full balance (${formatNepaliRupees(suggestedAmount)})")
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount Received (Rs.) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("payment_amount_input")
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    modes.forEach { mode ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(mode) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 160) note = it },
                    label = { Text("Reference / Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val combinedNote = listOf(selectedMode, note.trim())
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    onConfirm(amount, combinedNote)
                },
                enabled = amount > 0.0,
                modifier = Modifier.testTag("confirm_payment_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
