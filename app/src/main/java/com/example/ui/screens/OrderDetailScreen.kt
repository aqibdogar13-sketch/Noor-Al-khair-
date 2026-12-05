package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.localization.AppLanguage
import com.example.localization.LocalAppLanguage
import com.example.localization.LocalAppStrings
import com.example.model.OrderStatus
import com.example.model.ParcelOrder
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    order: ParcelOrder?,
    currentUser: UserProfile,
    drivers: List<UserProfile>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onAssignDriver: (String) -> Unit,
    onUpdateStatus: (OrderStatus) -> Unit,
    onVerifyOtp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val isArabic = LocalAppLanguage.current == AppLanguage.AR

    var showAssignDialog by remember { mutableStateOf(false) }
    var otpInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = order?.trackingNumber ?: strings.orderDetails,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        )

        if (order == null) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(strings.noOrdersTitle, style = MaterialTheme.typography.bodyLarge)
            }
            return
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Summary Card
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = strings.trackingNumber,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = order.trackingNumber,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            StatusBadge(status = order.status)
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        DetailRow(
                            icon = Icons.Filled.Inventory2,
                            label = strings.parcelDescription,
                            value = "${order.parcelDescription} • ${order.weightKg} ${strings.kgUnit}"
                        )
                        DetailRow(
                            icon = Icons.Filled.LocationOn,
                            label = strings.pickupDetails,
                            value = "${if (isArabic) order.branchNameAr else order.branchNameEn} — ${order.pickupAddress}"
                        )
                        DetailRow(
                            icon = Icons.Filled.Person,
                            label = strings.dropoffDetails,
                            value = "${order.recipientName} (${order.emirate})\n${order.deliveryAddress}"
                        )
                        DetailRow(
                            icon = Icons.Filled.Phone,
                            label = strings.recipientPhone,
                            value = order.recipientPhone
                        )
                        DetailRow(
                            icon = Icons.Filled.DirectionsCar,
                            label = strings.assignedDriver,
                            value = order.driverName?.let { "$it (${order.driverPhone ?: ""})" } ?: strings.unassigned
                        )

                        if (order.codAmountAed > 0.0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = strings.codAmountAed,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "${order.codAmountAed.toInt()} ${strings.aedCurrency}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }

                // OTP Highlight Card when Out For Delivery
                if (order.status == OrderStatus.OUT_FOR_DELIVERY && !order.deliveryOtp.isNullOrBlank()) {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer
                        ),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Key,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = strings.deliveryOtpLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = order.deliveryOtp,
                                style = MaterialTheme.typography.displaySmall.copy(letterSpacing = 6.sp),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("order_demo_otp_text")
                            )
                            Text(
                                text = if (currentUser.role == UserRole.CUSTOMER) {
                                    strings.deliveryOtpHintCustomer
                                } else {
                                    strings.deliveryOtpHintDriver
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                // Role-Based Action Panel
                RoleActionCard(
                    order = order,
                    role = currentUser.role,
                    isBusy = isBusy,
                    otpInput = otpInput,
                    onOtpInputChange = { otpInput = it },
                    onOpenAssignDialog = { showAssignDialog = true },
                    onUpdateStatus = onUpdateStatus,
                    onVerifyOtp = { onVerifyOtp(otpInput) }
                )

                // Timeline Events
                if (order.events.isNotEmpty()) {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = strings.timelineTitle,
                                style = MaterialTheme.typography.titleMedium
                            )
                            order.events.forEach { ev ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isArabic) ev.noteAr else ev.noteEn,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "${ev.actorName} • ${formatTimestamp(ev.timestampMillis)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showAssignDialog && order != null) {
        AssignDriverDialog(
            drivers = drivers,
            currentDriverId = order.driverId,
            onDismiss = { showAssignDialog = false },
            onConfirm = { driverId ->
                showAssignDialog = false
                onAssignDriver(driverId)
            }
        )
    }
}

