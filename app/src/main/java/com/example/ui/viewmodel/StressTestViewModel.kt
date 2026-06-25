package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.database.StressTestEntity
import com.example.data.repository.StressTestRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StressTestUiState(
    val activeTest: StressTestEntity? = null,
    val isLoading: Boolean = false,
    val isEvaluatingDefense: Boolean = false,
    val loadingStage: String = "",
    val errorMessage: String? = null
)

class StressTestViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val repository = StressTestRepository(database.stressTestDao())

    private val _uiState = MutableStateFlow(StressTestUiState())
    val uiState: StateFlow<StressTestUiState> = _uiState.asStateFlow()

    // Expose all saved tests reactively
    val savedTests: StateFlow<List<StressTestEntity>> = repository.allStressTests
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private var loadingJob: Job? = null

    private val loadingStages = listOf(
        "Analyzing user confirmation biases...",
        "Simulating worst-case market scenarios...",
        "Evaluating unit economics & scale bottleneck...",
        "Detecting hidden competitive monopolies...",
        "Auditing growth and retention assumptions...",
        "Formulating the fatal flaw argument...",
        "Drafting sharp strategic counter-arguments...",
        "Sharpening the Devil's Advocate scalpel..."
    )

    private fun startLoadingRotation() {
        loadingJob?.cancel()
        loadingJob = viewModelScope.launch {
            var index = 0
            while (true) {
                _uiState.update { it.copy(loadingStage = loadingStages[index]) }
                delay(2000)
                index = (index + 1) % loadingStages.size
            }
        }
    }

    private fun stopLoadingRotation() {
        loadingJob?.cancel()
        loadingJob = null
        _uiState.update { it.copy(loadingStage = "") }
    }

    fun submitIdea(idea: String, category: String, severity: String) {
        if (idea.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please enter an idea to stress-test.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null, activeTest = null) }
            startLoadingRotation()

            try {
                val newTest = repository.runStressTest(idea, category, severity)
                _uiState.update { it.copy(activeTest = newTest, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        errorMessage = e.message ?: "An unexpected error occurred while consulting.",
                        isLoading = false
                    )
                }
            } finally {
                stopLoadingRotation()
            }
        }
    }

    fun submitDefense(defense: String) {
        val activeTest = _uiState.value.activeTest ?: return
        if (defense.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please write a response to defend your idea.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isEvaluatingDefense = true, errorMessage = null) }
            try {
                val updatedTest = repository.defendIdea(activeTest.id, defense)
                _uiState.update { it.copy(activeTest = updatedTest, isEvaluatingDefense = false) }
            } catch (e: Exception) {
                _uiState.update { 
                    it.copy(
                        errorMessage = e.message ?: "An error occurred while evaluating your defense.",
                        isEvaluatingDefense = false
                    )
                }
            }
        }
    }

    fun selectActiveTest(test: StressTestEntity?) {
        _uiState.update { it.copy(activeTest = test, errorMessage = null) }
    }

    fun deleteTest(id: Int) {
        viewModelScope.launch {
            try {
                repository.deleteStressTest(id)
                if (_uiState.value.activeTest?.id == id) {
                    _uiState.update { it.copy(activeTest = null) }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(errorMessage = "Failed to delete item: ${e.message}") }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
