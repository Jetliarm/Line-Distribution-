package com.example.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class ProjectData(
    val maxDuration: Float = 20f,
    val alignment: String = "dynamic", // "dynamic" (auto-sort) or "static" (alphabetical)
    val theme: String = "default",
    val highlightColor: String = "#42E2FF",
    val pctColor: String = "#89CFF0",
    val barType: String = "default", // "default" or "pill"
    val iconShape: String = "square", // "square" or "circle"
    val animSpeedMs: Int = 250,
    val barThicknessPx: Int = 13,
    val memberFit: Int = 6,
    val memberGapDp: Int = 0,
    val memberPaddingDp: Int = 5,
    val vizPaddingDp: Int = 21,
    val isVizOn: Boolean = true,
    val isPctOn: Boolean = true,
    val isIconsOn: Boolean = true,
    val isBarBgOn: Boolean = true,
    val isNameFontFamily: String = "sans-serif",
    val isTimerFontFamily: String = "sans-serif",
    val isPctFontFamily: String = "sans-serif",
    val nameFontSizeSp: Int = 18,
    val timerFontSizeSp: Int = 18,
    val pctFontSizeSp: Int = 18,
    val iconSizeDp: Int = 50,
    val zoomPercent: Int = 60,
    val members: List<MemberModel> = emptyList()
)

@JsonClass(generateAdapter = true)
data class MemberModel(
    val id: String,
    val name: String,
    val colorHex: String? = null,
    val avatarUri: String? = null,
    val clips: List<ClipModel> = emptyList(),
    val dimClips: List<DimClipModel> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ClipModel(
    val start: Float,
    val duration: Float,
    val isAdlib: Boolean = false
)

@JsonClass(generateAdapter = true)
data class DimClipModel(
    val start: Float,
    val type: String // "on" or "off"
)
