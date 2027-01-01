package com.casediary.app.ui.theme

import androidx.compose.ui.graphics.Color

// Reserved legal status & risk semantic colors (consistent across all themes)
val StatusUrgentLightContainer = Color(0xFFFEF2F2)
val StatusUrgentLightContent = Color(0xFF991B1B)
val StatusUrgentLightBorder = Color(0xFFFECACA)
val StatusUrgentDarkContainer = Color(0xFF450A0A)
val StatusUrgentDarkContent = Color(0xFFFCA5A5)
val StatusUrgentDarkBorder = Color(0xFF7F1D1D)

val StatusWarningLightContainer = Color(0xFFFFFBEB)
val StatusWarningLightContent = Color(0xFF92400E)
val StatusWarningLightBorder = Color(0xFFFDE68A)
val StatusWarningDarkContainer = Color(0xFF422006)
val StatusWarningDarkContent = Color(0xFFFCD34D)
val StatusWarningDarkBorder = Color(0xFF78350F)

val StatusSafeLightContainer = Color(0xFFF0FDF4)
val StatusSafeLightContent = Color(0xFF166534)
val StatusSafeLightBorder = Color(0xFFBBF7D0)
val StatusSafeDarkContainer = Color(0xFF052E16)
val StatusSafeDarkContent = Color(0xFF86EFAC)
val StatusSafeDarkBorder = Color(0xFF14532D)

val StatusStageLightContainer = Color(0xFFEFF6FF)
val StatusStageLightContent = Color(0xFF1D4ED8)
val StatusStageLightBorder = Color(0xFFBFDBFE)
val StatusStageDarkContainer = Color(0xFF172554)
val StatusStageDarkContent = Color(0xFF93C5FD)
val StatusStageDarkBorder = Color(0xFF1E3A8A)

val ErrorLight = StatusUrgentLightContent
val OnErrorLight = Color(0xFFFFFFFF)
val ErrorContainerLight = StatusUrgentLightContainer
val OnErrorContainerLight = Color(0xFF7F1D1D)

val ErrorDark = StatusUrgentDarkContent
val OnErrorDark = Color(0xFF450A0A)
val ErrorContainerDark = StatusUrgentDarkContainer
val OnErrorContainerDark = Color(0xFFFEE2E2)

data class PaletteSpec(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val headerContainer: Color,
    val headerContent: Color,
    val headerSubContent: Color,
    val headerAccentRule: Color,
    val solidButtonContainer: Color,
    val solidButtonContent: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val placeholderText: Color,
    val fieldBorder: Color,
    val cardBorder: Color,
    val outline: Color,
    val outlineVariant: Color,
    val inverseSurface: Color,
    val inverseOnSurface: Color,
    val inversePrimary: Color,
    val accentHighlight: Color,
    val rowShadowColor: Color,
    val swatchPrimary: Color,
    val swatchAccent: Color,
    val swatchBackground: Color,
)

// 1. Heritage Chambers (Default — Indian Courts & Litigation)
val HeritageChambersLight = PaletteSpec(
    primary = Color(0xFF14352B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE5EFEA),
    onPrimaryContainer = Color(0xFF14352B),
    secondary = Color(0xFF7A5E36),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF4EDE1),
    onSecondaryContainer = Color(0xFF4A371C),
    headerContainer = Color(0xFF14352B),
    headerContent = Color(0xFFFAF9F6),
    headerSubContent = Color(0xFFE5C99B),
    headerAccentRule = Color(0xFF9A7B4F),
    solidButtonContainer = Color(0xFF14352B),
    solidButtonContent = Color(0xFFFFFFFF),
    background = Color(0xFFFAF9F6),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF2EFE9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F5F0),
    surfaceContainer = Color(0xFFF2EFE9),
    surfaceContainerHigh = Color(0xFFECE8DF),
    surfaceContainerHighest = Color(0xFFE5E0D8),
    onSurface = Color(0xFF1C1917),
    onSurfaceVariant = Color(0xFF57534E),
    placeholderText = Color(0xFF736D66),
    fieldBorder = Color(0xFF7A7368),
    cardBorder = Color(0xFFE5E0D8),
    outline = Color(0xFF7A7368),
    outlineVariant = Color(0xFFE5E0D8),
    inverseSurface = Color(0xFF1C1917),
    inverseOnSurface = Color(0xFFFAF9F6),
    inversePrimary = Color(0xFFD4B483),
    accentHighlight = Color(0xFF9A7B4F),
    rowShadowColor = Color(0x141C1917),
    swatchPrimary = Color(0xFF14352B),
    swatchAccent = Color(0xFF9A7B4F),
    swatchBackground = Color(0xFFFAF9F6),
)

