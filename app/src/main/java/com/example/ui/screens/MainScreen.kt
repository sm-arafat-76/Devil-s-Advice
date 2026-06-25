package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.database.StressTestEntity
import com.example.ui.theme.*
import com.example.ui.viewmodel.StressTestViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MainScreen(viewModel: StressTestViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val savedTests by viewModel.savedTests.collectAsState()
    var selectedTab by remember { mutableIntStateOf(0) }

    // Automatically switch tabs or open details when an active test is loaded
    if (uiState.activeTest != null) {
        selectedTab = 0
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
        topBar = {
            ConsultantHeader()
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(DarkBackground)
        ) {
            // Main Tab Row (only show if not viewing an active evaluation detail)
            if (uiState.activeTest == null && !uiState.isLoading) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = DarkSurface,
                    contentColor = TextPrimary,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = CrimsonPrimary
                        )
                    }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Text(
                                text = "New Challenge",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (selectedTab == 0) TextPrimary else TextSecondary
                            )
                        },
                        modifier = Modifier.testTag("tab_new_challenge")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Consultation Log",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (selectedTab == 1) TextPrimary else TextSecondary
                                )
                                if (savedTests.isNotEmpty()) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .background(CrimsonPrimary, RoundedCornerShape(9.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = savedTests.size.toString(),
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        },
                        modifier = Modifier.testTag("tab_consultation_log")
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    uiState.isLoading -> {
                        LoadingStateView(
                            stage = uiState.loadingStage,
                            onCancel = { viewModel.selectActiveTest(null) }
                        )
                    }
                    uiState.activeTest != null -> {
                        EvaluationDetailView(
                            entity = uiState.activeTest!!,
                            isEvaluatingDefense = uiState.isEvaluatingDefense,
                            errorMessage = uiState.errorMessage,
                            onBack = { viewModel.selectActiveTest(null) },
                            onSubmitDefense = { defense -> viewModel.submitDefense(defense) },
                            onClearError = { viewModel.clearError() }
                        )
                    }
                    selectedTab == 0 -> {
                        NewChallengeView(
                            errorMessage = uiState.errorMessage,
                            onSubmit = { idea, category, severity ->
                                viewModel.submitIdea(idea, category, severity)
                            },
                            onClearError = { viewModel.clearError() }
                        )
                    }
                    selectedTab == 1 -> {
                        HistoryView(
                            savedTests = savedTests,
                            onSelect = { test -> viewModel.selectActiveTest(test) },
                            onDelete = { id -> viewModel.deleteTest(id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConsultantHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(DarkBackground)
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                // Greek letter Psi symbol logo inside custom container
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CrimsonContainer)
                        .border(1.dp, CrimsonPrimary.copy(alpha = 0.2f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Ψ",
                        color = CrimsonPrimary,
                        fontSize = 20.sp,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "CONSULTANT MODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        fontSize = 10.sp
                    )
                    Text(
                        text = "The Devil's Advocate",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Medium,
                        fontSize = 18.sp
                    )
                }
            }

            // Glowing red dot indicator
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(CrimsonPrimary)
            )
        }
        HorizontalDivider(color = BorderColor, thickness = 1.dp)
    }
}

