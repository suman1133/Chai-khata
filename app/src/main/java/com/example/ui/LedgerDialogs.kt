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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.Creditor
import com.example.data.TeaItem
import com.example.ui.components.GenjutsuButton
import com.example.ui.components.GenjutsuModalCard
import com.example.ui.components.GenjutsuTextField
import com.example.ui.components.SlidingPillSegmentedControl
import com.example.ui.components.SlidingSegmentOption
import com.example.ui.components.TactileBentoCard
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
import java.util.Locale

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

    GenjutsuModalCard(
        title = if (initial == null) "New Creditor" else "Edit Creditor",
        subtitle = "Track credit balance, WhatsApp contact & delivery pin",
        onDismiss = onDismiss,
        footer = {
            GenjutsuButton(
                onClick = onDismiss,
                primary = false,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            GenjutsuButton(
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
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_creditor_button")
            ) {
                Text("Save")
            }
        }
    ) {
        GenjutsuTextField(
            value = name,
            onValueChange = { if (it.length <= 80) name = it },
            label = "Creditor / Shop Name *",
            placeholder = "e.g. Himalayan Tea House",
            inputTestTag = "creditor_name_input"
        )
        GenjutsuTextField(
            value = phone,
            onValueChange = { if (it.length <= 24) phone = it },
            label = "Phone (WhatsApp)",
            placeholder = "e.g. 9800000000",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            inputTestTag = "creditor_phone_input"
        )
        GenjutsuTextField(
            value = address,
            onValueChange = { if (it.length <= 160) address = it },
            label = "Market / Street Address",
            placeholder = "e.g. Asan Bazar, Kathmandu",
            inputTestTag = "creditor_address_input"
        )

        Surface(
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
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
                            tint = LocalLedgerColors.current.accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (latitude != null && longitude != null) {
                                locationLabel.ifBlank {
                                    "Pinned (${String.format(Locale.US, "%.4f", latitude)}, ${String.format(Locale.US, "%.4f", longitude)})"
                                }
                            } else {
                                "No delivery pin set"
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
                Spacer(Modifier.height(8.dp))
                GenjutsuButton(
                    onClick = { showMapPicker = true },
                    primary = false,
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
    val mapsEnabled = remember { isMapsApiKeyConfigured() }
    val startLatLng = remember(initialLat, initialLng) {
        if (initialLat != null && initialLng != null) LatLng(initialLat, initialLng)
        else LatLng(27.7172, 85.3240)
    }
    var pickedLatLng by remember(initialLat, initialLng) {
        mutableStateOf(
            if (initialLat != null && initialLng != null) LatLng(initialLat, initialLng) else null
        )
    }
    var latText by remember(initialLat) { mutableStateOf(initialLat?.toString() ?: "27.7172") }
    var lngText by remember(initialLng) { mutableStateOf(initialLng?.toString() ?: "85.3240") }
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
                            latText = String.format(Locale.US, "%.6f", current.latitude)
                            lngText = String.format(Locale.US, "%.6f", current.longitude)
                            if (mapsEnabled) {
                                scope.launch {
                                    cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(current, 16f))
                                }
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
        androidx.compose.material3.Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (mapsEnabled) "Tap Map to Pin Shop" else "Pin Shop Coordinates") },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close map picker")
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                if (mapsEnabled) {
                                    val pin = pickedLatLng ?: cameraPositionState.position.target
                                    onConfirm(pin.latitude, pin.longitude, label)
                                } else {
                                    val parsedLat = latText.toDoubleOrNull() ?: startLatLng.latitude
                                    val parsedLng = lngText.toDoubleOrNull() ?: startLatLng.longitude
                                    onConfirm(parsedLat, parsedLng, label)
                                }
                            },
                            modifier = Modifier.testTag("confirm_map_pin_button")
                        ) {
                            Text("Confirm", fontWeight = FontWeight.SemiBold)
                        }
                    }
                )
            }
        ) { padding ->
            if (!mapsEnabled) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.large,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Use your device GPS or enter coordinates directly (add MAPS_API_KEY in AI Studio Secrets for live map tiles).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            GenjutsuButton(
                                onClick = {
                                    if (hasLocationPermission) {
                                        try {
                                            LocationServices.getFusedLocationProviderClient(context).lastLocation
                                                .addOnSuccessListener { loc ->
                                                    if (loc != null) {
                                                        val current = LatLng(loc.latitude, loc.longitude)
                                                        pickedLatLng = current
                                                        latText = String.format(Locale.US, "%.6f", current.latitude)
                                                        lngText = String.format(Locale.US, "%.6f", current.longitude)
                                                    }
                                                }
                                        } catch (_: SecurityException) {
                                        }
                                    } else {
                                        locationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                                    }
                                },
                                primary = false,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Use My Current GPS Location")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                GenjutsuTextField(
                                    value = latText,
                                    onValueChange = { latText = it },
                                    label = "Latitude",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                                GenjutsuTextField(
                                    value = lngText,
                                    onValueChange = { lngText = it },
                                    label = "Longitude",
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            GenjutsuTextField(
                                value = label,
                                onValueChange = { if (it.length <= 160) label = it },
                                label = "Landmark / Pin Label (optional)",
                                placeholder = "e.g. Near Chowk Gate"
                            )
                        }
                    }
                }
            } else {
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
                                    "Pinned: ${String.format(Locale.US, "%.5f", it.latitude)}, ${String.format(Locale.US, "%.5f", it.longitude)}"
                                } ?: "Tap anywhere on the map or use My Location",
                                style = MaterialTheme.typography.labelMedium,
                                color = LocalLedgerColors.current.accent
                            )
                            Spacer(Modifier.height(8.dp))
                            GenjutsuTextField(
                                value = label,
                                onValueChange = { if (it.length <= 160) label = it },
                                label = "Landmark / Pin Label (optional)",
                                placeholder = "e.g. Near Chowk Gate"
                            )
                        }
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

    GenjutsuModalCard(
        title = if (initial == null) "Add Tea Variety" else "Edit Tea Variety",
        subtitle = "Warehouse grade, default rate & sack weight",
        onDismiss = onDismiss,
        footer = {
            GenjutsuButton(
                onClick = onDismiss,
                primary = false,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            GenjutsuButton(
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
                modifier = Modifier
                    .weight(1f)
                    .testTag("save_tea_button")
            ) {
                Text(if (initial == null) "Add Tea" else "Save")
            }
        }
    ) {
        GenjutsuTextField(
            value = name,
            onValueChange = { if (it.length <= 80) name = it },
            label = "Tea Name *",
            placeholder = "e.g. Ilam Orthodox",
            inputTestTag = "tea_name_input"
        )
        GenjutsuTextField(
            value = grade,
            onValueChange = { if (it.length <= 40) grade = it },
            label = "Grade / Type",
            placeholder = "CTC, Orthodox, Green..."
        )
        GenjutsuTextField(
            value = stockText,
            onValueChange = { stockText = it },
            label = "Stock Available (kg)",
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GenjutsuTextField(
                value = rateText,
                onValueChange = { rateText = it },
                label = "Rate (Rs./kg)",
                placeholder = "850",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            GenjutsuTextField(
                value = bagSizeText,
                onValueChange = { bagSizeText = it },
                label = "Bag Size (kg)",
                placeholder = "25",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }
    }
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

    GenjutsuModalCard(
        title = "Restock ${tea.name}",
        subtitle = "Current warehouse stock: ${formatKg(tea.stockKg)}",
        onDismiss = onDismiss,
        footer = {
            GenjutsuButton(
                onClick = onDismiss,
                primary = false,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            GenjutsuButton(
                onClick = { onConfirm(totalAddedKg) },
                enabled = totalAddedKg > 0.0,
                modifier = Modifier
                    .weight(1f)
                    .testTag("confirm_restock_button")
            ) {
                Text("Add Stock")
            }
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GenjutsuTextField(
                value = bagsText,
                onValueChange = { bagsText = it },
                label = "Bags / Sacks",
                placeholder = "0",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            GenjutsuTextField(
                value = bagSizeText,
                onValueChange = { bagSizeText = it },
                label = "Kg / Bag",
                placeholder = "25",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }
        GenjutsuTextField(
            value = looseKgText,
            onValueChange = { looseKgText = it },
            label = "Loose Quantity (kg)",
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
        )
        Surface(
            color = LocalLedgerColors.current.settledContainer,
            shape = MaterialTheme.shapes.medium,
            border = BorderStroke(1.dp, LocalLedgerColors.current.settled.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Adding to stock", style = MaterialTheme.typography.labelMedium)
                Text(
                    text = formatKg(totalAddedKg),
                    style = TabularAmountStyle.copy(fontSize = 15.sp),
                    color = LocalLedgerColors.current.settled
                )
            }
        }
    }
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
    val ledgerColors = LocalLedgerColors.current

    GenjutsuModalCard(
        title = "Assign Tea Inventory",
        subtitle = "Stock deducts automatically on save",
        onDismiss = onDismiss,
        footer = {
            GenjutsuButton(
                onClick = onDismiss,
                primary = false,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            val tea = selectedTea
            GenjutsuButton(
                onClick = {
                    if (tea != null) {
                        onConfirm(tea, bags, bagSize, looseKg, rate, note.trim())
                    }
                },
                enabled = tea != null && totalKg > 0.0 && rate >= 0.0 && !exceedsStock,
                modifier = Modifier
                    .weight(1f)
                    .testTag("confirm_assign_tea_button")
            ) {
                Text("Assign")
            }
        }
    ) {
        if (teaItems.isEmpty()) {
            Text(
                text = "Add at least one tea variety in the Stock tab first.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Box {
                TactileBentoCard(
                    onClick = { dropdownExpanded = true },
                    shape = MaterialTheme.shapes.medium,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("select_tea_dropdown")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "TEA VARIETY",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = selectedTea?.let { "${it.name} (${formatKg(it.stockKg)} avail)" } ?: "Select Tea",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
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
                GenjutsuTextField(
                    value = bagsText,
                    onValueChange = { bagsText = it },
                    label = "Bags / Sacks",
                    placeholder = "0",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    inputTestTag = "assign_bags_input",
                    modifier = Modifier.weight(1f)
                )
                GenjutsuTextField(
                    value = bagSizeText,
                    onValueChange = { bagSizeText = it },
                    label = "Kg / Bag",
                    placeholder = "25",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            GenjutsuTextField(
                value = looseKgText,
                onValueChange = { looseKgText = it },
                label = "Loose Quantity (kg)",
                placeholder = "0",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                inputTestTag = "assign_loose_kg_input"
            )

            GenjutsuTextField(
                value = rateText,
                onValueChange = { rateText = it },
                label = "Rate per kg (Rs.) *",
                placeholder = "850",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                inputTestTag = "assign_rate_input"
            )

            GenjutsuTextField(
                value = note,
                onValueChange = { if (it.length <= 200) note = it },
                label = "Note / Bill No. (optional)",
                placeholder = "e.g. Bill #104"
            )

            Surface(
                color = if (exceedsStock) ledgerColors.dueContainer else ledgerColors.settledContainer,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                    1.dp,
                    if (exceedsStock) ledgerColors.due.copy(alpha = 0.25f) else ledgerColors.settled.copy(alpha = 0.25f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(formatKg(totalKg), style = TabularAmountStyle.copy(fontSize = 14.sp))
                        Text(
                            text = formatNepaliRupees(totalReceivable),
                            style = TabularAmountStyle.copy(fontSize = 15.sp),
                            color = if (exceedsStock) ledgerColors.due else ledgerColors.settled
                        )
                    }
                    if (exceedsStock) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Exceeds available stock (${formatKg(available)}).",
                            style = MaterialTheme.typography.bodySmall,
                            color = ledgerColors.due
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RecordPaymentDialog(
    suggestedAmount: Double,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    val modes = remember { listOf("Cash", "eSewa", "Khalti", "Bank") }
    var selectedModeIndex by remember { mutableIntStateOf(0) }
    var note by remember { mutableStateOf("") }

    val amount = amountText.toDoubleOrNull() ?: 0.0

    GenjutsuModalCard(
        title = "Receive Payment",
        subtitle = "Credit payment toward outstanding balance",
        onDismiss = onDismiss,
        footer = {
            GenjutsuButton(
                onClick = onDismiss,
                primary = false,
                modifier = Modifier.weight(1f)
            ) {
                Text("Cancel")
            }
            GenjutsuButton(
                onClick = {
                    val combinedNote = listOf(modes[selectedModeIndex], note.trim())
                        .filter { it.isNotBlank() }
                        .joinToString(" • ")
                    onConfirm(amount, combinedNote)
                },
                enabled = amount > 0.0,
                modifier = Modifier
                    .weight(1f)
                    .testTag("confirm_payment_button")
            ) {
                Text("Save")
            }
        }
    ) {
        if (suggestedAmount > 0.01) {
            GenjutsuButton(
                onClick = { amountText = formatCompactNumber(suggestedAmount) },
                primary = false,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Fill full balance (${formatNepaliRupees(suggestedAmount)})")
            }
        }

        GenjutsuTextField(
            value = amountText,
            onValueChange = { amountText = it },
            label = "Amount Received (Rs.) *",
            placeholder = "0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            inputTestTag = "payment_amount_input"
        )

        Column {
            Text(
                text = "PAYMENT METHOD",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.7.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 2.dp, bottom = 6.dp)
            )
            SlidingPillSegmentedControl(
                options = modes.map { SlidingSegmentOption(it) },
                selectedIndex = selectedModeIndex,
                onSelect = { selectedModeIndex = it }
            )
        }

        GenjutsuTextField(
            value = note,
            onValueChange = { if (it.length <= 160) note = it },
            label = "Reference / Note (optional)",
            placeholder = "e.g. Receipt #22"
        )
    }
}
