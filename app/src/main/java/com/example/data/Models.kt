package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String, val label: String, val nativeLabel: String) {
    ENGLISH("en", "EN", "English"),
    KANNADA("kn", "ಕನ್ನಡ", "ಕನ್ನಡ (Kannada)")
}

enum class AppDestination {
    HOME,
    REGISTER,
    TRACK,
    ASSISTANT,
    ADMIN
}

enum class ComplaintCategory(val key: String) {
    WATER_SUPPLY("Water Supply"),
    ROAD_PROBLEMS("Road Problems"),
    STREET_LIGHTS("Street Lights"),
    DRAINAGE("Drainage"),
    SANITATION("Sanitation"),
    ELECTRICITY("Electricity"),
    WASTE_MANAGEMENT("Waste Management"),
    OTHER_ISSUES("Other Issues");

    companion object {
        fun fromKey(raw: String): ComplaintCategory =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: OTHER_ISSUES
    }
}

enum class ComplaintStatus(val key: String) {
    SUBMITTED("Submitted"),
    UNDER_REVIEW("Under Review"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved"),
    REJECTED("Rejected");

    companion object {
        fun fromKey(raw: String): ComplaintStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: SUBMITTED
    }
}

@Keep
@IgnoreExtraProperties
data class Complaint(
    @DocumentId val id: String = "",
    val userId: String = "",
    val registrationId: String = "",
    val fullName: String = "",
    val mobileNumber: String = "",
    val village: String = "",
    val gramPanchayat: String = "",
    val district: String = "",
    val taluk: String = "",
    val category: String = ComplaintCategory.WATER_SUPPLY.key,
    val description: String = "",
    val status: String = ComplaintStatus.SUBMITTED.key,
    val adminRemarks: String? = null,
    val photoBase64: String? = null,
    val photoName: String? = null,
    val photoMimeType: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ComplaintDraft(
    val fullName: String = "",
    val mobileNumber: String = "",
    val village: String = "",
    val gramPanchayat: String = "",
    val district: String = "",
    val taluk: String = "",
    val category: ComplaintCategory = ComplaintCategory.WATER_SUPPLY,
    val description: String = "",
    val photoBase64: String? = null,
    val photoName: String? = null,
    val photoMimeType: String? = null
)

data class ComplaintStats(
    val total: Int = 0,
    val pending: Int = 0,
    val inProgress: Int = 0,
    val resolved: Int = 0
)

data class ChatMessage(
    val id: String,
    val text: String,
    val fromAssistant: Boolean,
    val isStreaming: Boolean = false
)

sealed interface ComplaintsUiState {
    data object Idle : ComplaintsUiState
    data object Loading : ComplaintsUiState
    data class Success(val items: List<Complaint>) : ComplaintsUiState
    data class Error(val message: String) : ComplaintsUiState
}
