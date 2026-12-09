package com.example.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val ZiliObsidian = Color(0xFF070711)
val ZiliSurfaceDark = Color(0xFF101022)
val ZiliSurfaceElevated = Color(0xFF181834)
val ZiliSurfaceCard = Color(0xFF1E1E3F)
val ZiliOutlineSubtle = Color(0xFF2D2D5A)

val ZiliPurple = Color(0xFF8B5CF6)
val ZiliPurpleBright = Color(0xFFA855F7)
val ZiliBlue = Color(0xFF3B82F6)
val ZiliCyan = Color(0xFF06B6D4)
val ZiliRose = Color(0xFFF43F5E)
val ZiliGold = Color(0xFFF59E0B)
val ZiliEmerald = Color(0xFF10B981)

val ZiliTextPrimary = Color(0xFFF8FAFC)
val ZiliTextSecondary = Color(0xFFA5B4FC)
val ZiliTextMuted = Color(0xFF94A3B8)

val ZiliPrimaryGradient = Brush.linearGradient(
    colors = listOf(ZiliPurple, ZiliBlue),
    start = Offset(0f, 0f),
    end = Offset(400f, 400f)
)

val ZiliAccentGradient = Brush.horizontalGradient(
    colors = listOf(ZiliPurpleBright, ZiliBlue, ZiliCyan)
)

val ZiliBackgroundGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF0B091D), ZiliObsidian, Color(0xFF060918))
)
