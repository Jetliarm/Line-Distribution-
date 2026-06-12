package com.example

import com.example.db.ProjectRepository
import com.example.model.ClipModel
import com.example.model.DimClipModel
import com.example.model.MemberModel
import com.example.model.ProjectData
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ProjectRepositoryTest {

    private lateinit var repository: ProjectRepository

    @Before
    fun setup() {
        // ProjectRepository requires a ProjectDao, but for serialization tests
        // we can create a fake one since we only test serialize/deserialize
        val fakeDao = FakeProjectDao()
        repository = ProjectRepository(fakeDao)
    }

    @Test
    fun `serialize and deserialize empty ProjectData round-trips`() {
        val data = ProjectData()
        val json = repository.serializeProjectData(data)
        val restored = repository.deserializeProjectData(json)

        assertNotNull(restored)
        assertEquals(data.maxDuration, restored!!.maxDuration, 0.001f)
        assertEquals(data.alignment, restored.alignment)
        assertEquals(data.theme, restored.theme)
        assertEquals(data.highlightColor, restored.highlightColor)
        assertEquals(data.pctColor, restored.pctColor)
        assertEquals(data.barType, restored.barType)
        assertEquals(data.iconShape, restored.iconShape)
        assertEquals(data.animSpeedMs, restored.animSpeedMs)
        assertEquals(data.barThicknessPx, restored.barThicknessPx)
        assertEquals(data.memberFit, restored.memberFit)
        assertEquals(data.members.size, restored.members.size)
    }

    @Test
    fun `serialize and deserialize ProjectData with members`() {
        val members = listOf(
            MemberModel(
                id = "m1",
                name = "ALICE",
                colorHex = "#FF0000",
                clips = listOf(
                    ClipModel(start = 0f, duration = 2f),
                    ClipModel(start = 5f, duration = 3f, isAdlib = true)
                ),
                dimClips = listOf(DimClipModel(start = 1f, type = "on"))
            ),
            MemberModel(
                id = "m2",
                name = "BOB",
                colorHex = "#00FF00",
                avatarUri = "content://some/uri"
            )
        )
        val data = ProjectData(
            maxDuration = 30f,
            alignment = "static",
            theme = "bubblegum",
            highlightColor = "#FF85FF",
            pctColor = "#FFB3FF",
            barType = "pill",
            iconShape = "circle",
            animSpeedMs = 500,
            barThicknessPx = 20,
            memberFit = 8,
            members = members
        )

        val json = repository.serializeProjectData(data)
        val restored = repository.deserializeProjectData(json)

        assertNotNull(restored)
        assertEquals(30f, restored!!.maxDuration, 0.001f)
        assertEquals("static", restored.alignment)
        assertEquals("bubblegum", restored.theme)
        assertEquals("pill", restored.barType)
        assertEquals("circle", restored.iconShape)
        assertEquals(500, restored.animSpeedMs)
        assertEquals(20, restored.barThicknessPx)
        assertEquals(8, restored.memberFit)
        assertEquals(2, restored.members.size)

        val alice = restored.members[0]
        assertEquals("m1", alice.id)
        assertEquals("ALICE", alice.name)
        assertEquals("#FF0000", alice.colorHex)
        assertEquals(2, alice.clips.size)
        assertEquals(0f, alice.clips[0].start, 0.001f)
        assertEquals(2f, alice.clips[0].duration, 0.001f)
        assertFalse(alice.clips[0].isAdlib)
        assertEquals(5f, alice.clips[1].start, 0.001f)
        assertTrue(alice.clips[1].isAdlib)
        assertEquals(1, alice.dimClips.size)
        assertEquals("on", alice.dimClips[0].type)

        val bob = restored.members[1]
        assertEquals("m2", bob.id)
        assertEquals("BOB", bob.name)
        assertEquals("content://some/uri", bob.avatarUri)
    }

    @Test
    fun `deserialize invalid JSON returns null`() {
        val result = repository.deserializeProjectData("not valid json {{{")
        assertNull(result)
    }

    @Test
    fun `deserialize empty string returns null`() {
        val result = repository.deserializeProjectData("")
        assertNull(result)
    }

    @Test
    fun `serialize produces valid JSON string`() {
        val data = ProjectData(maxDuration = 15f)
        val json = repository.serializeProjectData(data)

        assertTrue(json.contains("\"maxDuration\""))
        assertTrue(json.contains("15"))
    }

    @Test
    fun `serialize preserves all font settings`() {
        val data = ProjectData(
            isNameFontFamily = "monospace",
            isTimerFontFamily = "serif",
            isPctFontFamily = "monospace",
            nameFontSizeSp = 24,
            timerFontSizeSp = 20,
            pctFontSizeSp = 16,
            iconSizeDp = 60
        )
        val json = repository.serializeProjectData(data)
        val restored = repository.deserializeProjectData(json)

        assertNotNull(restored)
        assertEquals("monospace", restored!!.isNameFontFamily)
        assertEquals("serif", restored.isTimerFontFamily)
        assertEquals("monospace", restored.isPctFontFamily)
        assertEquals(24, restored.nameFontSizeSp)
        assertEquals(20, restored.timerFontSizeSp)
        assertEquals(16, restored.pctFontSizeSp)
        assertEquals(60, restored.iconSizeDp)
    }

    @Test
    fun `serialize preserves boolean toggle settings`() {
        val data = ProjectData(
            isVizOn = false,
            isPctOn = false,
            isIconsOn = false,
            isBarBgOn = false
        )
        val json = repository.serializeProjectData(data)
        val restored = repository.deserializeProjectData(json)

        assertNotNull(restored)
        assertFalse(restored!!.isVizOn)
        assertFalse(restored.isPctOn)
        assertFalse(restored.isIconsOn)
        assertFalse(restored.isBarBgOn)
    }
}