val HeritageChambersDark = PaletteSpec(
    primary = Color(0xFFD4B483),
    onPrimary = Color(0xFF1C1917),
    primaryContainer = Color(0xFF1D3A30),
    onPrimaryContainer = Color(0xFFDCEEE5),
    secondary = Color(0xFF8EC5AD),
    onSecondary = Color(0xFF0E1D17),
    secondaryContainer = Color(0xFF22332C),
    onSecondaryContainer = Color(0xFFDCECE4),
    headerContainer = Color(0xFF14352B),
    headerContent = Color(0xFFFAF9F6),
    headerSubContent = Color(0xFFE5C99B),
    headerAccentRule = Color(0xFF9A7B4F),
    solidButtonContainer = Color(0xFF1E5242),
    solidButtonContent = Color(0xFFFAF9F6),
    background = Color(0xFF0F1613),
    surface = Color(0xFF17211C),
    surfaceVariant = Color(0xFF212E28),
    surfaceContainerLowest = Color(0xFF0B110E),
    surfaceContainerLow = Color(0xFF141D19),
    surfaceContainer = Color(0xFF1A2520),
    surfaceContainerHigh = Color(0xFF212E28),
    surfaceContainerHighest = Color(0xFF293831),
    onSurface = Color(0xFFF5F3EE),
    onSurfaceVariant = Color(0xFFB7C0BA),
    placeholderText = Color(0xFF8E9B94),
    fieldBorder = Color(0xFF7A8A81),
    cardBorder = Color(0xFF283730),
    outline = Color(0xFF7A8A81),
    outlineVariant = Color(0xFF283730),
    inverseSurface = Color(0xFFF5F3EE),
    inverseOnSurface = Color(0xFF141C19),
    inversePrimary = Color(0xFF14352B),
    accentHighlight = Color(0xFFD4B483),
    rowShadowColor = Color(0x36000000),
    swatchPrimary = Color(0xFF14352B),
    swatchAccent = Color(0xFFD4B483),
    swatchBackground = Color(0xFF17211C),
)

// 2. Modern Corporate (Deep Navy + Muted Gold / Slate Blue)
val ModernCorporateLight = PaletteSpec(
    primary = Color(0xFF0F172A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF9A4707),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = Color(0xFF78350F),
    headerContainer = Color(0xFF0F172A),
    headerContent = Color(0xFFFFFFFF),
    headerSubContent = Color(0xFFFCD34D),
    headerAccentRule = Color(0xFFB45309),
    solidButtonContainer = Color(0xFF0F172A),
    solidButtonContent = Color(0xFFFFFFFF),
    background = Color(0xFFF8FAFC),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF1F5F9),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE2E8F0),
    surfaceContainerHighest = Color(0xFFCBD5E1),
    onSurface = Color(0xFF1E293B),
    onSurfaceVariant = Color(0xFF475569),
    placeholderText = Color(0xFF64748B),
    fieldBorder = Color(0xFF64748B),
    cardBorder = Color(0xFFE2E8F0),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFFE2E8F0),
    inverseSurface = Color(0xFF0F172A),
    inverseOnSurface = Color(0xFFF8FAFC),
    inversePrimary = Color(0xFF93C5FD),
    accentHighlight = Color(0xFFB45309),
    rowShadowColor = Color(0x140F172A),
    swatchPrimary = Color(0xFF0F172A),
    swatchAccent = Color(0xFFB45309),
    swatchBackground = Color(0xFFF8FAFC),
)

