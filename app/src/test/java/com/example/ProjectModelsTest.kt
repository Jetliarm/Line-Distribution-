package com.example

import com.example.model.ClipModel
import com.example.model.DimClipModel
import com.example.model.MemberModel
import com.example.model.ProjectData
import org.junit.Assert.*
import org.junit.Test

class ProjectModelsTest {

    @Test
    fun `ProjectData has correct default values`() {
        val data = ProjectData()
        assertEquals(20f, data.maxDuration, 0.001f)
        assertEquals("dynamic", data.alignment)
        assertEquals("default", data.theme)
        assertEquals("#42E2FF", data.highlightColor)
        assertEquals("#89CFF0", data.pctColor)
        assertEquals("default", data.barType)
        assertEquals("square", data.iconShape)
        assertEquals(250, data.animSpeedMs)
        assertEquals(13, data.barThicknessPx)
        assertEquals(6, data.memberFit)
        assertEquals(0, data.memberGapDp)
        assertEquals(5, data.memberPaddingDp)
        assertEquals(21, data.vizPaddingDp)
        assertTrue(data.isVizOn)
        assertTrue(data.isPctOn)
        assertTrue(data.isIconsOn)
        assertTrue(data.isBarBgOn)
        assertEquals("sans-serif", data.isNameFontFamily)
        assertEquals("sans-serif", data.isTimerFontFamily)
        assertEquals("sans-serif", data.isPctFontFamily)
        assertEquals(18, data.nameFontSizeSp)
        assertEquals(18, data.timerFontSizeSp)
        assertEquals(18, data.pctFontSizeSp)
        assertEquals(50, data.iconSizeDp)
        assertEquals(60, data.zoomPercent)
        assertTrue(data.members.isEmpty())
    }

    @Test
    fun `MemberModel has correct defaults`() {
        val member = MemberModel(id = "test", name = "TEST")
        assertEquals("test", member.id)
        assertEquals("TEST", member.name)
        assertNull(member.colorHex)
        assertNull(member.avatarUri)
        assertTrue(member.clips.isEmpty())
        assertTrue(member.dimClips.isEmpty())
    }

    @Test
    fun `ClipModel has correct defaults`() {
        val clip = ClipModel(start = 1f, duration = 2f)
        assertEquals(1f, clip.start, 0.001f)
        assertEquals(2f, clip.duration, 0.001f)
        assertFalse(clip.isAdlib)
    }

    @Test
    fun `ClipModel with adlib flag`() {
        val clip = ClipModel(start = 3f, duration = 1.5f, isAdlib = true)
        assertTrue(clip.isAdlib)
    }

    @Test
    fun `DimClipModel stores type correctly`() {
        val on = DimClipModel(start = 5f, type = "on")
        val off = DimClipModel(start = 10f, type = "off")
        assertEquals("on", on.type)
        assertEquals("off", off.type)
        assertEquals(5f, on.start, 0.001f)
        assertEquals(10f, off.start, 0.001f)
    }

    @Test
    fun `ProjectData copy works correctly`() {
        val original = ProjectData(maxDuration = 30f, theme = "sunset")
        val copy = original.copy(maxDuration = 60f)
        assertEquals(60f, copy.maxDuration, 0.001f)
        assertEquals("sunset", copy.theme)
    }

    @Test
    fun `MemberModel copy preserves clips`() {
        val clips = listOf(ClipModel(start = 0f, duration = 1f))
        val member = MemberModel(id = "m1", name = "A", clips = clips)
        val copy = member.copy(name = "B")
        assertEquals("B", copy.name)
        assertEquals(1, copy.clips.size)
        assertEquals(0f, copy.clips[0].start, 0.001f)
    }

    @Test
    fun `ProjectData equality`() {
        val a = ProjectData(maxDuration = 10f, theme = "default")
        val b = ProjectData(maxDuration = 10f, theme = "default")
        assertEquals(a, b)
    }

    @Test
    fun `ProjectData inequality`() {
        val a = ProjectData(maxDuration = 10f)
        val b = ProjectData(maxDuration = 20f)
        assertNotEquals(a, b)
    }

    @Test
    fun `MemberModel with all fields populated`() {
        val member = MemberModel(
            id = "id1",
            name = "SINGER",
            colorHex = "#AABBCC",
            avatarUri = "file:///path/to/img",
            clips = listOf(ClipModel(start = 0f, duration = 5f)),
            dimClips = listOf(DimClipModel(start = 2f, type = "on"))
        )
        assertEquals("id1", member.id)
        assertEquals("SINGER", member.name)
        assertEquals("#AABBCC", member.colorHex)
        assertEquals("file:///path/to/img", member.avatarUri)
        assertEquals(1, member.clips.size)
        assertEquals(1, member.dimClips.size)
    }
}
