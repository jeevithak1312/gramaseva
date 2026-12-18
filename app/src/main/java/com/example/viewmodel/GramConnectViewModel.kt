package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.assistant.AiAssistantService
import com.example.assistant.AssistantResponse
import com.example.assistant.VoiceAssistantEngine
import com.example.data.AppDestination
import com.example.data.AppLanguage
import com.example.data.ChatMessage
import com.example.data.Complaint
import com.example.data.ComplaintCategory
import com.example.data.ComplaintDraft
import com.example.data.ComplaintRepository
import com.example.data.ComplaintStats
import com.example.data.ComplaintStatus
import com.example.data.ImagePickResult
import com.example.data.ImageProcessor
import com.example.data.stringsFor
import com.example.firebase.ADMIN_EMAIL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class RegistrationFormState(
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
    val photoMimeType: String? = null,
    val photoPreview: Bitmap? = null,
    val photoError: String? = null,
    val fieldErrors: Map<String, String> = emptyMap(),
    val isSubmitting: Boolean = false,
    val submitError: String? = null,
    val submittedComplaint: Complaint? = null
)

data class TrackUiState(
    val registrationIdInput: String = "",
    val mobileInput: String = "",
    val isSearching: Boolean = false,
    val error: String? = null,
    val notFound: Boolean = false,
    val result: Complaint? = null
)

data class AdminUiState(
    val searchQuery: String = "",
    val selectedCategory: String = "All",
    val selectedStatus: String = "All",
    val selectedComplaint: Complaint? = null,
    val isUpdating: Boolean = false,
    val updateError: String? = null,
    val updateSuccessMessage: String? = null
)

data class MainUiState(
    val language: AppLanguage = AppLanguage.ENGLISH,
    val currentDestination: AppDestination = AppDestination.HOME,
    val userUid: String? = null,
    val userEmail: String? = null,
    val userDisplayName: String? = null,
    val isAdmin: Boolean = false,
    val authError: String? = null,
    val myComplaints: List<Complaint> = emptyList(),
    val adminComplaints: List<Complaint> = emptyList(),
    val statsLoading: Boolean = false,
    val statsError: String? = null,
    val stats: ComplaintStats = ComplaintStats(),
    val adminStats: ComplaintStats = ComplaintStats(),
    val registration: RegistrationFormState = RegistrationFormState(),
    val track: TrackUiState = TrackUiState(),
    val admin: AdminUiState = AdminUiState(),
    val messages: List<ChatMessage> = emptyList(),
    val assistantInput: String = "",
    val assistantThinking: Boolean = false,
    val assistantError: String? = null,
    val welcomeSpokenOnce: Boolean = false
)