@Composable
fun DevilLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        // Draw glowing background shield / flame
        val shieldPath = Path().apply {
            moveTo(width / 2f, height * 0.05f)
            cubicTo(width * 0.9f, height * 0.05f, width * 0.95f, height * 0.45f, width / 2f, height * 0.95f)
            cubicTo(width * 0.05f, height * 0.45f, width * 0.1f, height * 0.05f, width / 2f, height * 0.05f)
        }
        drawPath(
            path = shieldPath,
            color = CrimsonPrimary
        )

        // Horns outline (darker red overlay)
        val leftHorn = Path().apply {
            moveTo(width * 0.35f, height * 0.35f)
            quadraticTo(width * 0.12f, height * 0.15f, width * 0.22f, height * 0.08f)
            quadraticTo(width * 0.42f, height * 0.12f, width * 0.42f, height * 0.32f)
        }
        drawPath(leftHorn, color = Color.Black.copy(alpha = 0.4f))

        val rightHorn = Path().apply {
            moveTo(width * 0.65f, height * 0.35f)
            quadraticTo(width * 0.88f, height * 0.15f, width * 0.78f, height * 0.08f)
            quadraticTo(width * 0.58f, height * 0.12f, width * 0.58f, height * 0.32f)
        }
        drawPath(rightHorn, color = Color.Black.copy(alpha = 0.4f))

        // Draw fiery glowing focal center
        drawCircle(
            color = AmberAccent,
            radius = width * 0.12f,
            center = Offset(width / 2f, height * 0.55f)
        )

        // Draw cross scale inside glowing core
        drawLine(
            color = Color.Black,
            start = Offset(width / 2f, height * 0.45f),
            end = Offset(width / 2f, height * 0.65f),
            strokeWidth = 3f
        )
        drawLine(
            color = Color.Black,
            start = Offset(width * 0.42f, height * 0.52f),
            end = Offset(width * 0.58f, height * 0.52f),
            strokeWidth = 3f
        )
    }
}

