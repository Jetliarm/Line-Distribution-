package com.example

import android.app.Application
import android.util.Log
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.db.AppDatabase
import com.example.db.ProjectEntry
import com.example.db.ProjectRepository
import com.example.db.RepositoryResult
import com.example.model.ClipModel
import com.example.model.DimClipModel
import com.example.model.MemberModel
import com.example.model.ProjectData
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ProjectRepository
    val allProjectsFlow: StateFlow<List<ProjectEntry>>

    // Error events emitted to the UI as a one-shot channel
    private val _errorEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val errorEvents: SharedFlow<String> = _errorEvents.asSharedFlow()

    // Current project state
    private val _currentProjectData = MutableStateFlow(ProjectData())
    val currentProjectData: StateFlow<ProjectData> = _currentProjectData.asStateFlow()

    private val _currentProjectId = MutableStateFlow<Int?>(null)
    val currentProjectId: StateFlow<Int?> = _currentProjectId.asStateFlow()

    private val _currentProjectName = MutableStateFlow("Untitled Project")
    val currentProjectName: StateFlow<String> = _currentProjectName.asStateFlow()

    // Interactive States
    private val _playhead = MutableStateFlow(0f)
    val playhead: StateFlow<Float> = _playhead.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isAdlibMode = MutableStateFlow(false)
    val isAdlibMode: StateFlow<Boolean> = _isAdlibMode.asStateFlow()

    private val _isDeleteMemberMode = MutableStateFlow(false)
    val isDeleteMemberMode: StateFlow<Boolean> = _isDeleteMemberMode.asStateFlow()

    private val _isMultiMode = MutableStateFlow(false)
    val isMultiMode: StateFlow<Boolean> = _isMultiMode.asStateFlow()

    // Selected Clip Tracking: Pair(MemberId, ClipIndex)
    private val _selectedClip = MutableStateFlow<Pair<String, Int>?>(null)
    val selectedClip: StateFlow<Pair<String, Int>?> = _selectedClip.asStateFlow()

    // History stack for Undo
    private val historyStack = mutableStateListOf<String>()

    private var playJob: Job? = null

    init {
        val database = AppDatabase.getDatabase(application)
        repository = ProjectRepository(database.projectDao())
        
        allProjectsFlow = repository.allProjectsFlow.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Setup a beautiful initial template so first launch isn't a blank page
        setupDefaultProject()
    }

    private fun setupDefaultProject() {
        val defaultMembers = listOf(
            MemberModel(
                id = "m1",
                name = "YUNA",
                colorHex = "#42E2FF",
                clips = listOf(
                    ClipModel(start = 1f, duration = 3.5f),
                    ClipModel(start = 10f, duration = 2.5f)
                ),
                dimClips = listOf(DimClipModel(start = 12.5f, type = "on"))
            ),
            MemberModel(
                id = "m2",
                name = "MINA",
                colorHex = "#FF85FF",
                clips = listOf(
                    ClipModel(start = 4.5f, duration = 2.5f),
                    ClipModel(start = 13f, duration = 3f)
                )
            ),
            MemberModel(
                id = "m3",
                name = "KARINA",
                colorHex = "#A3FF33",
                clips = listOf(
                    ClipModel(start = 7f, duration = 3f),
                    ClipModel(start = 16f, duration = 2.5f)
                )
            )
        )
        val initialData = ProjectData(
            maxDuration = 20f,
            members = defaultMembers
        )
        _currentProjectData.value = initialData
    }

    // Capture Undo State
    fun saveToHistory() {
        val json = repository.serializeProjectData(_currentProjectData.value)
        historyStack.add(json)
        if (historyStack.size > 30) {
            historyStack.removeAt(0)
        }
    }

    fun undo() {
        if (historyStack.isNotEmpty()) {
            val lastJson = historyStack.removeAt(historyStack.size - 1)
            when (val result = repository.deserializeProjectData(lastJson)) {
                is RepositoryResult.Success -> {
                    _currentProjectData.value = result.data
                    _selectedClip.value = null
                }
                is RepositoryResult.Error -> {
                    Log.e(TAG, "Undo failed: ${result.message}", result.cause)
                    _errorEvents.tryEmit("Undo failed: history entry is corrupted")
                }
            }
        }
    }

    // Set playhead position safely inside bounds
    fun seekTo(seconds: Float) {
        val maxDur = _currentProjectData.value.maxDuration
        _playhead.value = seconds.coerceIn(0f, maxDur)
    }

    // Start or pause the live ticking playhead
    fun togglePlay() {
        if (_isPlaying.value) {
            pausePlayback()
        } else {
            if (_playhead.value >= _currentProjectData.value.maxDuration) {
                _playhead.value = 0f
            }
            startPlayback()
        }
    }

    private fun startPlayback() {
        playJob?.cancel()
        _isPlaying.value = true
        val startTime = System.currentTimeMillis()
        val initialPlayhead = _playhead.value

        playJob = viewModelScope.launch {
            while (_isPlaying.value && _playhead.value < _currentProjectData.value.maxDuration) {
                val elapsedSec = (System.currentTimeMillis() - startTime) / 1000f
                var nextPlayhead = initialPlayhead + elapsedSec
                if (nextPlayhead >= _currentProjectData.value.maxDuration) {
                    nextPlayhead = _currentProjectData.value.maxDuration
                    _isPlaying.value = false
                }
                _playhead.value = nextPlayhead
                delay(16) // Smooth 60fps ticking
            }
            _isPlaying.value = false
        }
    }

    fun pausePlayback() {
        _isPlaying.value = false
        playJob?.cancel()
    }

    // Toggle Modes
    fun toggleAdlibMode() {
        _isAdlibMode.value = !_isAdlibMode.value
    }

    fun toggleDeleteMemberMode() {
        _isDeleteMemberMode.value = !_isDeleteMemberMode.value
    }

    fun toggleMultiMode() {
        _isMultiMode.value = !_isMultiMode.value
    }

    // Add Member
    fun addMember(name: String) {
        saveToHistory()
        val defaultColors = listOf("#42E2FF", "#FF85FF", "#A3FF33", "#00F2FF", "#FF9500", "#B280FF")
        val color = defaultColors[_currentProjectData.value.members.size % defaultColors.size]
        
        val newMember = MemberModel(
            id = UUID.randomUUID().toString(),
            name = name.uppercase().trim(),
            colorHex = color
        )
        
        _currentProjectData.value = _currentProjectData.value.copy(
            members = _currentProjectData.value.members + newMember
        )
    }

    // Update individual member attributes e.g. name / color
    fun updateMember(memberId: String, name: String?, colorHex: String?, avatarUri: String?) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(
            members = _currentProjectData.value.members.map { m ->
                if (m.id == memberId) {
                    m.copy(
                        name = name?.uppercase() ?: m.name,
                        colorHex = colorHex ?: m.colorHex,
                        avatarUri = avatarUri ?: m.avatarUri
                    )
                } else m
            }
        )
    }

    // Remove single member
    fun removeMember(memberId: String) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(
            members = _currentProjectData.value.members.filterNot { it.id == memberId }
        )
        if (_selectedClip.value?.first == memberId) {
            _selectedClip.value = null
        }
    }

    // Remove multiple members
    fun removeMembers(memberIds: Set<String>) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(
            members = _currentProjectData.value.members.filterNot { memberIds.contains(it.id) }
        )
        if (memberIds.contains(_selectedClip.value?.first)) {
            _selectedClip.value = null
        }
    }

    // Timeline Clip Management: Add Clip
    fun addClip(memberId: String, startSec: Float, durationSec: Float = 2f, isAdlib: Boolean = false) {
        saveToHistory()
        val clips = _currentProjectData.value.members.find { it.id == memberId }?.clips ?: return
        
        // Find a non-overlapping spot or simply insert
        val finalStart = startSec.coerceIn(0f, _currentProjectData.value.maxDuration - durationSec)
        
        val newClip = ClipModel(
            start = finalStart,
            duration = durationSec,
            isAdlib = isAdlib
        )

        _currentProjectData.value = _currentProjectData.value.copy(
            members = _currentProjectData.value.members.map { m ->
                if (m.id == memberId) {
                    m.copy(clips = (m.clips + newClip).sortedBy { it.start })
                } else m
            }
        )
    }

    // Update Clip Model Parameters (dragging, resizing)
    fun updateClip(memberId: String, clipIndex: Int, newStart: Float, newDuration: Float) {
        saveToHistory()
        val maxDur = _currentProjectData.value.maxDuration
        _currentProjectData.value = _currentProjectData.value.copy(
            members = _currentProjectData.value.members.map { m ->
                if (m.id == memberId) {
                    val updatedClips = m.clips.mapIndexed { idx, c ->
                        if (idx == clipIndex) {
                            val boundedStart = newStart.coerceIn(0f, maxDur)
                            val boundedDuration = newDuration.coerceAtLeast(0.1f).coerceAtMost(maxDur - boundedStart)
                            c.copy(start = boundedStart, duration = boundedDuration)
                        } else c
                    }.sortedBy { it.start }
                    m.copy(clips = updatedClips)
                } else m
            }
        )
        // Reset selection coordinate if sorting changed index
        val updatedMember = _currentProjectData.value.members.find { it.id == memberId }
        val newIndex = updatedMember?.clips?.indexOfFirst { it.start == newStart } ?: -1
        if (newIndex != -1) {
            _selectedClip.value = Pair(memberId, newIndex)
        }
    }

    // Select a Clip
    fun selectClip(memberId: String, clipIndex: Int) {
        _selectedClip.value = Pair(memberId, clipIndex)
    }

    fun clearClipSelection() {
        _selectedClip.value = null
    }

    // Toggle adlib state on selected clip
    fun toggleSelectedClipAdlib() {
        val (memberId, index) = _selectedClip.value ?: return
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(
            members = _currentProjectData.value.members.map { m ->
                if (m.id == memberId) {
                    m.copy(clips = m.clips.mapIndexed { i, c ->
                        if (i == index) c.copy(isAdlib = !c.isAdlib) else c
                    })
                } else m
            }
        )
    }

    // Split selected clip at playhead
    fun splitSelectedClip() {
        val (memberId, index) = _selectedClip.value ?: return
        val member = _currentProjectData.value.members.find { it.id == memberId } ?: return
        val clip = member.clips.getOrNull(index) ?: return
        val currentPlayhead = _playhead.value

        if (currentPlayhead > clip.start && currentPlayhead < clip.start + clip.duration) {
            saveToHistory()
            val leftDuration = currentPlayhead - clip.start
            val rightDuration = (clip.start + clip.duration) - currentPlayhead

            val clipLeft = clip.copy(duration = leftDuration)
            val clipRight = ClipModel(start = currentPlayhead, duration = rightDuration, isAdlib = clip.isAdlib)

            _currentProjectData.value = _currentProjectData.value.copy(
                members = _currentProjectData.value.members.map { m ->
                    if (m.id == memberId) {
                        val filtered = m.clips.filterIndexed { i, _ -> i != index }
                        m.copy(clips = (filtered + clipLeft + clipRight).sortedBy { it.start })
                    } else m
                }
            )
            _selectedClip.value = null // reset selection
        }
    }

    // Delete selected clip
    fun deleteSelectedClip() {
        val (memberId, index) = _selectedClip.value ?: return
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(
            members = _currentProjectData.value.members.map { m ->
                if (m.id == memberId) {
                    m.copy(clips = m.clips.filterIndexed { idx, _ -> idx != index })
                } else m
            }
        )
        _selectedClip.value = null
    }

    // Nudge selected clip forwards or backwards
    fun nudgeClip(amount: Float) {
        val (memberId, index) = _selectedClip.value ?: return
        val member = _currentProjectData.value.members.find { it.id == memberId } ?: return
        val clip = member.clips.getOrNull(index) ?: return
        val maxDur = _currentProjectData.value.maxDuration

        val newStart = (clip.start + amount).coerceIn(0f, maxDur - clip.duration)
        updateClip(memberId, index, newStart, clip.duration)
    }

    // Snap Trim Left/Right to current playhead
    fun snapTrim(side: String) {
        val (memberId, index) = _selectedClip.value ?: return
        val member = _currentProjectData.value.members.find { it.id == memberId } ?: return
        val clip = member.clips.getOrNull(index) ?: return
        val currentPlayhead = _playhead.value

        saveToHistory()
        if (side == "left") {
            if (currentPlayhead > clip.start && currentPlayhead < clip.start + clip.duration) {
                val newDuration = (clip.start + clip.duration) - currentPlayhead
                updateClip(memberId, index, currentPlayhead, newDuration)
            }
        } else if (side == "right") {
            if (currentPlayhead > clip.start && currentPlayhead < clip.start + clip.duration) {
                val newDuration = currentPlayhead - clip.start
                updateClip(memberId, index, clip.start, newDuration)
            }
        }
    }

    // Dim ON/OFF Marker Operations
    fun toggleDimMarker(memberId: String, startSec: Float) {
        saveToHistory()
        val member = _currentProjectData.value.members.find { it.id == memberId } ?: return
        val existingIndex = member.dimClips.indexOfFirst { kotlin.math.abs(it.start - startSec) < 0.5f }
        
        val newDimClips = if (existingIndex != -1) {
            val currentType = member.dimClips[existingIndex].type
            if (currentType == "on") {
                // Change to off
                member.dimClips.mapIndexed { idx, d ->
                    if (idx == existingIndex) d.copy(type = "off") else d
                }
            } else {
                // Remove
                member.dimClips.filterIndexed { idx, _ -> idx != existingIndex }
            }
        } else {
            // Create new ON dim
            val newDim = DimClipModel(start = startSec, type = "on")
            (member.dimClips + newDim).sortedBy { it.start }
        }

        _currentProjectData.value = _currentProjectData.value.copy(
            members = _currentProjectData.value.members.map { m ->
                if (m.id == memberId) m.copy(dimClips = newDimClips) else m
            }
        )
    }

    // Layout Customizer functions
    fun updateTheme(themeName: String) {
        saveToHistory()
        val themes = mapOf(
            "default"   to Pair("#42E2FF", "#89CFF0"),
            "bubblegum" to Pair("#FF85FF", "#FFB3FF"),
            "lime"      to Pair("#A3FF33", "#D4FF80"),
            "cyan"      to Pair("#00F2FF", "#80FBFF"),
            "sunset"    to Pair("#FF9500", "#FFD280"),
            "lavender"  to Pair("#B280FF", "#D9B3FF"),
            "rose"      to Pair("#E5989B", "#FFB7B2"),
            "forest"    to Pair("#6B705C", "#A5A58D"),
            "sand"      to Pair("#BC8A5F", "#D4A373"),
            "clay"      to Pair("#CB997E", "#EDDCD2")
        )
        val selectedColors = themes[themeName] ?: Pair("#42E2FF", "#89CFF0")
        _currentProjectData.value = _currentProjectData.value.copy(
            theme = themeName,
            highlightColor = selectedColors.first,
            pctColor = selectedColors.second
        )
    }

    fun updateHighlightColor(colorHex: String) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(highlightColor = colorHex)
    }

    fun updatePctColor(colorHex: String) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(pctColor = colorHex)
    }

    fun updateBarType(barType: String) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(barType = barType)
    }

    fun updateIconShape(shape: String) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(iconShape = shape)
    }

    fun updateAnimSpeed(speedMs: Int) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(animSpeedMs = speedMs.coerceIn(0, 2000))
    }

    fun updateBarThickness(thicknessPx: Int) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(barThicknessPx = thicknessPx.coerceIn(3, 48))
    }

    fun updateMemberFit(fitLines: Int) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(memberFit = fitLines.coerceIn(3, 16))
    }

    fun updateMemberGap(gapDp: Int) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(memberGapDp = gapDp.coerceIn(-20, 50))
    }

    fun updateMemberPadding(paddingDp: Int) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(memberPaddingDp = paddingDp.coerceIn(0, 50))
    }

    fun updateVizPadding(paddingDp: Int) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(vizPaddingDp = paddingDp.coerceIn(0, 100))
    }

    fun updateAlignment(align: String) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(alignment = align)
    }

    fun updateMaxDuration(seconds: Float) {
        saveToHistory()
        val finalSecs = seconds.coerceAtLeast(5f)
        _currentProjectData.value = _currentProjectData.value.copy(maxDuration = finalSecs)
        if (_playhead.value > finalSecs) {
            _playhead.value = finalSecs
        }
    }

    fun updateZoom(zoomVal: Int) {
        _currentProjectData.value = _currentProjectData.value.copy(zoomPercent = zoomVal.coerceIn(30, 300))
    }

    fun toggleVizOn() {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(isVizOn = !_currentProjectData.value.isVizOn)
    }

    fun togglePctOn() {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(isPctOn = !_currentProjectData.value.isPctOn)
    }

    fun toggleIconsOn() {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(isIconsOn = !_currentProjectData.value.isIconsOn)
    }

    fun toggleBarBgOn() {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(isBarBgOn = !_currentProjectData.value.isBarBgOn)
    }

    fun updateFontSizes(name: Int, timer: Int, pct: Int, icon: Int) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(
            nameFontSizeSp = name,
            timerFontSizeSp = timer,
            pctFontSizeSp = pct,
            iconSizeDp = icon
        )
    }

    fun updateFontFamilies(name: String, timer: String, pct: String) {
        saveToHistory()
        _currentProjectData.value = _currentProjectData.value.copy(
            isNameFontFamily = name,
            isTimerFontFamily = timer,
            isPctFontFamily = pct
        )
    }

    // Export/Import JSON Config
    fun exportToClipboard(): String {
        val dat = _currentProjectData.value
        val json = repository.serializeProjectData(dat)
        return android.util.Base64.encodeToString(json.toByteArray(), android.util.Base64.NO_WRAP or android.util.Base64.URL_SAFE)
    }

    fun importFromClipboard(base64Str: String): Boolean {
        val decoded = try {
            String(android.util.Base64.decode(base64Str, android.util.Base64.NO_WRAP or android.util.Base64.URL_SAFE))
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Import failed: invalid Base64 input", e)
            _errorEvents.tryEmit("Import failed: clipboard content is not valid encoded data")
            return false
        }
        return when (val result = repository.deserializeProjectData(decoded)) {
            is RepositoryResult.Success -> {
                saveToHistory()
                _currentProjectData.value = result.data
                true
            }
            is RepositoryResult.Error -> {
                Log.e(TAG, "Import failed: ${result.message}", result.cause)
                _errorEvents.tryEmit("Import failed: ${result.message}")
                false
            }
        }
    }

    // Database Actions: SAVE/LOAD Projects
    fun saveProject(name: String) {
        viewModelScope.launch {
            val data = _currentProjectData.value
            val existingId = _currentProjectId.value
            if (existingId != null) {
                when (val result = repository.updateProject(existingId, name, data)) {
                    is RepositoryResult.Success -> {
                        _currentProjectName.value = name
                    }
                    is RepositoryResult.Error -> {
                        Log.e(TAG, "Save failed: ${result.message}", result.cause)
                        _errorEvents.tryEmit("Failed to save project: ${result.message}")
                    }
                }
            } else {
                when (val result = repository.insertProject(name, data)) {
                    is RepositoryResult.Success -> {
                        _currentProjectName.value = name
                        _currentProjectId.value = result.data.toInt()
                    }
                    is RepositoryResult.Error -> {
                        Log.e(TAG, "Save failed: ${result.message}", result.cause)
                        _errorEvents.tryEmit("Failed to save project: ${result.message}")
                    }
                }
            }
        }
    }

    fun createNewProject(name: String) {
        saveToHistory()
        _currentProjectId.value = null
        _currentProjectName.value = name
        _currentProjectData.value = ProjectData(members = emptyList())
    }

    fun loadProject(id: Int) {
        viewModelScope.launch {
            when (val fetchResult = repository.getProjectById(id)) {
                is RepositoryResult.Success -> {
                    val entry = fetchResult.data
                    if (entry == null) {
                        _errorEvents.tryEmit("Project not found")
                        return@launch
                    }
                    when (val parseResult = repository.deserializeProjectData(entry.jsonContent)) {
                        is RepositoryResult.Success -> {
                            saveToHistory()
                            _currentProjectId.value = entry.id
                            _currentProjectName.value = entry.name
                            _currentProjectData.value = parseResult.data
                            _playhead.value = 0f
                        }
                        is RepositoryResult.Error -> {
                            Log.e(TAG, "Load failed: ${parseResult.message}", parseResult.cause)
                            _errorEvents.tryEmit("Failed to load project: data is corrupted")
                        }
                    }
                }
                is RepositoryResult.Error -> {
                    Log.e(TAG, "Load failed: ${fetchResult.message}", fetchResult.cause)
                    _errorEvents.tryEmit("Failed to load project: ${fetchResult.message}")
                }
            }
        }
    }

    fun deleteProject(id: Int) {
        viewModelScope.launch {
            when (val result = repository.deleteProjectById(id)) {
                is RepositoryResult.Success -> {
                    if (_currentProjectId.value == id) {
                        _currentProjectId.value = null
                        _currentProjectName.value = "Untitled Project"
                        setupDefaultProject()
                    }
                }
                is RepositoryResult.Error -> {
                    Log.e(TAG, "Delete failed: ${result.message}", result.cause)
                    _errorEvents.tryEmit("Failed to delete project: ${result.message}")
                }
            }
        }
    }

    companion object {
        private const val TAG = "MainViewModel"
    }
}