class GramConnectViewModel(
    private val repository: ComplaintRepository,
    val voiceEngine: VoiceAssistantEngine,
    private val aiService: AiAssistantService
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    val isSpeaking: StateFlow<Boolean> = voiceEngine.isSpeaking
    val isListening: StateFlow<Boolean> = voiceEngine.isListening
    val isMuted: StateFlow<Boolean> = voiceEngine.isMuted

    private var citizenListenerJob: Job? = null
    private var adminListenerJob: Job? = null
    private var aiStreamJob: Job? = null

    init {
        val initialGreeting = stringsFor(AppLanguage.ENGLISH).assistantGreeting
        _uiState.update {
            it.copy(
                messages = listOf(
                    ChatMessage(
                        id = "welcome_init",
                        text = initialGreeting,
                        fromAssistant = true
                    )
                )
            )
        }
        syncAuthUser(Firebase.auth.currentUser)
    }

    fun syncAuthUser(user: FirebaseUser?) {
        val uid = user?.uid
        val isVerifiedAdmin = user != null &&
            user.email.equals(ADMIN_EMAIL, ignoreCase = true) &&
            user.isEmailVerified

        val previousUid = _uiState.value.userUid
        val previousAdmin = _uiState.value.isAdmin

        _uiState.update {
            it.copy(
                userUid = uid,
                userEmail = user?.email,
                userDisplayName = user?.displayName,
                isAdmin = isVerifiedAdmin,
                authError = null
            )
        }

        if (uid != previousUid || isVerifiedAdmin != previousAdmin) {
            stopFirestoreListeners()
            if (!uid.isNullOrBlank()) {
                startCitizenListener(uid)
                if (isVerifiedAdmin) {
                    startAdminListener(uid)
                }
            } else {
                _uiState.update {
                    it.copy(
                        myComplaints = emptyList(),
                        adminComplaints = emptyList(),
                        stats = ComplaintStats(),
                        adminStats = ComplaintStats(),
                        statsLoading = false,
                        statsError = null
                    )
                }
            }
        }
    }

    fun stopFirestoreListeners() {
        citizenListenerJob?.cancel()
        citizenListenerJob = null
        adminListenerJob?.cancel()
        adminListenerJob = null
    }

    private fun startCitizenListener(uid: String) {
        citizenListenerJob?.cancel()
        citizenListenerJob = viewModelScope.launch {
            _uiState.update { it.copy(statsLoading = true, statsError = null) }
            repository.observeMyComplaints(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _uiState.update {
                        it.copy(
                            statsLoading = false,
                            statsError = (firestoreError ?: error).localizedMessage
                        )
                    }
                }
                .collect { items ->
                    _uiState.update {
                        it.copy(
                            myComplaints = items,
                            stats = computeStats(items),
                            statsLoading = false,
                            statsError = null
                        )
                    }
                }
        }
    }

    private fun startAdminListener(uid: String) {
        adminListenerJob?.cancel()
        adminListenerJob = viewModelScope.launch {
            repository.observeAllComplaintsForAdmin(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    _uiState.update {
                        it.copy(
                            admin = it.admin.copy(
                                updateError = (firestoreError ?: error).localizedMessage
                            )
                        )
                    }
                }
                .collect { items ->
                    _uiState.update { state ->
                        val refreshedSelected = state.admin.selectedComplaint?.let { sel ->
                            items.firstOrNull { it.id == sel.id } ?: sel
                        }
                        state.copy(
                            adminComplaints = items,
                            adminStats = computeStats(items),
                            admin = state.admin.copy(selectedComplaint = refreshedSelected)
                        )
                    }
                }
        }
    }

    private fun computeStats(items: List<Complaint>): ComplaintStats {
        var pending = 0
        var inProgress = 0
        var resolved = 0
        items.forEach { c ->
            when (ComplaintStatus.fromKey(c.status)) {
                ComplaintStatus.SUBMITTED, ComplaintStatus.UNDER_REVIEW -> pending++
                ComplaintStatus.IN_PROGRESS -> inProgress++
                ComplaintStatus.RESOLVED -> resolved++
                ComplaintStatus.REJECTED -> Unit
            }
        }
        return ComplaintStats(
            total = items.size,
            pending = pending,
            inProgress = inProgress,
            resolved = resolved
        )
    }

    fun navigateTo(destination: AppDestination) {
        _uiState.update { it.copy(currentDestination = destination) }
        if (destination == AppDestination.ASSISTANT) {
            triggerInitialWelcomeVoice()
        }
    }

    fun setLanguage(language: AppLanguage) {
        if (_uiState.value.language == language) return
        val strings = stringsFor(language)
        _uiState.update { state ->
            val updatedMessages = if (state.messages.size == 1 && state.messages.first().id == "welcome_init") {
                listOf(state.messages.first().copy(text = strings.assistantGreeting))
            } else state.messages
            state.copy(language = language, messages = updatedMessages)
        }
        if (_uiState.value.currentDestination == AppDestination.ASSISTANT) {
            voiceEngine.speak(strings.assistantGreeting, language)
        }
    }

    fun setAuthError(message: String?) {
        _uiState.update { it.copy(authError = message) }
    }

    fun triggerInitialWelcomeVoice() {
        val state = _uiState.value
        if (!state.welcomeSpokenOnce && !voiceEngine.isMuted.value) {
            _uiState.update { it.copy(welcomeSpokenOnce = true) }
            val greeting = stringsFor(state.language).assistantGreeting
            voiceEngine.speak(greeting, state.language)
        }
    }

    // --- Registration Form ---
    fun updateFullName(value: String) = _uiState.update {
        it.copy(
            registration = it.registration.copy(
                fullName = value,
                fieldErrors = it.registration.fieldErrors - "fullName"
            )
        )
    }

    fun updateMobile(value: String) {
        val digits = value.filter { ch -> ch.isDigit() }.take(10)
        _uiState.update {
            it.copy(
                registration = it.registration.copy(
                    mobileNumber = digits,
                    fieldErrors = it.registration.fieldErrors - "mobileNumber"
                )
            )
        }
    }

    fun updateVillage(value: String) = _uiState.update {
        it.copy(
            registration = it.registration.copy(
                village = value,
                fieldErrors = it.registration.fieldErrors - "village"
            )
        )
    }

    fun updateGramPanchayat(value: String) = _uiState.update {
        it.copy(
            registration = it.registration.copy(
                gramPanchayat = value,
                fieldErrors = it.registration.fieldErrors - "gramPanchayat"
            )
        )
    }

    fun updateDistrict(value: String) = _uiState.update {
        it.copy(
            registration = it.registration.copy(
                district = value,
                fieldErrors = it.registration.fieldErrors - "district"
            )
        )
    }

    fun updateTaluk(value: String) = _uiState.update {
        it.copy(
            registration = it.registration.copy(
                taluk = value,
                fieldErrors = it.registration.fieldErrors - "taluk"
            )
        )
    }

    fun updateCategory(category: ComplaintCategory) = _uiState.update {
        it.copy(registration = it.registration.copy(category = category))
    }

    fun updateDescription(value: String) = _uiState.update {
        it.copy(
            registration = it.registration.copy(
                description = value,
                fieldErrors = it.registration.fieldErrors - "description"
            )
        )
    }

    fun onImageSelected(context: Context, uri: Uri) {
        val isKannada = _uiState.value.language == AppLanguage.KANNADA
        viewModelScope.launch {
            when (val res = ImageProcessor.processSelectedImage(context, uri, isKannada)) {
                is ImagePickResult.Valid -> {
                    _uiState.update {
                        it.copy(
                            registration = it.registration.copy(
                                photoBase64 = res.base64,
                                photoName = res.displayName,
                                photoMimeType = res.mimeType,
                                photoPreview = res.bitmap,
                                photoError = null
                            )
                        )
                    }
                }
                is ImagePickResult.Invalid -> {
                    _uiState.update {
                        it.copy(registration = it.registration.copy(photoError = res.error))
                    }
                }
            }
        }
    }

    fun removeSelectedImage() = _uiState.update {
        it.copy(
            registration = it.registration.copy(
                photoBase64 = null,
                photoName = null,
                photoMimeType = null,
                photoPreview = null,
                photoError = null
            )
        )
    }

    fun submitComplaint() {
        val state = _uiState.value
        val strings = stringsFor(state.language)
        val reg = state.registration

        val errors = mutableMapOf<String, String>()
        if (reg.fullName.trim().length < 2) errors["fullName"] = strings.validationRequired
        if (!reg.mobileNumber.trim().matches(Regex("^[0-9]{10}$"))) errors["mobileNumber"] = strings.validationMobile
        if (reg.village.trim().length < 2) errors["village"] = strings.validationRequired
        if (reg.gramPanchayat.trim().length < 2) errors["gramPanchayat"] = strings.validationRequired
        if (reg.district.trim().length < 2) errors["district"] = strings.validationRequired
        if (reg.taluk.trim().length < 2) errors["taluk"] = strings.validationRequired
        if (reg.description.trim().length < 10) errors["description"] = strings.validationDescShort

        if (errors.isNotEmpty()) {
            _uiState.update {
                it.copy(registration = it.registration.copy(fieldErrors = errors, submitError = null))
            }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(registration = it.registration.copy(isSubmitting = true, submitError = null))
            }
            val result = repository.submitComplaint(
                ComplaintDraft(
                    fullName = reg.fullName,
                    mobileNumber = reg.mobileNumber,
                    village = reg.village,
                    gramPanchayat = reg.gramPanchayat,
                    district = reg.district,
                    taluk = reg.taluk,
                    category = reg.category,
                    description = reg.description,
                    photoBase64 = reg.photoBase64,
                    photoName = reg.photoName,
                    photoMimeType = reg.photoMimeType
                )
            )
            result.fold(
                onSuccess = { created ->
                    _uiState.update {
                        it.copy(
                            registration = RegistrationFormState(submittedComplaint = created),
                            track = it.track.copy(
                                registrationIdInput = created.registrationId,
                                mobileInput = created.mobileNumber
                            )
                        )
                    }
                    val spokenConfirm = if (state.language == AppLanguage.KANNADA) {
                        "ನಿಮ್ಮ ದೂರು ಯಶಸ್ವಿಯಾಗಿ ನೋಂದಾಯಿಸಲಾಗಿದೆ. ದೂರು ಸಂಖ್ಯೆ ${created.registrationId}."
                    } else {
                        "Your complaint has been registered successfully. Your complaint ID is ${created.registrationId}."
                    }
                    voiceEngine.speak(spokenConfirm, state.language)
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            registration = it.registration.copy(
                                isSubmitting = false,
                                submitError = e.localizedMessage ?: "Failed to submit complaint."
                            )
                        )
                    }
                }
            )
        }
    }

    fun resetRegistrationForm() = _uiState.update {
        it.copy(registration = RegistrationFormState())
    }

    fun jumpToTrackWithComplaint(complaint: Complaint) {
        _uiState.update {
            it.copy(
                currentDestination = AppDestination.TRACK,
                track = TrackUiState(
                    registrationIdInput = complaint.registrationId,
                    mobileInput = complaint.mobileNumber,
                    result = complaint
                )
            )
        }
    }

    // --- Track Complaint ---
    fun updateTrackId(value: String) = _uiState.update {
        it.copy(track = it.track.copy(registrationIdInput = value.uppercase(), error = null, notFound = false))
    }

    fun updateTrackMobile(value: String) {
        val digits = value.filter { ch -> ch.isDigit() }.take(10)
        _uiState.update {
            it.copy(track = it.track.copy(mobileInput = digits, error = null, notFound = false))
        }
    }

    fun fillAndTrack(complaint: Complaint) {
        _uiState.update {
            it.copy(
                track = TrackUiState(
                    registrationIdInput = complaint.registrationId,
                    mobileInput = complaint.mobileNumber,
                    result = complaint
                )
            )
        }
    }

    fun searchComplaint() {
        val state = _uiState.value
        val strings = stringsFor(state.language)
        val regId = state.track.registrationIdInput.trim().uppercase()
        val mobile = state.track.mobileInput.trim()

        if (regId.isBlank()) {
            _uiState.update { it.copy(track = it.track.copy(error = strings.regIdInputLabel, notFound = false)) }
            return
        }
        if (!mobile.matches(Regex("^[0-9]{10}$"))) {
            _uiState.update { it.copy(track = it.track.copy(error = strings.validationMobile, notFound = false)) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(track = it.track.copy(isSearching = true, error = null, notFound = false, result = null))
            }
            val result = repository.trackComplaint(regId, mobile)
            result.fold(
                onSuccess = { found ->
                    _uiState.update {
                        it.copy(
                            track = it.track.copy(
                                isSearching = false,
                                result = found,
                                notFound = found == null
                            )
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            track = it.track.copy(
                                isSearching = false,
                                error = e.localizedMessage ?: "Lookup failed."
                            )
                        )
                    }
                }
            )
        }
    }

    // --- Voice Assistant ---
    fun updateAssistantInput(value: String) = _uiState.update {
        it.copy(assistantInput = value, assistantError = null)
    }

    fun toggleVoiceListening() {
        if (voiceEngine.isListening.value) {
            voiceEngine.stopListening()
            return
        }
        val lang = _uiState.value.language
        voiceEngine.startListening(
            language = lang,
            onResult = { spokenText ->
                _uiState.update { it.copy(assistantInput = spokenText) }
                sendAssistantMessage(spokenText)
            },
            onError = { msg ->
                _uiState.update { it.copy(assistantError = msg) }
            }
        )
    }

    fun repeatLastAssistantMessage() {
        val last = _uiState.value.messages.lastOrNull { it.fromAssistant } ?: return
        if (voiceEngine.isMuted.value) {
            voiceEngine.toggleMute()
        }
        voiceEngine.speak(last.text, _uiState.value.language)
    }

    fun toggleMute() {
        voiceEngine.toggleMute()
    }

    fun sendAssistantMessage(rawText: String? = null) {
        val prompt = (rawText ?: _uiState.value.assistantInput).trim()
        if (prompt.isEmpty()) return

        val lang = _uiState.value.language
        val userMsgId = UUID.randomUUID().toString()
        val assistantMsgId = UUID.randomUUID().toString()

        _uiState.update {
            it.copy(
                assistantInput = "",
                assistantError = null,
                assistantThinking = true,
                messages = it.messages + ChatMessage(id = userMsgId, text = prompt, fromAssistant = false) +
                    ChatMessage(id = assistantMsgId, text = "", fromAssistant = true, isStreaming = true)
            )
        }

        aiStreamJob?.cancel()
        aiStreamJob = viewModelScope.launch {
            aiService.askStream(prompt, lang).collect { event ->
                when (event) {
                    is AssistantResponse.Instant -> {
                        _uiState.update { state ->
                            state.copy(
                                assistantThinking = false,
                                messages = state.messages.map { m ->
                                    if (m.id == assistantMsgId) m.copy(text = event.text, isStreaming = false) else m
                                }
                            )
                        }
                        voiceEngine.speak(event.text, lang)
                    }
                    is AssistantResponse.StreamChunk -> {
                        _uiState.update { state ->
                            state.copy(
                                assistantThinking = !event.done,
                                messages = state.messages.map { m ->
                                    if (m.id == assistantMsgId) m.copy(text = event.accumulated, isStreaming = !event.done) else m
                                }
                            )
                        }
                        if (event.done) {
                            voiceEngine.speak(event.accumulated, lang)
                        }
                    }
                    is AssistantResponse.Error -> {
                        _uiState.update { state ->
                            state.copy(
                                assistantThinking = false,
                                assistantError = event.message,
                                messages = state.messages.filterNot { it.id == assistantMsgId && it.text.isBlank() }
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Admin Dashboard ---
    fun updateAdminSearch(value: String) = _uiState.update {
        it.copy(admin = it.admin.copy(searchQuery = value))
    }

    fun selectAdminCategory(category: String) = _uiState.update {
        it.copy(admin = it.admin.copy(selectedCategory = category))
    }

    fun selectAdminStatus(status: String) = _uiState.update {
        it.copy(admin = it.admin.copy(selectedStatus = status))
    }

    fun openComplaintDetails(complaint: Complaint?) = _uiState.update {
        it.copy(
            admin = it.admin.copy(
                selectedComplaint = complaint,
                updateError = null,
                updateSuccessMessage = null
            )
        )
    }

    fun updateComplaintStatus(complaintDocId: String, newStatus: ComplaintStatus, remarks: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    admin = it.admin.copy(
                        isUpdating = true,
                        updateError = null,
                        updateSuccessMessage = null
                    )
                )
            }
            val result = repository.updateComplaintStatus(complaintDocId, newStatus, remarks)
            result.fold(
                onSuccess = {
                    val msg = if (_uiState.value.language == AppLanguage.KANNADA) {
                        "ದೂರು ಸ್ಥಿತಿ ಯಶಸ್ವಿಯಾಗಿ ನವೀಕರಿಸಲಾಗಿದೆ."
                    } else {
                        "Status and remarks saved to GramConnect."
                    }
                    _uiState.update { state ->
                        val updated = state.adminComplaints.map {
                            if (it.id == complaintDocId) it.copy(status = newStatus.key, adminRemarks = remarks.trim()) else it
                        }
                        state.copy(
                            adminComplaints = updated,
                            adminStats = computeStats(updated),
                            admin = state.admin.copy(
                                isUpdating = false,
                                updateSuccessMessage = msg,
                                selectedComplaint = state.admin.selectedComplaint?.copy(
                                    status = newStatus.key,
                                    adminRemarks = remarks.trim()
                                )
                            )
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            admin = it.admin.copy(
                                isUpdating = false,
                                updateError = e.localizedMessage ?: "Update failed."
                            )
                        )
                    }
                }
            )
        }
    }

    override fun onCleared() {
        stopFirestoreListeners()
        aiStreamJob?.cancel()
        voiceEngine.release()
        super.onCleared()
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val appContext = context.applicationContext
                    return GramConnectViewModel(
                        repository = ComplaintRepository(appContext),
                        voiceEngine = VoiceAssistantEngine(appContext),
                        aiService = AiAssistantService()
                    ) as T
                }
            }
    }
}
