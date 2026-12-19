package com.example.ui

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.AimExercise
import com.example.data.CrosshairColorOption
import com.example.data.CrosshairStyle
import com.example.data.DevicePreset
import com.example.data.DragHeadshotTip
import com.example.data.PanelPreferences
import com.example.data.PanelPreferencesRepository
import com.example.data.PracticeMode
import com.example.data.SensitivitySettings
import com.example.data.TipCategory
import com.example.data.TrainingCatalog
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ShotOutcome {
    IDLE,
    HEADSHOT,
    BODY,
    OVERSHOT,
    SHORT,
    DRIFT,
    NO_CURVE,
}

data class PracticeFeedback(
    val outcome: ShotOutcome = ShotOutcome.IDLE,
    @StringRes val messageRes: Int = R.string.pad_idle_prompt,
    val angleDegrees: Int = 0,
    val speedPxPerSec: Int = 0,
)

data class PracticeSessionState(
    val mode: PracticeMode = PracticeMode.STRAIGHT,
    val attempts: Int = 0,
    val headshots: Int = 0,
    val bodyHits: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val lastSpeed: Int = 0,
    val feedback: PracticeFeedback = PracticeFeedback(),
) {
    val headshotPercent: Int
        get() = if (attempts == 0) 0 else ((headshots * 100f) / attempts).toInt()
}

data class DrillTimerState(
    val activeExercise: AimExercise? = null,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 1,
    val isRunning: Boolean = false,
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else (remainingSeconds.toFloat() / totalSeconds).coerceIn(0f, 1f)
}

data class PanelUiState(
    val preferences: PanelPreferences = PanelPreferences(),
    val exercises: List<AimExercise> = TrainingCatalog.exercises,
    val allTips: List<DragHeadshotTip> = TrainingCatalog.tips,
    val selectedTipCategory: TipCategory = TipCategory.ALL,
    val completedExerciseIds: Set<String> = emptySet(),
    val drillTimer: DrillTimerState = DrillTimerState(),
    val practiceSession: PracticeSessionState = PracticeSessionState(),
) {
    val filteredTips: List<DragHeadshotTip>
        get() = if (selectedTipCategory == TipCategory.ALL) {
            allTips
        } else {
            allTips.filter { it.category == selectedTipCategory }
        }
}

sealed interface PanelEvent {
    data class ShowMessage(@StringRes val messageRes: Int) : PanelEvent
}

private data class TransientPanelState(
    val selectedTipCategory: TipCategory = TipCategory.ALL,
    val completedExerciseIds: Set<String> = emptySet(),
    val drillTimer: DrillTimerState = DrillTimerState(),
    val practiceSession: PracticeSessionState = PracticeSessionState(),
)