@Composable
fun NewChallengeView(
    errorMessage: String?,
    onSubmit: (String, String, String) -> Unit,
    onClearError: () -> Unit
) {
    var ideaText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("💼 Business Model") }
    var selectedSeverity by remember { mutableStateOf("🌶️ Brutally Honest") }

    val categories = listOf(
        "💼 Business Model",
        "🚀 Startup / Tech Product",
        "🎬 Video / Content Concept",
        "🔬 Scientific / Tech Theory",
        "💡 General Idea"
    )

    val severities = listOf(
        "🧐 Polite & Analytical",
        "🌶️ Brutally Honest",
        "🎭 Sarcastic & Witty",
        "👑 Master Strategist"
    )

    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var severityDropdownExpanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = "FEED THE ADVERSARY",
            style = MaterialTheme.typography.labelLarge,
            color = CrimsonPrimary,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Text(
            text = "Submit any business idea, video concept, scientific model, or startup theory. The Devil's Advocate will dissect and stress-test it for hidden vulnerabilities.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            modifier = Modifier.padding(bottom = 20.dp)
        )

        // Category Selector Dropdown
        Text(
            text = "Concept Category",
            style = MaterialTheme.typography.titleLarge,
            fontSize = 14.sp,
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface, RoundedCornerShape(8.dp))
                .border(1.dp, CrimsonPrimary.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                .clickable { categoryDropdownExpanded = true }
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("category_selector")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = selectedCategory, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
                Icon(
                    imageVector = if (categoryDropdownExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Expand categories",
                    tint = TextSecondary
                )
            }
            DropdownMenu(
                expanded = categoryDropdownExpanded,
                onDismissRequest = { categoryDropdownExpanded = false },
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .background(DarkSurfaceVariant)
            ) {
                categories.forEach { category ->
                    DropdownMenuItem(
                        text = { Text(text = category, color = TextPrimary) },
                        onClick = {
                            selectedCategory = category
                            categoryDropdownExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Critique Severity Selector
        Text(
            text = "Critique Style & Severity",
            style = MaterialTheme.typography.titleLarge,
            fontSize = 14.sp,
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(DarkSurface, RoundedCornerShape(8.dp))
                .border(1.dp, CrimsonPrimary.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                .clickable { severityDropdownExpanded = true }
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("severity_selector")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = selectedSeverity, color = TextPrimary, style = MaterialTheme.typography.bodyLarge)
                Icon(
                    imageVector = if (severityDropdownExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Expand severity levels",
                    tint = TextSecondary
                )
            }
            DropdownMenu(
                expanded = severityDropdownExpanded,
                onDismissRequest = { severityDropdownExpanded = false },
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .background(DarkSurfaceVariant)
            ) {
                severities.forEach { severity ->
                    DropdownMenuItem(
                        text = { Text(text = severity, color = TextPrimary) },
                        onClick = {
                            selectedSeverity = severity
                            severityDropdownExpanded = false
                        }
                    )
                }
            }
        }

        // Display style advice warning
        val disclaimerText = when {
            selectedSeverity.contains("Polite") -> "🧐 High-level analytical critique. Civil, professional, but deeply critical."
            selectedSeverity.contains("Brutally") -> "🌶️ Pulls no punches. Blunt assessments pointing out core amateur mistakes."
            selectedSeverity.contains("Sarcastic") -> "🎭 Biting corporate wit, dry humor, and highly entertaining logical takedowns."
            else -> "👑 Elite VC panel roast. Speaks purely in metrics, scale bottlenecks, and unit economics."
        }
        Text(
            text = disclaimerText,
            color = AmberAccent,
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = FontStyle.Italic,
            modifier = Modifier.padding(top = 8.dp, bottom = 16.dp)
        )

        // Idea input
        Text(
            text = "Concept Description",
            style = MaterialTheme.typography.titleLarge,
            fontSize = 14.sp,
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        OutlinedTextField(
            value = ideaText,
            onValueChange = { ideaText = it },
            placeholder = {
                Text(
                    text = "Provide the core value proposition, targeted audience, operational mechanics, and any initial plans...",
                    color = TextMuted,
                    fontSize = 14.sp
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .testTag("idea_input_field"),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = DarkSurface,
                unfocusedContainerColor = DarkSurface,
                focusedBorderColor = CrimsonPrimary,
                unfocusedBorderColor = CrimsonPrimary.copy(alpha = 0.3f),
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary
            ),
            shape = RoundedCornerShape(8.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Text(
                text = "${ideaText.length} characters",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }

        // Error message if any
        AnimatedVisibility(visible = errorMessage != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CrimsonContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⚠️",
                        fontSize = 18.sp,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = errorMessage ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnCrimsonContainer
                        )
                    }
                    IconButton(
                        onClick = onClearError,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Text(text = "✕", color = OnCrimsonContainer, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Large Accent Action Button
        Button(
            onClick = {
                focusManager.clearFocus()
                onSubmit(ideaText, selectedCategory, selectedSeverity)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .testTag("stress_test_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = CrimsonPrimary,
                contentColor = Color.White
            ),
            shape = RoundedCornerShape(10.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
        ) {
            Text(
                text = "STRESS-TEST CONCEPT",
                style = MaterialTheme.typography.labelLarge,
                fontSize = 14.sp,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun LoadingStateView(stage: String, onCancel: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Glowing flashing logo
        Box(
            modifier = Modifier
                .size(100.dp)
                .clickable(enabled = false) {},
            contentAlignment = Alignment.Center
        ) {
            DevilLogo(
                modifier = Modifier
                    .size(90.dp)
                    .offset(y = (-6).dp)
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        CircularProgressIndicator(
            color = CrimsonPrimary,
            strokeWidth = 3.dp,
            modifier = Modifier.size(48.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "THE DEVIL'S ADVOCATE",
            style = MaterialTheme.typography.labelLarge,
            color = CrimsonPrimary,
            letterSpacing = 2.sp
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stage,
            style = MaterialTheme.typography.bodyLarge,
            color = TextPrimary.copy(alpha = alpha),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.height(48.dp)
        )

        Spacer(modifier = Modifier.height(40.dp))

        Button(
            onClick = onCancel,
            colors = ButtonDefaults.buttonColors(
                containerColor = DarkSurfaceVariant,
                contentColor = TextSecondary
            )
        ) {
            Text("Cancel consultation")
        }
    }
}

@Composable
fun EvaluationDetailView(
    entity: StressTestEntity,
    isEvaluatingDefense: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onSubmitDefense: (String) -> Unit,
    onClearError: () -> Unit
) {
    var defenseText by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val isDefended = entity.userDefense != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .navigationBarsPadding()
    ) {
        // Back Button & Category Tags
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .background(DarkSurface, RoundedCornerShape(8.dp))
                    .size(40.dp)
                    .testTag("back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }

            Row {
                Box(
                    modifier = Modifier
                        .background(CrimsonContainer, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = entity.category.split(" ").firstOrNull() ?: "💡",
                        fontSize = 12.sp,
                        color = OnCrimsonContainer
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .background(DarkSurfaceVariant, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = entity.severity,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                }
            }
        }

        // Original Idea / Current Subject Collapsible block (Sophisticated Dark design)
        var showOriginalIdea by remember { mutableStateOf(false) }
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp)
                .clickable { showOriginalIdea = !showOriginalIdea },
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderColor)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CURRENT SUBJECT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = TextMuted
                    )
                    Icon(
                        imageVector = if (showOriginalIdea) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                        contentDescription = "Toggle subject",
                        tint = TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (showOriginalIdea) {
                    Text(
                        text = "\"${entity.idea}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        lineHeight = 20.sp,
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif
                    )
                } else {
                    Text(
                        text = "\"${entity.idea}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif,
                        fontSize = 14.sp
                    )
                }
            }
        }

        // 🔴 THE FATAL FLAW (Sophisticated Dark design)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            colors = CardDefaults.cardColors(containerColor = CrimsonContainer),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, CrimsonPrimary.copy(alpha = 0.2f))
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 8.dp)
                ) {
                    Text(
                        text = "🔴",
                        fontSize = 12.sp,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = "THE FATAL FLAW",
                        style = MaterialTheme.typography.labelLarge,
                        color = OnCrimsonContainer,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        fontSize = 11.sp
                    )
                }
                Text(
                    text = entity.fatalFlaw,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    lineHeight = 22.sp,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Normal,
                    fontSize = 15.sp
                )
            }
        }

        // ⚠️ HIDDEN OBSTACLES (Sophisticated Dark single nested block)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            colors = CardDefaults.cardColors(containerColor = DarkSurface),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, BorderColor)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 12.dp)
                ) {
                    Text(
                        text = "⚠️",
                        fontSize = 12.sp,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = "HIDDEN RISKS",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        fontSize = 11.sp
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val risks = listOfNotNull(
                        entity.hiddenRisk1.takeIf { it.isNotBlank() },
                        entity.hiddenRisk2.takeIf { it.isNotBlank() },
                        entity.hiddenRisk3.takeIf { it.isNotBlank() }
                    )
                    risks.forEachIndexed { idx, risk ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = String.format("%02d", idx + 1),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextMuted,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                            Text(
                                text = risk,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                lineHeight = 20.sp,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 🔥 THE STRESS-TEST (Sophisticated Dark layout)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 8.dp)
            ) {
                Text(
                    text = "🔥",
                    fontSize = 14.sp,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = "THE STRESS-TEST",
                    style = MaterialTheme.typography.labelLarge,
                    color = CrimsonPrimary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    fontSize = 11.sp
                )
            }
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = LightCardBackground),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "\"${entity.stressTestQuestion}\"",
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextDark,
                        lineHeight = 24.sp,
                        fontSize = 18.sp,
                        fontStyle = FontStyle.Italic,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Start,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Error message inside evaluation view
        AnimatedVisibility(visible = errorMessage != null) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CrimsonContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "⚠️",
                        fontSize = 16.sp,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = errorMessage ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OnCrimsonContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearError, modifier = Modifier.size(24.dp)) {
                        Text("✕", color = OnCrimsonContainer, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Interactive Defense / Verdict Rebuttal Block
        Text(
            text = "🛡️ DEFEND YOUR CONCEPT",
            style = MaterialTheme.typography.labelLarge,
            color = TextSecondary,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        if (!isDefended) {
            if (isEvaluatingDefense) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkSurface, RoundedCornerShape(8.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(32.dp), color = CrimsonPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Analyzing defense logic...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkSurface, RoundedCornerShape(8.dp))
                        .border(1.dp, CrimsonPrimary.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = "The Devil's Advocate has challenged you. Draft your strategic response to counter the Fatal Flaw or address the crucial question.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    OutlinedTextField(
                        value = defenseText,
                        onValueChange = { defenseText = it },
                        placeholder = {
                            Text(
                                text = "Detail how your plan bypasses the fatal flaw or answers the crucial question...",
                                color = TextMuted,
                                fontSize = 13.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .testTag("defense_input_field"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = DarkSurfaceVariant,
                            unfocusedContainerColor = DarkSurfaceVariant,
                            focusedBorderColor = CrimsonPrimary,
                            unfocusedBorderColor = Color.Transparent,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        shape = RoundedCornerShape(6.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onSubmitDefense(defenseText)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_defense_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonPrimary,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "SUBMIT REBUTTAL",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }
            }
        } else {
            // Displays both user defense and advocate final response
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                // User's Submitted Rebuttal
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DarkSurface),
                    border = borderStroke()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "YOUR REBUTTAL Defense:",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberAccent,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        Text(
                            text = entity.userDefense ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary,
                            fontStyle = FontStyle.Italic
                        )
                    }
                }

                // 🏛️ The Advocate's Verdict
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = DarkSurfaceVariant),
                    border = borderStroke(CrimsonPrimary.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "🏛️", fontSize = 18.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "ADVOCATE'S REBUTTAL VERDICT",
                                style = MaterialTheme.typography.labelLarge,
                                color = CrimsonPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = entity.advocateVerdict ?: "No verdict available.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary,
                            lineHeight = 22.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryView(
    savedTests: List<StressTestEntity>,
    onSelect: (StressTestEntity) -> Unit,
    onDelete: (Int) -> Unit
) {
    if (savedTests.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = "⚖️", fontSize = 48.sp, modifier = Modifier.padding(bottom = 12.dp))
            Text(
                text = "NO CONCEPTS CHALLENGED YET",
                style = MaterialTheme.typography.titleLarge,
                color = CrimsonPrimary,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                text = "The Devil's Advocate awaits. Go to the 'New Challenge' tab and submit your first proposal to evaluate.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(savedTests, key = { it.id }) { test ->
                HistoryCard(
                    test = test,
                    onClick = { onSelect(test) },
                    onDelete = { onDelete(test.id) }
                )
            }
        }
    }
}

@Composable
fun HistoryCard(
    test: StressTestEntity,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val dateString = remember(test.timestamp) {
        val sdf = SimpleDateFormat("MMM d, yyyy - HH:mm", Locale.getDefault())
        sdf.format(Date(test.timestamp))
    }

    val isDefended = test.userDefense != null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("history_card_${test.id}"),
        colors = CardDefaults.cardColors(containerColor = DarkSurface),
        border = borderStroke()
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Category icon and label
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = test.category.split(" ").firstOrNull() ?: "💡",
                        fontSize = 16.sp,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = test.category.replace(Regex("^[^\\s]+\\s"), ""),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 180.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isDefended) {
                        Box(
                            modifier = Modifier
                                .background(AmberContainer, RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Defended",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnAmberContainer
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(24.dp)
                            .testTag("delete_history_btn_${test.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete Stress Test",
                            tint = TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Original Idea snippet
            Text(
                text = test.idea,
                style = MaterialTheme.typography.titleLarge,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Fatal flaw snippet
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = "🔴 Fatal Flaw: ",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = test.fatalFlaw,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            HorizontalDivider(color = CrimsonPrimary.copy(alpha = 0.05f), thickness = 1.dp)

            Spacer(modifier = Modifier.height(6.dp))

            // Timestamp and click instructions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = dateString,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = TextMuted
                )
                Text(
                    text = "Review analysis ➔",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = CrimsonPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// Simple helper to draw precise borders in Material 3 cards
@Composable
fun borderStroke(color: Color = CrimsonPrimary.copy(alpha = 0.15f)) =
    androidx.compose.foundation.BorderStroke(1.dp, color)
