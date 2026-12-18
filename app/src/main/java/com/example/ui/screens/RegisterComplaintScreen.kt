package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Complaint
import com.example.data.ComplaintCategory
import com.example.data.GramStrings
import com.example.data.categoryLabel
import com.example.ui.components.GoogleSignInCard
import com.example.ui.components.GramConnectFooter
import com.example.ui.theme.ErrorBg
import com.example.ui.theme.ErrorBorder
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ForestGreen
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.FreshGreen
import com.example.ui.theme.InfoBg
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBorder
import com.example.ui.theme.LightGreenWash
import com.example.ui.theme.MintSurface
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftGreenBorder
import com.example.ui.theme.SoftGreenTint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.viewmodel.RegistrationFormState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterComplaintScreen(
    strings: GramStrings,
    isKannada: Boolean,
    isSignedIn: Boolean,
    authError: String?,
    formState: RegistrationFormState,
    onAuthSuccess: () -> Unit,
    onAuthError: (String?) -> Unit,
    onFullNameChange: (String) -> Unit,
    onMobileChange: (String) -> Unit,
    onVillageChange: (String) -> Unit,
    onGramPanchayatChange: (String) -> Unit,
    onDistrictChange: (String) -> Unit,
    onTalukChange: (String) -> Unit,
    onCategoryChange: (ComplaintCategory) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onImageSelected: (android.content.Context, android.net.Uri) -> Unit,
    onRemoveImage: () -> Unit,
    onSubmit: () -> Unit,
    onTrackComplaint: (Complaint) -> Unit,
    onResetForm: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var categoryExpanded by remember { mutableStateOf(false) }
    var copiedBanner by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onImageSelected(context, uri)
        }
    }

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
                modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = strings.registerHeading,
                    style = MaterialTheme.typography.headlineLarge,
                    color = ForestGreenDark,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = strings.registerSubtitle,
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
        } else if (formState.submittedComplaint != null) {
            val submitted = formState.submittedComplaint
            item {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .testTag("registration_success_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = PureWhite,
                    border = BorderStroke(1.5.dp, FreshGreen),
                    shadowElevation = 3.dp
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(SoftGreenTint),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = FreshGreen,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Text(
                            text = strings.regSuccessTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = ForestGreenDark,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.regSuccessSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = LightGreenWash,
                            border = BorderStroke(1.dp, SoftGreenBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = strings.yourComplaintId,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextSecondary
                                )
                                Text(
                                    text = submitted.registrationId,
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = ForestGreen,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("generated_complaint_id")
                                )
                                TextButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(submitted.registrationId))
                                        copiedBanner = true
                                    },
                                    modifier = Modifier.testTag("copy_complaint_id_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ContentCopy,
                                        contentDescription = strings.copyIdBtn,
                                        tint = FreshGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (copiedBanner) strings.copiedMsg else strings.copyIdBtn,
                                        color = FreshGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // Clearly labelled Simulated Demo SMS Notification
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = InfoBg,
                            border = BorderStroke(1.dp, InfoBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Sms,
                                    contentDescription = null,
                                    tint = InfoBlue,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = strings.demoSmsLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InfoBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.demoSmsBody.format(submitted.registrationId),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onTrackComplaint(submitted) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = FreshGreen),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("success_track_button")
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.trackNowBtn, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    copiedBanner = false
                                    onResetForm()
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ForestGreen),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("register_another_button")
                            ) {
                                Text(strings.fileAnotherBtn, color = ForestGreen, maxLines = 1)
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 820.dp)
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, SoftGreenBorder),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val twoColumn = maxWidth >= 520.dp
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                if (twoColumn) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        FormField(
                                            value = formState.fullName,
                                            onValueChange = onFullNameChange,
                                            label = strings.fullNameLabel,
                                            placeholder = strings.fullNamePlaceholder,
                                            error = formState.fieldErrors["fullName"],
                                            tag = "input_full_name",
                                            modifier = Modifier.weight(1f)
                                        )
                                        FormField(
                                            value = formState.mobileNumber,
                                            onValueChange = onMobileChange,
                                            label = strings.mobileLabel,
                                            placeholder = strings.mobilePlaceholder,
                                            error = formState.fieldErrors["mobileNumber"],
                                            keyboardType = KeyboardType.Phone,
                                            tag = "input_mobile",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        FormField(
                                            value = formState.village,
                                            onValueChange = onVillageChange,
                                            label = strings.villageLabel,
                                            placeholder = strings.villagePlaceholder,
                                            error = formState.fieldErrors["village"],
                                            tag = "input_village",
                                            modifier = Modifier.weight(1f)
                                        )
                                        FormField(
                                            value = formState.gramPanchayat,
                                            onValueChange = onGramPanchayatChange,
                                            label = strings.gpLabel,
                                            placeholder = strings.gpPlaceholder,
                                            error = formState.fieldErrors["gramPanchayat"],
                                            tag = "input_gp",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        FormField(
                                            value = formState.district,
                                            onValueChange = onDistrictChange,
                                            label = strings.districtLabel,
                                            placeholder = strings.districtPlaceholder,
                                            error = formState.fieldErrors["district"],
                                            tag = "input_district",
                                            modifier = Modifier.weight(1f)
                                        )
                                        FormField(
                                            value = formState.taluk,
                                            onValueChange = onTalukChange,
                                            label = strings.talukLabel,
                                            placeholder = strings.talukPlaceholder,
                                            error = formState.fieldErrors["taluk"],
                                            tag = "input_taluk",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                } else {
                                    FormField(
                                        value = formState.fullName,
                                        onValueChange = onFullNameChange,
                                        label = strings.fullNameLabel,
                                        placeholder = strings.fullNamePlaceholder,
                                        error = formState.fieldErrors["fullName"],
                                        tag = "input_full_name"
                                    )
                                    FormField(
                                        value = formState.mobileNumber,
                                        onValueChange = onMobileChange,
                                        label = strings.mobileLabel,
                                        placeholder = strings.mobilePlaceholder,
                                        error = formState.fieldErrors["mobileNumber"],
                                        keyboardType = KeyboardType.Phone,
                                        tag = "input_mobile"
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        FormField(
                                            value = formState.village,
                                            onValueChange = onVillageChange,
                                            label = strings.villageLabel,
                                            placeholder = strings.villagePlaceholder,
                                            error = formState.fieldErrors["village"],
                                            tag = "input_village",
                                            modifier = Modifier.weight(1f)
                                        )
                                        FormField(
                                            value = formState.gramPanchayat,
                                            onValueChange = onGramPanchayatChange,
                                            label = strings.gpLabel,
                                            placeholder = strings.gpPlaceholder,
                                            error = formState.fieldErrors["gramPanchayat"],
                                            tag = "input_gp",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        FormField(
                                            value = formState.district,
                                            onValueChange = onDistrictChange,
                                            label = strings.districtLabel,
                                            placeholder = strings.districtPlaceholder,
                                            error = formState.fieldErrors["district"],
                                            tag = "input_district",
                                            modifier = Modifier.weight(1f)
                                        )
                                        FormField(
                                            value = formState.taluk,
                                            onValueChange = onTalukChange,
                                            label = strings.talukLabel,
                                            placeholder = strings.talukPlaceholder,
                                            error = formState.fieldErrors["taluk"],
                                            tag = "input_taluk",
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        // Category Dropdown
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = strings.categoryLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = ForestGreen
                            )
                            ExposedDropdownMenuBox(
                                expanded = categoryExpanded,
                                onExpandedChange = { categoryExpanded = it }
                            ) {
                                OutlinedTextField(
                                    value = strings.categoryLabel(formState.category, isKannada),
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = FreshGreen,
                                        unfocusedBorderColor = SoftGreenBorder,
                                        focusedContainerColor = PureWhite,
                                        unfocusedContainerColor = LightGreenWash
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                        .fillMaxWidth()
                                        .testTag("category_dropdown")
                                )
                                ExposedDropdownMenu(
                                    expanded = categoryExpanded,
                                    onDismissRequest = { categoryExpanded = false }
                                ) {
                                    ComplaintCategory.entries.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(strings.categoryLabel(cat, isKannada)) },
                                            onClick = {
                                                onCategoryChange(cat)
                                                categoryExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // Description Field
                        FormField(
                            value = formState.description,
                            onValueChange = onDescriptionChange,
                            label = strings.descriptionLabel,
                            placeholder = strings.descriptionPlaceholder,
                            error = formState.fieldErrors["description"],
                            singleLine = false,
                            minLines = 4,
                            tag = "input_description"
                        )

                        // Image Upload Section (Zero-Permission Photo Picker)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = strings.uploadImageLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = ForestGreen
                            )
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = LightGreenWash,
                                border = BorderStroke(1.dp, if (formState.photoError != null) ErrorRed else SoftGreenBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = formState.photoName ?: strings.uploadImageHint,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        OutlinedButton(
                                            onClick = {
                                                photoPickerLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, ForestGreen),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("choose_photo_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AddPhotoAlternate,
                                                contentDescription = strings.chooseImageBtn,
                                                tint = ForestGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.chooseImageBtn, color = ForestGreen, maxLines = 1)
                                        }
                                    }

                                    formState.photoPreview?.let { bmp ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(170.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        ) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = strings.evidencePhotoLabel,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                            Surface(
                                                onClick = onRemoveImage,
                                                color = PureWhite.copy(alpha = 0.92f),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(8.dp)
                                                    .height(48.dp)
                                                    .testTag("remove_photo_button")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = strings.removeImageBtn,
                                                        tint = ErrorRed,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        strings.removeImageBtn,
                                                        color = ErrorRed,
                                                        style = MaterialTheme.typography.labelMedium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (formState.photoError != null) {
                                Text(
                                    text = formState.photoError,
                                    color = ErrorRed,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }

                        if (!formState.submitError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ErrorBg,
                                border = BorderStroke(1.dp, ErrorBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = formState.submitError,
                                    color = ErrorRed,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        Button(
                            onClick = onSubmit,
                            enabled = !formState.isSubmitting,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FreshGreen,
                                contentColor = PureWhite
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("submit_complaint_button")
                        ) {
                            if (formState.isSubmitting) {
                                CircularProgressIndicator(
                                    color = PureWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(strings.submittingText, style = MaterialTheme.typography.titleSmall)
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(strings.submitComplaintBtn, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
            }
        }

        item {
            GramConnectFooter(strings = strings, modifier = Modifier.widthIn(max = 820.dp))
        }
    }
}

@Composable
private fun FormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    error: String?,
    tag: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    minLines: Int = 1
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = ForestGreen
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    color = TextMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            isError = error != null,
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = FreshGreen,
                unfocusedBorderColor = SoftGreenBorder,
                focusedContainerColor = PureWhite,
                unfocusedContainerColor = LightGreenWash,
                errorBorderColor = ErrorRed
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(tag)
        )
        if (error != null) {
            Text(
                text = error,
                color = ErrorRed,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
