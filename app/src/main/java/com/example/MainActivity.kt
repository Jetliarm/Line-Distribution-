package com.example

import android.net.Uri
import android.os.Bundle
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.ClipModel
import com.example.model.DimClipModel
import com.example.model.MemberModel
import com.example.model.ProjectData
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppScreen()
            }
        }
    }
}

@Composable
fun MainAppScreen() {
    val viewModel: MainViewModel = viewModel()
    val projectData by viewModel.currentProjectData.collectAsState()
    val playhead by viewModel.playhead.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    val isAdlibMode by viewModel.isAdlibMode.collectAsState()
    val isDeleteMemberMode by viewModel.isDeleteMemberMode.collectAsState()
    val isMultiMode by viewModel.isMultiMode.collectAsState()
    val selectedClip by viewModel.selectedClip.collectAsState()
    val currentProjectName by viewModel.currentProjectName.collectAsState()
    val savedProjects by viewModel.allProjectsFlow.collectAsState()

    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()

    // UI Configuration Visibility toggles
    var showCustomizeMenu by remember { mutableStateOf(false) }
    var showSaveLoadDialog by remember { mutableStateOf(false) }
    var showAddMemberDialog by remember { mutableStateOf(false) }
    var showEditMemberDialog by remember { mutableStateOf<MemberModel?>(null) }
    var isUiHidden by remember { mutableStateOf(false) }

    // Search and Sort states for line distribution members
    var searchQuery by remember { mutableStateOf("") }
    var activeSortOption by remember { mutableStateOf("live") } // "live", "name_asc", "name_desc", "duration_asc", "duration_desc", "adlib_status"

    // Video Placement States
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var videoViewInstance by remember { mutableStateOf<VideoView?>(null) }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedVideoUri = uri
        }
    }

    // Selected member indicators for deleting
    val selectedMembersForDelete = remember { mutableStateListOf<String>() }

    // Color conversion helper
    fun parseColor(hex: String, fallback: Color = Color.White): Color {
        return try {
            Color(android.graphics.Color.parseColor(hex))
        } catch (e: Exception) {
            fallback
        }
    }

    // Themes configuration
    val highlightColor = parseColor(projectData.highlightColor, Color(0xFF42E2FF))
    val pctColor = parseColor(projectData.pctColor, Color(0xFF89CFF0))

    // Realtime clip distributions matching HTML state calculations
    // Sum active singing seconds for each member up to 't'
    fun calculateActiveSeconds(member: MemberModel, t: Float): Float {
        var sum = 0f
        member.clips.forEach { clip ->
            // compute intersection of [clip.start, clip.start + clip.duration] with [0, t]
            val intersection = kotlin.math.max(0f, kotlin.math.min(t, clip.start + clip.duration) - clip.start)
            sum += intersection
        }
        return sum
    }

    // Total active singing seconds across all members up to 't'
    fun calculateTotalActiveSeconds(members: List<MemberModel>, t: Float): Float {
        var total = 0f
        members.forEach { m ->
            total += calculateActiveSeconds(m, t)
        }
        return total
    }

    // Sort order
    val renderedMembers = remember(projectData.members, playhead, projectData.alignment, searchQuery, activeSortOption) {
        val totalActive = calculateTotalActiveSeconds(projectData.members, playhead)
        val statsList = projectData.members.map { m ->
            val activeSec = calculateActiveSeconds(m, playhead)
            val pct = if (totalActive > 0f) (activeSec / totalActive) * 100f else {
                // If playhead represents absolute zero (beginning), fall back to total duration proportion of song representation
                val mTotal = m.clips.fold(0f) { sum, c -> sum + c.duration }
                val songTotal = projectData.members.fold(0f) { sum, x -> sum + x.clips.fold(0f) { s, c -> s + c.duration } }
                if (songTotal > 0f) (mTotal / songTotal) * 100f else 0f
            }
            Triple(m, activeSec, pct)
        }

        val filteredList = if (searchQuery.isBlank()) {
            statsList
        } else {
            statsList.filter { it.first.name.contains(searchQuery, ignoreCase = true) }
        }

        when (activeSortOption) {
            "name_asc" -> filteredList.sortedBy { it.first.name.lowercase() }
            "name_desc" -> filteredList.sortedByDescending { it.first.name.lowercase() }
            "duration_asc" -> filteredList.sortedBy { item -> item.first.clips.fold(0f) { sum, c -> sum + c.duration } }
            "duration_desc" -> filteredList.sortedByDescending { item -> item.first.clips.fold(0f) { sum, c -> sum + c.duration } }
            "adlib_status" -> filteredList.sortedByDescending { item -> item.first.clips.any { it.isAdlib } }
            else -> {
                if (projectData.alignment == "dynamic") {
                    // Sorted descending by active singing percentage
                    filteredList.sortedByDescending { it.third }
                } else {
                    // Sorted alphabetical
                    filteredList.sortedBy { it.first.name.lowercase() }
                }
            }
        }
    }

    // Determine if a member is currently actively singing/talking (within clip boundaries)
    fun isMemberActiveAtPlayhead(member: MemberModel, t: Float): Boolean {
        return member.clips.any { clip ->
            t >= clip.start && t <= (clip.start + clip.duration)
        }
    }

    // Detemine if an adlib is active
    fun isMemberAdlibActiveAtPlayhead(member: MemberModel, t: Float): Boolean {
        return member.clips.any { clip ->
            clip.isAdlib && t >= clip.start && t <= (clip.start + clip.duration)
        }
    }

    // Zoom conversions
    val pxPerSec = (projectData.zoomPercent.toFloat() * 1.5f).dp
    val totalTimelineWidth = pxPerSec * projectData.maxDuration

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        containerColor = Color.Black
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Header Action Zone (Hidden in full preview hides UX mode)
            if (!isUiHidden) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "FRAME SEEK",
                            style = TextStyle(
                                color = Color(0xFFFF9900),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        )
                        Text(
                            text = currentProjectName.uppercase(),
                            style = TextStyle(
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        IconButton(
                            onClick = { showSaveLoadDialog = true },
                            modifier = Modifier
                                .testTag("open_project_btn")
                                .background(Color(0xFF1A1A1A), RoundedCornerShape(4.dp))
                                .border(1.dp, Color(0xFF333333), RoundedCornerShape(4.dp))
                                .size(36.dp)
                        ) {
                            Icon(Icons.Default.Folder, contentDescription = "Projects", tint = Color.White, modifier = Modifier.size(16.dp))
                        }

                        IconButton(
                            onClick = { viewModel.saveProject(currentProjectName) },
                            modifier = Modifier
                                .testTag("save_project_btn")
                                .background(Color(0xFF1A1A1A), RoundedCornerShape(4.dp))
                                .border(1.dp, Color(0xFF333333), RoundedCornerShape(4.dp))
                                .size(36.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = "Quick Save", tint = Color.Green, modifier = Modifier.size(16.dp))
                        }

                        IconButton(
                            onClick = { isUiHidden = true },
                            modifier = Modifier
                                .testTag("hide_ui_btn")
                                .background(Color(0xFF1A1A1A), RoundedCornerShape(4.dp))
                                .border(1.dp, Color(0xFF333333), RoundedCornerShape(4.dp))
                                .size(36.dp)
                        ) {
                            Icon(Icons.Default.VisibilityOff, contentDescription = "Hide UI", tint = Color.LightGray, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            } else {
                // If UI is hidden, display simple center floating buttons to play and exit full mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { viewModel.togglePlay() },
                        colors = ButtonDefaults.buttonColors(containerColor = highlightColor, contentColor = Color.Black),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .testTag("hidden_play_btn")
                            .height(38.dp)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Hidden Play",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isPlaying) "PAUSE" else "PLAY", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }

                    Button(
                        onClick = { isUiHidden = false },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF222222), contentColor = Color.White),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(38.dp)
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = "Restore UI", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("SHOW ALL", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }

            // Realtime Syncing Video Box (Saves 56dp height video block top-left)
            var isVideoLoaded by remember { mutableStateOf(false) }
            if (selectedVideoUri != null && !isUiHidden) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 100.dp, height = 56.dp)
                            .background(Color.DarkGray)
                            .border(1.dp, Color(0xFF444444))
                    ) {
                        VideoPlayer(
                            videoUri = selectedVideoUri,
                            playheadMs = (playhead * 1000f).toInt(),
                            isPlaying = isPlaying,
                            onPlayerReady = { player ->
                                videoViewInstance = player
                                isVideoLoaded = true
                            }
                        )
                        Box(
                            modifier = Modifier
                                .background(Color.Black.copy(0.7f))
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                .align(Alignment.BottomEnd)
                        ) {
                            Text(
                                text = String.format(java.util.Locale.US, "%.2fs", playhead),
                                color = Color.White,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "VIDEO LINKED OK",
                            color = Color(0xFF00FF00),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = selectedVideoUri?.lastPathSegment ?: "External Media",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Tap or swipe timeline to seek",
                            color = Color.Gray,
                            fontSize = 8.sp
                        )
                    }

                    IconButton(
                        onClick = { selectedVideoUri = null },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Unlink video", tint = Color.Red, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // --- Search & Filter Controls ---
            if (!isUiHidden) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("member_search_input"),
                        placeholder = {
                            Text(
                                "Search member name...",
                                color = Color.Gray,
                                fontSize = 13.sp
                            )
                        },
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search icon",
                                tint = Color(0xFFFF9900),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Clear search",
                                        tint = Color.LightGray,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.LightGray,
                            focusedContainerColor = Color(0xFF161616),
                            unfocusedContainerColor = Color(0xFF161616),
                            focusedBorderColor = Color(0xFFFF9900),
                            unfocusedBorderColor = Color(0xFF333333),
                            cursorColor = Color(0xFFFF9900)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        textStyle = TextStyle(fontSize = 13.sp)
                    )

                    // Sort Option Label / Filter Chips Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Tiny label
                        Text(
                            text = "SORT BY:",
                            color = Color.Gray,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(end = 4.dp)
                        )

                        // Helper structure for sort option items (using existing built-in icons to guarantee safety)
                        val sortOptions = listOf(
                            Triple("live", "Live Progress", Icons.Default.Refresh),
                            Triple("name_asc", "Name A-Z ▲", Icons.Default.Sort),
                            Triple("name_desc", "Name Z-A ▼", Icons.Default.Sort),
                            Triple("duration_desc", "Duration High ▼", Icons.Default.Palette),
                            Triple("duration_asc", "Duration Low ▲", Icons.Default.Palette),
                            Triple("adlib_status", "Has Ad-lib", Icons.Default.MusicNote)
                        )

                        sortOptions.forEach { (optionId, label, icon) ->
                            val isSelected = activeSortOption == optionId
                            val borderCol = if (isSelected) highlightColor else Color(0xFF333333)
                            val bgCol = if (isSelected) highlightColor.copy(alpha = 0.15f) else Color(0xFF121212)
                            val txtCol = if (isSelected) highlightColor else Color.LightGray

                            Row(
                                modifier = Modifier
                                    .testTag("sort_chip_$optionId")
                                    .background(bgCol, RoundedCornerShape(6.dp))
                                    .border(1.dp, borderCol, RoundedCornerShape(6.dp))
                                    .clickable { activeSortOption = optionId }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = txtCol,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = label.uppercase(),
                                    color = txtCol,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }

            // --- Upper Section: Real-Time Member Line Distribution list ---
            val fitCount = projectData.memberFit
            val densityDependentHeight = (310.dp / fitCount).coerceIn(24.dp, 80.dp)

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                if (projectData.members.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(1.dp, Color(0xFF1E1E1E), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Group, contentDescription = "Empty", tint = Color.DarkGray, modifier = Modifier.size(48.dp))
                            Text("No members active.", color = Color.Gray, fontSize = 14.sp)
                            Button(
                                onClick = { showAddMemberDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1F1F1F))
                            ) {
                                Text("+ Add Member")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(projectData.memberGapDp.dp)
                    ) {
                        items(renderedMembers, key = { it.first.id }) { item ->
                            val member = item.first
                            val activeSec = item.second
                            val pct = item.third

                            val activeNow = isMemberActiveAtPlayhead(member, playhead)
                            val adlibNow = isMemberAdlibActiveAtPlayhead(member, playhead)

                            val animatedWeight by animateFloatAsState(
                                targetValue = pct / 100f,
                                animationSpec = tween(durationMillis = projectData.animSpeedMs),
                                label = "progressAnimation"
                            )

                            val borderBrush = if (adlibNow) {
                                Brush.linearGradient(listOf(Color(0xFFFFEE00), Color(0xFFFFCC00)))
                            } else if (activeNow) {
                                Brush.linearGradient(listOf(highlightColor, Color(0xFFFFFFFF)))
                            } else {
                                Brush.linearGradient(listOf(Color(0xFF222222), Color(0xFF222222)))
                            }

                            val rowBg = if (adlibNow) {
                                Color(0xFFFFEE00).copy(0.1f)
                            } else if (activeNow) {
                                highlightColor.copy(0.12f)
                            } else {
                                Color.Transparent
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(densityDependentHeight)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(rowBg)
                                    .border(
                                        width = if (activeNow || adlibNow) 1.5.dp else 1.dp,
                                        brush = borderBrush,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .clickable {
                                        // Edit Member settings or quick trigger customizable options
                                        showEditMemberDialog = member
                                    }
                                    .padding(horizontal = projectData.memberPaddingDp.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Member Icon (Toggleable on/off under customize presets)
                                if (projectData.isIconsOn) {
                                    Box(
                                        modifier = Modifier
                                            .size((densityDependentHeight.value * 0.8f).coerceIn(20f, 48f).dp)
                                            .clip(if (projectData.iconShape == "circle") CircleShape else RoundedCornerShape(2.dp))
                                            .background(
                                                parseColor(
                                                    member.colorHex ?: "#42E2FF",
                                                    highlightColor
                                                )
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = member.name.take(1),
                                            color = Color.Black,
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                // Name Column
                                Column(
                                    modifier = Modifier
                                        .weight(0.24f)
                                        .widthIn(max = 120.dp)
                                ) {
                                    Text(
                                        text = member.name,
                                        color = if (adlibNow) Color(0xFFFFEE00) else if (activeNow) highlightColor else Color.White,
                                        fontWeight = FontWeight.Black,
                                        fontSize = (projectData.nameFontSizeSp * 0.85f).sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Dynamic Bar Column
                                Box(
                                    modifier = Modifier
                                        .weight(0.5f)
                                        .height(projectData.barThicknessPx.dp)
                                        .clip(if (projectData.barType == "pill") CircleShape else RoundedCornerShape(1.dp))
                                        .background(if (projectData.isBarBgOn) Color(0xFF111111) else Color.Transparent)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(animatedWeight.coerceIn(0f, 1f))
                                            .clip(if (projectData.barType == "pill") CircleShape else RoundedCornerShape(1.dp))
                                            .background(
                                                if (adlibNow) Color(0xFFFFEE00) else if (activeNow) highlightColor else parseColor(
                                                    member.colorHex ?: "#42E2FF",
                                                    highlightColor
                                                )
                                            )
                                    )
                                }

                                // Percent Info (Toggleable on/off under customize variables)
                                if (projectData.isPctOn) {
                                    Text(
                                        text = String.format(java.util.Locale.US, "%.1f%%", pct),
                                        color = if (adlibNow) Color(0xFFFFEE00) else if (activeNow) pctColor else pctColor.copy(0.7f),
                                        fontWeight = FontWeight.Black,
                                        fontSize = (projectData.pctFontSizeSp * 0.85f).sp,
                                        modifier = Modifier.width(48.dp),
                                        textAlign = TextAlign.End,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }

                                // Running line counter timer
                                Text(
                                    text = String.format(java.util.Locale.US, "%.2fs", activeSec),
                                    color = if (adlibNow) Color(0xFFFFEE00) else if (activeNow) highlightColor else Color.LightGray,
                                    fontWeight = FontWeight.Black,
                                    fontSize = (projectData.timerFontSizeSp * 0.85f).sp,
                                    modifier = Modifier.width(52.dp),
                                    textAlign = TextAlign.End,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            }

            // --- Middle Section: Real-time Sliding Clip Wave Visualizer ----
            if (projectData.isVizOn && !isUiHidden) {
                val vizScrollState = rememberScrollState()
                val centerOffsetPixels = remember { mutableStateOf(0f) }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = projectData.vizPaddingDp.dp, vertical = 6.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF080808))
                        .border(1.dp, Color(0xFF222222), RoundedCornerShape(4.dp))
                ) {
                    val currentMaxDuration by rememberUpdatedState(projectData.maxDuration)
                    // Tapping or dragging anywhere on the Sliding Viz Container lets you seek playhead
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val localX = offset.x
                                    val width = size.width
                                    val targetT = (localX / width) * currentMaxDuration
                                    viewModel.seekTo(targetT)
                                }
                            }
                            .pointerInput(Unit) {
                                detectDragGestures { change, _ ->
                                    change.consume()
                                    val localX = change.position.x
                                    val width = size.width
                                    val targetT = (localX / width) * currentMaxDuration
                                    viewModel.seekTo(targetT)
                                }
                            }
                    ) {
                        val canvasW = size.width
                        val canvasH = size.height

                        // Grid lines
                        val secondarySteps = projectData.maxDuration.toInt()
                        for (i in 0..secondarySteps) {
                            val lineX = (i.toFloat() / projectData.maxDuration) * canvasW
                            drawLine(
                                color = Color(0xFF1E1E1E),
                                start = Offset(lineX, 0f),
                                end = Offset(lineX, canvasH),
                                strokeWidth = 1f
                            )
                        }

                        // Drawing clips as colored line intervals
                        projectData.members.forEach { m ->
                            val mColor = parseColor(m.colorHex ?: "#42E2FF", highlightColor)
                            m.clips.forEach { c ->
                                val xStart = (c.start / projectData.maxDuration) * canvasW
                                val xWidth = (c.duration / projectData.maxDuration) * canvasW
                                val isClpAdlib = c.isAdlib

                                drawRect(
                                    color = if (isClpAdlib) Color(0xFFFFEE00) else mColor,
                                    topLeft = Offset(xStart, 3f),
                                    size = androidx.compose.ui.geometry.Size(xWidth, canvasH - 6f),
                                    alpha = if (playhead >= c.start && playhead <= c.start + c.duration) 1f else 0.4f
                                )
                            }
                        }

                        // Playhead bar overlay
                        val pxPlayhead = (playhead / projectData.maxDuration) * canvasW
                        drawLine(
                            color = Color.Red,
                            start = Offset(pxPlayhead, 0f),
                            end = Offset(pxPlayhead, canvasH),
                            strokeWidth = 3f
                        )
                    }
                }
            }

            // --- Bottom Selection/Timing Timeline Editor Section ---
            if (!isUiHidden) {
                val horizontalScroll = rememberScrollState()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(Color(0xFF070707))
                        .border(1.dp, Color(0xFF1A1A1A))
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        // Ruler header seconds tick bars — tap or drag to seek
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .background(Color(0xFF0F0F0F))
                                .horizontalScroll(horizontalScroll)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(totalTimelineWidth)
                                    .fillMaxHeight()
                                    .pointerInput(Unit) {
                                        detectTapGestures { offset ->
                                            val time = offset.x / (projectData.zoomPercent.toFloat() * 1.5f)
                                            viewModel.seekTo(time)
                                        }
                                    }
                                    .pointerInput(Unit) {
                                        detectDragGestures { change, _ ->
                                            change.consume()
                                            val time = change.position.x / (projectData.zoomPercent.toFloat() * 1.5f)
                                            viewModel.seekTo(time)
                                        }
                                    }
                            ) {
                                val secondsCount = projectData.maxDuration.toInt()
                                for (sec in 0..secondsCount) {
                                    val leftOffset = pxPerSec * sec
                                    Box(
                                        modifier = Modifier
                                            .offset(x = leftOffset)
                                            .fillMaxHeight()
                                            .width(1.dp)
                                            .background(Color(0xFF2E2E2E))
                                    )
                                    Text(
                                        text = "${sec}s",
                                        color = Color.DarkGray,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .offset(x = leftOffset + 3.dp, y = 2.dp)
                                            .padding(2.dp)
                                    )
                                }
                            }
                        }

                        // Lanes Scroll container
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(horizontalScroll)
                        ) {
                            Box(modifier = Modifier.width(totalTimelineWidth)) {
                                // Draw lanes background lines
                                Column(modifier = Modifier.fillMaxSize()) {
                                    projectData.members.forEachIndexed { index, member ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(36.dp)
                                                .background(if (index % 2 == 0) Color.Transparent else Color(0xFF0A0A0A))
                                                .border(0.5.dp, Color(0xFF151515))
                                                .pointerInput(member.id) {
                                                    detectTapGestures { offset ->
                                                        val localX = offset.x
                                                        val time = localX / (projectData.zoomPercent.toFloat() * 1.5f)
                                                        viewModel.seekTo(time)
                                                    }
                                                }
                                                .pointerInput(member.id) {
                                                    detectDragGestures { change, _ ->
                                                        change.consume()
                                                        val time = change.position.x / (projectData.zoomPercent.toFloat() * 1.5f)
                                                        viewModel.seekTo(time)
                                                    }
                                                }
                                        )
                                    }
                                }

                                // Render Member Clips block layers
                                Column(modifier = Modifier.fillMaxSize()) {
                                    projectData.members.forEach { m ->
                                        val mColor = parseColor(m.colorHex ?: "#42E2FF", highlightColor)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(36.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            // Render Dim Overlay clips
                                            m.dimClips.forEach { d ->
                                                val dOffset = pxPerSec * d.start
                                                Card(
                                                    colors = CardDefaults.cardColors(
                                                        containerColor = if (d.type == "on") Color.DarkGray else Color.White
                                                    ),
                                                    modifier = Modifier
                                                        .offset(x = dOffset)
                                                        .size(width = 45.dp, height = 30.dp)
                                                        .border(
                                                            1.dp,
                                                            if (d.type == "on") Color.White else Color.Black,
                                                            RoundedCornerShape(3.dp)
                                                        )
                                                        .clickable {
                                                            viewModel.toggleDimMarker(m.id, d.start)
                                                        }
                                                ) {
                                                    Box(
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = d.type.uppercase(),
                                                            color = if (d.type == "on") Color.White else Color.Black,
                                                            fontSize = 7.sp,
                                                            fontWeight = FontWeight.Black
                                                        )
                                                    }
                                                }
                                            }
                                            // Render Standard singing clips block
                                            m.clips.forEachIndexed { clipIndex, c ->
                                                val cOffset = pxPerSec * c.start
                                                val cWidth = pxPerSec * c.duration
                                                val isSel = selectedClip?.first == m.id && selectedClip?.second == clipIndex
                                                val isActive = playhead >= c.start && playhead <= c.start + c.duration

                                                val currentClipStateByDrag = rememberUpdatedState(c)
                                                val currentZoomStateByDrag = rememberUpdatedState(projectData.zoomPercent)

                                                Card(
                                                    colors = CardDefaults.cardColors(
                                                        containerColor = if (c.isAdlib) Color(0xFFFFCC00) else mColor
                                                    ),
                                                    modifier = Modifier
                                                        .offset(x = cOffset)
                                                        .size(width = cWidth, height = 30.dp)
                                                        .border(
                                                            width = if (isSel) 2.dp else if (isActive) 1.dp else 0.dp,
                                                            color = if (isSel) Color.White else if (isActive) Color.White.copy(0.7f) else Color.Transparent,
                                                            shape = RoundedCornerShape(4.dp)
                                                        )
                                                        .clickable {
                                                            viewModel.selectClip(m.id, clipIndex)
                                                        }
                                                        .pointerInput(m.id, clipIndex) {
                                                            detectDragGestures(
                                                                onDrag = { change, dragAmount ->
                                                                    change.consume()
                                                                    val latestClip = currentClipStateByDrag.value
                                                                    val latestZoom = currentZoomStateByDrag.value
                                                                    // Convert delta pointer pixel movement x to seconds representation
                                                                    val deltaSec = dragAmount.x / (latestZoom.toFloat() * 1.5f)
                                                                    val newStart = (latestClip.start + deltaSec).coerceAtLeast(0f)
                                                                    viewModel.updateClip(m.id, clipIndex, newStart, latestClip.duration)
                                                                }
                                                            )
                                                        },
                                                    shape = RoundedCornerShape(4.dp),
                                                    elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 6.dp else 2.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxSize()
                                                            .padding(horizontal = 4.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = m.name,
                                                            color = Color.Black,
                                                            fontSize = 7.sp,
                                                            fontWeight = FontWeight.Black,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = String.format(java.util.Locale.US, "%.1fs", c.duration),
                                                            color = Color.Black,
                                                            fontSize = 7.sp,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Interactive Active Playhead line overlay
                                val playheadOffset = pxPerSec * playhead
                                Box(
                                    modifier = Modifier
                                        .offset(x = playheadOffset)
                                        .fillMaxHeight()
                                        .width(2.dp)
                                        .background(Color.Red)
                                )
                            }
                        }
                    }
                }
            }

            // Playback Transport and Zoom Control Ribbon (Unveiled in UI active mode)
            if (!isUiHidden) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Zoom Slider segment
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(100.dp)
                    ) {
                        Text("ZOOM ${projectData.zoomPercent}%", color = Color.Gray, fontSize = 7.sp, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { viewModel.updateZoom(projectData.zoomPercent - 10) }, modifier = Modifier.size(20.dp)) {
                                Text("-", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                            Slider(
                                value = projectData.zoomPercent.toFloat(),
                                onValueChange = { viewModel.updateZoom(it.toInt()) },
                                valueRange = 30f..300f,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(24.dp),
                                colors = SliderDefaults.colors(
                                    thumbColor = highlightColor,
                                    activeTrackColor = highlightColor,
                                    inactiveTrackColor = Color.DarkGray
                                )
                            )
                            IconButton(onClick = { viewModel.updateZoom(projectData.zoomPercent + 10) }, modifier = Modifier.size(20.dp)) {
                                Text("+", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    // Main Interactive Controller buttons
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                val currentPlayhead = playhead
                                val previousClipStart = projectData.members.flatMap { it.clips }
                                    .map { it.start }
                                    .filter { it < currentPlayhead - 0.2f }
                                    .maxOrNull() ?: 0f
                                viewModel.seekTo(previousClipStart)
                            },
                            modifier = Modifier
                                .testTag("prev_clip_btn")
                                .background(Color(0xFF151515), CircleShape)
                                .size(32.dp)
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Prev Clip", tint = Color.White, modifier = Modifier.size(16.dp))
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Button(
                            onClick = { viewModel.togglePlay() },
                            colors = ButtonDefaults.buttonColors(containerColor = highlightColor, contentColor = Color.Black),
                            shape = CircleShape,
                            modifier = Modifier
                                .testTag("play_toggle_btn")
                                .height(40.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play Control",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isPlaying) "PAUSE" else "PLAY", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        IconButton(
                            onClick = {
                                val currentPlayhead = playhead
                                val nextClipStart = projectData.members.flatMap { it.clips }
                                    .map { it.start }
                                    .filter { it > currentPlayhead + 0.2f }
                                    .minOrNull() ?: projectData.maxDuration
                                viewModel.seekTo(nextClipStart)
                            },
                            modifier = Modifier
                                .testTag("next_clip_btn")
                                .background(Color(0xFF151515), CircleShape)
                                .size(32.dp)
                        ) {
                            Icon(Icons.Default.ArrowForward, contentDescription = "Next Clip", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { viewModel.undo() },
                            modifier = Modifier
                                .background(Color(0xFF1F1F1F), RoundedCornerShape(4.dp))
                                .size(32.dp)
                        ) {
                            Icon(Icons.Default.Undo, contentDescription = "Undo", tint = Color.White, modifier = Modifier.size(14.dp))
                        }

                        IconButton(
                            onClick = { showCustomizeMenu = !showCustomizeMenu },
                            modifier = Modifier
                                .testTag("customize_panel_btn")
                                .background(if (showCustomizeMenu) highlightColor else Color(0xFF1F1F1F), RoundedCornerShape(4.dp))
                                .size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = "Settings Customize",
                                tint = if (showCustomizeMenu) Color.Black else Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Quick function triggers row and secondary timeline tools
            if (!isUiHidden) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 2.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Video Link Button
                    Button(
                        onClick = { videoPickerLauncher.launch("video/*") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF222222)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("IMPORT VIDEO", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }

                    // Adlib Toggle Button (Yellow)
                    Button(
                        onClick = { viewModel.toggleAdlibMode() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isAdlibMode) Color(0xFFFFCC00) else Color(0xFF222222),
                            contentColor = if (isAdlibMode) Color.Black else Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("🎙️ ADLIB", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }

                    // Add member prompt
                    Button(
                        onClick = { showAddMemberDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF222222)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("➕ MEMBER", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }

                    // Multi mode selector (toggleable)
                    Button(
                        onClick = { viewModel.toggleMultiMode() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isMultiMode) highlightColor else Color(0xFF222222),
                            contentColor = if (isMultiMode) Color.Black else Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text("MULTI SELECT", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }

                    // Split selected clip
                    Button(
                        onClick = { viewModel.splitSelectedClip() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF222222)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(28.dp),
                        enabled = selectedClip != null
                    ) {
                        Icon(Icons.Default.ContentCut, contentDescription = null, modifier = Modifier.size(11.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("SPLIT", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }

                    // Trigger member delete settings
                    Button(
                        onClick = { viewModel.toggleDeleteMemberMode() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDeleteMemberMode) Color.Red else Color(0xFF222222),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(11.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(if (isDeleteMemberMode) "SELECT REMOVE JOIN" else "👤 REMOVE", fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Quick Move and Snap-Trimming Sub-Transport HUD (If Clip is selected)
            if (selectedClip != null && !isUiHidden) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF151515)),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .border(1.dp, Color(0xFFFF8500).copy(0.4f), RoundedCornerShape(4.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Selected Clip:", color = Color.Gray, fontSize = 9.sp)
                            Button(
                                onClick = { viewModel.toggleSelectedClipAdlib() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray)
                            ) {
                                Text("ADLIB ON/OFF", fontSize = 8.sp)
                            }
                            Button(
                                onClick = { viewModel.deleteSelectedClip() },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                            ) {
                                Text("DELETE", fontSize = 8.sp)
                            }
                        }

                        // Move and trim snap triggers
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            IconButton(onClick = { viewModel.nudgeClip(-0.1f) }, modifier = Modifier.size(24.dp).background(Color.Gray)) {
                                Text("-0.1", color = Color.White, fontSize = 8.sp)
                            }
                            IconButton(onClick = { viewModel.nudgeClip(0.1f) }, modifier = Modifier.size(24.dp).background(Color.Gray)) {
                                Text("+0.1", color = Color.White, fontSize = 8.sp)
                            }

                            Button(
                                onClick = { viewModel.snapTrim("left") },
                                colors = ButtonDefaults.buttonColors(containerColor = highlightColor, contentColor = Color.Black),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Text("TRIM [L]", fontSize = 7.sp, fontWeight = FontWeight.ExtraBold)
                            }

                            Button(
                                onClick = { viewModel.snapTrim("right") },
                                colors = ButtonDefaults.buttonColors(containerColor = highlightColor, contentColor = Color.Black),
                                modifier = Modifier.height(24.dp)
                            ) {
                                Text("TRIM [R]", fontSize = 7.sp, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }

            // Expandable Settings Customize panel Drawer inline
            AnimatedVisibility(visible = showCustomizeMenu) {
                Card(
                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF111111)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.5f)
                        .border(1.dp, Color(0xFF222222), RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "CUSTOM DISPLAY AND CALIBRATION",
                            color = highlightColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )

                        // Main quick overlay toggles (Viz, percent, icons, backgrounds)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { viewModel.toggleVizOn() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (projectData.isVizOn) highlightColor else Color(0xFF222222),
                                    contentColor = if (projectData.isVizOn) Color.Black else Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("VIZ ${if (projectData.isVizOn) "ON" else "OFF"}", fontSize = 8.sp)
                            }

                            Button(
                                onClick = { viewModel.togglePctOn() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (projectData.isPctOn) highlightColor else Color(0xFF222222),
                                    contentColor = if (projectData.isPctOn) Color.Black else Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("PCT ${if (projectData.isPctOn) "ON" else "OFF"}", fontSize = 8.sp)
                            }

                            Button(
                                onClick = { viewModel.toggleIconsOn() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (projectData.isIconsOn) highlightColor else Color(0xFF222222),
                                    contentColor = if (projectData.isIconsOn) Color.Black else Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("ICONS ${if (projectData.isIconsOn) "ON" else "OFF"}", fontSize = 8.sp)
                            }

                            Button(
                                onClick = { viewModel.toggleBarBgOn() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (projectData.isBarBgOn) highlightColor else Color(0xFF222222),
                                    contentColor = if (projectData.isBarBgOn) Color.Black else Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("BAR BG ${if (projectData.isBarBgOn) "ON" else "OFF"}", fontSize = 8.sp)
                            }
                        }

                        // Presets themes Selection
                        Text("Visual Vibe Palette Themes:", color = Color.Gray, fontSize = 9.sp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "default", "bubblegum", "lime", "cyan", "sunset", "lavender", "rose"
                            ).forEach { themeName ->
                                Button(
                                    onClick = { viewModel.updateTheme(themeName) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (projectData.theme == themeName) highlightColor else Color(0xFF222222)
                                    )
                                ) {
                                    Text(themeName.uppercase(), fontSize = 8.sp, color = if (projectData.theme == themeName) Color.Black else Color.White)
                                }
                            }
                        }

                        // Highlight Custom Hex picker options
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Line Color Hex:", color = Color.Gray, fontSize = 8.sp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .background(highlightColor)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    var customHexText by remember { mutableStateOf(projectData.highlightColor) }
                                    OutlinedTextField(
                                        value = customHexText,
                                        onValueChange = {
                                            customHexText = it
                                            if (it.startsWith("#") && it.length == 7) {
                                                viewModel.updateHighlightColor(it)
                                            }
                                        },
                                        textStyle = TextStyle(color = Color.White, fontSize = 10.sp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = highlightColor,
                                            unfocusedBorderColor = Color.DarkGray
                                        ),
                                        modifier = Modifier.height(32.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text("Stats Color Hex:", color = Color.Gray, fontSize = 8.sp)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .background(pctColor)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    var customPctHexText by remember { mutableStateOf(projectData.pctColor) }
                                    OutlinedTextField(
                                        value = customPctHexText,
                                        onValueChange = {
                                            customPctHexText = it
                                            if (it.startsWith("#") && it.length == 7) {
                                                viewModel.updatePctColor(it)
                                            }
                                        },
                                        textStyle = TextStyle(color = Color.White, fontSize = 10.sp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = pctColor,
                                            unfocusedBorderColor = Color.DarkGray
                                        ),
                                        modifier = Modifier.height(32.dp)
                                    )
                                }
                            }
                        }

                        // Sizing custom parameters
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Thickness: ${projectData.barThicknessPx}px", color = Color.Gray, fontSize = 8.sp)
                                Slider(
                                    value = projectData.barThicknessPx.toFloat(),
                                    onValueChange = { viewModel.updateBarThickness(it.toInt()) },
                                    valueRange = 3f..32f,
                                    colors = SliderDefaults.colors(thumbColor = highlightColor)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Visible Rows count: ${projectData.memberFit}", color = Color.Gray, fontSize = 8.sp)
                                Slider(
                                    value = projectData.memberFit.toFloat(),
                                    onValueChange = { viewModel.updateMemberFit(it.toInt()) },
                                    valueRange = 3f..12f,
                                    colors = SliderDefaults.colors(thumbColor = highlightColor)
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Row spacing: ${projectData.memberGapDp}dp", color = Color.Gray, fontSize = 8.sp)
                                Slider(
                                    value = projectData.memberGapDp.toFloat(),
                                    onValueChange = { viewModel.updateMemberGap(it.toInt()) },
                                    valueRange = -10f..40f,
                                    colors = SliderDefaults.colors(thumbColor = highlightColor)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Max duration: ${projectData.maxDuration.toInt()}s", color = Color.Gray, fontSize = 8.sp)
                                Slider(
                                    value = projectData.maxDuration,
                                    onValueChange = { viewModel.updateMaxDuration(it) },
                                    valueRange = 10f..120f,
                                    colors = SliderDefaults.colors(thumbColor = highlightColor)
                                )
                            }
                        }

                        // Align setup (Dynamic Sort vs Static)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Auto-Sort Alignment:", color = Color.Gray, fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Button(
                                    onClick = { viewModel.updateAlignment("dynamic") },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (projectData.alignment == "dynamic") highlightColor else Color(0xFF222222),
                                        contentColor = if (projectData.alignment == "dynamic") Color.Black else Color.White
                                    )
                                ) {
                                    Text("DYNAMIC (BY %)", fontSize = 8.sp)
                                }
                                Button(
                                    onClick = { viewModel.updateAlignment("static") },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (projectData.alignment == "static") highlightColor else Color(0xFF222222),
                                        contentColor = if (projectData.alignment == "static") Color.Black else Color.White
                                    )
                                ) {
                                    Text("STATIC (A-Z)", fontSize = 8.sp)
                                }
                            }
                        }

                        // Display Settings & Design styles (Bar pill vs rectangle, shape circular vs sq)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Bar Style Type:", color = Color.Gray, fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Button(
                                    onClick = { viewModel.updateBarType("default") },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (projectData.barType == "default") highlightColor else Color(0xFF222222),
                                        contentColor = if (projectData.barType == "default") Color.Black else Color.White
                                    )
                                ) { Text("DEFAULT RECT", fontSize = 8.sp) }
                                Button(
                                    onClick = { viewModel.updateBarType("pill") },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (projectData.barType == "pill") highlightColor else Color(0xFF222222),
                                        contentColor = if (projectData.barType == "pill") Color.Black else Color.White
                                    )
                                ) { Text("PILL CARD", fontSize = 8.sp) }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Icon Avatar Shape:", color = Color.Gray, fontSize = 10.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Button(
                                    onClick = { viewModel.updateIconShape("square") },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (projectData.iconShape == "square") highlightColor else Color(0xFF222222),
                                        contentColor = if (projectData.iconShape == "square") Color.Black else Color.White
                                    )
                                ) { Text("SQUARE", fontSize = 8.sp) }
                                Button(
                                    onClick = { viewModel.updateIconShape("circle") },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (projectData.iconShape == "circle") highlightColor else Color(0xFF222222),
                                        contentColor = if (projectData.iconShape == "circle") Color.Black else Color.White
                                    )
                                ) { Text("ROUND", fontSize = 8.sp) }
                            }
                        }

                        // Clipboard Configuration Copy / Paste
                        Text("Clipboard layout Synchronization:", color = Color.Gray, fontSize = 9.sp)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val copiedText = viewModel.exportToClipboard()
                                    clipboardManager.setText(AnnotatedString(copiedText))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF333333)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("COPY CONFIG STRING", fontSize = 8.sp)
                            }

                            Button(
                                onClick = {
                                    val text = clipboardManager.getText()?.text
                                    if (text != null) {
                                        val ok = viewModel.importFromClipboard(text)
                                        if (ok) {
                                            coroutineScope.launch {
                                                // Alert success
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF005511)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("PASTE CONFIG STRING", fontSize = 8.sp)
                            }
                        }

                        Button(
                            onClick = { showCustomizeMenu = false },
                            colors = ButtonDefaults.buttonColors(containerColor = highlightColor, contentColor = Color.Black),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp)
                        ) {
                            Text("SAVE & CLOSE SETTINGS", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    // Dialog Window for adding Member
    if (showAddMemberDialog) {
        var memberNameText by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showAddMemberDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF151515)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("ADD MEMBER NAME", fontWeight = FontWeight.Black, color = Color.White)
                    OutlinedTextField(
                        value = memberNameText,
                        onValueChange = { memberNameText = it },
                        placeholder = { Text("e.g. LISA", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = highlightColor)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { showAddMemberDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White)
                        ) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                if (memberNameText.isNotBlank()) {
                                    viewModel.addMember(memberNameText)
                                    showAddMemberDialog = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = highlightColor, contentColor = Color.Black)
                        ) {
                            Text("Add Member")
                        }
                    }
                }
            }
        }
    }

    // Dialog Window to edit Member (Rename / pick color / assign clips)
    if (showEditMemberDialog != null) {
        val member = showEditMemberDialog!!
        var renameText by remember { mutableStateOf(member.name) }
        var pickingColorHex by remember { mutableStateOf(member.colorHex ?: "#42E2FF") }

        Dialog(onDismissRequest = { showEditMemberDialog = null }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF151515)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("MANAGE ${member.name}", fontWeight = FontWeight.Black, color = highlightColor)
                    
                    OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        label = { Text("Member Name", color = Color.Gray) },
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = highlightColor)
                    )

                    Text("Custom Member Palette Swatch Color:", color = Color.White, fontSize = 10.sp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("#42E2FF", "#FF85FF", "#A3FF33", "#00F2FF", "#FF9500", "#B280FF", "#FFFFFF", "#FFFF00").forEach { colorCode ->
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .background(Color(android.graphics.Color.parseColor(colorCode)))
                                    .border(
                                        width = if (pickingColorHex == colorCode) 2.dp else 0.dp,
                                        color = Color.White
                                    )
                                    .clickable { pickingColorHex = colorCode }
                            )
                        }
                    }

                    // Clip adding helpers inside Member manage
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.addClip(member.id, playhead, durationSec = 2f, isAdlib = false)
                                showEditMemberDialog = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF222222)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("ADD CLIP", fontSize = 8.sp)
                        }

                        Button(
                            onClick = {
                                viewModel.addClip(member.id, playhead, durationSec = 2f, isAdlib = true)
                                showEditMemberDialog = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFCC00), contentColor = Color.Black),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+ ADLIB", fontSize = 8.sp)
                        }

                        Button(
                            onClick = {
                                viewModel.toggleDimMarker(member.id, playhead)
                                showEditMemberDialog = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                            modifier = Modifier.weight(1.1f)
                        ) {
                            Text("+ DIM MARKER", fontSize = 8.sp)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                viewModel.removeMember(member.id)
                                showEditMemberDialog = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red, contentColor = Color.White)
                        ) {
                            Text("DELETE MEMBER")
                        }

                        Row {
                            Button(
                                onClick = { showEditMemberDialog = null },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Color.White)
                            ) { Text("Cancel") }
                            Spacer(modifier = Modifier.width(4.dp))
                            Button(
                                onClick = {
                                    viewModel.updateMember(member.id, renameText, pickingColorHex, null)
                                    showEditMemberDialog = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = highlightColor, contentColor = Color.Black)
                            ) { Text("Save") }
                        }
                    }
                }
            }
        }
    }

    // Dialog Window for Loading / Saving Projects from ROOM database
    if (showSaveLoadDialog) {
        var newProjectNameText by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showSaveLoadDialog = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color(0xFF151515)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("PROJECTS DATABASE SHEETS", fontWeight = FontWeight.Black, color = Color.White)

                    // Create New Project input
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newProjectNameText,
                            onValueChange = { newProjectNameText = it },
                            placeholder = { Text("Sheet Name", color = Color.Gray) },
                            textStyle = TextStyle(color = Color.White, fontSize = 11.sp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = highlightColor),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newProjectNameText.isNotBlank()) {
                                    viewModel.createNewProject(newProjectNameText)
                                    viewModel.saveProject(newProjectNameText)
                                    newProjectNameText = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = highlightColor, contentColor = Color.Black)
                        ) {
                            Text("NEW SHEET", fontSize = 8.sp)
                        }
                    }

                    Spacer(modifier = Modifier.padding(vertical = 2.dp))
                    Text("Saved Projects:", color = Color.Gray, fontSize = 9.sp)

                    // List of existing Room Database saved entries
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(savedProjects) { projectEntry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF222222), RoundedCornerShape(4.dp))
                                    .clickable {
                                        viewModel.loadProject(projectEntry.id)
                                        showSaveLoadDialog = false
                                    }
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = projectEntry.name.uppercase(),
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Row {
                                    IconButton(
                                        onClick = { viewModel.deleteProject(projectEntry.id) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = { showSaveLoadDialog = false },
                            colors = ButtonDefaults.buttonColors(containerColor = highlightColor, contentColor = Color.Black)
                        ) {
                            Text("Close")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VideoPlayer(
    videoUri: Uri?,
    playheadMs: Int,
    isPlaying: Boolean,
    onPlayerReady: (VideoView) -> Unit
) {
    if (videoUri == null) return
    AndroidView(
        factory = { ctx ->
            VideoView(ctx).apply {
                setVideoURI(videoUri)
                setOnPreparedListener { mp ->
                    mp.isLooping = true
                    onPlayerReady(this)
                }
            }
        },
        update = { videoView ->
            if (isPlaying) {
                if (!videoView.isPlaying) {
                    videoView.start()
                }
            } else {
                if (videoView.isPlaying) {
                    videoView.pause()
                }
            }
            // Allow synchronization threshold
            val currentPos = videoView.currentPosition
            if (kotlin.math.abs(currentPos - playheadMs) > 150) {
                videoView.seekTo(playheadMs)
            }
        },
        modifier = Modifier.fillMaxSize()
    )
}
