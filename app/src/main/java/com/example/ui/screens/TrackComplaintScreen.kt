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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Complaint
import com.example.data.ComplaintCategory
import com.example.data.ComplaintStatus
import com.example.data.GramStrings
import com.example.data.ImageProcessor
import com.example.data.categoryLabel
import com.example.data.statusDisplayLabel
import com.example.ui.components.GoogleSignInCard
import com.example.ui.components.GramConnectFooter
import com.example.ui.components.StatusBadge
import com.example.ui.components.formatTimestamp
import com.example.ui.components.statusStepIndex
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
import com.example.viewmodel.TrackUiState

@Composable
fun TrackComplaintScreen(
    strings: GramStrings,
    isKannada: Boolean,
    isSignedIn: Boolean,
    authError: String?,
    trackState: TrackUiState,
    recentComplaints: List<Complaint>,
    onAuthSuccess: () -> Unit,
    onAuthError: (String?) -> Unit,
    onIdChange: (String) -> Unit,
    onMobileChange: (String) -> Unit,
    onTrackClick: () -> Unit,
    onSelectRecent: (Complaint) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MintSurface),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = strings.trackHeading,
                    style = MaterialTheme.typography.headlineLarge,
                    color = ForestGreenDark,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.trackSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        if (!isSignedIn) {
            item {
                GoogleSignInCard(
                    title = strings.citizenSignInTitle,
                    description = strings.citizenSignInDesc,
                    buttonLabel = strings.signInWithGoogle,
                    errorMessage = authError,
                    onAuthSuccess = onAuthSuccess,
                    onAuthError = onAuthError,
                    modifier = Modifier.widthIn(max = 560.dp)
                )
            }
        } else {
            item {
                Surface(
                    modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, SoftGreenBorder),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = strings.regIdInputLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = ForestGreen
                            )
                            OutlinedTextField(
                                value = trackState.registrationIdInput,
                                onValueChange = onIdChange,
                                placeholder = { Text(strings.regIdInputPlaceholder, color = TextMuted) },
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
                                    .testTag("track_id_input")
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = strings.mobileInputLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = ForestGreen
                            )
                            OutlinedTextField(
                                value = trackState.mobileInput,
                                onValueChange = onMobileChange,
                                placeholder = { Text(strings.mobileInputPlaceholder, color = TextMuted) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = FreshGreen,
                                    unfocusedBorderColor = SoftGreenBorder,
                                    focusedContainerColor = PureWhite,
                                    unfocusedContainerColor = LightGreenWash
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("track_mobile_input")
                            )
                        }

                        if (!trackState.error.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ErrorBg,
                                border = BorderStroke(1.dp, ErrorBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = trackState.error,
                                    color = ErrorRed,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onTrackClick,
                            enabled = !trackState.isSearching,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FreshGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("track_status_button")
                        ) {
                            if (trackState.isSearching) {
                                CircularProgressIndicator(
                                    color = PureWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(strings.searchingText)
                            } else {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.trackStatusBtn, style = MaterialTheme.typography.titleSmall)
                            }
                        }

                        if (recentComplaints.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.myRecentIdsLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextMuted
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    recentComplaints.take(6).forEach { item ->
                                        AssistChip(
                                            onClick = { onSelectRecent(item) },
                                            label = {
                                                Text(
                                                    text = item.registrationId,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = ForestGreen
                                                )
                                            },
                                            colors = AssistChipDefaults.assistChipColors(
                                                containerColor = SoftGreenTint
                                            ),
                                            border = BorderStroke(1.dp, SoftGreenBorder)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (trackState.notFound) {
                item {
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .testTag("track_not_found_card"),
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, ErrorBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = ErrorRed,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = strings.noComplaintFound,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            trackState.result?.let { complaint ->
                item {
                    TrackedComplaintDetailCard(
                        complaint = complaint,
                        strings = strings,
                        isKannada = isKannada,
                        modifier = Modifier.widthIn(max = 760.dp)
                    )
                }
            }
        }

        item {
            GramConnectFooter(strings = strings, modifier = Modifier.widthIn(max = 760.dp))
        }
    }
}

@Composable
private fun TrackedComplaintDetailCard(
    complaint: Complaint,
    strings: GramStrings,
    isKannada: Boolean,
    modifier: Modifier = Modifier
) {
    val photoBitmap = remember(complaint.photoBase64) {
        ImageProcessor.decodeBase64ToBitmap(complaint.photoBase64)
    }
    val status = ComplaintStatus.fromKey(complaint.status)
    val category = ComplaintCategory.fromKey(complaint.category)
    val activeStep = statusStepIndex(complaint.status)
    val isRejected = status == ComplaintStatus.REJECTED

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tracked_complaint_card"),
        shape = RoundedCornerShape(20.dp),
        color = PureWhite,
        border = BorderStroke(1.dp, SoftGreenBorder),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.yourComplaintId,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = complaint.registrationId,
                        style = MaterialTheme.typography.titleLarge,
                        color = ForestGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
                StatusBadge(statusKey = complaint.status, isKannada = isKannada)
            }

            HorizontalDivider(color = SoftGreenBorder)

            // Progress Timeline
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.progressTimelineLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = ForestGreenDark,
                    fontWeight = FontWeight.Bold
                )
                val steps = listOf(
                    ComplaintStatus.SUBMITTED,
                    ComplaintStatus.UNDER_REVIEW,
                    ComplaintStatus.IN_PROGRESS,
                    if (isRejected) ComplaintStatus.REJECTED else ComplaintStatus.RESOLVED
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    steps.forEachIndexed { idx, stepStatus ->
                        val reached = idx <= activeStep
                        val dotColor = when {
                            reached && stepStatus == ComplaintStatus.REJECTED -> ErrorRed
                            reached -> FreshGreen
                            else -> SoftGreenBorder
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(3.dp)
                                        .background(
                                            if (idx == 0) androidx.compose.ui.graphics.Color.Transparent
                                            else if (idx <= activeStep) dotColor else SoftGreenBorder
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(dotColor),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (reached && stepStatus == ComplaintStatus.REJECTED) {
                                        Icon(
                                            Icons.Rounded.Cancel,
                                            contentDescription = null,
                                            tint = PureWhite,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else if (reached) {
                                        Icon(
                                            Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = PureWhite,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(3.dp)
                                        .background(
                                            if (idx == steps.lastIndex) androidx.compose.ui.graphics.Color.Transparent
                                            else if (idx < activeStep) FreshGreen else SoftGreenBorder
                                        )
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = statusDisplayLabel(stepStatus, isKannada),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (reached) ForestGreenDark else TextMuted,
                                fontWeight = if (reached) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = SoftGreenBorder)

            DetailInfoRow(icon = Icons.Rounded.Person, label = strings.citizenNameLabel, value = complaint.fullName)
            DetailInfoRow(
                icon = Icons.Rounded.LocationOn,
                label = "${strings.villageLabel} / ${strings.districtLabel}",
                value = "${complaint.village}, ${complaint.gramPanchayat}, ${complaint.taluk}, ${complaint.district}"
            )
            DetailInfoRow(
                icon = Icons.Rounded.Schedule,
                label = strings.registrationDateLabel,
                value = formatTimestamp(complaint.createdAt)
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SoftGreenTint
            ) {
                Text(
                    text = "${strings.categoryLabel}: ${strings.categoryLabel(category, isKannada)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = ForestGreen,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.descriptionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = ForestGreen
                )
                Text(
                    text = complaint.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LightGreenWash,
                border = BorderStroke(1.dp, SoftGreenBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = strings.adminRemarksLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = ForestGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = complaint.adminRemarks?.takeIf { it.isNotBlank() } ?: strings.noRemarksYet,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }

            photoBitmap?.let { bmp ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.evidencePhotoLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = ForestGreen
                    )
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = strings.evidencePhotoLabel,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = FreshGreen,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            Text(text = value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Medium)
        }
    }
}
