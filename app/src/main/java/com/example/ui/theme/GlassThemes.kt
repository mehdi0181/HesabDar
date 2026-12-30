package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AppBrightnessMode(val labelFa: String) {
  SYSTEM("سیستم"),
  LIGHT("روشن"),
  DARK("تاریک"),
}

enum class GlassFrostLevel(val labelFa: String, val surfaceAlphaLight: Float, val surfaceAlphaDark: Float) {
  CRYSTAL("شفاف", 0.42f, 0.14f),
  BALANCED("متعادل", 0.62f, 0.22f),
  SOFT("مات", 0.78f, 0.34f),
}

enum class AppColorTheme(
  val titleFa: String,
  val subtitleFa: String,
  val swatchStart: Color,
  val swatchEnd: Color,
) {
  EMERALD_OCEAN(
    titleFa = "اقیانوس زمردی",
    subtitleFa = "فیروزه‌ای و آرامش‌بخش",
    swatchStart = Color(0xFF0D9488),
    swatchEnd = Color(0xFF06B6D4),
  ),
  VIOLET_AURORA(
    titleFa = "شفق بنفش",
    subtitleFa = "مدرن و کهکشانی",
    swatchStart = Color(0xFF7C3AED),
    swatchEnd = Color(0xFFEC4899),
  ),
  CORAL_SUNSET(
    titleFa = "غروب مرجانی",
    subtitleFa = "گرم و پرانرژی",
    swatchStart = Color(0xFFF97316),
    swatchEnd = Color(0xFFF43F5E),
  ),
  SAPPHIRE_SKY(
    titleFa = "آسمان یاقوتی",
    subtitleFa = "شفاف و حرفه‌ای",
    swatchStart = Color(0xFF2563EB),
    swatchEnd = Color(0xFF38BDF8),
  ),
  ROYAL_GOLD(
    titleFa = "طلای سلطنتی",
    subtitleFa = "لوکس و کلاسیک",
    swatchStart = Color(0xFFD97706),
    swatchEnd = Color(0xFFFBBF24),
  ),
  ROSE_QUARTZ(
    titleFa = "رز کریستالی",
    subtitleFa = "لطیف و درخشان",
    swatchStart = Color(0xFFDB2777),
    swatchEnd = Color(0xFFA855F7),
  ),
  OBSIDIAN_SKY(
    titleFa = "مشکی آسمانی",
    subtitleFa = "مشکی با حاشیه آبی آسمانی",
    swatchStart = Color(0xFF02060D),
    swatchEnd = Color(0xFF38BDF8),
  ),
}

@Immutable
data class GlassTokens(
  val isDark: Boolean,
  val theme: AppColorTheme,
  val backgroundTop: Color,
  val backgroundBottom: Color,
  val orbPrimary: Color,
  val orbSecondary: Color,
  val orbTertiary: Color,
  val glassFillTop: Color,
  val glassFillBottom: Color,
  val glassBorderStart: Color,
  val glassBorderEnd: Color,
  val glassStrongFill: Color,
  val primaryAccent: Color,
  val secondaryAccent: Color,
  val onGlassPrimary: Color,
  val onGlassSecondary: Color,
  val incomeColor: Color,
  val incomeSurface: Color,
  val expenseColor: Color,
  val expenseSurface: Color,
  val chartPalette: List<Color>,
)

