package com.example.ui

import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.ChatMessage
import com.example.data.model.StartupIdea
import com.example.viewmodel.AnalysisUiState
import com.example.viewmodel.AnalyzerViewModel

// Selected Navigation Tab
enum class AppTab(val title: String) {
    DASHBOARD("Dashboard"),
    CHATBOT("AI Strategic Advisor"),
    BENCHMARKS("Competitors")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainLayout(
    viewModel: AnalyzerViewModel,
    modifier: Modifier = Modifier,
    darkTheme: Boolean = false,
    onToggleTheme: () -> Unit = {}
) {
    val context = LocalContext.current
    
    val ideas by viewModel.allIdeas.collectAsStateWithLifecycle()
    val selectedIdeaId by viewModel.selectedIdeaId.collectAsStateWithLifecycle()
    val selectedIdea by viewModel.selectedIdea.collectAsStateWithLifecycle()
    val activeChatMessages by viewModel.activeChatMessages.collectAsStateWithLifecycle()
    val chatLoading by viewModel.chatLoading.collectAsStateWithLifecycle()
    val analysisState by viewModel.analysisState.collectAsStateWithLifecycle()
    val syncingState by viewModel.syncingState.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(AppTab.DASHBOARD) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showIdeasDropdown by remember { mutableStateOf(false) }
    var showNotificationsPanel by remember { mutableStateOf(false) }

    // Floating notifications alert
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "STARTUP INTELLIGENCE",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 2.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showIdeasDropdown = !showIdeasDropdown }
                        ) {
                            Text(
                                text = selectedIdea?.name ?: "Select Venture Idea",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 200.dp)
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Dropdown menu",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                },
                actions = {
                    // Sync system
                    IconButton(
                        onClick = { viewModel.triggerManualSync() },
                        modifier = Modifier.testTag("sync_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Syncing system status",
                            tint = if (syncingState == AnalyzerViewModel.SyncStatus.Syncing) 
                                     MaterialTheme.colorScheme.tertiary 
                                   else MaterialTheme.colorScheme.onBackground
                        )
                    }

                    // Bell notifications badge
                    IconButton(
                        onClick = { showNotificationsPanel = !showNotificationsPanel },
                        modifier = Modifier.testTag("notification_bell")
                    ) {
                        BadgedBox(
                            badge = {
                                if (notifications.isNotEmpty()) {
                                    Badge { Text(notifications.size.toString()) }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "WebSocket notifications feed"
                            )
                        }
                    }

                    // Theme selector button
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (darkTheme) Icons.Default.Star else Icons.Default.Settings,
                            contentDescription = "Switch Theme Mode"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.testTag("top_navigation_bar")
            )
        },
        bottomBar = {
            if (selectedIdea != null) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp
                ) {
                    NavigationBarItem(
                        selected = activeTab == AppTab.DASHBOARD,
                        onClick = { activeTab = AppTab.DASHBOARD },
                        icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard Analytics") },
                        label = { Text("Dashboard") },
                        modifier = Modifier.testTag("nav_tab_dashboard")
                    )
                    NavigationBarItem(
                        selected = activeTab == AppTab.CHATBOT,
                        onClick = { activeTab = AppTab.CHATBOT },
                        icon = { Icon(Icons.Default.Edit, contentDescription = "AI Companion Guide") },
                        label = { Text("Strategic Advisor") },
                        modifier = Modifier.testTag("nav_tab_chatbot")
                    )
                    NavigationBarItem(
                        selected = activeTab == AppTab.BENCHMARKS,
                        onClick = { activeTab = AppTab.BENCHMARKS },
                        icon = { Icon(Icons.Default.List, contentDescription = "Competitor Mapping") },
                        label = { Text("Competitors") },
                        modifier = Modifier.testTag("nav_tab_benchmarks")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Idea Selection Dropdown Menu
            DropdownMenu(
                expanded = showIdeasDropdown,
                onDismissRequest = { showIdeasDropdown = false },
                modifier = Modifier.width(260.dp)
            ) {
                DropdownMenuItem(
                    text = { Text("+ Create New Idea", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary) },
                    onClick = {
                        showIdeasDropdown = false
                        showCreateDialog = true
                    },
                    modifier = Modifier.testTag("create_new_idea_menu_item")
                )
                if (ideas.isNotEmpty()) {
                    HorizontalDivider()
                    ideas.forEach { idea ->
                        DropdownMenuItem(
                            text = { 
                                Column {
                                    Text(idea.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(idea.industry, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                                }
                            },
                            onClick = {
                                viewModel.selectIdea(idea.id)
                                showIdeasDropdown = false
                            },
                            trailingIcon = {
                                if (idea.id == selectedIdeaId) {
                                    Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        )
                    }
                }
            }

            // Realtime WebSocket Alerts overlay
            AnimatedVisibility(
                visible = showNotificationsPanel,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut(),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .zIndex(10f)
            ) {
                Card(
                    shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Live WebSocket Notifications Feed",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Clear",
                                fontSize = 11.sp,
                                modifier = Modifier.clickable { viewModel.triggerManualSync() },
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        if (notifications.isEmpty()) {
                            Text(
                                "No current WebSocket intelligence signals.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(0.6f),
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            notifications.forEachIndexed { idx, log ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            Icons.Default.Warning,
                                            contentDescription = "Signal alert",
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(log, fontSize = 12.sp)
                                    }
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Dismiss notification",
                                        tint = MaterialTheme.colorScheme.onSurface.copy(0.4f),
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clickable { viewModel.dismissNotification(idx) }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = { showNotificationsPanel = false },
                            modifier = Modifier.align(Alignment.End),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Minimize feed", fontSize = 11.sp)
                        }
                    }
                }
            }

            // Main State Routing
            val currentIdeaTemp = selectedIdea
            if (currentIdeaTemp == null) {
                // Pristine Clean Empty State
                EmptyStateView(
                    ideasSize = ideas.size,
                    onCreateClick = { showCreateDialog = true }
                )
            } else {
                // Main Workspace Layout
                when (activeTab) {
                    AppTab.DASHBOARD -> DashboardView(
                        idea = currentIdeaTemp,
                        analysisState = analysisState,
                        onAnalyzeClick = { viewModel.analyzeActiveIdea() },
                        onShareReport = {
                            val markdown = viewModel.generateInvestorReportMarkdown(currentIdeaTemp)
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Strategic Viability Report: ${currentIdeaTemp.name}")
                                putExtra(Intent.EXTRA_TEXT, markdown)
                            }
                            context.startActivity(Intent.createChooser(intent, "Export Investor Intelligence"))
                        },
                        onDeleteClick = { viewModel.deleteIdea(currentIdeaTemp.id) }
                    )
                    AppTab.CHATBOT -> ChatView(
                        idea = currentIdeaTemp,
                        chatMessages = activeChatMessages,
                        chatLoading = chatLoading,
                        onSendMessage = { prompt -> viewModel.sendChatMessage(prompt) },
                        onClearChat = { viewModel.clearChatHistory() }
                    )
                    AppTab.BENCHMARKS -> CompetitorBenchmarkingView(
                        idea = currentIdeaTemp
                    )
                }
            }

            // Dialog for creating Startup Idea
            if (showCreateDialog) {
                CreateIdeaDialog(
                    onDismiss = { showCreateDialog = false },
                    onConfirm = { name, desc, industry, target, competitors ->
                        viewModel.createIdea(name, desc, industry, target, competitors)
                        showCreateDialog = false
                        activeTab = AppTab.DASHBOARD
                    }
                )
            }
        }
    }
}

@Composable
fun EmptyStateView(
    ideasSize: Int,
    onCreateClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // High Contrast, Minimalist Layout
        Box(
            modifier = Modifier
                .size(96.dp)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                            Color.Transparent
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Star,
                contentDescription = "Ascending trajectory signal",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(24.dp))
        
        Text(
            text = "Venture Intelligence Matrix",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Text(
            text = "Evaluate market viability, map competitor networks, and receive custom strategic blueprints with Silicon Valley AI benchmarking.",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 320.dp)
        )
        
        Spacer(modifier = Modifier.height(32.dp))
        
        Button(
            onClick = onCreateClick,
            modifier = Modifier
                .testTag("create_first_idea_btn")
                .widthIn(min = 220.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Launch Analyst Workspace", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
        
        if (ideasSize > 0) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "Or choose a cached startup idea from the top left dropdown.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun DashboardView(
    idea: StartupIdea,
    analysisState: AnalysisUiState,
    onAnalyzeClick: () -> Unit,
    onShareReport: () -> Unit,
    onDeleteClick: () -> Unit
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Action Headers
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = idea.name.uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${idea.industry} • Target: ${idea.targetMarket}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = idea.description,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onAnalyzeClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("run_analysis_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            shape = RoundedCornerShape(8.dp),
                            enabled = analysisState !is AnalysisUiState.Loading
                        ) {
                            if (analysisState is AnalysisUiState.Loading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (idea.isAnalyzed) "Re-Analyze Model" else "Run AI Valuation", fontSize = 13.sp)
                            }
                        }

                        IconButton(
                            onClick = onShareReport,
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                .size(40.dp)
                                .testTag("share_report_btn"),
                            enabled = idea.isAnalyzed
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share Report to Investors", tint = MaterialTheme.colorScheme.secondary)
                        }

                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier
                                .background(Color.Red.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                                .size(40.dp)
                                .testTag("delete_venture_btn")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete venture", tint = Color.Red.copy(0.8f))
                        }
                    }
                }
            }
        }

        if (analysisState is AnalysisUiState.Error) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Evaluation Error", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(analysisState.message, fontSize = 12.sp, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }

        if (!idea.isAnalyzed && analysisState !is AnalysisUiState.Loading) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Workspace Ready",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(0.7f)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Click 'Run AI Valuation' above to perform a custom SWOT evaluation score, benchmark, and obtain refinement intelligence.",
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onBackground.copy(0.5f),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        }

        if (idea.isAnalyzed) {
            // Viability Score Gauge and Market Trends
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Score Progress Ring
                    Card(
                        modifier = Modifier
                            .weight(1.2f)
                            .height(160.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("Viability Index", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(8.dp))
                            
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(80.dp).testTag("viability_percentage_gauge")) {
                                val canvasStroke = MaterialTheme.colorScheme.onSurface.copy(0.08f)
                                val canvasProgress = MaterialTheme.colorScheme.primary
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawArc(
                                        color = canvasStroke,
                                        startAngle = -225f,
                                        sweepAngle = 270f,
                                        useCenter = false,
                                        size = Size(size.width, size.height),
                                        style = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        color = canvasProgress,
                                        startAngle = -225f,
                                        sweepAngle = (idea.viabilityScore.toFloat() / 100f) * 270f,
                                        useCenter = false,
                                        size = Size(size.width, size.height),
                                        style = Stroke(8.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "${idea.viabilityScore}%",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 18.sp,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                    val verdict = when {
                                        idea.viabilityScore >= 80 -> "High"
                                        idea.viabilityScore >= 50 -> "Modest"
                                        else -> "Pivot"
                                    }
                                    Text(verdict, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    // Market Trend description
                    Card(
                        modifier = Modifier
                            .weight(1.8f)
                            .height(160.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Market Trend Insight", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = idea.marketTrend,
                                fontSize = 12.sp,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 16.sp,
                                modifier = Modifier.fillMaxHeight(),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            // SWOT quadrant layout
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Model SWOT Diagnostic",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "SECURE PROTOCOL",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 9.sp,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SwotCard(
                            title = "STRENGTHS",
                            content = idea.swotStrengths,
                            headerColor = Color(0xFF10B981), // Emerald
                            modifier = Modifier.weight(1f).testTag("swot_card_strengths")
                        )
                        SwotCard(
                            title = "WEAKNESSES",
                            content = idea.swotWeaknesses,
                            headerColor = Color(0xFFF59E0B), // Amber
                            modifier = Modifier.weight(1f).testTag("swot_card_weaknesses")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SwotCard(
                            title = "OPPORTUNITIES",
                            content = idea.swotOpportunities,
                            headerColor = Color(0xFF3B82F6), // Blue
                            modifier = Modifier.weight(1f).testTag("swot_card_opportunities")
                        )
                        SwotCard(
                            title = "THREATS",
                            content = idea.swotThreats,
                            headerColor = Color(0xFFEF4444), // Rose
                            modifier = Modifier.weight(1f).testTag("swot_card_threats")
                        )
                    }
                }
            }

            // Personalized AI Refinement Suggestions
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Personalized Model Suggestions",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = idea.refinementSuggestions,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Confirm Workspace Erase", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete this startup model? All SWOT evaluations and related Strategic AI conversation histories will be removed permanently.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteClick()
                        showDeleteConfirm = false
                    }
                ) {
                    Text("Erase", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun SwotCard(
    title: String,
    content: String,
    headerColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .heightIn(min = 150.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerColor)
                    .padding(vertical = 4.dp, horizontal = 8.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = content,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                modifier = Modifier.padding(8.dp),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ChatView(
    idea: StartupIdea,
    chatMessages: List<ChatMessage>,
    chatLoading: Boolean,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit
) {
    var promptToSend by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    
    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            listState.animateScrollToItem(chatMessages.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Chat Header with summary metrics
        Card(
            shape = RoundedCornerShape(0.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Venture Advisor Brain",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                
                Text(
                    text = "Clear dialogue",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier
                        .clickable { onClearChat() }
                        .padding(horizontal = 6.dp)
                )
            }
        }

        // Chat message dynamic space
        Box(modifier = Modifier.weight(1f)) {
            if (chatMessages.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(0.4f),
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Ask Your Corporate Blueprint Advisor",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Strategize pricing tiers, discuss product distribution channels, pivot viability criteria, or benchmark key parameters.",
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                        modifier = Modifier.widthIn(max = 280.dp)
                    )
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // Quick brainstorm shortcuts
                    Text("BRAINSTORM SHORTCUTS", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(6.dp))
                    val suggestions = listOf(
                        "What is our biggest moat against listed competition?",
                        "How can we lower initial client acquisition cost (CAC)?",
                        "Design 3 distinct SaaS monetization plans."
                    )
                    suggestions.forEach { prompt ->
                        Card(
                            modifier = Modifier
                                .clickable { promptToSend = prompt }
                                .padding(vertical = 4.dp)
                                .widthIn(max = 300.dp),
                            shape = RoundedCornerShape(6.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = prompt,
                                fontSize = 11.sp,
                                modifier = Modifier.padding(10.dp),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(chatMessages) { msg ->
                        val isUser = msg.sender == "user"
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                        ) {
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 280.dp)
                                    .background(
                                        color = if (isUser) MaterialTheme.colorScheme.primary 
                                                else MaterialTheme.colorScheme.surface,
                                        shape = RoundedCornerShape(
                                            topStart = 12.dp,
                                            topEnd = 12.dp,
                                            bottomStart = if (isUser) 12.dp else 0.dp,
                                            bottomEnd = if (isUser) 0.dp else 12.dp
                                        )
                                    )
                                    .border(
                                        width = if (isUser) 0.dp else 1.dp,
                                        color = MaterialTheme.colorScheme.outline,
                                        shape = RoundedCornerShape(
                                            topStart = 12.dp,
                                            topEnd = 12.dp,
                                            bottomStart = if (isUser) 12.dp else 0.dp,
                                            bottomEnd = if (isUser) 0.dp else 12.dp
                                        )
                                    )
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = msg.message,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = if (isUser) Color.White 
                                            else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    if (chatLoading) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                        .padding(12.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 1.5.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("AI analyzing strategics...", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Chat Input box
        Card(
            shape = RoundedCornerShape(0.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = promptToSend,
                    onValueChange = { promptToSend = it },
                    placeholder = { Text("Ask about distribution, pricing...", fontSize = 13.sp) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                    shape = RoundedCornerShape(24.dp),
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (promptToSend.trim().isNotEmpty()) {
                            onSendMessage(promptToSend)
                            promptToSend = ""
                        }
                    })
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (promptToSend.trim().isNotEmpty()) {
                            onSendMessage(promptToSend)
                            promptToSend = ""
                        }
                    },
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(50))
                        .size(40.dp)
                        .testTag("send_chat_message_btn"),
                    enabled = promptToSend.trim().isNotEmpty() && !chatLoading
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send direct Strategic AI query",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CompetitorBenchmarkingView(
    idea: StartupIdea
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Competitor Mapping & Benchmarks",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Evaluate your brand's placement relative to the declared field and potential industry clones.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }
        }

        item {
            // Mapping declared competitors
            val compList = idea.competitors.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Benchmarking Network Matrix", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    if (compList.isEmpty()) {
                        Text(
                            text = "No specified competitors declared during setup. Go to suggestions or use the chatbot to evaluate potential cloned forces.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(0.6f)
                        )
                    } else {
                        compList.forEach { competitor ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(competitor, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text("Status: Benchmarked Network", fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                                }
                                Box(
                                    modifier = Modifier
                                        .background(MaterialTheme.colorScheme.primary.copy(0.12f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "VS Score",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Competitor Benchmarking Blueprints", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MaterialTheme.colorScheme.secondary)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "Tips for Outclassing Checked Targets:\n\n" +
                        "1. Deepen Niche Moats: Avoid competing directly on commoditized tools. Focus custom features on underserved specific customer layers.\n" +
                        "2. Pricing Flexibility: Deploy customized models (i.e. free starter tier) to slash CAC resistance and encourage onboarding.\n" +
                        "3. Product Speed: Speed is the startup's key weapon. Deploy responsive feedback iteration workflows 3x faster than heavy actors.",
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateIdeaDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, desc: String, industry: String, target: String, competitors: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedIndustry by remember { mutableStateOf("Tech & SaaS") }
    var targetMarket by remember { mutableStateOf("") }
    var competitors by remember { mutableStateOf("") }

    val industries = listOf("Tech & SaaS", "Sovereign Health & Wellness", "Fintech Innovations", "EduTech / AI Learning", "Circular Green Tech", "Consumer & Retail")
    var expandIndustryDropdown by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Launch Strategic Intelligence Matrix", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Business/Venture Name") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_idea_name_input"),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Concept Description") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_idea_desc_input"),
                        minLines = 3,
                        maxLines = 4
                    )
                }
                item {
                    ExposedDropdownMenuBox(
                        expanded = expandIndustryDropdown,
                        onExpandedChange = { expandIndustryDropdown = !expandIndustryDropdown }
                    ) {
                        OutlinedTextField(
                            value = selectedIndustry,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Industry Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandIndustryDropdown) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                                .testTag("create_idea_industry_input")
                        )
                        ExposedDropdownMenu(
                            expanded = expandIndustryDropdown,
                            onDismissRequest = { expandIndustryDropdown = false }
                        ) {
                            industries.forEach { ind ->
                                DropdownMenuItem(
                                    text = { Text(ind) },
                                    onClick = {
                                        selectedIndustry = ind
                                        expandIndustryDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = targetMarket,
                        onValueChange = { targetMarket = it },
                        label = { Text("Target Market Segment") },
                        placeholder = { Text("e.g. Small business B2B, GenZ gamers") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_idea_target_input"),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = competitors,
                        onValueChange = { competitors = it },
                        label = { Text("Competitors (Comma Separated)") },
                        placeholder = { Text("e.g. Shopify, Stripe, Retool") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_idea_competitors_input"),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isNotEmpty() && description.trim().isNotEmpty()) {
                        onConfirm(name, description, selectedIndustry, targetMarket, competitors)
                    }
                },
                enabled = name.trim().isNotEmpty() && description.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_create_idea_btn"),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Analyze")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_create_idea_btn")
            ) {
                Text("Cancel")
            }
        }
    )
}
