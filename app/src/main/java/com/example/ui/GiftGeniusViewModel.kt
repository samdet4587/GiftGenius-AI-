package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.GiftReminder
import com.example.data.database.SavedGift
import com.example.data.repository.ChatMessage
import com.example.data.repository.GiftRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class GiftGeniusViewModel(
    application: Application,
    private val repository: GiftRepository
) : AndroidViewModel(application) {

    private val sharedPrefs = application.getSharedPreferences("giftgenius_prefs", Context.MODE_PRIVATE)

    // Saved wishlist items
    val savedGifts: StateFlow<List<SavedGift>> = repository.allSavedGifts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Reminders
    val reminders: StateFlow<List<GiftReminder>> = repository.allReminders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- User Profile (Persisted via SharedPreferences) ---
    private val _profileName = MutableStateFlow(sharedPrefs.getString("profile_name", "Gamer Friend") ?: "Gamer Friend")
    val profileName = _profileName.asStateFlow()

    private val _profileAge = MutableStateFlow(sharedPrefs.getString("profile_age", "25") ?: "25")
    val profileAge = _profileAge.asStateFlow()

    private val _profileGender = MutableStateFlow(sharedPrefs.getString("profile_gender", "Male") ?: "Male")
    val profileGender = _profileGender.asStateFlow()

    private val _profileCountry = MutableStateFlow(sharedPrefs.getString("profile_country", "India") ?: "India")
    val profileCountry = _profileCountry.asStateFlow()

    private val _profileLanguage = MutableStateFlow(sharedPrefs.getString("profile_language", "Hindi/English") ?: "Hindi/English")
    val profileLanguage = _profileLanguage.asStateFlow()

    private val _profileCurrency = MutableStateFlow(sharedPrefs.getString("profile_currency", "INR (₹)") ?: "INR (₹)")
    val profileCurrency = _profileCurrency.asStateFlow()

    private val _profileInterests = MutableStateFlow(sharedPrefs.getString("profile_interests", "Gaming, Tech, Reading") ?: "Gaming, Tech, Reading")
    val profileInterests = _profileInterests.asStateFlow()

    fun updateProfile(
        name: String,
        age: String,
        gender: String,
        country: String,
        language: String,
        currency: String,
        interests: String
    ) {
        viewModelScope.launch {
            _profileName.value = name
            _profileAge.value = age
            _profileGender.value = gender
            _profileCountry.value = country
            _profileLanguage.value = language
            _profileCurrency.value = currency
            _profileInterests.value = interests

            sharedPrefs.edit().apply {
                putString("profile_name", name)
                putString("profile_age", age)
                putString("profile_gender", gender)
                putString("profile_country", country)
                putString("profile_language", language)
                putString("profile_currency", currency)
                putString("profile_interests", interests)
                apply()
            }
        }
    }

    // --- AI Gift Quiz Form ---
    private val _quizRelationship = MutableStateFlow("Friend")
    val quizRelationship = _quizRelationship.asStateFlow()

    private val _quizOccasion = MutableStateFlow("Birthday")
    val quizOccasion = _quizOccasion.asStateFlow()

    private val _quizBudget = MutableStateFlow("₹1000–5000")
    val quizBudget = _quizBudget.asStateFlow()

    private val _quizAge = MutableStateFlow("25")
    val quizAge = _quizAge.asStateFlow()

    private val _quizGender = MutableStateFlow("Male")
    val quizGender = _quizGender.asStateFlow()

    private val _quizHobbies = MutableStateFlow("Gaming, Gadgets")
    val quizHobbies = _quizHobbies.asStateFlow()

    private val _quizPersonality = MutableStateFlow("Creative")
    val quizPersonality = _quizPersonality.asStateFlow()

    private val _quizCountry = MutableStateFlow("India")
    val quizCountry = _quizCountry.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating = _isGenerating.asStateFlow()

    private val _generatedGifts = MutableStateFlow<List<SavedGift>>(emptyList())
    val generatedGifts = _generatedGifts.asStateFlow()

    private val _generationError = MutableStateFlow<String?>(null)
    val generationError = _generationError.asStateFlow()

    fun updateQuizFields(
        relationship: String? = null,
        occasion: String? = null,
        budget: String? = null,
        age: String? = null,
        gender: String? = null,
        hobbies: String? = null,
        personality: String? = null,
        country: String? = null
    ) {
        relationship?.let { _quizRelationship.value = it }
        occasion?.let { _quizOccasion.value = it }
        budget?.let { _quizBudget.value = it }
        age?.let { _quizAge.value = it }
        gender?.let { _quizGender.value = it }
        hobbies?.let { _quizHobbies.value = it }
        personality?.let { _quizPersonality.value = it }
        country?.let { _quizCountry.value = it }
    }

    fun findGifts() {
        viewModelScope.launch {
            _isGenerating.value = true
            _generationError.value = null
            _generatedGifts.value = emptyList()
            try {
                val suggestions = repository.getGiftSuggestions(
                    relationship = _quizRelationship.value,
                    occasion = _quizOccasion.value,
                    budget = _quizBudget.value,
                    age = _quizAge.value,
                    gender = _quizGender.value,
                    hobbies = _quizHobbies.value,
                    personality = _quizPersonality.value,
                    country = _quizCountry.value
                )
                _generatedGifts.value = suggestions
            } catch (e: Exception) {
                _generationError.value = "Failed to suggest gifts: ${e.localizedMessage}"
            } finally {
                _isGenerating.value = false
            }
        }
    }

    // --- AI Chat Assistant ---
    private val _chatHistory = MutableStateFlow<List<ChatMessage>>(
        listOf(
            ChatMessage(
                text = "नमस्ते! मैं हूँ आपका GiftGenius AI Gifting Expert. आप मुझसे किसी भी बजट, व्यक्ति या अवसर के लिए गिफ्ट आइडियाज़ पूछ सकते हैं!\n\nजैसे:\n• '₹2000 के अंदर माँ के लिए गिफ्ट'\n• 'Gaming पसंद करने वाले दोस्त के लिए गिफ्ट'\n• 'Quick last-minute gift ideas'",
                isUser = false
            )
        )
    )
    val chatHistory = _chatHistory.asStateFlow()

    private val _isChatGenerating = MutableStateFlow(false)
    val isChatGenerating = _isChatGenerating.asStateFlow()

    fun sendChatMessage(text: String) {
        if (text.isBlank()) return
        val userMsg = ChatMessage(text = text, isUser = true)
        _chatHistory.update { it + userMsg }

        viewModelScope.launch {
            _isChatGenerating.value = true
            try {
                val aiResponse = repository.chatWithAI(_chatHistory.value, text)
                _chatHistory.update { it + aiResponse }
            } catch (e: Exception) {
                _chatHistory.update {
                    it + ChatMessage(
                        text = "I ran into an issue finding suggestions: ${e.localizedMessage}. Please try again shortly!",
                        isUser = false
                    )
                }
            } finally {
                _isChatGenerating.value = false
            }
        }
    }

    fun clearChat() {
        _chatHistory.value = listOf(
            ChatMessage(
                text = "चैट साफ़ कर दी गई है। पूछिए, आज आपको किसके लिए गिफ्ट खोजना है?",
                isUser = false
            )
        )
    }

    // --- Wishlist Management ---
    fun toggleGiftSaved(gift: SavedGift) {
        viewModelScope.launch {
            val alreadySaved = savedGifts.value.any { it.title.equals(gift.title, ignoreCase = true) }
            if (alreadySaved) {
                // Delete
                val existing = savedGifts.value.find { it.title.equals(gift.title, ignoreCase = true) }
                existing?.let { repository.deleteSavedGiftById(it.id) }
            } else {
                // Save
                repository.saveGift(gift.copy(timestamp = System.currentTimeMillis()))
            }
        }
    }

    fun deleteSavedGift(id: Long) {
        viewModelScope.launch {
            repository.deleteSavedGiftById(id)
        }
    }

    // --- Reminder Management ---
    fun saveReminder(
        title: String,
        personName: String,
        relationship: String,
        dateString: String,
        occasion: String,
        notes: String
    ) {
        viewModelScope.launch {
            val reminder = GiftReminder(
                title = title,
                personName = personName,
                relationship = relationship,
                dateString = dateString,
                occasion = occasion,
                notes = notes,
                isEnabled = true
            )
            repository.addReminder(reminder)
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            repository.deleteReminderById(id)
        }
    }

    companion object {
        fun provideFactory(
            application: Application,
            repository: GiftRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return GiftGeniusViewModel(application, repository) as T
            }
        }
    }
}