fun buildGlassTokens(
  theme: AppColorTheme,
  isDark: Boolean,
  frost: GlassFrostLevel,
): GlassTokens {
  val fillAlpha = if (isDark) frost.surfaceAlphaDark else frost.surfaceAlphaLight
  val borderTopAlpha = if (isDark) 0.34f else 0.85f
  val borderBottomAlpha = if (isDark) 0.08f else 0.28f

  val (bgTop, bgBottom, orb1, orb2, orb3, accent1, accent2, chartColors) = when (theme) {
    AppColorTheme.EMERALD_OCEAN -> ThemePaletteSeed(
      darkBgTop = Color(0xFF041A21),
      darkBgBottom = Color(0xFF0A2A35),
      lightBgTop = Color(0xFFE0F7F4),
      lightBgBottom = Color(0xFFEFF6FF),
      orb1 = Color(0xFF14B8A6),
      orb2 = Color(0xFF06B6D4),
      orb3 = Color(0xFF6366F1),
      accent1 = Color(0xFF0D9488),
      accent2 = Color(0xFF06B6D4),
      charts = listOf(Color(0xFF14B8A6), Color(0xFF38BDF8), Color(0xFFF59E0B), Color(0xFFF43F5E), Color(0xFF8B5CF6), Color(0xFF10B981)),
    ).pick(isDark)

    AppColorTheme.VIOLET_AURORA -> ThemePaletteSeed(
      darkBgTop = Color(0xFF110A2B),
      darkBgBottom = Color(0xFF211245),
      lightBgTop = Color(0xFFF3E8FF),
      lightBgBottom = Color(0xFFFCE7F3),
      orb1 = Color(0xFF8B5CF6),
      orb2 = Color(0xFFEC4899),
      orb3 = Color(0xFF38BDF8),
      accent1 = Color(0xFF7C3AED),
      accent2 = Color(0xFFEC4899),
      charts = listOf(Color(0xFFA78BFA), Color(0xFFF472B6), Color(0xFF38BDF8), Color(0xFFFBBF24), Color(0xFF34D399), Color(0xFFFB7185)),
    ).pick(isDark)

    AppColorTheme.CORAL_SUNSET -> ThemePaletteSeed(
      darkBgTop = Color(0xFF220E14),
      darkBgBottom = Color(0xFF2E1712),
      lightBgTop = Color(0xFFFFEDE5),
      lightBgBottom = Color(0xFFFFF5E6),
      orb1 = Color(0xFFF97316),
      orb2 = Color(0xFFF43F5E),
      orb3 = Color(0xFFFBBF24),
      accent1 = Color(0xFFEA580C),
      accent2 = Color(0xFFF43F5E),
      charts = listOf(Color(0xFFF97316), Color(0xFFF43F5E), Color(0xFFFBBF24), Color(0xFF14B8A6), Color(0xFF8B5CF6), Color(0xFF38BDF8)),
    ).pick(isDark)

    AppColorTheme.SAPPHIRE_SKY -> ThemePaletteSeed(
      darkBgTop = Color(0xFF07142B),
      darkBgBottom = Color(0xFF0E2448),
      lightBgTop = Color(0xFFE0EEFF),
      lightBgBottom = Color(0xFFECF8FF),
      orb1 = Color(0xFF3B82F6),
      orb2 = Color(0xFF38BDF8),
      orb3 = Color(0xFF818CF8),
      accent1 = Color(0xFF2563EB),
      accent2 = Color(0xFF0EA5E9),
      charts = listOf(Color(0xFF3B82F6), Color(0xFF06B6D4), Color(0xFF6366F1), Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFF43F5E)),
    ).pick(isDark)

    AppColorTheme.ROYAL_GOLD -> ThemePaletteSeed(
      darkBgTop = Color(0xFF16130C),
      darkBgBottom = Color(0xFF241E12),
      lightBgTop = Color(0xFFFFF7E0),
      lightBgBottom = Color(0xFFF5F3EE),
      orb1 = Color(0xFFF59E0B),
      orb2 = Color(0xFFD97706),
      orb3 = Color(0xFF64748B),
      accent1 = Color(0xFFD97706),
      accent2 = Color(0xFFF59E0B),
      charts = listOf(Color(0xFFF59E0B), Color(0xFF10B981), Color(0xFF6366F1), Color(0xFFF43F5E), Color(0xFF38BDF8), Color(0xFFA855F7)),
    ).pick(isDark)

    AppColorTheme.ROSE_QUARTZ -> ThemePaletteSeed(
      darkBgTop = Color(0xFF1F0C1E),
      darkBgBottom = Color(0xFF2F1230),
      lightBgTop = Color(0xFFFFE4F0),
      lightBgBottom = Color(0xFFF5EBFF),
      orb1 = Color(0xFFEC4899),
      orb2 = Color(0xFFA855F7),
      orb3 = Color(0xFFFB7185),
      accent1 = Color(0xFFDB2777),
      accent2 = Color(0xFFA855F7),
      charts = listOf(Color(0xFFEC4899), Color(0xFFA855F7), Color(0xFFFB7185), Color(0xFF38BDF8), Color(0xFF34D399), Color(0xFFFBBF24)),
    ).pick(isDark)

    AppColorTheme.OBSIDIAN_SKY -> ThemePaletteSeed(
      darkBgTop = Color(0xFF000000),
      darkBgBottom = Color(0xFF030A14),
      lightBgTop = Color(0xFFF0F9FF),
      lightBgBottom = Color(0xFFE0F2FE),
      orb1 = Color(0xFF38BDF8),
      orb2 = Color(0xFF0EA5E9),
      orb3 = Color(0xFF0284C7),
      accent1 = Color(0xFF0284C7),
      accent2 = Color(0xFF38BDF8),
      charts = listOf(Color(0xFF38BDF8), Color(0xFF0EA5E9), Color(0xFF22D3EE), Color(0xFF34D399), Color(0xFFFBBF24), Color(0xFFFB7185)),
    ).pick(isDark)
  }

  val isObsidianSky = theme == AppColorTheme.OBSIDIAN_SKY
  val baseGlassColor = if (isObsidianSky && isDark) Color(0xFF0A121E) else Color.White

  val glassFillTop = if (isObsidianSky && isDark) {
    baseGlassColor.copy(alpha = (fillAlpha + 0.56f).coerceIn(0.68f, 0.90f))
  } else {
    baseGlassColor.copy(alpha = (fillAlpha + if (isDark) 0.08f else 0.14f).coerceAtMost(0.92f))
  }
  val glassFillBottom = if (isObsidianSky && isDark) {
    Color(0xFF02050A).copy(alpha = (fillAlpha + 0.60f).coerceIn(0.74f, 0.94f))
  } else {
    baseGlassColor.copy(alpha = (fillAlpha - 0.06f).coerceAtLeast(0.06f))
  }

  val glassBorderStart = if (isObsidianSky) {
    Color(0xFF38BDF8).copy(alpha = if (isDark) 0.92f else 0.78f)
  } else {
    Color.White.copy(alpha = borderTopAlpha)
  }
  val glassBorderEnd = if (isObsidianSky) {
    Color(0xFF0EA5E9).copy(alpha = if (isDark) 0.48f else 0.42f)
  } else {
    (if (isDark) accent2 else accent1).copy(alpha = borderBottomAlpha)
  }

  return GlassTokens(
    isDark = isDark,
    theme = theme,
    backgroundTop = bgTop,
    backgroundBottom = bgBottom,
    orbPrimary = orb1.copy(alpha = if (isObsidianSky && isDark) 0.16f else if (isDark) 0.42f else 0.34f),
    orbSecondary = orb2.copy(alpha = if (isObsidianSky && isDark) 0.11f else if (isDark) 0.34f else 0.28f),
    orbTertiary = orb3.copy(alpha = if (isObsidianSky && isDark) 0.08f else if (isDark) 0.26f else 0.20f),
    glassFillTop = glassFillTop,
    glassFillBottom = glassFillBottom,
    glassBorderStart = glassBorderStart,
    glassBorderEnd = glassBorderEnd,
    glassStrongFill = if (isObsidianSky && isDark) {
      Color(0xFF050A12).copy(alpha = 0.95f)
    } else if (isDark) {
      Color(0xFF141B2D).copy(alpha = 0.88f)
    } else {
      Color.White.copy(alpha = 0.90f)
    },
    primaryAccent = if (isDark) accent2 else accent1,
    secondaryAccent = if (isDark) accent1 else accent2,
    onGlassPrimary = if (isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
    onGlassSecondary = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
    incomeColor = if (isDark) IncomeEmeraldBright else IncomeEmeraldDeep,
    incomeSurface = IncomeEmerald.copy(alpha = if (isDark) 0.22f else 0.14f),
    expenseColor = if (isDark) ExpenseCoralBright else ExpenseCoralDeep,
    expenseSurface = ExpenseCoral.copy(alpha = if (isDark) 0.22f else 0.13f),
    chartPalette = chartColors,
  )
}

private data class ThemePaletteSeed(
  val darkBgTop: Color,
  val darkBgBottom: Color,
  val lightBgTop: Color,
  val lightBgBottom: Color,
  val orb1: Color,
  val orb2: Color,
  val orb3: Color,
  val accent1: Color,
  val accent2: Color,
  val charts: List<Color>,
) {
  fun pick(isDark: Boolean): PickedTheme = PickedTheme(
    bgTop = if (isDark) darkBgTop else lightBgTop,
    bgBottom = if (isDark) darkBgBottom else lightBgBottom,
    orb1 = orb1,
    orb2 = orb2,
    orb3 = orb3,
    accent1 = accent1,
    accent2 = accent2,
    charts = charts,
  )
}

private data class PickedTheme(
  val bgTop: Color,
  val bgBottom: Color,
  val orb1: Color,
  val orb2: Color,
  val orb3: Color,
  val accent1: Color,
  val accent2: Color,
  val charts: List<Color>,
)

val LocalGlassTokens = staticCompositionLocalOf {
  buildGlassTokens(AppColorTheme.EMERALD_OCEAN, isDark = true, frost = GlassFrostLevel.BALANCED)
}
