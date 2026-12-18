package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import com.example.data.Complaint
import com.example.data.ComplaintCategory
import com.example.data.ComplaintStats
import com.example.data.ComplaintStatus
import com.example.data.GramStrings
import com.example.data.ImageProcessor
import com.example.data.categoryLabel
import com.example.data.statusDisplayLabel
import com.example.firebase.ADMIN_EMAIL
import com.example.firebase.signOutFromGramConnect
import com.example.ui.components.GoogleSignInCard
import com.example.ui.components.GramConnectFooter
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.ErrorBg
import com.example.ui.theme.ErrorBorder
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.LightGreenWash
import com.example.ui.theme.MintSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGreenBorder
import com.example.ui.theme.SoftGreenTint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.AdminUiState

@Composable
fun AdminDashboardScreen(
    strings: GramStrings,
    isKannada: Boolean,
    isSignedIn: Boolean,
    isAdmin: Boolean,
    userEmail: String?,
    authError: String?,
    adminStats: ComplaintStats,
    complaints: List<Complaint>,
    adminState: AdminUiState,
    onAuthSuccess: () -> Unit,
    onAuthError: (String?) -> Unit,
    onSignOutComplete: () -> Unit,
    onBeforeSignOut: () -> Unit,
    onSearchChange: (String) -> Unit,
    onCategoryFilter: (String) -> Unit,
    onStatusFilter: (String) -> Unit,
    onOpenComplaint: (Complaint?) -> Unit,
    onSaveUpdate: (String, ComplaintStatus, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val filteredComplaints = remember(
        complaints,
        adminState.searchQuery,
        adminState.selectedCategory,
        adminState.selectedStatus
    ) {
        val q = adminState.searchQuery.trim().lowercase()
        complaints.filter { c ->
            val matchCat = adminState.selectedCategory == "All" || c.category == adminState.selectedCategory
            val matchStatus = adminState.selectedStatus == "All" || c.status == adminState.selectedStatus
            val matchSearch = q.isEmpty() ||
                c.registrationId.lowercase().contains(q) ||
                c.fullName.lowercase().contains(q) ||
                c.village.lowercase().contains(q) ||
                c.district.lowercase().contains(q) ||
                c.mobileNumber.contains(q)
            matchCat && matchStatus && matchSearch
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MintSurface),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .widthIn(max = 980.dp)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.adminHeading,
                        style = MaterialTheme.typography.headlineLarge,
                        color = ForestGreenDark,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.adminSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                if (isSignedIn) {
                    OutlinedButton(
                        onClick = {
                            onBeforeSignOut()
                            signOutFromGramConnect(credentialManager, scope, onSignOutComplete)
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, SoftGreenBorder),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = strings.signOutBtn,
                            tint = ForestGreen,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(strings.signOutBtn, color = ForestGreen, maxLines = 1)
                    }
                }
            }
        }

        if (!isSignedIn) {
            item {
                GoogleSignInCard(
                    title = strings.adminLoginBtn,
                    description = strings.adminAccessDeniedDesc,
                    buttonLabel = strings.signInWithGoogle,
                    errorMessage = authError,
                    onAuthSuccess = onAuthSuccess,
                    onAuthError = onAuthError,
                    modifier = Modifier.widthIn(max = 560.dp)
                )
            }
        } else if (!isAdmin) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, SoftGreenBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(ErrorBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Text(
                            text = strings.adminAccessDeniedTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = ForestGreenDark,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${strings.adminAccessDeniedDesc}\nSigned in as: ${userEmail ?: "—"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "Authorized administrator account: $ADMIN_EMAIL",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }
            }
        } else {
            // Admin Stat Summary Grid
            item {
                Row(
                    modifier = Modifier
                        .widthIn(max = 980.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AdminStatCard(
                        value = adminStats.total.toString(),
                        label = strings.statTotal,
                        accent = ForestGreen,
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatCard(
                        value = adminStats.pending.toString(),
                        label = strings.statPending,
                        accent = Color(0xFF92400E),
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatCard(
                        value = adminStats.inProgress.toString(),
                        label = strings.statInProgress,
                        accent = Color(0xFF3730A3),
                        modifier = Modifier.weight(1f)
                    )
                    AdminStatCard(
                        value = adminStats.resolved.toString(),
                        label = strings.statResolved,
                        accent = FreshGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Search & Filter Controls
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, SoftGreenBorder),
                    modifier = Modifier
                        .widthIn(max = 980.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = adminState.searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text(strings.searchComplaintsPlaceholder, color = TextMuted) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = ForestGreen) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = FreshGreen,
                                unfocusedBorderColor = SoftGreenBorder,
                                focusedContainerColor = PureWhite,
                                unfocusedContainerColor = LightGreenWash
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_search_input")
                        )

                        // Status Filter Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            val allOption = "All"
                            FilterChip(
                                selected = adminState.selectedStatus == allOption,
                                onClick = { onStatusFilter(allOption) },
                                label = { Text(strings.allFilter, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForestGreen,
                                    selectedLabelColor = PureWhite
                                )
                            )
                            ComplaintStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = adminState.selectedStatus == st.key,
                                    onClick = { onStatusFilter(st.key) },
                                    label = { Text(statusDisplayLabel(st, isKannada), maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ForestGreen,
                                        selectedLabelColor = PureWhite
                                    )
                                )
                            }
                        }

                        // Category Filter Chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = adminState.selectedCategory == "All",
                                onClick = { onCategoryFilter("All") },
                                label = { Text(strings.allFilter, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FreshGreen,
                                    selectedLabelColor = PureWhite
                                )
                            )
                            ComplaintCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = adminState.selectedCategory == cat.key,
                                    onClick = { onCategoryFilter(cat.key) },
                                    label = { Text(strings.categoryLabel(cat, isKannada), maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FreshGreen,
                                        selectedLabelColor = PureWhite
                                    )
                                )
                            }
                        }
                    }
                }
            }

            if (filteredComplaints.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, SoftGreenBorder),
                        modifier = Modifier
                            .widthIn(max = 980.dp)
                            .fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Inbox,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = strings.noComplaintsYet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            } else {
                items(filteredComplaints, key = { it.id }) { item ->
                    AdminComplaintRowCard(
                        complaint = item,
                        strings = strings,
                        isKannada = isKannada,
                        onOpen = { onOpenComplaint(item) },
                        modifier = Modifier.widthIn(max = 980.dp)
                    )
                }
            }
        }

        item {
            GramConnectFooter(strings = strings, modifier = Modifier.widthIn(max = 980.dp))
        }
    }

    adminState.selectedComplaint?.let { selected ->
        AdminComplaintDetailDialog(
            complaint = selected,
            strings = strings,
            isKannada = isKannada,
            isUpdating = adminState.isUpdating,
            errorMessage = adminState.updateError,
            successMessage = adminState.updateSuccessMessage,
            onDismiss = { onOpenComplaint(null) },
            onSave = { newStatus, remarks ->
                onSaveUpdate(selected.id, newStatus, remarks)
            }
        )
    }
}