class PanelViewModel(
    private val repository: PanelPreferencesRepository,
) : ViewModel() {

    private val transientState = MutableStateFlow(TransientPanelState())
    private val _events = MutableSharedFlow<PanelEvent>(extraBufferCapacity = 4)
    val events: SharedFlow<PanelEvent> = _events.asSharedFlow()

    private var timerJob: Job? = null

    val uiState: StateFlow<PanelUiState> = combine(
        repository.preferencesFlow,
        transientState,
    ) { prefs, transient ->
        PanelUiState(
            preferences = prefs,
            selectedTipCategory = transient.selectedTipCategory,
            completedExerciseIds = transient.completedExerciseIds,
            drillTimer = transient.drillTimer,
            practiceSession = transient.practiceSession,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PanelUiState(),
    )

    fun setAutoAimTrainingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoAimTrainingEnabled(enabled)
            _events.tryEmit(
                PanelEvent.ShowMessage(
                    if (enabled) R.string.snackbar_training_on else R.string.snackbar_training_off,
                ),
            )
        }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHapticFeedbackEnabled(enabled)
        }
    }

    fun setShowGhostGuide(enabled: Boolean) {
        viewModelScope.launch {
            repository.setShowGhostGuide(enabled)
        }
    }

    fun selectTipCategory(category: TipCategory) {
        transientState.update { it.copy(selectedTipCategory = category) }
    }

    fun openExercise(exercise: AimExercise) {
        timerJob?.cancel()
        transientState.update { state ->
            state.copy(
                drillTimer = DrillTimerState(
                    activeExercise = exercise,
                    remainingSeconds = exercise.durationSeconds,
                    totalSeconds = exercise.durationSeconds,
                    isRunning = false,
                ),
            )
        }
    }

    fun closeExercise() {
        timerJob?.cancel()
        transientState.update { it.copy(drillTimer = DrillTimerState()) }
    }

    fun toggleDrillTimer() {
        val current = transientState.value.drillTimer
        val exercise = current.activeExercise ?: return
        if (current.isRunning) {
            timerJob?.cancel()
            transientState.update { it.copy(drillTimer = current.copy(isRunning = false)) }
        } else {
            val startFrom = if (current.remainingSeconds <= 0) exercise.durationSeconds else current.remainingSeconds
            transientState.update {
                it.copy(
                    drillTimer = current.copy(
                        remainingSeconds = startFrom,
                        isRunning = true,
                    ),
                )
            }
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (true) {
                    delay(1_000L)
                    var finished = false
                    transientState.update { state ->
                        val next = (state.drillTimer.remainingSeconds - 1).coerceAtLeast(0)
                        if (next == 0) {
                            finished = true
                            state.copy(
                                drillTimer = state.drillTimer.copy(remainingSeconds = 0, isRunning = false),
                                completedExerciseIds = state.completedExerciseIds + exercise.id,
                            )
                        } else {
                            state.copy(drillTimer = state.drillTimer.copy(remainingSeconds = next))
                        }
                    }
                    if (finished) {
                        _events.tryEmit(PanelEvent.ShowMessage(R.string.snackbar_drill_complete))
                        break
                    }
                }
            }
        }
    }

    fun resetDrillTimer() {
        timerJob?.cancel()
        val exercise = transientState.value.drillTimer.activeExercise ?: return
        transientState.update { state ->
            state.copy(
                drillTimer = DrillTimerState(
                    activeExercise = exercise,
                    remainingSeconds = exercise.durationSeconds,
                    totalSeconds = exercise.durationSeconds,
                    isRunning = false,
                ),
            )
        }
    }

    fun toggleExerciseCompleted(exerciseId: String) {
        transientState.update { state ->
            val updated = if (exerciseId in state.completedExerciseIds) {
                state.completedExerciseIds - exerciseId
            } else {
                _events.tryEmit(PanelEvent.ShowMessage(R.string.snackbar_drill_complete))
                state.completedExerciseIds + exerciseId
            }
            state.copy(completedExerciseIds = updated)
        }
    }

    fun selectPracticeMode(mode: PracticeMode) {
        val promptRes = if (mode == PracticeMode.J_DRAG) {
            R.string.pad_idle_jdrag
        } else {
            R.string.pad_idle_prompt
        }
        transientState.update { state ->
            state.copy(
                practiceSession = state.practiceSession.copy(
                    mode = mode,
                    feedback = PracticeFeedback(outcome = ShotOutcome.IDLE, messageRes = promptRes),
                ),
            )
        }
    }

    fun recordPracticeShot(
        outcome: ShotOutcome,
        @StringRes messageRes: Int,
        angleDegrees: Int,
        speedPxPerSec: Int,
    ) {
        transientState.update { state ->
            val session = state.practiceSession
            val isHead = outcome == ShotOutcome.HEADSHOT
            val isBody = outcome == ShotOutcome.BODY
            val nextStreak = if (isHead) session.streak + 1 else 0
            state.copy(
                practiceSession = session.copy(
                    attempts = session.attempts + 1,
                    headshots = session.headshots + if (isHead) 1 else 0,
                    bodyHits = session.bodyHits + if (isBody) 1 else 0,
                    streak = nextStreak,
                    bestStreak = maxOf(session.bestStreak, nextStreak),
                    lastSpeed = speedPxPerSec,
                    feedback = PracticeFeedback(
                        outcome = outcome,
                        messageRes = messageRes,
                        angleDegrees = angleDegrees,
                        speedPxPerSec = speedPxPerSec,
                    ),
                ),
            )
        }
    }

    fun resetPracticeSession() {
        val currentMode = transientState.value.practiceSession.mode
        val promptRes = if (currentMode == PracticeMode.J_DRAG) {
            R.string.pad_idle_jdrag
        } else {
            R.string.pad_idle_prompt
        }
        transientState.update { state ->
            state.copy(
                practiceSession = PracticeSessionState(
                    mode = currentMode,
                    feedback = PracticeFeedback(outcome = ShotOutcome.IDLE, messageRes = promptRes),
                ),
            )
        }
    }

    fun applyPreset(preset: DevicePreset) {
        viewModelScope.launch {
            repository.applyPreset(preset)
        }
    }

    fun resetCurrentPreset() {
        val preset = TrainingCatalog.presetById(uiState.value.preferences.selectedPresetId)
        viewModelScope.launch {
            repository.applyPreset(preset)
            _events.tryEmit(PanelEvent.ShowMessage(R.string.snackbar_preset_reset))
        }
    }

    fun updateSensitivity(updated: SensitivitySettings) {
        viewModelScope.launch {
            repository.updateSensitivity(updated)
        }
    }

    fun setFireButtonSize(size: Int) {
        viewModelScope.launch {
            repository.setFireButtonSize(size)
        }
    }

    fun setCrosshairStyle(style: CrosshairStyle) {
        viewModelScope.launch {
            repository.setCrosshairStyle(style)
        }
    }

    fun setCrosshairColor(color: CrosshairColorOption) {
        viewModelScope.launch {
            repository.setCrosshairColor(color)
        }
    }

    fun notifySetupCopied() {
        _events.tryEmit(PanelEvent.ShowMessage(R.string.snackbar_setup_copied))
    }

    class Factory(
        private val repository: PanelPreferencesRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PanelViewModel::class.java)) {
                return PanelViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
