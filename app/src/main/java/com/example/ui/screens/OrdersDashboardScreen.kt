package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.localization.LocalAppStrings
import com.example.model.ConnectionMode
import com.example.model.OrderStatus
import com.example.model.UserRole
import com.example.ui.components.EmptyOrdersState
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.OrderSummaryCard
import com.example.ui.viewmodel.MainUiState

@Composable
fun OrdersDashboardScreen(
    uiState: MainUiState,
    onToggleLanguage: () -> Unit,
    onRefresh: () -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (OrderStatus?) -> Unit,
    onOrderClick: (String) -> Unit,
    onBookParcelClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val user = uiState.currentUser ?: return

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter)
        ) {
            // Top Gradient Emerald Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary,
                                Color(0xFF0E6861)
                            )
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.welcomeBack}, ${user.name.substringBefore(" ")}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = when (user.role) {
                                            UserRole.ADMIN -> strings.roleAdmin
                                            UserRole.DRIVER -> strings.roleDriver
                                            UserRole.CUSTOMER -> strings.roleCustomer
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondary
                                ) {
                                    Text(
                                        text = if (uiState.settings.connectionMode == ConnectionMode.LOCAL_SANDBOX) {
                                            "SANDBOX"
                                        } else {
                                            "LIVE API"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (uiState.settings.connectionMode == ConnectionMode.REMOTE_API) {
                                IconButton(
                                    onClick = onRefresh,
                                    modifier = Modifier.testTag("refresh_orders_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = strings.refresh,
                                        tint = Color.White
                                    )
                                }
                            }
                            LanguageToggleChip(onToggle = onToggleLanguage)
                        }
                    }

                    // Admin KPI Strip or Driver / Customer Summary
                    Spacer(modifier = Modifier.height(14.dp))
                    if (user.role == UserRole.ADMIN) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KpiTile(
                                label = strings.totalOrders,
                                value = uiState.adminSummary.totalOrders.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                label = strings.pendingOrders,
                                value = uiState.adminSummary.pendingOrders.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                label = strings.outForDeliveryCount,
                                value = uiState.adminSummary.inTransitOrders.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                label = strings.activeDriversCount,
                                value = uiState.adminSummary.activeDrivers.toString(),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        val activeCount = uiState.orders.count {
                            it.status != OrderStatus.DELIVERED && it.status != OrderStatus.CANCELLED
                        }
                        val deliveredCount = uiState.orders.count { it.status == OrderStatus.DELIVERED }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            KpiTile(
                                label = strings.activeShipments,
                                value = activeCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            KpiTile(
                                label = strings.deliveredOrders,
                                value = deliveredCount.toString(),
                                modifier = Modifier.weight(1f)
                            )
                            if (user.role == UserRole.DRIVER && !user.vehicleInfo.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color.White.copy(alpha = 0.14f),
                                    modifier = Modifier.weight(1.6f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DirectionsCar,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = strings.vehicleLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFFD0EAE6)
                                            )
                                            Text(
                                                text = user.vehicleInfo,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Search & Filter Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("${strings.trackingNumber} / ${strings.recipientName} / ${strings.emirateLabel}") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Filled.Clear, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("orders_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = uiState.selectedStatusFilter == null,
                        onClick = { onFilterChange(null) },
                        label = { Text(strings.allFilter) },
                        modifier = Modifier.testTag("filter_chip_all")
                    )
                    val statuses = listOf(
                        OrderStatus.PENDING to strings.statusPending,
                        OrderStatus.ASSIGNED to strings.statusAssigned,
                        OrderStatus.PICKED_UP to strings.statusPickedUp,
                        OrderStatus.OUT_FOR_DELIVERY to strings.statusOutForDelivery,
                        OrderStatus.DELIVERED to strings.statusDelivered
                    )
                    statuses.forEach { (status, label) ->
                        FilterChip(
                            selected = uiState.selectedStatusFilter == status,
                            onClick = {
                                onFilterChange(if (uiState.selectedStatusFilter == status) null else status)
                            },
                            label = { Text(label) },
                            modifier = Modifier.testTag("filter_chip_${status.apiValue.lowercase()}")
                        )
                    }
                }
            }

            // Orders List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (uiState.orders.isEmpty()) {
                    item {
                        EmptyOrdersState(role = user.role)
                    }
                } else {
                    items(uiState.orders, key = { it.id }) { order ->
                        OrderSummaryCard(
                            order = order,
                            onClick = { onOrderClick(order.id) }
                        )
                    }
                }
            }
        }

        // FAB for Customer & Admin to quickly book a parcel
        if (user.role == UserRole.CUSTOMER || user.role == UserRole.ADMIN) {
            FloatingActionButton(
                onClick = onBookParcelClick,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("fab_book_parcel")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.newParcelOrder)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.navBook, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun KpiTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFFD0EAE6),
                maxLines = 1
            )
        }
    }
}