@Composable
private fun AdminStatCard(
    value: String,
    label: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, SoftGreenBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdminComplaintRowCard(
    complaint: Complaint,
    strings: GramStrings,
    isKannada: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val category = ComplaintCategory.fromKey(complaint.category)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("admin_complaint_card_${complaint.registrationId}"),
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, SoftGreenBorder),
        shadowElevation = 1.dp,
        onClick = onOpen
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = complaint.registrationId,
                    style = MaterialTheme.typography.titleSmall,
                    color = ForestGreen,
                    fontWeight = FontWeight.Bold
                )
                StatusBadge(statusKey = complaint.status, isKannada = isKannada)
            }
            Text(
                text = "${complaint.fullName} • ${complaint.village}, ${complaint.district}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SoftGreenTint
                ) {
                    Text(
                        text = strings.categoryLabel(category, isKannada),
                        style = MaterialTheme.typography.labelSmall,
                        color = ForestGreen,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = strings.viewDetailsBtn,
                    style = MaterialTheme.typography.labelMedium,
                    color = FreshGreen,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminComplaintDetailDialog(
    complaint: Complaint,
    strings: GramStrings,
    isKannada: Boolean,
    isUpdating: Boolean,
    errorMessage: String?,
    successMessage: String?,
    onDismiss: () -> Unit,
    onSave: (ComplaintStatus, String) -> Unit
) {
    var selectedStatus by remember(complaint.id, complaint.status) {
        mutableStateOf(ComplaintStatus.fromKey(complaint.status))
    }
    var remarks by remember(complaint.id, complaint.adminRemarks) {
        mutableStateOf(complaint.adminRemarks.orEmpty())
    }
    var statusExpanded by remember { mutableStateOf(false) }
    val photoBitmap = remember(complaint.photoBase64) {
        ImageProcessor.decodeBase64ToBitmap(complaint.photoBase64)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 560.dp),
            shape = RoundedCornerShape(20.dp),
            color = PureWhite,
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = ForestGreen
                        )
                        Text(
                            text = complaint.registrationId,
                            style = MaterialTheme.typography.titleLarge,
                            color = ForestGreenDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = strings.closeBtn, tint = TextSecondary)
                    }
                }

                HorizontalDivider(color = SoftGreenBorder)

                Text(
                    text = "${complaint.fullName} • ${complaint.mobileNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = "${complaint.village}, ${complaint.gramPanchayat}, ${complaint.taluk}, ${complaint.district}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Text(
                    text = "${strings.registrationDateLabel}: ${formatTimestamp(complaint.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Text(
                    text = complaint.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )

                photoBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = strings.evidencePhotoLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                HorizontalDivider(color = SoftGreenBorder)

                Text(
                    text = strings.updateStatusTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = ForestGreen,
                    fontWeight = FontWeight.Bold
                )

                ExposedDropdownMenuBox(
                    expanded = statusExpanded,
                    onExpandedChange = { statusExpanded = it }
                ) {
                    OutlinedTextField(
                        value = statusDisplayLabel(selectedStatus, isKannada),
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = statusExpanded) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = FreshGreen,
                            unfocusedBorderColor = SoftGreenBorder,
                            unfocusedContainerColor = LightGreenWash
                        ),
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("admin_status_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = statusExpanded,
                        onDismissRequest = { statusExpanded = false }
                    ) {
                        ComplaintStatus.entries.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(statusDisplayLabel(st, isKannada)) },
                                onClick = {
                                    selectedStatus = st
                                    statusExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = remarks,
                    onValueChange = { remarks = it.take(1000) },
                    label = { Text(strings.adminRemarksLabel) },
                    placeholder = { Text(strings.remarksPlaceholder, color = TextMuted) },
                    minLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = FreshGreen,
                        unfocusedBorderColor = SoftGreenBorder,
                        unfocusedContainerColor = LightGreenWash
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_remarks_input")
                )

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ErrorBg,
                        border = BorderStroke(1.dp, ErrorBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            color = ErrorRed,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                if (!successMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SoftGreenTint,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = successMessage,
                            color = ForestGreen,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Button(
                    onClick = { onSave(selectedStatus, remarks) },
                    enabled = !isUpdating,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FreshGreen),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_save_update_button")
                ) {
                    if (isUpdating) {
                        CircularProgressIndicator(
                            color = PureWhite,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(strings.saveUpdateBtn, style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}
