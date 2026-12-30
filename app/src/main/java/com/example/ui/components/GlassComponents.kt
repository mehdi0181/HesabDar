package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.DashboardTab
import com.example.ui.theme.AppColorTheme
import com.example.ui.theme.ExpenseCoral
import com.example.ui.theme.ExpenseCoralDeep
import com.example.ui.theme.IncomeEmerald
import com.example.ui.theme.IncomeEmeraldDeep
import com.example.ui.theme.LocalGlassTokens
import com.example.util.JalaliDate

@Composable
fun GlassAtmosphereBackground(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val bgTop by animateColorAsState(tokens.backgroundTop, spring(stiffness = Spring.StiffnessMediumLow), label = "bgTop")
  val bgBottom by animateColorAsState(tokens.backgroundBottom, spring(stiffness = Spring.StiffnessMediumLow), label = "bgBottom")
  val orb1 by animateColorAsState(tokens.orbPrimary, spring(stiffness = Spring.StiffnessMediumLow), label = "orb1")
  val orb2 by animateColorAsState(tokens.orbSecondary, spring(stiffness = Spring.StiffnessMediumLow), label = "orb2")
  val orb3 by animateColorAsState(tokens.orbTertiary, spring(stiffness = Spring.StiffnessMediumLow), label = "orb3")

  Box(
    modifier = modifier
      .fillMaxSize()
      .drawWithCache {
        val w = size.width
        val h = size.height
        val bgBrush = Brush.verticalGradient(colors = listOf(bgTop, bgBottom))
        val c1 = Offset(w * 0.15f, h * 0.12f)
        val r1 = w * 0.92f
        val brush1 = Brush.radialGradient(colors = listOf(orb1, Color.Transparent), center = c1, radius = r1)

        val c2 = Offset(w * 0.92f, h * 0.42f)
        val r2 = w * 0.85f
        val brush2 = Brush.radialGradient(colors = listOf(orb2, Color.Transparent), center = c2, radius = r2)

        val c3 = Offset(w * 0.25f, h * 0.88f)
        val r3 = w * 0.88f
        val brush3 = Brush.radialGradient(colors = listOf(orb3, Color.Transparent), center = c3, radius = r3)

        onDrawBehind {
          drawRect(brush = bgBrush)
          drawCircle(brush = brush1, radius = r1, center = c1)
          drawCircle(brush = brush2, radius = r2, center = c2)
          drawCircle(brush = brush3, radius = r3, center = c3)
        }
      },
    content = content,
  )
}

@Composable
fun GlassCard(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 24.dp,
  onClick: (() -> Unit)? = null,
  contentPadding: Dp = 16.dp,
  tintColor: Color? = null,
  content: @Composable BoxScope.() -> Unit,
) {
  val tokens = LocalGlassTokens.current
  val shape: Shape = RoundedCornerShape(cornerRadius)
  val topColor = tintColor?.copy(alpha = if (tokens.isDark) 0.26f else 0.20f) ?: tokens.glassFillTop
  val bottomColor = tintColor?.copy(alpha = if (tokens.isDark) 0.10f else 0.08f) ?: tokens.glassFillBottom

  val clickableModifier = if (onClick != null) {
    Modifier.clickable(
      interactionSource = remember { MutableInteractionSource() },
      indication = ripple(color = tokens.primaryAccent),
      onClick = onClick,
    )
  } else Modifier

  Box(
    modifier = modifier
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(topColor, bottomColor),
        ),
        shape = shape,
      )
      .border(
        width = if (tokens.theme == AppColorTheme.OBSIDIAN_SKY) 1.25.dp else 1.dp,
        brush = Brush.linearGradient(
          colors = listOf(tokens.glassBorderStart, tokens.glassBorderEnd),
        ),
        shape = shape,
      )
      .then(clickableModifier)
      .padding(contentPadding),
    content = content,
  )
}

