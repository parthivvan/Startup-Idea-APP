package com.example.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.ChatMessage
import com.example.data.model.StartupIdea
import com.example.data.repository.IdeaRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface AnalysisUiState {
    object Idle : AnalysisUiState
    object Loading : AnalysisUiState
    data class Success(val idea: StartupIdea) : AnalysisUiState
    data class Error(val message: String) : AnalysisUiState
}

class AnalyzerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: IdeaRepository
    
    val allIdeas: StateFlow<List<StartupIdea>>
    
    private val _selectedIdeaId = MutableStateFlow<Int?>(null)
    val selectedIdeaId: StateFlow<Int?> = _selectedIdeaId.asStateFlow()

    val selectedIdea: StateFlow<StartupIdea?> = _selectedIdeaId
        .flatMapLatest { id ->
            if (id == null) flowOf(null)
            else repository.getIdeaById(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val activeChatMessages: StateFlow<List<ChatMessage>> = _selectedIdeaId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else repository.getChatMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // UI States
    private val _analysisState = MutableStateFlow<AnalysisUiState>(AnalysisUiState.Idle)
    val analysisState: StateFlow<AnalysisUiState> = _analysisState.asStateFlow()

    private val _chatLoading = MutableStateFlow(false)
    val chatLoading: StateFlow<Boolean> = _chatLoading.asStateFlow()

    // Syncing simulation
    private val _syncingState = MutableStateFlow<SyncStatus>(SyncStatus.Synced)
    val syncingState: StateFlow<SyncStatus> = _syncingState.asStateFlow()

    // Realtime notification simulation (WebSocket-like alert alerts)
    private val _notifications = MutableStateFlow<List<String>>(
        listOf("Market intel initialized.", "Team space set: Secure sandbox encrypted.")
    )
    val notifications: StateFlow<List<String>> = _notifications.asStateFlow()

    enum class SyncStatus { Syncing, Synced, Offline }

    init {
        val database = AppDatabase.getDatabase(application)
        repository = IdeaRepository(database.ideaDao())
        allIdeas = repository.allIdeas
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    }

    fun selectIdea(id: Int?) {
        _selectedIdeaId.value = id
        _analysisState.value = AnalysisUiState.Idle
    }

    fun createIdea(name: String, description: String, industry: String, targetMarket: String, competitors: String) {
        viewModelScope.launch {
            _syncingState.value = SyncStatus.Syncing
            val freshIdea = StartupIdea(
                name = name,
                description = description,
                industry = industry,
                targetMarket = targetMarket,
                competitors = competitors
            )
            val newId = repository.insertIdea(freshIdea)
            _selectedIdeaId.value = newId.toInt()
            
            // Push dynamic notification (WS simulator)
            addNotification("Idea '${name}' created. Strategic workspace synchronized.")
            _syncingState.value = SyncStatus.Synced
        }
    }

    fun deleteIdea(id: Int) {
        viewModelScope.launch {
            _syncingState.value = SyncStatus.Syncing
            repository.deleteIdeaById(id)
            repository.deleteChatForIdea(id)
            if (_selectedIdeaId.value == id) {
                _selectedIdeaId.value = null
            }
            addNotification("Business idea deleted.")
            _syncingState.value = SyncStatus.Synced
        }
    }

    fun analyzeActiveIdea() {
        val current = selectedIdea.value ?: return
        viewModelScope.launch {
            _analysisState.value = AnalysisUiState.Loading
            _syncingState.value = SyncStatus.Syncing
            try {
                addNotification("Contacting strategic engine...")
                val result = repository.analyzeIdea(current)
                
                val updatedIdea = current.copy(
                    viabilityScore = result.viabilityScore,
                    marketTrend = result.marketTrend,
                    swotStrengths = result.swotStrengths,
                    swotWeaknesses = result.swotWeaknesses,
                    swotOpportunities = result.swotOpportunities,
                    swotThreats = result.swotThreats,
                    refinementSuggestions = result.refinementSuggestions,
                    isAnalyzed = true
                )
                repository.updateIdea(updatedIdea)
                _analysisState.value = AnalysisUiState.Success(updatedIdea)
                addNotification("Analysis complete: ${updatedIdea.name} viability evaluated at ${result.viabilityScore}%.")
            } catch (e: Exception) {
                Log.e("AnalyzerViewModel", "Analysis failed", e)
                _analysisState.value = AnalysisUiState.Error(e.localizedMessage ?: "Unknown compilation error from Gemini API.")
                addNotification("Strategic connection failure. Verify your credentials.")
            } finally {
                _syncingState.value = SyncStatus.Synced
            }
        }
    }

    fun sendChatMessage(promptText: String) {
        val currentId = _selectedIdeaId.value ?: return
        val currentIdea = selectedIdea.value ?: return
        if (promptText.trim().isEmpty()) return

        viewModelScope.launch {
            // Write User query
            val usrMsg = ChatMessage(ideaId = currentId, sender = "user", message = promptText)
            repository.insertChatMessage(usrMsg)

            _chatLoading.value = true
            _syncingState.value = SyncStatus.Syncing
            try {
                val currentHistory = activeChatMessages.value
                val reply = repository.getStrategicChatGuidance(currentHistory, promptText, currentIdea)
                
                // Write AI response
                val aiMsg = ChatMessage(ideaId = currentId, sender = "ai", message = reply)
                repository.insertChatMessage(aiMsg)
                addNotification("Strategic feedback received.")
            } catch (e: Exception) {
                val errReply = "Connection interrupted: ${e.localizedMessage ?: "Gemini timeout. Please try again."}"
                val aiMsg = ChatMessage(ideaId = currentId, sender = "ai", message = errReply)
                repository.insertChatMessage(aiMsg)
            } finally {
                _chatLoading.value = false
                _syncingState.value = SyncStatus.Synced
            }
        }
    }

    fun clearChatHistory() {
        val currentId = _selectedIdeaId.value ?: return
        viewModelScope.launch {
            repository.deleteChatForIdea(currentId)
            addNotification("Strategic discussion history reset.")
        }
    }

    fun triggerManualSync() {
        viewModelScope.launch {
            _syncingState.value = SyncStatus.Syncing
            kotlinx.coroutines.delay(1200) // Realistic secure TLS syncing duration
            _syncingState.value = SyncStatus.Synced
            addNotification("Global model cache synced. Team workspaces aligned.")
        }
    }

    fun dismissNotification(index: Int) {
        val mutable = _notifications.value.toMutableList()
        if (index in mutable.indices) {
            mutable.removeAt(index)
            _notifications.value = mutable
        }
    }

    private fun addNotification(msg: String) {
        val updated = _notifications.value.toMutableList()
        updated.add(msg)
        if (updated.size > 5) {
            updated.removeAt(0) // keep list neat and optimized
        }
        _notifications.value = updated
    }

    fun generateInvestorReportMarkdown(idea: StartupIdea): String {
        return """
            # INVESTOR VIABILITY REPORT: ${idea.name.uppercase()}
            Generated via Startup Idea Analyzer
            --------------------------------------------------------
            
            ## EXECUTIVE SUMMARY
            * **Industry:** ${idea.industry}
            * **Target Market:** ${idea.targetMarket}
            * **Viability Index:** ${idea.viabilityScore}%
            
            ### Concept Description
            ${idea.description}
            
            --------------------------------------------------------
            
            ## MARKET TRENDS
            ${idea.marketTrend}
            
            --------------------------------------------------------
            
            ## SWOT ANALYSIS
            
            ### Strengths
            ${idea.swotStrengths}
            
            ### Weaknesses
            ${idea.swotWeaknesses}
            
            ### Opportunities
            ${idea.swotOpportunities}
            
            ### Threats
            ${idea.swotThreats}
            
            --------------------------------------------------------
            
            ## TACTICAL SUGGESTIONS & MODEL REFINEMENT
            ${idea.refinementSuggestions}
            
            --------------------------------------------------------
            ## Declared Competitor Index
            Declared Competitors: ${idea.competitors}
            
            Disclaimer: Compiled using automated AI-fueled competitor mapping.
        """.trimIndent()
    }
}