@Composable
private fun RoleActionCard(
    order: ParcelOrder,
    role: UserRole,
    isBusy: Boolean,
    otpInput: String,
    onOtpInputChange: (String) -> Unit,
    onOpenAssignDialog: () -> Unit,
    onUpdateStatus: (OrderStatus) -> Unit,
    onVerifyOtp: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isTerminal = order.status == OrderStatus.DELIVERED || order.status == OrderStatus.CANCELLED
    if (isTerminal) return

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (role == UserRole.ADMIN) {
                Button(
                    onClick = onOpenAssignDialog,
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_assign_driver_button")
                ) {
                    Icon(Icons.Filled.DirectionsCar, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.assignDriver)
                }

                if (order.status == OrderStatus.ASSIGNED) {
                    OutlinedButton(
                        onClick = { onUpdateStatus(OrderStatus.PICKED_UP) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_mark_picked_up_button")
                    ) {
                        Text(strings.markPickedUp)
                    }
                }
                if (order.status == OrderStatus.PICKED_UP) {
                    OutlinedButton(
                        onClick = { onUpdateStatus(OrderStatus.OUT_FOR_DELIVERY) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_mark_out_for_delivery_button")
                    ) {
                        Text(strings.markOutForDelivery)
                    }
                }
                if (order.status == OrderStatus.OUT_FOR_DELIVERY) {
                    OtpVerificationSection(
                        otpInput = otpInput,
                        onOtpInputChange = onOtpInputChange,
                        isBusy = isBusy,
                        onVerify = onVerifyOtp
                    )
                }
                OutlinedButton(
                    onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_cancel_order_button")
                ) {
                    Text(strings.cancelOrder)
                }
            } else if (role == UserRole.DRIVER) {
                when (order.status) {
                    OrderStatus.ASSIGNED -> {
                        Button(
                            onClick = { onUpdateStatus(OrderStatus.PICKED_UP) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("driver_mark_picked_up_button")
                        ) {
                            Icon(Icons.Filled.Inventory2, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.markPickedUp)
                        }
                    }
                    OrderStatus.PICKED_UP -> {
                        Button(
                            onClick = { onUpdateStatus(OrderStatus.OUT_FOR_DELIVERY) },
                            enabled = !isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("driver_mark_out_for_delivery_button")
                        ) {
                            Icon(Icons.Filled.LocalShipping, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(strings.markOutForDelivery)
                        }
                    }
                    OrderStatus.OUT_FOR_DELIVERY -> {
                        OtpVerificationSection(
                            otpInput = otpInput,
                            onOtpInputChange = onOtpInputChange,
                            isBusy = isBusy,
                            onVerify = onVerifyOtp
                        )
                    }
                    else -> Unit
                }
            } else if (role == UserRole.CUSTOMER && order.status == OrderStatus.PENDING) {
                OutlinedButton(
                    onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("customer_cancel_order_button")
                ) {
                    Text(strings.cancelOrder)
                }
            }
        }
    }
}

@Composable
private fun OtpVerificationSection(
    otpInput: String,
    onOtpInputChange: (String) -> Unit,
    isBusy: Boolean,
    onVerify: () -> Unit
) {
    val strings = LocalAppStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            text = strings.verifyDeliveryOtp,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        OutlinedTextField(
            value = otpInput,
            onValueChange = { if (it.length <= 6) onOtpInputChange(it) },
            label = { Text(strings.enterOtpCode) },
            placeholder = { Text(strings.otpPlaceholder) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("driver_otp_input")
        )
        Button(
            onClick = onVerify,
            enabled = !isBusy && otpInput.isNotBlank(),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("verify_otp_submit_button")
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.verifyAndComplete)
        }
    }
}

@Composable
private fun AssignDriverDialog(
    drivers: List<UserProfile>,
    currentDriverId: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedId by remember {
        mutableStateOf(currentDriverId ?: drivers.firstOrNull()?.id.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.selectDriver) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                drivers.forEach { driver ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedId = driver.id }
                            .padding(vertical = 8.dp, horizontal = 4.dp)
                            .testTag("driver_option_${driver.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedId == driver.id,
                            onClick = { selectedId = driver.id }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = driver.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = driver.vehicleInfo ?: driver.phone,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (selectedId.isNotBlank()) onConfirm(selectedId) },
                enabled = selectedId.isNotBlank(),
                modifier = Modifier.testTag("confirm_assign_driver_button")
            ) {
                Text(strings.confirmAssign)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.back)
            }
        }
    )
}

@Composable
private fun DetailRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