val ModernCorporateDark = PaletteSpec(
    primary = Color(0xFF93C5FD),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF1E1B18),
    secondaryContainer = Color(0xFF451A03),
    onSecondaryContainer = Color(0xFFFDE68A),
    headerContainer = Color(0xFF0F172A),
    headerContent = Color(0xFFF8FAFC),
    headerSubContent = Color(0xFFFBBF24),
    headerAccentRule = Color(0xFFB45309),
    solidButtonContainer = Color(0xFF1E3A8A),
    solidButtonContent = Color(0xFFFFFFFF),
    background = Color(0xFF0B1120),
    surface = Color(0xFF131C31),
    surfaceVariant = Color(0xFF1B2742),
    surfaceContainerLowest = Color(0xFF080D1A),
    surfaceContainerLow = Color(0xFF11192D),
    surfaceContainer = Color(0xFF17223B),
    surfaceContainerHigh = Color(0xFF1E2B48),
    surfaceContainerHighest = Color(0xFF263659),
    onSurface = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFFA8B7CC),
    placeholderText = Color(0xFF8193AD),
    fieldBorder = Color(0xFF7484A3),
    cardBorder = Color(0xFF24324D),
    outline = Color(0xFF7484A3),
    outlineVariant = Color(0xFF24324D),
    inverseSurface = Color(0xFFF1F5F9),
    inverseOnSurface = Color(0xFF0F172A),
    inversePrimary = Color(0xFF0F172A),
    accentHighlight = Color(0xFFFBBF24),
    rowShadowColor = Color(0x36000000),
    swatchPrimary = Color(0xFF0F172A),
    swatchAccent = Color(0xFFFBBF24),
    swatchBackground = Color(0xFF131C31),
)

// 3. Clean Legal-Tech Workspace (Obsidian + Steel Indigo)
val CleanLegalTechLight = PaletteSpec(
    primary = Color(0xFF111827),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF312E81),
    secondary = Color(0xFF4338CA),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFEEF2FF),
    onSecondaryContainer = Color(0xFF312E81),
    headerContainer = Color(0xFF111827),
    headerContent = Color(0xFFFFFFFF),
    headerSubContent = Color(0xFFC7D2FE),
    headerAccentRule = Color(0xFF4338CA),
    solidButtonContainer = Color(0xFF4338CA),
    solidButtonContent = Color(0xFFFFFFFF),
    background = Color(0xFFF9FAFB),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF3F4F6),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9FAFB),
    surfaceContainer = Color(0xFFF3F4F6),
    surfaceContainerHigh = Color(0xFFE5E7EB),
    surfaceContainerHighest = Color(0xFFD1D5DB),
    onSurface = Color(0xFF111827),
    onSurfaceVariant = Color(0xFF4B5563),
    placeholderText = Color(0xFF6B7280),
    fieldBorder = Color(0xFF6B7280),
    cardBorder = Color(0xFFE5E7EB),
    outline = Color(0xFF6B7280),
    outlineVariant = Color(0xFFE5E7EB),
    inverseSurface = Color(0xFF111827),
    inverseOnSurface = Color(0xFFF9FAFB),
    inversePrimary = Color(0xFFA5B4FC),
    accentHighlight = Color(0xFF4338CA),
    rowShadowColor = Color(0x14111827),
    swatchPrimary = Color(0xFF111827),
    swatchAccent = Color(0xFF4338CA),
    swatchBackground = Color(0xFFF9FAFB),
)

val CleanLegalTechDark = PaletteSpec(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFF93C5FD),
    onSecondary = Color(0xFF111827),
    secondaryContainer = Color(0xFF252A3D),
    onSecondaryContainer = Color(0xFFE0E7FF),
    headerContainer = Color(0xFF111827),
    headerContent = Color(0xFFF9FAFB),
    headerSubContent = Color(0xFFA5B4FC),
    headerAccentRule = Color(0xFF4338CA),
    solidButtonContainer = Color(0xFF4338CA),
    solidButtonContent = Color(0xFFFFFFFF),
    background = Color(0xFF0F1117),
    surface = Color(0xFF181B24),
    surfaceVariant = Color(0xFF212531),
    surfaceContainerLowest = Color(0xFF0B0D12),
    surfaceContainerLow = Color(0xFF141720),
    surfaceContainer = Color(0xFF1B1F2B),
    surfaceContainerHigh = Color(0xFF242938),
    surfaceContainerHighest = Color(0xFF2E3447),
    onSurface = Color(0xFFF3F4F6),
    onSurfaceVariant = Color(0xFFA9B0BE),
    placeholderText = Color(0xFF838B9B),
    fieldBorder = Color(0xFF7A8296),
    cardBorder = Color(0xFF282D3B),
    outline = Color(0xFF7A8296),
    outlineVariant = Color(0xFF282D3B),
    inverseSurface = Color(0xFFF3F4F6),
    inverseOnSurface = Color(0xFF111827),
    inversePrimary = Color(0xFF111827),
    accentHighlight = Color(0xFF818CF8),
    rowShadowColor = Color(0x36000000),
    swatchPrimary = Color(0xFF111827),
    swatchAccent = Color(0xFF818CF8),
    swatchBackground = Color(0xFF181B24),
)

