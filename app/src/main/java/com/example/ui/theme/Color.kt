package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Blockverse Brand Accents
val ElectricNavy = Color(0xFF0B102E)
val DeepIndigo = Color(0xFF141B4D)
val NeonCyan = Color(0xFF00F0FF)
val ElectricBlue = Color(0xFF2563EB)
val NeonPurple = Color(0xFF8B5CF6)
val HotMagenta = Color(0xFFFF2A85)
val SolarGold = Color(0xFFFFC93C)
val EmeraldMint = Color(0xFF10F0A0)
val CoralBurst = Color(0xFFFF5E62)
val SoftWhite = Color(0xFFF4F7FF)
val MutedBlueGray = Color(0xFF94A3C8)

// Standard vivid glossy block palette (indices 0..6)
val StandardBlockColors = listOf(
    Color(0xFF00E5FF), // 0 Cyan
    Color(0xFFFF3D9A), // 1 Magenta Pink
    Color(0xFFFFC400), // 2 Solar Gold
    Color(0xFF2EE59D), // 3 Mint Emerald
    Color(0xFF8B5CF6), // 4 Electric Violet
    Color(0xFFFF6D3F), // 5 Tangerine
    Color(0xFF3B82F6), // 6 Royal Blue
)

// Okabe-Ito inspired Colorblind-Friendly high-distinctness palette
val ColorblindBlockColors = listOf(
    Color(0xFF56B4E9), // Sky Blue
    Color(0xFFCC79A7), // Reddish Purple
    Color(0xFFF0E442), // Yellow
    Color(0xFF009E73), // Bluish Green
    Color(0xFF0072B2), // Deep Blue
    Color(0xFFE69F00), // Orange
    Color(0xFFD55E00), // Vermilion
)

data class VibeThemeSpec(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val bgTop: Color,
    val bgBottom: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val boardOuter: Color,
    val boardCellEmpty: Color,
    val boardCellEmptyAlt: Color,
    val boardBorder: Color,
    val primary: Color,
    val secondary: Color,
    val accent: Color,
    val onSurface: Color,
    val onSurfaceMuted: Color,
    val blockColors: List<Color>,
    val coinCost: Int = 0,
    val gemCost: Int = 0,
    val isSecret: Boolean = false
)

