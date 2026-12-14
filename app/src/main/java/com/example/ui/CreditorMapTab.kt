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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.R
import com.example.data.CreditorSummary
import com.example.ui.theme.LocalLedgerColors
import com.example.ui.theme.TabularAmountStyle
import com.example.util.LedgerExporter
import com.example.util.formatKg
import com.example.util.formatNepaliRupees
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

private val DEFAULT_NEPAL_CENTER = LatLng(27.7172, 85.3240) // Kathmandu

@Composable
fun CreditorMapTab(
    dashboard: LedgerDashboardData,
    onOpenCreditor: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingOnly by remember { mutableStateOf(false) }
    var selectedCreditor by remember { mutableStateOf<CreditorSummary?>(null) }

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val pinnedCreditors = remember(dashboard.creditors, pendingOnly) {
        dashboard.creditors.filter { summary ->
            summary.creditor.hasLocation && (!pendingOnly || summary.balanceDue > 0.01)
        }
    }

    val initialCenter = remember(pinnedCreditors) {
        pinnedCreditors.firstOrNull()?.creditor?.let {
            LatLng(it.latitude!!, it.longitude!!)
        } ?: DEFAULT_NEPAL_CENTER
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialCenter, if (pinnedCreditors.isEmpty()) 7f else 12f)
    }

    LaunchedEffect(pinnedCreditors.size) {
        val first = pinnedCreditors.firstOrNull()?.creditor
        if (first?.latitude != null && first.longitude != null) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(LatLng(first.latitude, first.longitude), 12f)
            )
        }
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
                            scope.launch {
                                cameraPositionState.animate(
                                    CameraUpdateFactory.newLatLngZoom(LatLng(loc.latitude, loc.longitude), 14f)
                                )
                            }
                        }
                    }
            } catch (_: SecurityException) {
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(isMyLocationEnabled = hasLocationPermission),
            uiSettings = MapUiSettings(
                myLocationButtonEnabled = false,
                zoomControlsEnabled = false,
                mapToolbarEnabled = false
            ),
            onMapClick = { selectedCreditor = null }
        ) {
            pinnedCreditors.forEach { summary ->
                val lat = summary.creditor.latitude ?: return@forEach
                val lng = summary.creditor.longitude ?: return@forEach
                val hasDue = summary.balanceDue > 0.01
                val hue = if (hasDue) BitmapDescriptorFactory.HUE_ROSE else BitmapDescriptorFactory.HUE_GREEN
                Marker(
                    state = MarkerState(position = LatLng(lat, lng)),
                    title = summary.name,
                    snippet = "${formatNepaliRupees(summary.balanceDue)} • ${formatKg(summary.totalAssignedKg)}",
                    icon = BitmapDescriptorFactory.defaultMarker(hue),
                    onClick = {
                        selectedCreditor = summary
                        true
                    }
                )
            }
        }

        // Top Filter & My Location Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = pendingOnly,
                onClick = { pendingOnly = !pendingOnly },
                modifier = Modifier.testTag("map_pending_filter_chip"),
                label = {
                    Text(
                        if (pendingOnly) "Pending due (${pinnedCreditors.size})"
                        else "All pinned (${pinnedCreditors.size})"
                    )
                },
                leadingIcon = if (pendingOnly) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else null,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )

            FilledTonalIconButton(
                onClick = {
                    if (hasLocationPermission) {
                        try {
                            LocationServices.getFusedLocationProviderClient(context).lastLocation
                                .addOnSuccessListener { loc ->
                                    if (loc != null) {
                                        scope.launch {
                                            cameraPositionState.animate(
                                                CameraUpdateFactory.newLatLngZoom(
                                                    LatLng(loc.latitude, loc.longitude),
                                                    14f
                                                )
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
                modifier = Modifier.testTag("map_my_location_button")
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Center on my location")
            }
        }

        // API key setup hint if placeholder is still active
        val apiKeyMissing = BuildConfig.MAPS_API_KEY.isBlank() || BuildConfig.MAPS_API_KEY == "MY_MAPS_API_KEY"
        if (apiKeyMissing) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 68.dp, start = 16.dp, end = 16.dp)
            ) {
                Text(
                    text = "Set MAPS_API_KEY in AI Studio Secrets to render live Google Maps tiles.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Empty state overlay when no pinned creditors exist
        if (pinnedCreditors.isEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 92.dp),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        Icons.Default.LocationOff,
                        contentDescription = null,
                        tint = LocalLedgerColors.current.accent
                    )
                    Column {
                        Text(stringResource(R.string.no_pinned_title), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.no_pinned_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Selected Pin Bottom Card
        selectedCreditor?.let { summary ->
            val hasDue = summary.balanceDue > 0.01
            val ledgerColors = LocalLedgerColors.current
            Card(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 92.dp)
                    .testTag("map_selected_creditor_card"),
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(summary.name, style = MaterialTheme.typography.titleMedium)
                            val subtitle = listOfNotNull(
                                summary.creditor.locationLabel,
                                summary.address.takeIf { it.isNotBlank() }
                            ).joinToString(" • ")
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(onClick = { selectedCreditor = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Dismiss pin card")
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Tea Assigned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatKg(summary.totalAssignedKg), style = TabularAmountStyle.copy(fontSize = 15.sp))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Balance To Receive", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = formatNepaliRupees(summary.balanceDue),
                                style = TabularAmountStyle.copy(fontSize = 16.sp),
                                color = if (hasDue) ledgerColors.due else ledgerColors.settled
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = { onOpenCreditor(summary.id) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("map_view_ledger_button")
                        ) {
                            Icon(Icons.Default.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("View Ledger")
                        }
                        Button(
                            onClick = {
                                val lat = summary.creditor.latitude
                                val lng = summary.creditor.longitude
                                if (lat != null && lng != null) {
                                    LedgerExporter.launchGoogleMapsNavigation(context, lat, lng, summary.name)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("map_navigate_button")
                        ) {
                            Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stringResource(R.string.action_navigate))
                        }
                    }
                }
            }
        }
    }
}
