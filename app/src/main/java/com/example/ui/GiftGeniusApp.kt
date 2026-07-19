package com.example.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.example.data.database.GiftReminder
import com.example.data.database.SavedGift
import com.example.data.repository.ChatMessage
import com.example.ui.theme.GoldAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiftGeniusApp(viewModel: GiftGeniusViewModel) {
    val context = LocalContext.current
    var currentTab by remember { mutableStateOf(0) }

    // Check if real Gemini key is active
    val isRealKeyActive = remember {
        val key = BuildConfig.GEMINI_API_KEY
        key.isNotEmpty() && key != "MY_GEMINI_API_KEY" && !key.contains("placeholder", ignoreCase = true)
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 8.dp,
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(if (currentTab == 0) Icons.Filled.Home else Icons.Outlined.Home, "Home") },
                    label = { Text("Home", fontWeight = FontWeight.Medium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(if (currentTab == 1) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome, "AI Finder") },
                    label = { Text("AI Finder", fontWeight = FontWeight.Medium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(if (currentTab == 2) Icons.Filled.ChatBubble else Icons.Outlined.ChatBubbleOutline, "AI Chat") },
                    label = { Text("AI Chat", fontWeight = FontWeight.Medium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(if (currentTab == 3) Icons.Filled.Person else Icons.Outlined.Person, "My Space") },
                    label = { Text("My Space", fontWeight = FontWeight.Medium) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                0 -> HomeScreen(viewModel, onNavigateToQuiz = { currentTab = 1 })
                1 -> AiFinderScreen(viewModel)
                2 -> AiChatScreen(viewModel)
                3 -> MySpaceScreen(viewModel)
            }

            // Security caution notice as mandated by gemini-api and android-secret-management guidelines
            if (!isRealKeyActive) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFFFB300).copy(alpha = 0.95f))
                        .border(1.dp, Color(0xFFE65100), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .clickable {
                            Toast.makeText(context, "Configure your API key in the AI Studio Secrets panel for infinite custom gifts!", Toast.LENGTH_LONG).show()
                        }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, "Warning", tint = Color(0xFF3E2723), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Sandbox Mode (Enter GEMINI_API_KEY in Secrets)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF3E2723)
                        )
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN 1: HOME SCREEN (DASHBOARD)
// ==========================================
@Composable
fun HomeScreen(viewModel: GiftGeniusViewModel, onNavigateToQuiz: () -> Unit) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedBudgetFilter by remember { mutableStateOf("₹1000–5000") }
    var selectedOccasionFilter by remember { mutableStateOf("Birthday") }
    var isSimulatingScan by remember { mutableStateOf(false) }

    val savedGifts by viewModel.savedGifts.collectAsStateWithLifecycle()

    if (isSimulatingScan) {
        BarcodeScannerDialog(onDismiss = { isSimulatingScan = false })
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Welcome and Header
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "गिफ्टजीनियस",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "GiftGenius AI",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
                        .border(1.dp, MaterialTheme.colorScheme.primary, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.CardGiftcard,
                        contentDescription = "App Logo",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Beautiful Search Bar (Text, Voice, Barcode)
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_bar"),
                placeholder = { Text("Search gifts, brands or scan...") },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                leadingIcon = {
                    Icon(Icons.Filled.Search, "Search Icon", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                },
                trailingIcon = {
                    Row(modifier = Modifier.padding(end = 8.dp)) {
                        IconButton(onClick = {
                            Toast.makeText(context, "Voice Search is listening...", Toast.LENGTH_SHORT).show()
                            searchQuery = "Perfect gift for dad"
                        }) {
                            Icon(Icons.Filled.Mic, "Voice search", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { isSimulatingScan = true }) {
                            Icon(Icons.Filled.QrCodeScanner, "Barcode search", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    Toast.makeText(context, "Searching for: $searchQuery", Toast.LENGTH_SHORT).show()
                })
            )
        }

        // Hero CTA Banner to AI Finder Quiz
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .clickable { onNavigateToQuiz() },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.95f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f)
                                )
                            )
                        )
                        .padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50.dp))
                                .background(Color.White.copy(alpha = 0.2f))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                "✦ AI POWERED QUIZ",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "Unsure what to buy?\nFind the perfect gift in 1 minute!",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 26.sp
                        )

                        Text(
                            text = "Our AI analyzes personality, relationship, hobbies, and budget to find tailor-made options.",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Button(
                            onClick = onNavigateToQuiz,
                            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Discover Now", color = Color(0xFF3E2723), fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(Icons.Filled.ArrowForward, "Go", tint = Color(0xFF3E2723), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Quick Budget Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Browse by Budget",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val budgets = listOf("₹100–500", "₹500–1000", "₹1000–5000", "₹5000+", "Custom Budget")
                    items(budgets) { budget ->
                        FilterChip(
                            selected = selectedBudgetFilter == budget,
                            onClick = { selectedBudgetFilter = budget },
                            label = { Text(budget) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }
        }

        // Quick Categories Icons Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Gifts Categories",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CategoryItem("Electronics", Icons.Default.PhoneAndroid, onNavigateToQuiz)
                    CategoryItem("Fashion", Icons.Default.Checkroom, onNavigateToQuiz)
                    CategoryItem("Beauty", Icons.Default.Face, onNavigateToQuiz)
                    CategoryItem("Gaming", Icons.Default.Gamepad, onNavigateToQuiz)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CategoryItem("Books", Icons.Default.Book, onNavigateToQuiz)
                    CategoryItem("Handmade", Icons.Default.Brush, onNavigateToQuiz)
                    CategoryItem("Personalized", Icons.Default.Stars, onNavigateToQuiz)
                    CategoryItem("Home Decor", Icons.Default.Home, onNavigateToQuiz)
                }
            }
        }

        // Quick Occasion Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Occasion Trends",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val occasions = listOf("Birthday", "Wedding", "Anniversary", "Diwali", "Eid", "Holi", "Rakhi")
                    items(occasions) { occ ->
                        FilterChip(
                            selected = selectedOccasionFilter == occ,
                            onClick = { selectedOccasionFilter = occ },
                            label = { Text(occ) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.secondary
                            )
                        )
                    }
                }
            }
        }

        // Trending Ideas Mock list
        item {
            Text(
                text = "Trending Gifts This Week",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        val mockTrending = listOf(
            SavedGift(
                title = "Handcrafted Ceramic Desk Planter",
                description = "Perfect organic succulent container made by regional potters.",
                price = "₹899",
                storeLink = "Local Craft Union",
                coupon = "CRAFTY12",
                imageUrl = "homedecor"
            ),
            SavedGift(
                title = "Smart Digital Temperature Flask",
                description = "Insulated stainless steel bottle featuring active temperature display.",
                price = "₹1,299",
                storeLink = "Amazon",
                coupon = "COOLDRINK",
                imageUrl = "electronics"
            )
        )

        items(mockTrending) { gift ->
            GiftIdeaCard(
                gift = gift,
                isSaved = savedGifts.any { it.title == gift.title },
                onToggleSave = { viewModel.toggleGiftSaved(gift) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun CategoryItem(name: String, icon: ImageVector, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(80.dp)
            .clickable { onClick() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = name,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        Text(
            name,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

// Barcode scan simulation
@Composable
fun BarcodeScannerDialog(onDismiss: () -> Unit) {
    var scannedText by remember { mutableStateOf("") }
    var step by remember { mutableStateOf(0) } // 0: scanning, 1: found

    LaunchedEffect(Unit) {
        delay(2000)
        scannedText = "8901030752101 (Luxury Perfume Gift Box)"
        step = 1
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    "Smart Barcode Scanner",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                if (step == 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .background(Color.Black.copy(alpha = 0.05f))
                            .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            "Simulating Camera Scan...",
                            modifier = Modifier.padding(top = 80.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    Icon(
                        Icons.Filled.CheckCircle,
                        "Success",
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(50.dp)
                    )
                    Text(
                        "Scanned Code Found!",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF4CAF50)
                    )
                    Text(
                        scannedText,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(if (step == 0) "Cancel" else "Done")
                    }
                }
            }
        }
    }
}

// ==========================================
// SCREEN 2: AI FINDER (QUIZ)
// ==========================================
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiFinderScreen(viewModel: GiftGeniusViewModel) {
    val context = LocalContext.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val quizRelationship by viewModel.quizRelationship.collectAsStateWithLifecycle()
    val quizOccasion by viewModel.quizOccasion.collectAsStateWithLifecycle()
    val quizBudget by viewModel.quizBudget.collectAsStateWithLifecycle()
    val quizAge by viewModel.quizAge.collectAsStateWithLifecycle()
    val quizGender by viewModel.quizGender.collectAsStateWithLifecycle()
    val quizHobbies by viewModel.quizHobbies.collectAsStateWithLifecycle()
    val quizPersonality by viewModel.quizPersonality.collectAsStateWithLifecycle()
    val quizCountry by viewModel.quizCountry.collectAsStateWithLifecycle()

    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val generatedGifts by viewModel.generatedGifts.collectAsStateWithLifecycle()
    val generationError by viewModel.generationError.collectAsStateWithLifecycle()
    val savedGifts by viewModel.savedGifts.collectAsStateWithLifecycle()

    var showForm by remember { mutableStateOf(true) }

    // Toggle back to form if result is empty or error exists
    LaunchedEffect(generatedGifts, generationError) {
        if (generatedGifts.isNotEmpty() && !isGenerating) {
            showForm = false
        }
    }

    if (showForm) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "AI Gift Finder Quiz",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Fill in the details to let our AI recommendation engine optimize and suggest tailored gifts.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Relationship Selector
            item {
                QuizTitle("1. What's your relationship with them?")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val items = listOf("Wife", "Husband", "Mother", "Father", "Friend", "Brother", "Sister", "Child", "Boss", "Teacher")
                    items.forEach { rel ->
                        FilterChip(
                            selected = quizRelationship == rel,
                            onClick = { viewModel.updateQuizFields(relationship = rel) },
                            label = { Text(rel) }
                        )
                    }
                }
            }

            // Occasion Selector
            item {
                QuizTitle("2. What's the occasion?")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val items = listOf("Birthday", "Anniversary", "Wedding", "Valentine's Day", "Mother's Day", "Father's Day", "Graduation", "Baby Shower", "Festival")
                    items.forEach { occ ->
                        FilterChip(
                            selected = quizOccasion == occ,
                            onClick = { viewModel.updateQuizFields(occasion = occ) },
                            label = { Text(occ) }
                        )
                    }
                }
            }

            // Budget Selector
            item {
                QuizTitle("3. What is your budget limit?")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val items = listOf("₹100–500", "₹500–1000", "₹1000–5000", "₹5000+", "$50-$100", "Custom Budget")
                    items.forEach { bud ->
                        FilterChip(
                            selected = quizBudget == bud,
                            onClick = { viewModel.updateQuizFields(budget = bud) },
                            label = { Text(bud) }
                        )
                    }
                }
            }

            // Age & Gender
            item {
                QuizTitle("4. Recipient Demographics")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = quizAge,
                        onValueChange = { viewModel.updateQuizFields(age = it) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Recipient Age") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = quizGender,
                        onValueChange = { viewModel.updateQuizFields(gender = it) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Gender") },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            // Hobbies & Interests Text input
            item {
                QuizTitle("5. Hobbies, Interests, Passions")
                OutlinedTextField(
                    value = quizHobbies,
                    onValueChange = { viewModel.updateQuizFields(hobbies = it) },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Gaming, cooking, music, art, gym, cycling...") },
                    label = { Text("Type key interests") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Personality Chip selection
            item {
                QuizTitle("6. Recipient Personality Style")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val personalities = listOf("Creative", "Practical", "Techie", "Outdoor", "Bookworm", "Fashionista", "Luxury seeker")
                    personalities.forEach { pers ->
                        FilterChip(
                            selected = quizPersonality == pers,
                            onClick = { viewModel.updateQuizFields(personality = pers) },
                            label = { Text(pers) }
                        )
                    }
                }
            }

            // Country Selector
            item {
                QuizTitle("7. Recipient Country")
                OutlinedTextField(
                    value = quizCountry,
                    onValueChange = { viewModel.updateQuizFields(country = it) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Country") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        keyboardController?.hide()
                    }),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // Generate Button
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        keyboardController?.hide()
                        viewModel.findGifts()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("quiz_submit_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.AutoAwesome, "AI suggestion icon")
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "Generate Gift Ideas with AI ✦",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    } else {
        // Result Screen
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { showForm = true }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to quiz form")
                }
                Text(
                    "AI Suggestions",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Button(
                    onClick = { showForm = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Re-take Quiz", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Divider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.surfaceVariant)

            if (generationError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Filled.Error, "Error icon", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(50.dp))
                        Text(
                            generationError ?: "Unknown error occur",
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )
                        Button(onClick = { viewModel.findGifts() }) {
                            Text("Retry generation")
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Filled.Info, "Summary", tint = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = "Generated 5 optimal suggestions for $quizRelationship's $quizOccasion based on their '$quizPersonality' style and budget: $quizBudget.",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    items(generatedGifts) { gift ->
                        GiftIdeaCard(
                            gift = gift,
                            isSaved = savedGifts.any { it.title.equals(gift.title, ignoreCase = true) },
                            onToggleSave = { viewModel.toggleGiftSaved(gift) }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                    }
                }
            }
        }
    }

    // Modal Loading Spinner
    if (isGenerating) {
        Dialog(onDismissRequest = {}) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "GiftGenius AI ✦",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Optimizing budget parameters...",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Matching personality database...",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun QuizTitle(text: String) {
    Text(
        text = text,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

// ==========================================
// SCREEN 3: AI CHAT ASSISTANT
// ==========================================
@Composable
fun AiChatScreen(viewModel: GiftGeniusViewModel) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val context = LocalContext.current

    val chatHistory by viewModel.chatHistory.collectAsStateWithLifecycle()
    val isChatGenerating by viewModel.isChatGenerating.collectAsStateWithLifecycle()
    val savedGifts by viewModel.savedGifts.collectAsStateWithLifecycle()

    var textInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Chat Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Android, "Bot Logo", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                }
                Column {
                    Text("AI Chat Assistant", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Powered by Gemini 3.5-Flash", fontSize = 11.sp, color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                }
            }

            IconButton(onClick = { viewModel.clearChat() }) {
                Icon(Icons.Filled.DeleteOutline, "Clear Chat history")
            }
        }

        Divider(color = MaterialTheme.colorScheme.surfaceVariant)

        // Chat Bubble list
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { Spacer(modifier = Modifier.height(10.dp)) }

            // Preset Suggestion Chips to help the user trigger actions easily!
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Quick Suggestion Chips:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val presets = listOf(
                            "₹2000 के अंदर माँ के लिए गिफ्ट",
                            "Gaming पसंद करने वाले दोस्त के लिए गिफ्ट",
                            "Last-minute gift ideas for wedding anniversary",
                            "Handmade birthday gift for child"
                        )
                        items(presets) { preset ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .clickable { viewModel.sendChatMessage(preset) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(preset, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                            }
                        }
                    }
                }
            }

            items(chatHistory) { msg ->
                ChatBubble(
                    msg = msg,
                    savedGifts = savedGifts,
                    onToggleSave = { gift -> viewModel.toggleGiftSaved(gift) }
                )
            }

            if (isChatGenerating) {
                item {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text("GiftGenius is analyzing & writing suggestions...", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }

        Divider(color = MaterialTheme.colorScheme.surfaceVariant)

        // Typing Field
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_input_field"),
                placeholder = { Text("Ask anything... (Hindi/English)") },
                shape = RoundedCornerShape(24.dp),
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = {
                    if (textInput.isNotBlank()) {
                        viewModel.sendChatMessage(textInput)
                        textInput = ""
                        keyboardController?.hide()
                    }
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                leadingIcon = {
                    IconButton(onClick = {
                        Toast.makeText(context, "Attachment: Image uploaded for Gift Scan!", Toast.LENGTH_SHORT).show()
                        textInput = "Suggest a gift similar to this gold wristwatch"
                    }) {
                        Icon(Icons.Outlined.PhotoCamera, "Upload image to search", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            )

            FloatingActionButton(
                onClick = {
                    if (textInput.isNotBlank()) {
                        viewModel.sendChatMessage(textInput)
                        textInput = ""
                        keyboardController?.hide()
                    }
                },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("chat_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, "Send", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun ChatBubble(msg: ChatMessage, savedGifts: List<SavedGift>, onToggleSave: (SavedGift) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (msg.isUser) 16.dp else 0.dp,
                bottomEnd = if (msg.isUser) 0.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(
                containerColor = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
            ),
            modifier = Modifier.widthIn(max = 290.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = msg.text,
                    fontSize = 14.sp,
                    color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
        }

        // If message has AI embedded recommended gift cards, show them!
        if (msg.suggestedGifts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("✦ Recommended Gifts:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                msg.suggestedGifts.forEach { gift ->
                    GiftIdeaCard(
                        gift = gift,
                        isSaved = savedGifts.any { it.title.equals(gift.title, ignoreCase = true) },
                        onToggleSave = { onToggleSave(gift) }
                    )
                }
            }
        }
    }
}

// ==========================================
// SCREEN 4: MY SPACE (WISHLIST, SQLite REMINDERS, PROFILE)
// ==========================================
@Composable
fun MySpaceScreen(viewModel: GiftGeniusViewModel) {
    var selectedSubTab by remember { mutableStateOf(0) } // 0: Wishlist, 1: Reminders, 2: Profile Settings
    val tabs = listOf("Wishlist", "Reminders", "Profile")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TabRow(
            selectedTabIndex = selectedSubTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = selectedSubTab == index,
                    onClick = { selectedSubTab = index },
                    text = { Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp)
        ) {
            when (selectedSubTab) {
                0 -> WishlistTabScreen(viewModel)
                1 -> RemindersTabScreen(viewModel)
                2 -> ProfileTabScreen(viewModel)
            }
        }
    }
}

@Composable
fun WishlistTabScreen(viewModel: GiftGeniusViewModel) {
    val savedGifts by viewModel.savedGifts.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (savedGifts.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Outlined.FavoriteBorder, "Empty wishlist", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f), modifier = Modifier.size(80.dp))
                Text(
                    "Your wishlist is empty!",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Use AI Finder or Chat to discover gifts and save them here.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 32.dp)
                )
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${savedGifts.size} Saved Items", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Button(
                    onClick = {
                        val shareText = "Hey! Check out my GiftGenius Wishlist:\n" + savedGifts.joinToString("\n") { "- ${it.title} (${it.price}) on ${it.storeLink}" }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Wishlist"))
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.primary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Filled.Share, "Share", modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Wishlist", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(savedGifts) { gift ->
                    GiftIdeaCard(
                        gift = gift,
                        isSaved = true,
                        onToggleSave = { viewModel.toggleGiftSaved(gift) }
                    )
                }
                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
fun RemindersTabScreen(viewModel: GiftGeniusViewModel) {
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddReminderDialog(
            onDismiss = { showAddDialog = false },
            onSave = { person, title, rel, date, occ, notes ->
                viewModel.saveReminder(title, person, rel, date, occ, notes)
                showAddDialog = false
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (reminders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Outlined.Notifications, "No reminders", tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f), modifier = Modifier.size(80.dp))
                    Text(
                        "No reminders set!",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Add a friend or family member's event and GiftGenius will remind you to discover gifts beforehand.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { showAddDialog = true }) {
                        Icon(Icons.Filled.Add, "Add")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Event Reminder")
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${reminders.size} Active Events", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Button(
                        onClick = { showAddDialog = true },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.Add, "Add", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add New", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(reminders) { reminder ->
                        ReminderItemCard(
                            reminder = reminder,
                            onDelete = { viewModel.deleteReminder(reminder.id) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(24.dp)) }
                }
            }
        }
    }
}

@Composable
fun ReminderItemCard(reminder: GiftReminder, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.CalendarMonth,
                        contentDescription = "Event icon",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(reminder.personName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("${reminder.occasion} (${reminder.relationship})", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (reminder.notes.isNotEmpty()) {
                        Text(reminder.notes, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(GoldAccent.copy(alpha = 0.2f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(reminder.dateString, fontSize = 11.sp, color = GoldAccent, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Filled.Delete, "Delete event", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddReminderDialog(onDismiss: () -> Unit, onSave: (String, String, String, String, String, String) -> Unit) {
    var person by remember { mutableStateOf("") }
    var occasion by remember { mutableStateOf("Birthday") }
    var relationship by remember { mutableStateOf("Mother") }
    var dateString by remember { mutableStateOf("2026-10-15") }
    var notes by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth().padding(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Add Occasion Reminder", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)

                OutlinedTextField(
                    value = person,
                    onValueChange = { person = it },
                    label = { Text("Person Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = occasion,
                    onValueChange = { occasion = it },
                    label = { Text("Occasion (e.g. Birthday, Anniversary)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = relationship,
                    onValueChange = { relationship = it },
                    label = { Text("Relationship (e.g. Brother, Wife)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = dateString,
                    onValueChange = { dateString = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Gift notes (e.g., likes watches)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            if (person.isNotBlank()) {
                                onSave(person, "$person's $occasion", relationship, dateString, occasion, notes)
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = person.isNotBlank()
                    ) {
                        Text("Save Event")
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileTabScreen(viewModel: GiftGeniusViewModel) {
    val context = LocalContext.current

    val name by viewModel.profileName.collectAsStateWithLifecycle()
    val age by viewModel.profileAge.collectAsStateWithLifecycle()
    val gender by viewModel.profileGender.collectAsStateWithLifecycle()
    val country by viewModel.profileCountry.collectAsStateWithLifecycle()
    val language by viewModel.profileLanguage.collectAsStateWithLifecycle()
    val currency by viewModel.profileCurrency.collectAsStateWithLifecycle()
    val interests by viewModel.profileInterests.collectAsStateWithLifecycle()

    var editName by remember(name) { mutableStateOf(name) }
    var editAge by remember(age) { mutableStateOf(age) }
    var editGender by remember(gender) { mutableStateOf(gender) }
    var editCountry by remember(country) { mutableStateOf(country) }
    var editLanguage by remember(language) { mutableStateOf(language) }
    var editCurrency by remember(currency) { mutableStateOf(currency) }
    var editInterests by remember(interests) { mutableStateOf(interests) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(12.dp))
            Text("User Profile & Taste Profile", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Text("We personalize automatic AI suggestions based on these options.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        item {
            OutlinedTextField(
                value = editName,
                onValueChange = { editName = it },
                label = { Text("Full Name") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = editAge,
                    onValueChange = { editAge = it },
                    label = { Text("Age") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = editGender,
                    onValueChange = { editGender = it },
                    label = { Text("Gender") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        item {
            OutlinedTextField(
                value = editCountry,
                onValueChange = { editCountry = it },
                label = { Text("Default Country") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = editLanguage,
                    onValueChange = { editLanguage = it },
                    label = { Text("Preferred Language") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = editCurrency,
                    onValueChange = { editCurrency = it },
                    label = { Text("Display Currency") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        item {
            OutlinedTextField(
                value = editInterests,
                onValueChange = { editInterests = it },
                label = { Text("Your core hobbies / Favorite brands") },
                placeholder = { Text("Tech, books, gaming, Nike, organic candles...") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    viewModel.updateProfile(
                        name = editName,
                        age = editAge,
                        gender = editGender,
                        country = editCountry,
                        language = editLanguage,
                        currency = editCurrency,
                        interests = editInterests
                    )
                    Toast.makeText(context, "Profile settings saved securely!", Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Save Profile & Settings", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ==========================================
// CORE COMPONENT: GIFT IDEA CARD
// ==========================================
@Composable
fun GiftIdeaCard(
    gift: SavedGift,
    isSaved: Boolean,
    onToggleSave: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    val iconVector = when (gift.imageUrl.lowercase()) {
        "electronics" -> Icons.Default.PhoneAndroid
        "fashion" -> Icons.Default.Checkroom
        "beauty" -> Icons.Default.Face
        "gaming" -> Icons.Default.Gamepad
        "books" -> Icons.Default.Book
        "personalized" -> Icons.Default.Stars
        "handmade" -> Icons.Default.Brush
        "homedecor" -> Icons.Default.Home
        else -> Icons.Default.CardGiftcard
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Category tag, Saved toggle, Share
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(iconVector, "Category", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(12.dp))
                        Text(
                            text = gift.imageUrl.uppercase(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = {
                        val shareText = "Perfect Gift Idea suggested by GiftGenius AI:\n\n*${gift.title}*\n${gift.description}\n\nPrice: ${gift.price}\nStore: ${gift.storeLink}\nCoupon: ${gift.coupon}"
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Gift"))
                    }) {
                        Icon(Icons.Filled.Share, "Share suggestion", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                    }

                    IconButton(onClick = onToggleSave) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = "Save to Wishlist",
                            tint = if (isSaved) Color(0xFFE91E63) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Title & Price Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = gift.title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1.0f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(GoldAccent.copy(alpha = 0.15f))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = gift.price,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldAccent
                    )
                }
            }

            // Description
            Text(
                text = gift.description,
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )

            Divider(color = MaterialTheme.colorScheme.surfaceVariant)

            // Shop Link and Coupon
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Mock Store Link
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .clickable {
                            Toast.makeText(context, "Redirecting to ${gift.storeLink}...", Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.ShoppingBag, "Store", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(12.dp))
                        Text(
                            text = gift.storeLink,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Coupon code badge
                if (gift.coupon.isNotEmpty() && gift.coupon.lowercase() != "no coupon" && gift.coupon.lowercase() != "no coupon available") {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, GoldAccent.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .clickable {
                                clipboardManager.setText(AnnotatedString(gift.coupon))
                                Toast.makeText(context, "Coupon code '${gift.coupon}' copied!", Toast.LENGTH_SHORT).show()
                            }
                            .background(GoldAccent.copy(alpha = 0.05f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Discount, "Coupon", tint = GoldAccent, modifier = Modifier.size(12.dp))
                            Text(
                                text = "Code: ${gift.coupon}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldAccent
                            )
                        }
                    }
                }
            }
        }
    }
}
