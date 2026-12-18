package com.example.assistant

import android.util.Log
import com.example.data.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val TAG = "GramAiService"
private const val AI_TIMEOUT_MS = 25_000L

sealed interface AssistantResponse {
    data class Instant(val text: String) : AssistantResponse
    data class StreamChunk(val accumulated: String, val done: Boolean) : AssistantResponse
    data class Error(val message: String) : AssistantResponse
}

class AiAssistantService {

    private val fastModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
                maxOutputTokens = 1024
            },
            systemInstruction = content {
                text(
                    "You are the warm, welcoming GramConnect Voice Assistant for a Gram Panchayat citizen grievance portal in Karnataka, India. " +
                        "Answer concisely (2-4 short sentences max so it sounds natural when spoken aloud). " +
                        "If the user writes in Kannada or asks in Kannada, respond in natural Unicode Kannada. " +
                        "Otherwise respond in clear, simple English. " +
                        "Help citizens with registering complaints (Full Name, 10-digit mobile, Village, Gram Panchayat, District, Taluk, Category, Description, optional image up to 5 MB), " +
                        "tracking complaints (using GC-YYYY-XXXXXX ID + mobile number), categories (Water Supply, Road Problems, Street Lights, Drainage, Sanitation, Electricity, Waste Management, Other Issues), " +
                        "and general Gram Panchayat services."
                )
            }
        )
    }

    /**
     * Checks zero-latency instant guidance for common GramConnect portal actions so citizens
     * get immediate spoken feedback while open-ended questions stream from Firebase AI Logic.
     */
    private fun matchInstantGuide(query: String, language: AppLanguage): String? {
        val q = query.lowercase().trim()
        val askKannada = language == AppLanguage.KANNADA || q.any { it in '\u0C80'..'\u0CFF' }

        val isGreeting = q in setOf("hi", "hello", "hey", "namaskara", "namaste", "ನಮಸ್ಕಾರ", "ಹಲೋ")
        if (isGreeting) {
            return if (askKannada) {
                "ನಮಸ್ಕಾರ! ಗ್ರಾಮಕನೆಕ್ಟ್‌ಗೆ ಸ್ವಾಗತ. ದೂರು ನೋಂದಾಯಿಸಲು, ಸ್ಥಿತಿ ಪರಿಶೀಲಿಸಲು ಅಥವಾ ಗ್ರಾಮ ಪಂಚಾಯಿತಿ ಸೇವೆಗಳ ಬಗ್ಗೆ ಕೇಳಿ."
            } else {
                "Namaskara! Welcome to GramConnect. I can guide you on registering a complaint, tracking status, or Gram Panchayat services."
            }
        }

        if ((q.contains("register") && q.contains("complaint")) ||
            q.contains("how to file") ||
            q.contains("ನೋಂದಾಯಿಸುವುದು ಹೇಗೆ") ||
            (q.contains("ದೂರು") && q.contains("ನೋಂದಣಿ"))
        ) {
            return if (askKannada) {
                "ದೂರು ನೋಂದಾಯಿಸಲು 'ನೋಂದಣಿ' ಟ್ಯಾಬ್ ತೆರೆಯಿರಿ. ನಿಮ್ಮ ಹೆಸರು, 10 ಅಂಕಿಗಳ ಮೊಬೈಲ್ ಸಂಖ್ಯೆ, ಗ್ರಾಮ, ಗ್ರಾಮ ಪಂಚಾಯಿತಿ, ಜಿಲ್ಲೆ, ತಾಲ್ಲೂಕು, ವರ್ಗ ಮತ್ತು ಸಮಸ್ಯೆಯ ವಿವರವನ್ನು ಭರ್ತಿ ಮಾಡಿ ಸಲ್ಲಿಸಿ. ತಕ್ಷಣವೇ ನಿಮಗೆ ವಿಶಿಷ್ಟ ದೂರು ಸಂಖ್ಯೆ ದೊರೆಯುತ್ತದೆ."
            } else {
                "To register a complaint, open the Register tab. Enter your full name, 10-digit mobile number, village, Gram Panchayat, district, taluk, select a category, describe your issue, optionally attach a photo (JPG/PNG/WEBP up to 5 MB), and tap Submit Complaint. You will get a unique Tracking ID right away."
            }
        }

        if ((q.contains("track") && (q.contains("complaint") || q.contains("status"))) ||
            q.contains("ಸ್ಥಿತಿ ಪರಿಶೀಲಿಸುವುದು") ||
            (q.contains("ದೂರು") && q.contains("ಸ್ಥಿತಿ"))
        ) {
            return if (askKannada) {
                "ದೂರಿನ ಸ್ಥಿತಿ ತಿಳಿಯಲು 'ಸ್ಥಿತಿ' ಟ್ಯಾಬ್ ತೆರೆಯಿರಿ. ನಿಮ್ಮ ದೂರು ನೋಂದಣಿ ಸಂಖ್ಯೆ (ಉದಾ: GC-2026-123456) ಮತ್ತು ನೋಂದಾಯಿತ 10 ಅಂಕಿಗಳ ಮೊಬೈಲ್ ಸಂಖ್ಯೆಯನ್ನು ನಮೂದಿಸಿ 'ಸ್ಥಿತಿ ಪರಿಶೀಲಿಸಿ' ಒತ್ತಿ."
            } else {
                "To track your complaint, open the Track tab. Enter your Complaint Registration ID (like GC-2026-123456) and the 10-digit mobile number used during registration, then tap Track Status to view the progress timeline and admin remarks."
            }
        }

        if (q.contains("categories") || q.contains("what issues") || q.contains("ವರ್ಗಗಳಿವೆ")) {
            return if (askKannada) {
                "ನೀರು ಸರಬರಾಜು, ರಸ್ತೆ ಸಮಸ್ಯೆಗಳು, ಬೀದಿ ದೀಪಗಳು, ಒಳಚರಂಡಿ, ಸ್ವಚ್ಛತೆ, ವಿದ್ಯುತ್, ತ್ಯಾಜ್ಯ ನಿರ್ವಹಣೆ ಮತ್ತು ಇತರೆ ಸಮಸ್ಯೆಗಳಿಗೆ ನೀವು ದೂರು ದಾಖಲಿಸಬಹುದು."
            } else {
                "GramConnect supports 8 categories: Water Supply, Road Problems, Street Lights, Drainage, Sanitation, Electricity, Waste Management, and Other Issues."
            }
        }

        return null
    }

    fun askStream(prompt: String, language: AppLanguage): Flow<AssistantResponse> = flow {
        val instant = matchInstantGuide(prompt, language)
        if (instant != null) {
            emit(AssistantResponse.Instant(instant))
            return@flow
        }

        try {
            val langHint = if (language == AppLanguage.KANNADA) "Respond in Kannada." else "Respond in the same language the user used."
            val fullPrompt = "$prompt\n($langHint)"
            val buffer = StringBuilder()
            withTimeout(AI_TIMEOUT_MS) {
                fastModel.generateContentStream(fullPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                        emit(AssistantResponse.StreamChunk(buffer.toString(), done = false))
                    }
                }
            }
            val finalText = buffer.toString().trim()
            if (finalText.isNotEmpty()) {
                emit(AssistantResponse.StreamChunk(finalText, done = true))
            } else {
                emit(
                    AssistantResponse.Error(
                        if (language == AppLanguage.KANNADA) "ಉತ್ತರ ದೊರೆಯಲಿಲ್ಲ. ದಯವಿಟ್ಟು ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ."
                        else "No response received. Please try again."
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI stream timed out", e)
            emit(
                AssistantResponse.Error(
                    if (language == AppLanguage.KANNADA) "ಸಮಯ ಮೀರಿದೆ. ದಯವಿಟ್ಟು ಮತ್ತೆ ಪ್ರಯತ್ನಿಸಿ."
                    else "Request timed out. Please try again."
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI Logic request failed", e)
            emit(
                AssistantResponse.Error(
                    e.localizedMessage
                        ?: if (language == AppLanguage.KANNADA) "AI ಸಹಾಯಕ ಸಂಪರ್ಕಿಸಲು ಸಾಧ್ಯವಾಗಲಿಲ್ಲ."
                        else "Could not reach the AI assistant right now."
                )
            )
        }
    }
}