@Composable
fun GlassTabBar(
  activeTab: DashboardTab,
  onSelectTab: (DashboardTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  val shape = RoundedCornerShape(20.dp)

  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(shape)
      .background(tokens.glassFillBottom, shape)
      .border(
        width = if (tokens.theme == AppColorTheme.OBSIDIAN_SKY) 1.25.dp else 1.dp,
        brush = Brush.linearGradient(listOf(tokens.glassBorderStart, tokens.glassBorderEnd)),
        shape = shape,
      )
      .padding(4.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    DashboardTab.entries.forEach { tab ->
      val selected = tab == activeTab
      val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(tokens.primaryAccent, tokens.secondaryAccent))
      } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
      }
      val textColor = when {
        selected && tokens.theme == AppColorTheme.OBSIDIAN_SKY && tokens.isDark -> Color(0xFF031018)
        selected -> Color.White
        else -> tokens.onGlassSecondary
      }

      Box(
        modifier = Modifier
          .weight(1f)
          .height(48.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(bgBrush, RoundedCornerShape(16.dp))
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = ripple(color = tokens.primaryAccent),
            onClick = { onSelectTab(tab) },
          )
          .testTag("tab_${tab.name.lowercase()}"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = tab.labelFa,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          color = textColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun MonthSwitcherPill(
  selectedMonth: JalaliDate,
  onPrevMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onTapMonth: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  val shape = RoundedCornerShape(50)

  Row(
    modifier = modifier
      .clip(shape)
      .background(
        Brush.verticalGradient(listOf(tokens.glassFillTop, tokens.glassFillBottom)),
        shape,
      )
      .border(
        width = if (tokens.theme == AppColorTheme.OBSIDIAN_SKY) 1.25.dp else 1.dp,
        brush = Brush.linearGradient(listOf(tokens.glassBorderStart, tokens.glassBorderEnd)),
        shape = shape,
      ),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    // In RTL, Right arrow points visually backward/start (previous month)
    IconButton(
      onClick = onPrevMonth,
      modifier = Modifier
        .testTag("prev_month_button")
        .semantics { contentDescription = "ماه قبل" },
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
        contentDescription = "ماه قبل",
        tint = tokens.onGlassPrimary,
        modifier = Modifier.size(22.dp),
      )
    }

    Box(
      modifier = Modifier
        .height(48.dp)
        .clip(RoundedCornerShape(16.dp))
        .clickable(onClick = onTapMonth)
        .padding(horizontal = 8.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = selectedMonth.formatMonthYear(),
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = tokens.onGlassPrimary,
        maxLines = 1,
      )
    }

    IconButton(
      onClick = onNextMonth,
      modifier = Modifier
        .testTag("next_month_button")
        .semantics { contentDescription = "ماه بعد" },
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = "ماه بعد",
        tint = tokens.onGlassPrimary,
        modifier = Modifier.size(22.dp),
      )
    }
  }
}

/**
 * Floating glassmorphic bottom dock with the two primary actions requested by the user:
 * Income (درآمد) and Expense (خرج).
 */
@Composable
fun GlassBottomActionBar(
  onIncomeClick: () -> Unit,
  onExpenseClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val tokens = LocalGlassTokens.current
  val dockShape = RoundedCornerShape(28.dp)

  Box(
    modifier = modifier
      .fillMaxWidth()
      .windowInsetsPadding(WindowInsets.navigationBars)
      .padding(horizontal = 16.dp, vertical = 12.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .shadow(
          elevation = if (tokens.isDark) 18.dp else 10.dp,
          shape = dockShape,
          ambientColor = tokens.primaryAccent.copy(alpha = 0.25f),
          spotColor = tokens.primaryAccent.copy(alpha = 0.28f),
        )
        .clip(dockShape)
        .background(
          Brush.verticalGradient(
            colors = listOf(
              when {
                tokens.theme == AppColorTheme.OBSIDIAN_SKY && tokens.isDark -> Color(0xFF050B14).copy(alpha = 0.92f)
                tokens.isDark -> Color(0xFF121C2E).copy(alpha = 0.78f)
                else -> Color.White.copy(alpha = 0.80f)
              },
              when {
                tokens.theme == AppColorTheme.OBSIDIAN_SKY && tokens.isDark -> Color(0xFF000000).copy(alpha = 0.96f)
                tokens.isDark -> Color(0xFF0A1220).copy(alpha = 0.88f)
                else -> Color.White.copy(alpha = 0.68f)
              },
            ),
          ),
          shape = dockShape,
        )
        .border(
          width = if (tokens.theme == AppColorTheme.OBSIDIAN_SKY) 1.25.dp else 1.dp,
          brush = Brush.linearGradient(listOf(tokens.glassBorderStart, tokens.glassBorderEnd)),
          shape = dockShape,
        )
        .padding(8.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Income Button (درآمد)
      Surface(
        onClick = onIncomeClick,
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        modifier = Modifier
          .weight(1f)
          .height(54.dp)
          .testTag("bottom_income_button")
          .clip(RoundedCornerShape(20.dp))
          .background(
            Brush.horizontalGradient(
              listOf(IncomeEmeraldDeep, IncomeEmerald),
            ),
          )
          .border(
            width = 1.dp,
            color = Color.White.copy(alpha = 0.35f),
            shape = RoundedCornerShape(20.dp),
          ),
      ) {
        Row(
          modifier = Modifier.fillMaxSize(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.ArrowUpward,
              contentDescription = "افزودن درآمد",
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
          Spacer(Modifier.width(8.dp))
          Text(
            text = "درآمد",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Spacer(Modifier.width(4.dp))
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.size(16.dp),
          )
        }
      }

      // Expense Button (خرج)
      Surface(
        onClick = onExpenseClick,
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        modifier = Modifier
          .weight(1f)
          .height(54.dp)
          .testTag("bottom_expense_button")
          .clip(RoundedCornerShape(20.dp))
          .background(
            Brush.horizontalGradient(
              listOf(ExpenseCoralDeep, ExpenseCoral),
            ),
          )
          .border(
            width = 1.dp,
            color = Color.White.copy(alpha = 0.35f),
            shape = RoundedCornerShape(20.dp),
          ),
      ) {
        Row(
          modifier = Modifier.fillMaxSize(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Box(
            modifier = Modifier
              .size(28.dp)
              .clip(CircleShape)
              .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.ArrowDownward,
              contentDescription = "افزودن خرج",
              tint = Color.White,
              modifier = Modifier.size(18.dp),
            )
          }
          Spacer(Modifier.width(8.dp))
          Text(
            text = "خرج",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Spacer(Modifier.width(4.dp))
          Icon(
            imageVector = Icons.Rounded.Remove,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.size(16.dp),
          )
        }
      }
    }
  }
}