val AllVibeThemes: List<VibeThemeSpec> = listOf(
    VibeThemeSpec(
        id = "neon_arcade",
        displayName = "Neon Arcade",
        subtitle = "Electric midnight energy",
        bgTop = Color(0xFF0A0F2C),
        bgBottom = Color(0xFF1A1046),
        surface = Color(0xCC131B42),
        surfaceElevated = Color(0xE61D285E),
        boardOuter = Color(0xFF090E26),
        boardCellEmpty = Color(0xFF151E4A),
        boardCellEmptyAlt = Color(0xFF192456),
        boardBorder = Color(0x6600F0FF),
        primary = Color(0xFF00F0FF),
        secondary = Color(0xFF8B5CF6),
        accent = Color(0xFFFFC93C),
        onSurface = Color(0xFFF4F7FF),
        onSurfaceMuted = Color(0xFF9EB0D6),
        blockColors = StandardBlockColors,
        coinCost = 0
    ),
    VibeThemeSpec(
        id = "cyberpunk",
        displayName = "Cyberpunk City",
        subtitle = "Laser magenta skyline",
        bgTop = Color(0xFF140826),
        bgBottom = Color(0xFF2B0B3E),
        surface = Color(0xCC21103A),
        surfaceElevated = Color(0xE6301852),
        boardOuter = Color(0xFF110620),
        boardCellEmpty = Color(0xFF22113C),
        boardCellEmptyAlt = Color(0xFF281546),
        boardBorder = Color(0x77FF2A85),
        primary = Color(0xFFFF2A85),
        secondary = Color(0xFF05D9E8),
        accent = Color(0xFFF9F871),
        onSurface = Color(0xFFFFF5FA),
        onSurfaceMuted = Color(0xFFC29FD1),
        blockColors = listOf(
            Color(0xFF05D9E8),
            Color(0xFFFF2A85),
            Color(0xFFF9F871),
            Color(0xFF00FFA3),
            Color(0xFF9D4EDD),
            Color(0xFFFF6B35),
            Color(0xFF3A86FF),
        ),
        coinCost = 350
    ),
    VibeThemeSpec(
        id = "galaxy",
        displayName = "Galaxy Universe",
        subtitle = "Nebula starlight drift",
        bgTop = Color(0xFF060516),
        bgBottom = Color(0xFF1A0F3B),
        surface = Color(0xCC12102E),
        surfaceElevated = Color(0xE61F1B4A),
        boardOuter = Color(0xFF08061A),
        boardCellEmpty = Color(0xFF151236),
        boardCellEmptyAlt = Color(0xFF1A1642),
        boardBorder = Color(0x66A855F7),
        primary = Color(0xFFA855F7),
        secondary = Color(0xFF38BDF8),
        accent = Color(0xFFFBBF24),
        onSurface = Color(0xFFF5F3FF),
        onSurfaceMuted = Color(0xFFA5B4FC),
        blockColors = listOf(
            Color(0xFF38BDF8),
            Color(0xFFE879F9),
            Color(0xFFFBBF24),
            Color(0xFF34D399),
            Color(0xFFA855F7),
            Color(0xFFFB7185),
            Color(0xFF60A5FA),
        ),
        coinCost = 500
    ),
    VibeThemeSpec(
        id = "candy",
        displayName = "Candy World",
        subtitle = "Sweet glossy pops",
        bgTop = Color(0xFF341347),
        bgBottom = Color(0xFF1E2258),
        surface = Color(0xCC3C1A52),
        surfaceElevated = Color(0xE64B2266),
        boardOuter = Color(0xFF260E38),
        boardCellEmpty = Color(0xFF3B1B54),
        boardCellEmptyAlt = Color(0xFF452160),
        boardBorder = Color(0x77FF6EC7),
        primary = Color(0xFFFF6EC7),
        secondary = Color(0xFF38F9D7),
        accent = Color(0xFFFFD166),
        onSurface = Color(0xFFFFF8FC),
        onSurfaceMuted = Color(0xFFE0BBE4),
        blockColors = listOf(
            Color(0xFF43E9F5),
            Color(0xFFFF6EC7),
            Color(0xFFFFD166),
            Color(0xFF5CE6A0),
            Color(0xFFB388FF),
            Color(0xFFFF8A65),
            Color(0xFF64B5F6),
        ),
        coinCost = 450
    ),
    VibeThemeSpec(
        id = "dark_mode",
        displayName = "Dark Mode",
        subtitle = "Focused OLED clarity",
        bgTop = Color(0xFF0A0D12),
        bgBottom = Color(0xFF141923),
        surface = Color(0xCC161B24),
        surfaceElevated = Color(0xE61F2734),
        boardOuter = Color(0xFF0B0E14),
        boardCellEmpty = Color(0xFF171D28),
        boardCellEmptyAlt = Color(0xFF1D2432),
        boardBorder = Color(0x5538BDF8),
        primary = Color(0xFF38BDF8),
        secondary = Color(0xFF818CF8),
        accent = Color(0xFF4ADE80),
        onSurface = Color(0xFFF1F5F9),
        onSurfaceMuted = Color(0xFF94A3B8),
        blockColors = StandardBlockColors,
        coinCost = 200
    ),
    VibeThemeSpec(
        id = "retro_pixel",
        displayName = "Retro Pixel",
        subtitle = "8-bit emerald cabinet",
        bgTop = Color(0xFF0D1F22),
        bgBottom = Color(0xFF102A2E),
        surface = Color(0xCC132B2E),
        surfaceElevated = Color(0xE61A3B3F),
        boardOuter = Color(0xFF0A1719),
        boardCellEmpty = Color(0xFF153033),
        boardCellEmptyAlt = Color(0xFF1B3B3E),
        boardBorder = Color(0x6610B981),
        primary = Color(0xFF10F0A0),
        secondary = Color(0xFFF59E0B),
        accent = Color(0xFFFB7185),
        onSurface = Color(0xFFECFEFF),
        onSurfaceMuted = Color(0xFF7FC4B8),
        blockColors = listOf(
            Color(0xFF22D3EE),
            Color(0xFFF43F5E),
            Color(0xFFFACC15),
            Color(0xFF10F0A0),
            Color(0xFFA78BFA),
            Color(0xFFFB923C),
            Color(0xFF60A5FA),
        ),
        coinCost = 400
    ),
    VibeThemeSpec(
        id = "dreamy_pastel",
        displayName = "Dreamy Pastel",
        subtitle = "Calm twilight serenity",
        bgTop = Color(0xFF1F1D3A),
        bgBottom = Color(0xFF2C264F),
        surface = Color(0xCC2A264A),
        surfaceElevated = Color(0xE636315E),
        boardOuter = Color(0xFF191730),
        boardCellEmpty = Color(0xFF2B274C),
        boardCellEmptyAlt = Color(0xFF332E59),
        boardBorder = Color(0x66C4B5FD),
        primary = Color(0xFFC4B5FD),
        secondary = Color(0xFFFDA4AF),
        accent = Color(0xFF99F6E4),
        onSurface = Color(0xFFFAF5FF),
        onSurfaceMuted = Color(0xFFCBC3E3),
        blockColors = listOf(
            Color(0xFF7DD3FC),
            Color(0xFFF9A8D4),
            Color(0xFFFDE68A),
            Color(0xFF86EFAC),
            Color(0xFFC4B5FD),
            Color(0xFFFDBA74),
            Color(0xFF93C5FD),
        ),
        coinCost = 300
    ),
    VibeThemeSpec(
        id = "liquid_chrome",
        displayName = "Liquid Chrome",
        subtitle = "Secret prism alloy",
        bgTop = Color(0xFF0A1220),
        bgBottom = Color(0xFF1B2B44),
        surface = Color(0xCC162235),
        surfaceElevated = Color(0xE622324B),
        boardOuter = Color(0xFF080F1B),
        boardCellEmpty = Color(0xFF162439),
        boardCellEmptyAlt = Color(0xFF1E304A),
        boardBorder = Color(0x88E2E8F0),
        primary = Color(0xFFE2E8F0),
        secondary = Color(0xFF22D3EE),
        accent = Color(0xFFF472B6),
        onSurface = Color(0xFFF8FAFC),
        onSurfaceMuted = Color(0xFF94A3B8),
        blockColors = listOf(
            Color(0xFF67E8F9),
            Color(0xFFF472B6),
            Color(0xFFFDE047),
            Color(0xFF6EE7B7),
            Color(0xFFC084FC),
            Color(0xFFFDBA74),
            Color(0xFFE2E8F0),
        ),
        gemCost = 25,
        isSecret = true
    ),
)

fun themeById(id: String): VibeThemeSpec =
    AllVibeThemes.find { it.id == id } ?: AllVibeThemes.first()
