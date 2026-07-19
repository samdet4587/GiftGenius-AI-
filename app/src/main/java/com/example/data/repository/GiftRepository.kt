package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.api.*
import com.example.data.database.GiftDao
import com.example.data.database.GiftReminder
import com.example.data.database.ReminderDao
import com.example.data.database.SavedGift
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLDecoder
import java.util.Locale

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val timestamp: Long = System.currentTimeMillis(),
    val suggestedGifts: List<SavedGift> = emptyList()
)

class GiftRepository(
    private val giftDao: GiftDao,
    private val reminderDao: ReminderDao
) {
    val allSavedGifts: Flow<List<SavedGift>> = giftDao.getAllSavedGifts()
    val allReminders: Flow<List<GiftReminder>> = reminderDao.getAllReminders()

    fun isGiftSaved(title: String): Flow<Boolean> = giftDao.isGiftSaved(title)

    suspend fun saveGift(gift: SavedGift) = withContext(Dispatchers.IO) {
        giftDao.insertGift(gift)
    }

    suspend fun deleteSavedGiftById(id: Long) = withContext(Dispatchers.IO) {
        giftDao.deleteGiftById(id)
    }

    suspend fun addReminder(reminder: GiftReminder) = withContext(Dispatchers.IO) {
        reminderDao.insertReminder(reminder)
    }

    suspend fun deleteReminderById(id: Long) = withContext(Dispatchers.IO) {
        reminderDao.deleteReminderById(id)
    }

    /**
     * Calls Gemini to fetch personalized gift suggestions.
     * Fallbacks to a smart local rule-based generator if key is missing or network fails.
     */
    suspend fun getGiftSuggestions(
        relationship: String,
        occasion: String,
        budget: String,
        age: String,
        gender: String,
        hobbies: String,
        personality: String,
        country: String
    ): List<SavedGift> = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey.contains("placeholder", ignoreCase = true)) {
            Log.w("GiftRepository", "Gemini API Key is missing or placeholder. Using fallback suggestions.")
            return@withContext generateFallbackSuggestions(relationship, occasion, budget, hobbies, country)
        }

        val prompt = """
            Suggest 5 specific gift ideas for a $relationship for their $occasion.
            Budget: $budget.
            Recipient details: Age: $age, Gender: $gender, Hobbies/Interests: $hobbies, Personality: $personality.
            Recipient country: $country (please suggest items relevant to this country, with price in suitable currency).
            
            Respond ONLY with a valid JSON array of objects. Do NOT wrap the JSON in ```json or any other formatting characters.
            Each object in the array MUST have exactly these fields:
            - title: specific, creative gift product name (not generic, e.g., 'Royal Enfield Leather Rider Jacket' instead of 'Jacket')
            - description: why this is perfect, how it matches their hobbies, and personalized wrapping/gifting advice
            - price: estimated price formatted in appropriate currency (e.g. ₹1,500, ${'$'}50, €45)
            - storeLink: a realistic recommended online store name (e.g. 'Amazon', 'Etsy', 'Local Art Studio')
            - coupon: a creative simulated coupon (e.g. 'FATHER20', 'WELCOME10', or 'No coupon available')
            - imageUrl: a keyword indicating the type of product (e.g., 'watch', 'book', 'electronics', 'fashion', 'beauty', 'gaming', 'personalized', 'handmade', 'homedecor')
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                responseMimeType = "application/json",
                temperature = 0.8f
            ),
            systemInstruction = Content(
                parts = listOf(
                    Part(
                        text = "You are GiftGenius AI, an elite personal gifting assistant. You suggest extremely creative, thoughtful, and context-appropriate gifts and output them strictly as a JSON array of objects."
                    )
                )
            )
        )

        try {
            val response = GeminiApiClient.service.generateContent(apiKey, request)
            val jsonText = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
            if (jsonText != null) {
                return@withContext parseGiftsFromJson(jsonText, occasion, relationship)
            } else {
                throw Exception("Empty response content from Gemini")
            }
        } catch (e: Exception) {
            Log.e("GiftRepository", "Gemini API failed: ${e.message}. Using fallback generator.", e)
            return@withContext generateFallbackSuggestions(relationship, occasion, budget, hobbies, country)
        }
    }

    /**
     * Interactive AI Chat Assistant call
     */
    suspend fun chatWithAI(
        chatHistory: List<ChatMessage>,
        userMessage: String
    ): ChatMessage = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.GEMINI_API_KEY
        if (apiKey.isEmpty() || apiKey == "MY_GEMINI_API_KEY" || apiKey.contains("placeholder", ignoreCase = true)) {
            Log.w("GiftRepository", "Gemini API Key missing for Chat. Simulating smart assistant.")
            return@withContext simulateChatResponse(userMessage)
        }

        // Build history-based context prompt
        val historyPrompt = chatHistory.takeLast(10).joinToString("\n") {
            if (it.isUser) "User: ${it.text}" else "AI: ${it.text}"
        }

        val prompt = """
            $historyPrompt
            User: $userMessage
            
            Respond as a friendly, expert AI Gifting Assistant named GiftGenius. Give a helpful conversational response.
            If the user is asking for specific gift ideas, provide a direct chat message answer. Also, inside your answer, if you list gift recommendations, format your response in two parts:
            1. A friendly text response.
            2. To display them as interactable cards in the UI, include a JSON array at the end of your response inside a special marker <GIFTS>[...</GIFTS>].
            
            Each object in that JSON array MUST have:
            - title: Product name
            - description: Quick reason why it is great
            - price: Price string (e.g. ₹2,000)
            - storeLink: Recommended store
            - coupon: Coupon code
            - imageUrl: keyword (e.g., 'electronics', 'fashion', 'books', 'gaming', 'personalized')
            
            Example format of your response:
            Certainly! For your mother, here are some awesome ideas...
            <GIFTS>[{"title":"Aromatherapy Diffuser Set","description":"Relaxing lavender scent for her study","price":"₹1,800","storeLink":"Amazon","coupon":"MOMCARE","imageUrl":"beauty"}]</GIFTS>
        """.trimIndent()

        val request = GenerateContentRequest(
            contents = listOf(Content(parts = listOf(Part(text = prompt)))),
            generationConfig = GenerationConfig(
                temperature = 0.7f
            ),
            systemInstruction = Content(
                parts = listOf(
                    Part(text = "You are GiftGenius AI, a delightful, helpful chat assistant who suggests perfect gifts. You can speak in Hindi or English (Hinglish/Hindi if the user writes in Hindi/Hinglish).")
                )
            )
        )

        try {
            val response = GeminiApiClient.service.generateContent(apiKey, request)
            val text = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text ?: "No response from AI."
            
            // Parse out the gifts if present
            val gifts = mutableListOf<SavedGift>()
            var cleanText = text
            if (text.contains("<GIFTS>") && text.contains("</GIFTS>")) {
                try {
                    val startIndex = text.indexOf("<GIFTS>") + 7
                    val endIndex = text.indexOf("</GIFTS>")
                    val giftsJson = text.substring(startIndex, endIndex)
                    cleanText = text.substring(0, text.indexOf("<GIFTS>")).trim()
                    gifts.addAll(parseGiftsFromJson(giftsJson, "Chat Recommendation", "Friend"))
                } catch (e: Exception) {
                    Log.e("GiftRepository", "Failed to parse chat-embedded gifts: ${e.message}")
                }
            }

            ChatMessage(
                text = cleanText,
                isUser = false,
                suggestedGifts = gifts
            )
        } catch (e: Exception) {
            Log.e("GiftRepository", "Chat API failed: ${e.message}", e)
            ChatMessage(
                text = "Sorry, I had trouble connecting to the AI. Let me simulate a smart helper recommendation instead!",
                isUser = false,
                suggestedGifts = generateFallbackSuggestions("Friend", "Birthday", "₹2000", userMessage, "India")
            )
        }
    }

    private fun parseGiftsFromJson(jsonText: String, defaultOccasion: String, defaultRelationship: String): List<SavedGift> {
        val gifts = mutableListOf<SavedGift>()
        try {
            // Clean-up markdown blocks if model added them despite instructions
            var cleanJson = jsonText.trim()
            if (cleanJson.startsWith("```json")) {
                cleanJson = cleanJson.removePrefix("```json")
            } else if (cleanJson.startsWith("```")) {
                cleanJson = cleanJson.removePrefix("```")
            }
            if (cleanJson.endsWith("```")) {
                cleanJson = cleanJson.removeSuffix("```")
            }
            cleanJson = cleanJson.trim()

            val jsonArray = JSONArray(cleanJson)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                gifts.add(
                    SavedGift(
                        title = obj.optString("title", "Gift Idea"),
                        description = obj.optString("description", ""),
                        price = obj.optString("price", "N/A"),
                        occasion = defaultOccasion,
                        relationship = defaultRelationship,
                        storeLink = obj.optString("storeLink", "Amazon"),
                        coupon = obj.optString("coupon", "WELCOME10"),
                        imageUrl = obj.optString("imageUrl", "gift")
                    )
                )
            }
        } catch (e: Exception) {
            Log.e("GiftRepository", "Error parsing gift JSON: ${e.message}", e)
        }
        return gifts
    }

    private fun simulateChatResponse(userMessage: String): ChatMessage {
        val lower = userMessage.lowercase()
        val hindiMessage: String
        val relationship: String
        val budget: String
        val interest: String

        // Extract some parameters from query
        if (lower.contains("माँ") || lower.contains("mother") || lower.contains("mom")) {
            relationship = "Mother"
            budget = "₹1500"
            interest = "Relaxation, Home"
            hindiMessage = "आपकी माँ के लिए यहाँ कुछ बेहतरीन गिफ्ट्स दिए गए हैं जो उन्हें ज़रूर पसंद आएँगे! उनके आराम और घर की सजावट को ध्यान में रखते हुए ये रहे सुझाव:"
        } else if (lower.contains("gaming") || lower.contains("game") || lower.contains("दोस्त") || lower.contains("friend")) {
            relationship = "Friend"
            budget = "₹3000"
            interest = "Gaming, Tech"
            hindiMessage = "आपके गेमर दोस्त के लिए ये गिफ्ट्स एकदम ज़बरदस्त रहेंगे! उनके गेमिंग सेटअप को बढ़ाने और गेम प्ले को शानदार बनाने के लिए कुछ आईडिया:"
        } else if (lower.contains("last") || lower.contains("quick") || lower.contains("तुरंत")) {
            relationship = "Someone Special"
            budget = "₹1000"
            interest = "Instant, Easy"
            hindiMessage = "लास्ट-मिनट गिफ्ट्स के लिए ये क्विक और शानदार आईडियाज़ हैं जिन्हें आप तुरंत मँगवा या बना सकते हैं:"
        } else {
            relationship = "Someone Special"
            budget = "₹2000"
            interest = "General"
            hindiMessage = "गिफ्टजीनियस आपके लिए कुछ बेहद प्यारे और चुनिंदा गिफ्ट सुझाव लेकर आया है! यहाँ देखें:"
        }

        val gifts = generateFallbackSuggestions(relationship, "Celebration", budget, interest, "India")
        return ChatMessage(
            text = "$hindiMessage\n\n(Note: This is simulated as Gemini API key is not fully configured, enter your API key in the AI Studio Secrets panel for unlimited custom recommendations!)",
            isUser = false,
            suggestedGifts = gifts
        )
    }

    private fun generateFallbackSuggestions(
        relationship: String,
        occasion: String,
        budget: String,
        hobbies: String,
        country: String
    ): List<SavedGift> {
        val list = mutableListOf<SavedGift>()
        val relLower = relationship.lowercase()
        val occLower = occasion.lowercase()

        val currency = if (country.lowercase() == "india" || budget.contains("₹") || budget.contains("rs")) "₹" else "$"
        val factor = if (currency == "₹") 50 else 1

        if (relLower.contains("mother") || relLower.contains("माँ") || relLower.contains("father") || relLower.contains("पिता")) {
            list.add(
                SavedGift(
                    title = "Custom Engraved Wooden Photo Frame",
                    description = "A premium solid wood photo frame beautifully engraved with a heartfelt custom message. Handcrafted with high precision, it preserves precious memories beautifully on a study table or bedside.",
                    price = "${currency}${1200 / factor}",
                    occasion = occasion,
                    relationship = relationship,
                    storeLink = "Etsy Handmade",
                    coupon = "FAMILYLOVE",
                    imageUrl = "personalized"
                )
            )
            list.add(
                SavedGift(
                    title = "Premium Ceramic Teapot Set with Infuser",
                    description = "A sophisticated royal-style ceramic teapot accompanied by 4 cups and a stainless steel loose-leaf infuser. Perfect for relaxing afternoon tea rituals.",
                    price = "${currency}${1800 / factor}",
                    occasion = occasion,
                    relationship = relationship,
                    storeLink = "Home Decor Boutique",
                    coupon = "TEATIME15",
                    imageUrl = "homedecor"
                )
            )
            list.add(
                SavedGift(
                    title = "Handcrafted Soy Wax Scented Candles (Set of 4)",
                    description = "Eco-friendly natural soy candles infused with organic therapeutic lavender and vanilla essential oils. Long burning time to create a calming ambient home environment.",
                    price = "${currency}${850 / factor}",
                    occasion = occasion,
                    relationship = relationship,
                    storeLink = "Amazon",
                    coupon = "GLOW10",
                    imageUrl = "beauty"
                )
            )
        } else if (relLower.contains("friend") || relLower.contains("दोस्त") || hobbies.lowercase().contains("gaming") || hobbies.lowercase().contains("tech")) {
            list.add(
                SavedGift(
                    title = "RGB LED Smart Hexagon Wall Panels (Set of 6)",
                    description = "Modular touch-sensitive hexagon light panels with smart APP synchronization and sound-activated music visualization. Instantly upgrades any gaming room or tech desk setup.",
                    price = "${currency}${2999 / factor}",
                    occasion = occasion,
                    relationship = relationship,
                    storeLink = "Amazon / Gaming Hub",
                    coupon = "GAMERXP",
                    imageUrl = "gaming"
                )
            )
            list.add(
                SavedGift(
                    title = "Mechanical Gaming Keyboard with Custom Keycaps",
                    description = "Compact mechanical keyboard featuring hot-swappable brown switches and dual-tone premium keycaps. Outfitted with satisfying tactile responses and customizable yellow backlights.",
                    price = "${currency}${3500 / factor}",
                    occasion = occasion,
                    relationship = relationship,
                    storeLink = "MechanicalKeyboards Store",
                    coupon = "CLICKY10",
                    imageUrl = "gaming"
                )
            )
            list.add(
                SavedGift(
                    title = "Minimalist Waterproof Tech Organizer Pouch",
                    description = "Sleek, semi-hard canvas organizer with dedicated elastic loops, zipper compartments, and mesh dividers. Keeps chargers, dongles, SD cards, and power banks beautifully organized on the go.",
                    price = "${currency}${1100 / factor}",
                    occasion = occasion,
                    relationship = relationship,
                    storeLink = "DailyObjects / Flipkart",
                    coupon = "COMPACT12",
                    imageUrl = "electronics"
                )
            )
        } else {
            // General high-quality default options
            list.add(
                SavedGift(
                    title = "Minimalist Stainless Steel Smart Thermal Bottle",
                    description = "Double-walled vacuum insulated flask with an LED touch temperature display cap. Keeps water ice-cold for 24 hours or piping hot for 12 hours. Sleek and professional.",
                    price = "${currency}${1350 / factor}",
                    occasion = occasion,
                    relationship = relationship,
                    storeLink = "Lifestyle Premium",
                    coupon = "HYDRATE20",
                    imageUrl = "electronics"
                )
            )
            list.add(
                SavedGift(
                    title = "Handmade Leather Journal with Antique Key Binding",
                    description = "Exquisite genuine leather-bound notebook containing deckled-edge vintage blank papers. Ideal for sketches, secret recipes, or daily journaling.",
                    price = "${currency}${1500 / factor}",
                    occasion = occasion,
                    relationship = relationship,
                    storeLink = "Local Artisans Collective",
                    coupon = "WRITER15",
                    imageUrl = "handmade"
                )
            )
            list.add(
                SavedGift(
                    title = "Minimalist Tabletop Bonsai Succulent Planter",
                    description = "A sleek geometric concrete succulent planter on a rotating bamboo base. Adds a fresh touch of organic green life to modern workspace desks.",
                    price = "${currency}${990 / factor}",
                    occasion = occasion,
                    relationship = relationship,
                    storeLink = "Nursery Live",
                    coupon = "GREENLIVING",
                    imageUrl = "homedecor"
                )
            )
        }
        return list
    }
}
