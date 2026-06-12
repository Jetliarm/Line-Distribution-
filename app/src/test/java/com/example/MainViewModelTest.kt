package com.example

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MainViewModelTest {

    private lateinit var viewModel: MainViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val app = ApplicationProvider.getApplicationContext<Application>()
        viewModel = MainViewModel(app)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // --- Default State Tests ---

    @Test
    fun `initial state has default project with 3 members`() {
        val data = viewModel.currentProjectData.value
        assertEquals(3, data.members.size)
        assertEquals("YUNA", data.members[0].name)
        assertEquals("MINA", data.members[1].name)
        assertEquals("KARINA", data.members[2].name)
    }

    @Test
    fun `initial playhead is at zero`() {
        assertEquals(0f, viewModel.playhead.value, 0.001f)
    }

    @Test
    fun `initial state is not playing`() {
        assertFalse(viewModel.isPlaying.value)
    }

    @Test
    fun `initial adlib mode is off`() {
        assertFalse(viewModel.isAdlibMode.value)
    }

    @Test
    fun `initial project name is Untitled Project`() {
        assertEquals("Untitled Project", viewModel.currentProjectName.value)
    }

    @Test
    fun `initial project id is null`() {
        assertNull(viewModel.currentProjectId.value)
    }

    // --- Member Management Tests ---

    @Test
    fun `addMember adds a new member`() {
        val initialCount = viewModel.currentProjectData.value.members.size
        viewModel.addMember("Lisa")
        val data = viewModel.currentProjectData.value
        assertEquals(initialCount + 1, data.members.size)
        assertEquals("LISA", data.members.last().name)
    }

    @Test
    fun `addMember trims and uppercases name`() {
        viewModel.addMember("  jennie  ")
        val lastMember = viewModel.currentProjectData.value.members.last()
        assertEquals("JENNIE", lastMember.name)
    }

    @Test
    fun `addMember assigns a color`() {
        viewModel.addMember("Rose")
        val lastMember = viewModel.currentProjectData.value.members.last()
        assertNotNull(lastMember.colorHex)
        assertTrue(lastMember.colorHex!!.startsWith("#"))
    }

    @Test
    fun `addMember assigns a unique id`() {
        viewModel.addMember("Member1")
        viewModel.addMember("Member2")
        val members = viewModel.currentProjectData.value.members
        val ids = members.map { it.id }.toSet()
        assertEquals(members.size, ids.size)
    }

    @Test
    fun `removeMember removes the member`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        val initialCount = viewModel.currentProjectData.value.members.size
        viewModel.removeMember(memberId)
        assertEquals(initialCount - 1, viewModel.currentProjectData.value.members.size)
        assertNull(viewModel.currentProjectData.value.members.find { it.id == memberId })
    }

    @Test
    fun `removeMember clears selection if selected member is removed`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        viewModel.selectClip(memberId, 0)
        viewModel.removeMember(memberId)
        assertNull(viewModel.selectedClip.value)
    }

    @Test
    fun `removeMembers removes multiple members`() {
        val ids = viewModel.currentProjectData.value.members.take(2).map { it.id }.toSet()
        viewModel.removeMembers(ids)
        val remaining = viewModel.currentProjectData.value.members
        assertEquals(1, remaining.size)
        assertFalse(remaining.any { ids.contains(it.id) })
    }

    @Test
    fun `updateMember updates name`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        viewModel.updateMember(memberId, name = "NEWNAME", colorHex = null, avatarUri = null)
        val updated = viewModel.currentProjectData.value.members.find { it.id == memberId }
        assertEquals("NEWNAME", updated!!.name)
    }

    @Test
    fun `updateMember updates color`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        viewModel.updateMember(memberId, name = null, colorHex = "#000000", avatarUri = null)
        val updated = viewModel.currentProjectData.value.members.find { it.id == memberId }
        assertEquals("#000000", updated!!.colorHex)
    }

    @Test
    fun `updateMember updates avatar uri`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        viewModel.updateMember(memberId, name = null, colorHex = null, avatarUri = "content://img")
        val updated = viewModel.currentProjectData.value.members.find { it.id == memberId }
        assertEquals("content://img", updated!!.avatarUri)
    }

    // --- Clip Management Tests ---

    @Test
    fun `addClip adds a clip to a member`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        val initialClipCount = viewModel.currentProjectData.value.members[0].clips.size
        viewModel.addClip(memberId, 5f, 2f)
        val clips = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips
        assertEquals(initialClipCount + 1, clips.size)
    }

    @Test
    fun `addClip coerces start within bounds`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        val maxDur = viewModel.currentProjectData.value.maxDuration
        viewModel.addClip(memberId, maxDur + 10f, 2f)
        val clips = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips
        val addedClip = clips.last()
        assertTrue(addedClip.start <= maxDur - 2f)
    }

    @Test
    fun `addClip with adlib flag`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        viewModel.addClip(memberId, 5f, 2f, isAdlib = true)
        val clips = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips
        val adlibClip = clips.find { it.start == 5f && it.isAdlib }
        assertNotNull(adlibClip)
    }

    @Test
    fun `addClip sorts clips by start time`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        viewModel.addClip(memberId, 15f, 1f)
        viewModel.addClip(memberId, 0.5f, 1f)
        val clips = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips
        for (i in 0 until clips.size - 1) {
            assertTrue(clips[i].start <= clips[i + 1].start)
        }
    }

    @Test
    fun `updateClip changes start and duration`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        viewModel.updateClip(memberId, 0, 3f, 4f)
        val clip = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips[0]
        assertEquals(3f, clip.start, 0.001f)
        assertEquals(4f, clip.duration, 0.001f)
    }

    @Test
    fun `updateClip coerces within max duration`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        val maxDur = viewModel.currentProjectData.value.maxDuration
        viewModel.updateClip(memberId, 0, maxDur + 5f, 2f)
        val clip = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips[0]
        assertTrue(clip.start <= maxDur)
    }

    @Test
    fun `updateClip enforces minimum duration`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        viewModel.updateClip(memberId, 0, 1f, -5f)
        val clip = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips[0]
        assertTrue(clip.duration >= 0.1f)
    }

    @Test
    fun `deleteSelectedClip removes the clip`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        val initialCount = viewModel.currentProjectData.value.members[0].clips.size
        viewModel.selectClip(memberId, 0)
        viewModel.deleteSelectedClip()
        val clips = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips
        assertEquals(initialCount - 1, clips.size)
        assertNull(viewModel.selectedClip.value)
    }

    @Test
    fun `deleteSelectedClip does nothing when nothing selected`() {
        viewModel.clearClipSelection()
        val initialData = viewModel.currentProjectData.value
        viewModel.deleteSelectedClip()
        assertEquals(initialData, viewModel.currentProjectData.value)
    }

    @Test
    fun `toggleSelectedClipAdlib toggles adlib flag`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        val wasAdlib = viewModel.currentProjectData.value.members[0].clips[0].isAdlib
        viewModel.selectClip(memberId, 0)
        viewModel.toggleSelectedClipAdlib()
        val clip = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips[0]
        assertEquals(!wasAdlib, clip.isAdlib)
    }

    @Test
    fun `splitSelectedClip splits at playhead`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        val clip = viewModel.currentProjectData.value.members[0].clips[0]
        val splitPoint = clip.start + clip.duration / 2

        viewModel.seekTo(splitPoint)
        viewModel.selectClip(memberId, 0)
        val initialCount = viewModel.currentProjectData.value.members[0].clips.size
        viewModel.splitSelectedClip()

        val clips = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips
        assertEquals(initialCount + 1, clips.size)
        assertNull(viewModel.selectedClip.value)
    }

    @Test
    fun `splitSelectedClip does nothing when playhead outside clip`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        viewModel.seekTo(0f)
        viewModel.selectClip(memberId, 1)  // second clip starts at 10f
        val initialCount = viewModel.currentProjectData.value.members[0].clips.size
        viewModel.splitSelectedClip()
        val clips = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips
        assertEquals(initialCount, clips.size)
    }

    // --- Playhead Tests ---

    @Test
    fun `seekTo sets playhead within bounds`() {
        viewModel.seekTo(5f)
        assertEquals(5f, viewModel.playhead.value, 0.001f)
    }

    @Test
    fun `seekTo clamps to zero for negative values`() {
        viewModel.seekTo(-10f)
        assertEquals(0f, viewModel.playhead.value, 0.001f)
    }

    @Test
    fun `seekTo clamps to max duration`() {
        val maxDur = viewModel.currentProjectData.value.maxDuration
        viewModel.seekTo(maxDur + 100f)
        assertEquals(maxDur, viewModel.playhead.value, 0.001f)
    }

    // --- Mode Toggle Tests ---

    @Test
    fun `toggleAdlibMode flips adlib state`() {
        assertFalse(viewModel.isAdlibMode.value)
        viewModel.toggleAdlibMode()
        assertTrue(viewModel.isAdlibMode.value)
        viewModel.toggleAdlibMode()
        assertFalse(viewModel.isAdlibMode.value)
    }

    @Test
    fun `toggleDeleteMemberMode flips delete mode`() {
        assertFalse(viewModel.isDeleteMemberMode.value)
        viewModel.toggleDeleteMemberMode()
        assertTrue(viewModel.isDeleteMemberMode.value)
        viewModel.toggleDeleteMemberMode()
        assertFalse(viewModel.isDeleteMemberMode.value)
    }

    @Test
    fun `toggleMultiMode flips multi mode`() {
        assertFalse(viewModel.isMultiMode.value)
        viewModel.toggleMultiMode()
        assertTrue(viewModel.isMultiMode.value)
        viewModel.toggleMultiMode()
        assertFalse(viewModel.isMultiMode.value)
    }

    // --- Undo Tests ---

    @Test
    fun `undo restores previous state`() {
        val originalMembers = viewModel.currentProjectData.value.members.size
        viewModel.addMember("TestMember")
        assertEquals(originalMembers + 1, viewModel.currentProjectData.value.members.size)
        viewModel.undo()
        assertEquals(originalMembers, viewModel.currentProjectData.value.members.size)
    }

    @Test
    fun `undo does nothing when history is empty`() {
        // Create a fresh ViewModel so history is empty
        val app = ApplicationProvider.getApplicationContext<Application>()
        val freshViewModel = MainViewModel(app)
        val before = freshViewModel.currentProjectData.value
        freshViewModel.undo()
        assertEquals(before, freshViewModel.currentProjectData.value)
    }

    @Test
    fun `undo clears clip selection`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        viewModel.selectClip(memberId, 0)
        viewModel.addMember("Temp")
        viewModel.selectClip(memberId, 0)
        viewModel.undo()
        assertNull(viewModel.selectedClip.value)
    }

    // --- Theme / Customizer Tests ---

    @Test
    fun `updateTheme sets correct highlight and pct colors`() {
        viewModel.updateTheme("bubblegum")
        val data = viewModel.currentProjectData.value
        assertEquals("bubblegum", data.theme)
        assertEquals("#FF85FF", data.highlightColor)
        assertEquals("#FFB3FF", data.pctColor)
    }

    @Test
    fun `updateTheme with unknown name falls back to default colors`() {
        viewModel.updateTheme("nonexistent_theme")
        val data = viewModel.currentProjectData.value
        assertEquals("#42E2FF", data.highlightColor)
        assertEquals("#89CFF0", data.pctColor)
    }

    @Test
    fun `updateHighlightColor changes highlight color`() {
        viewModel.updateHighlightColor("#123456")
        assertEquals("#123456", viewModel.currentProjectData.value.highlightColor)
    }

    @Test
    fun `updatePctColor changes pct color`() {
        viewModel.updatePctColor("#654321")
        assertEquals("#654321", viewModel.currentProjectData.value.pctColor)
    }

    @Test
    fun `updateBarType changes bar type`() {
        viewModel.updateBarType("pill")
        assertEquals("pill", viewModel.currentProjectData.value.barType)
    }

    @Test
    fun `updateIconShape changes icon shape`() {
        viewModel.updateIconShape("circle")
        assertEquals("circle", viewModel.currentProjectData.value.iconShape)
    }

    @Test
    fun `updateAnimSpeed coerces within bounds`() {
        viewModel.updateAnimSpeed(5000)
        assertEquals(2000, viewModel.currentProjectData.value.animSpeedMs)
        viewModel.updateAnimSpeed(-10)
        assertEquals(0, viewModel.currentProjectData.value.animSpeedMs)
    }

    @Test
    fun `updateBarThickness coerces within bounds`() {
        viewModel.updateBarThickness(100)
        assertEquals(48, viewModel.currentProjectData.value.barThicknessPx)
        viewModel.updateBarThickness(1)
        assertEquals(3, viewModel.currentProjectData.value.barThicknessPx)
    }

    @Test
    fun `updateMemberFit coerces within bounds`() {
        viewModel.updateMemberFit(50)
        assertEquals(16, viewModel.currentProjectData.value.memberFit)
        viewModel.updateMemberFit(1)
        assertEquals(3, viewModel.currentProjectData.value.memberFit)
    }

    @Test
    fun `updateMemberGap coerces within bounds`() {
        viewModel.updateMemberGap(100)
        assertEquals(50, viewModel.currentProjectData.value.memberGapDp)
        viewModel.updateMemberGap(-50)
        assertEquals(-20, viewModel.currentProjectData.value.memberGapDp)
    }

    @Test
    fun `updateMemberPadding coerces within bounds`() {
        viewModel.updateMemberPadding(100)
        assertEquals(50, viewModel.currentProjectData.value.memberPaddingDp)
        viewModel.updateMemberPadding(-5)
        assertEquals(0, viewModel.currentProjectData.value.memberPaddingDp)
    }

    @Test
    fun `updateVizPadding coerces within bounds`() {
        viewModel.updateVizPadding(200)
        assertEquals(100, viewModel.currentProjectData.value.vizPaddingDp)
        viewModel.updateVizPadding(-5)
        assertEquals(0, viewModel.currentProjectData.value.vizPaddingDp)
    }

    @Test
    fun `updateMaxDuration sets duration and clamps playhead`() {
        viewModel.seekTo(15f)
        viewModel.updateMaxDuration(10f)
        assertEquals(10f, viewModel.currentProjectData.value.maxDuration, 0.001f)
        assertEquals(10f, viewModel.playhead.value, 0.001f)
    }

    @Test
    fun `updateMaxDuration enforces minimum of 5 seconds`() {
        viewModel.updateMaxDuration(1f)
        assertEquals(5f, viewModel.currentProjectData.value.maxDuration, 0.001f)
    }

    @Test
    fun `updateZoom coerces within bounds`() {
        viewModel.updateZoom(500)
        assertEquals(300, viewModel.currentProjectData.value.zoomPercent)
        viewModel.updateZoom(10)
        assertEquals(30, viewModel.currentProjectData.value.zoomPercent)
    }

    // --- Toggle Display Options Tests ---

    @Test
    fun `toggleVizOn flips value`() {
        val before = viewModel.currentProjectData.value.isVizOn
        viewModel.toggleVizOn()
        assertEquals(!before, viewModel.currentProjectData.value.isVizOn)
    }

    @Test
    fun `togglePctOn flips value`() {
        val before = viewModel.currentProjectData.value.isPctOn
        viewModel.togglePctOn()
        assertEquals(!before, viewModel.currentProjectData.value.isPctOn)
    }

    @Test
    fun `toggleIconsOn flips value`() {
        val before = viewModel.currentProjectData.value.isIconsOn
        viewModel.toggleIconsOn()
        assertEquals(!before, viewModel.currentProjectData.value.isIconsOn)
    }

    @Test
    fun `toggleBarBgOn flips value`() {
        val before = viewModel.currentProjectData.value.isBarBgOn
        viewModel.toggleBarBgOn()
        assertEquals(!before, viewModel.currentProjectData.value.isBarBgOn)
    }

    // --- Font Customization Tests ---

    @Test
    fun `updateFontSizes sets all font sizes`() {
        viewModel.updateFontSizes(name = 30, timer = 24, pct = 20, icon = 70)
        val data = viewModel.currentProjectData.value
        assertEquals(30, data.nameFontSizeSp)
        assertEquals(24, data.timerFontSizeSp)
        assertEquals(20, data.pctFontSizeSp)
        assertEquals(70, data.iconSizeDp)
    }

    @Test
    fun `updateFontFamilies sets all font families`() {
        viewModel.updateFontFamilies(name = "serif", timer = "monospace", pct = "sans-serif")
        val data = viewModel.currentProjectData.value
        assertEquals("serif", data.isNameFontFamily)
        assertEquals("monospace", data.isTimerFontFamily)
        assertEquals("sans-serif", data.isPctFontFamily)
    }

    // --- Alignment Tests ---

    @Test
    fun `updateAlignment changes alignment mode`() {
        viewModel.updateAlignment("static")
        assertEquals("static", viewModel.currentProjectData.value.alignment)
        viewModel.updateAlignment("dynamic")
        assertEquals("dynamic", viewModel.currentProjectData.value.alignment)
    }

    // --- Clip Selection Tests ---

    @Test
    fun `selectClip sets selection`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        viewModel.selectClip(memberId, 1)
        assertEquals(Pair(memberId, 1), viewModel.selectedClip.value)
    }

    @Test
    fun `clearClipSelection resets selection to null`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        viewModel.selectClip(memberId, 0)
        viewModel.clearClipSelection()
        assertNull(viewModel.selectedClip.value)
    }

    // --- Nudge Clip Tests ---

    @Test
    fun `nudgeClip moves clip forward`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        val originalStart = viewModel.currentProjectData.value.members[0].clips[0].start
        viewModel.selectClip(memberId, 0)
        viewModel.nudgeClip(1f)
        val newStart = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips[0].start
        assertEquals(originalStart + 1f, newStart, 0.01f)
    }

    @Test
    fun `nudgeClip clamps to bounds`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        viewModel.selectClip(memberId, 0)
        viewModel.nudgeClip(-100f)
        val clip = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips[0]
        assertTrue(clip.start >= 0f)
    }

    // --- Snap Trim Tests ---

    @Test
    fun `snapTrim left trims left edge to playhead`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        val clip = viewModel.currentProjectData.value.members[0].clips[0]
        val trimPoint = clip.start + 1f  // Within the clip

        viewModel.seekTo(trimPoint)
        viewModel.selectClip(memberId, 0)
        viewModel.snapTrim("left")

        val updatedClip = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips[0]
        assertEquals(trimPoint, updatedClip.start, 0.01f)
    }

    @Test
    fun `snapTrim right trims right edge to playhead`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        val clip = viewModel.currentProjectData.value.members[0].clips[0]
        val trimPoint = clip.start + 1f

        viewModel.seekTo(trimPoint)
        viewModel.selectClip(memberId, 0)
        viewModel.snapTrim("right")

        val updatedClip = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.clips[0]
        assertEquals(trimPoint - clip.start, updatedClip.duration, 0.01f)
    }

    // --- Dim Marker Tests ---

    @Test
    fun `toggleDimMarker adds dim marker when none exists`() {
        val memberId = viewModel.currentProjectData.value.members[1].id  // MINA has no dimClips
        viewModel.toggleDimMarker(memberId, 5f)
        val dimClips = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.dimClips
        assertEquals(1, dimClips.size)
        assertEquals("on", dimClips[0].type)
        assertEquals(5f, dimClips[0].start, 0.001f)
    }

    @Test
    fun `toggleDimMarker changes on to off`() {
        val memberId = viewModel.currentProjectData.value.members[0].id  // YUNA has dim at 12.5f
        viewModel.toggleDimMarker(memberId, 12.5f)
        val dimClips = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.dimClips
        val marker = dimClips.find { kotlin.math.abs(it.start - 12.5f) < 0.5f }
        assertNotNull(marker)
        assertEquals("off", marker!!.type)
    }

    @Test
    fun `toggleDimMarker removes off marker`() {
        val memberId = viewModel.currentProjectData.value.members[0].id
        // First toggle: on -> off
        viewModel.toggleDimMarker(memberId, 12.5f)
        // Second toggle: off -> remove
        viewModel.toggleDimMarker(memberId, 12.5f)
        val dimClips = viewModel.currentProjectData.value.members.find { it.id == memberId }!!.dimClips
        val marker = dimClips.find { kotlin.math.abs(it.start - 12.5f) < 0.5f }
        assertNull(marker)
    }

    // --- Project Management Tests ---

    @Test
    fun `createNewProject resets state`() {
        viewModel.createNewProject("New Project")
        assertEquals("New Project", viewModel.currentProjectName.value)
        assertNull(viewModel.currentProjectId.value)
        assertTrue(viewModel.currentProjectData.value.members.isEmpty())
    }
}