// 4. Brutalist Monochrome (Pure Black + Stone Fill + Crisp Borders)
val BrutalistMonochromeLight = PaletteSpec(
    primary = Color(0xFF000000),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4E4E7),
    onPrimaryContainer = Color(0xFF09090B),
    secondary = Color(0xFF27272A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF4F4F5),
    onSecondaryContainer = Color(0xFF09090B),
    headerContainer = Color(0xFF000000),
    headerContent = Color(0xFFFFFFFF),
    headerSubContent = Color(0xFFD4D4D8),
    headerAccentRule = Color(0xFF52525B),
    solidButtonContainer = Color(0xFF000000),
    solidButtonContent = Color(0xFFFFFFFF),
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFFE4E4E7),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = Color(0xFFF4F4F5),
    surfaceContainerHigh = Color(0xFFE4E4E7),
    surfaceContainerHighest = Color(0xFFD4D4D8),
    onSurface = Color(0xFF09090B),
    onSurfaceVariant = Color(0xFF52525B),
    placeholderText = Color(0xFF65656F),
    fieldBorder = Color(0xFF52525B),
    cardBorder = Color(0xFFD4D4D8),
    outline = Color(0xFF52525B),
    outlineVariant = Color(0xFFD4D4D8),
    inverseSurface = Color(0xFF09090B),
    inverseOnSurface = Color(0xFFFFFFFF),
    inversePrimary = Color(0xFFF4F4F5),
    accentHighlight = Color(0xFF000000),
    rowShadowColor = Color(0x10000000),
    swatchPrimary = Color(0xFF000000),
    swatchAccent = Color(0xFF52525B),
    swatchBackground = Color(0xFFFFFFFF),
)

val BrutalistMonochromeDark = PaletteSpec(
    primary = Color(0xFFF4F4F5),
    onPrimary = Color(0xFF09090B),
    primaryContainer = Color(0xFF27272A),
    onPrimaryContainer = Color(0xFFFAFAFA),
    secondary = Color(0xFFD4D4D8),
    onSecondary = Color(0xFF09090B),
    secondaryContainer = Color(0xFF1E1E22),
    onSecondaryContainer = Color(0xFFF4F4F5),
    headerContainer = Color(0xFF000000),
    headerContent = Color(0xFFFAFAFA),
    headerSubContent = Color(0xFFA1A1AA),
    headerAccentRule = Color(0xFF52525B),
    solidButtonContainer = Color(0xFFF4F4F5),
    solidButtonContent = Color(0xFF09090B),
    background = Color(0xFF09090B),
    surface = Color(0xFF141417),
    surfaceVariant = Color(0xFF202024),
    surfaceContainerLowest = Color(0xFF050507),
    surfaceContainerLow = Color(0xFF111114),
    surfaceContainer = Color(0xFF18181B),
    surfaceContainerHigh = Color(0xFF222227),
    surfaceContainerHighest = Color(0xFF2C2C32),
    onSurface = Color(0xFFFAFAFA),
    onSurfaceVariant = Color(0xFFA1A1AA),
    placeholderText = Color(0xFF83838D),
    fieldBorder = Color(0xFF71717A),
    cardBorder = Color(0xFF27272A),
    outline = Color(0xFF71717A),
    outlineVariant = Color(0xFF27272A),
    inverseSurface = Color(0xFFFAFAFA),
    inverseOnSurface = Color(0xFF09090B),
    inversePrimary = Color(0xFF09090B),
    accentHighlight = Color(0xFFF4F4F5),
    rowShadowColor = Color(0x36000000),
    swatchPrimary = Color(0xFF000000),
    swatchAccent = Color(0xFFA1A1AA),
    swatchBackground = Color(0xFF141417),
)

fun paletteSpecFor(
    palette: AppThemePalette,
    darkTheme: Boolean,
): PaletteSpec {
    return when (palette) {
        AppThemePalette.HERITAGE_CHAMBERS -> if (darkTheme) HeritageChambersDark else HeritageChambersLight
        AppThemePalette.MODERN_CORPORATE -> if (darkTheme) ModernCorporateDark else ModernCorporateLight
        AppThemePalette.CLEAN_LEGAL_TECH -> if (darkTheme) CleanLegalTechDark else CleanLegalTechLight
        AppThemePalette.BRUTALIST_MONOCHROME -> if (darkTheme) BrutalistMonochromeDark else BrutalistMonochromeLight
    }
}
