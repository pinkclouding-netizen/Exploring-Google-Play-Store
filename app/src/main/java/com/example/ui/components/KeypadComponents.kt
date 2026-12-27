package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calc.CalcKey
import com.example.calc.CalcPaneState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MultiCalcTheme

enum class KeyVisualStyle {
  DIGIT,
  UTILITY,
  OPERATOR,
  EQUALS,
  CLEAR,
}

@Composable
fun TactileCalcButton(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  style: KeyVisualStyle = KeyVisualStyle.DIGIT,
  accentColor: Color? = null,
  fontSize: TextUnit = 20.sp,
  cornerRadius: Dp = 16.dp,
  isBackspace: Boolean = false,
  accessibilityLabel: String = label,
  testTag: String,
) {
  val colors = MultiCalcTheme.colors
  val haptics = LocalHapticFeedback.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val scale by animateFloatAsState(
    targetValue = if (isPressed) 0.93f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessHigh, dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "key_scale",
  )

  val containerColor =
    when (style) {
      KeyVisualStyle.DIGIT -> colors.keyDigit
      KeyVisualStyle.UTILITY -> colors.keyUtility
      KeyVisualStyle.OPERATOR -> colors.keyOperator
      KeyVisualStyle.EQUALS -> accentColor ?: colors.equalsFill
      KeyVisualStyle.CLEAR -> colors.equalsSoft
    }

  val contentColor =
    when (style) {
      KeyVisualStyle.DIGIT -> colors.ink
      KeyVisualStyle.UTILITY -> colors.ink
      KeyVisualStyle.OPERATOR -> colors.ink
      KeyVisualStyle.EQUALS -> Color.White
      KeyVisualStyle.CLEAR -> colors.equalsFill
    }

  val borderColor =
    when {
      style == KeyVisualStyle.DIGIT && !colors.isDark -> colors.divider
      style == KeyVisualStyle.CLEAR -> colors.equalsFill.copy(alpha = 0.25f)
      style == KeyVisualStyle.EQUALS -> Color.Transparent
      else -> Color.Transparent
    }

  val shape = RoundedCornerShape(cornerRadius)

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(shape)
        .background(containerColor)
        .border(width = if (borderColor == Color.Transparent) 0.dp else 1.dp, color = borderColor, shape = shape)
        .clickable(
          interactionSource = interactionSource,
          indication = ripple(bounded = true),
          role = Role.Button,
          onClick = {
            val feedback =
              if (style == KeyVisualStyle.EQUALS || style == KeyVisualStyle.CLEAR) {
                HapticFeedbackType.LongPress
              } else {
                HapticFeedbackType.TextHandleMove
              }
            haptics.performHapticFeedback(feedback)
            onClick()
          },
        )
        .semantics { contentDescription = accessibilityLabel }
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    if (isBackspace) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.Backspace,
        contentDescription = null,
        tint = contentColor,
        modifier = Modifier.size(20.dp),
      )
    } else {
      Text(
        text = label,
        color = contentColor,
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight =
          when (style) {
            KeyVisualStyle.EQUALS, KeyVisualStyle.OPERATOR, KeyVisualStyle.CLEAR -> FontWeight.SemiBold
            else -> FontWeight.Medium
          },
        fontSize = fontSize,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun SharedCalcKeypad(
  activePane: CalcPaneState,
  visibleCount: Int,
  syncAll: Boolean,
  onToggleSyncAll: () -> Unit,
  onKey: (CalcKey) -> Unit,
  modifier: Modifier = Modifier,
  fillHeight: Boolean = false,
  topHandle: (@Composable () -> Unit)? = null,
) {
  val colors = MultiCalcTheme.colors
  val activeLane = colors.laneFor(activePane.index)
  val equalsAccent by animateColorAsState(
    targetValue = if (syncAll) colors.equalsFill else activeLane.accent,
    label = "equals_accent",
  )

  val syncContainer by animateColorAsState(
    targetValue = if (syncAll) colors.equalsFill else colors.keyUtility,
    label = "sync_bg",
  )
  val syncContent by animateColorAsState(
    targetValue = if (syncAll) Color.White else colors.ink,
    label = "sync_fg",
  )

  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    color = if (colors.isDark) colors.surfaceElevated else colors.canvas,
    tonalElevation = 0.dp,
    shadowElevation = if (topHandle != null) 4.dp else 0.dp,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .then(if (fillHeight) Modifier.fillMaxHeight() else Modifier)
          .padding(
            start = 12.dp,
            end = 12.dp,
            top = if (topHandle != null) 0.dp else 10.dp,
            bottom = 10.dp,
          ),
      verticalArrangement = Arrangement.spacedBy(if (topHandle != null) 4.dp else 8.dp),
    ) {
      topHandle?.invoke()

      // Target bar + Sync All toggle
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          if (syncAll) {
            repeat(visibleCount) { idx ->
              Box(
                modifier =
                  Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(colors.laneFor(idx).accent),
              )
              if (idx < visibleCount - 1) Spacer(Modifier.width(4.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(
              text = stringResource(R.string.keypad_target_all, visibleCount),
              style = MaterialTheme.typography.labelLarge,
              color = colors.equalsFill,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          } else {
            Box(
              modifier =
                Modifier
                  .size(10.dp)
                  .clip(CircleShape)
                  .background(activeLane.accent),
            )
            Spacer(Modifier.width(8.dp))
            Text(
              text = "${stringResource(R.string.keypad_target_prefix)} ${activePane.label}",
              style = MaterialTheme.typography.labelLarge,
              color = colors.inkMuted,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        if (visibleCount >= 2) {
          val syncCd = stringResource(R.string.sync_all_cd)
          Row(
            modifier =
              Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(999.dp))
                .background(syncContainer)
                .clickable(role = Role.Switch, onClick = onToggleSyncAll)
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .semantics { contentDescription = syncCd }
                .testTag("sync_all_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Sync,
              contentDescription = null,
              tint = syncContent,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text =
                if (syncAll) {
                  stringResource(R.string.sync_all_label)
                } else {
                  stringResource(R.string.sync_all_off_label)
                },
              style = MaterialTheme.typography.labelMedium,
              color = syncContent,
            )
          }
        }
      }

      if (fillHeight) {
        androidx.compose.foundation.layout.BoxWithConstraints(
          modifier = Modifier.fillMaxWidth().weight(1f),
        ) {
          val rowApprox = (maxHeight / 5f)
          val dynamicFont =
            when {
              rowApprox >= 78.dp -> 26.sp
              rowApprox >= 66.dp -> 23.sp
              rowApprox >= 56.dp -> 20.sp
              else -> 18.sp
            }
          val dynamicGap = if (rowApprox >= 64.dp) 8.dp else 6.dp
          val dynamicRadius = if (rowApprox >= 68.dp) 18.dp else 14.dp

          CalcKeypadGrid(
            onKey = onKey,
            equalsAccent = equalsAccent,
            keyHeight = 48.dp,
            gap = dynamicGap,
            fontSize = dynamicFont,
            cornerRadius = dynamicRadius,
            tagPrefix = "shared_key",
            fillHeight = true,
            modifier = Modifier.fillMaxWidth().fillMaxHeight(),
          )
        }
      } else {
        CalcKeypadGrid(
          onKey = onKey,
          equalsAccent = equalsAccent,
          keyHeight = 56.dp,
          gap = 8.dp,
          fontSize = 21.sp,
          cornerRadius = 16.dp,
          tagPrefix = "shared_key",
        )
      }
    }
  }
}

@Composable
fun CalcKeypadGrid(
  onKey: (CalcKey) -> Unit,
  equalsAccent: Color,
  keyHeight: Dp,
  gap: Dp,
  fontSize: TextUnit,
  cornerRadius: Dp,
  tagPrefix: String,
  modifier: Modifier = Modifier,
  fillHeight: Boolean = false,
) {
  val rowModifier =
    if (fillHeight) {
      Modifier.fillMaxWidth().weightOrNull()
    } else {
      Modifier.fillMaxWidth().height(keyHeight)
    }

  val keyClearCd = stringResource(R.string.key_clear)
  val keyNegateCd = stringResource(R.string.key_negate)
  val keyPercentCd = stringResource(R.string.key_percent)
  val keyDivideCd = stringResource(R.string.key_divide)
  val keyMultiplyCd = stringResource(R.string.key_multiply)
  val keySubtractCd = stringResource(R.string.key_subtract)
  val keyAddCd = stringResource(R.string.key_add)
  val keyEqualsCd = stringResource(R.string.key_equals)
  val keyBackspaceCd = stringResource(R.string.key_backspace)
  val keyDecimalCd = stringResource(R.string.key_decimal)

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
    val eachRowMod = if (fillHeight) Modifier.fillMaxWidth().weight(1f) else rowModifier
    val btnFill = if (fillHeight) Modifier.weight(1f).fillMaxHeight() else Modifier.weight(1f).height(keyHeight)

    val opFontSize = (fontSize.value + 2f).sp

    Row(modifier = eachRowMod, horizontalArrangement = Arrangement.spacedBy(gap)) {
      TactileCalcButton("C", { onKey(CalcKey.Clear) }, btnFill, KeyVisualStyle.CLEAR, fontSize = fontSize, cornerRadius = cornerRadius, accessibilityLabel = keyClearCd, testTag = "${tagPrefix}_clear")
      TactileCalcButton("±", { onKey(CalcKey.Negate) }, btnFill, KeyVisualStyle.UTILITY, fontSize = fontSize, cornerRadius = cornerRadius, accessibilityLabel = keyNegateCd, testTag = "${tagPrefix}_negate")
      TactileCalcButton("%", { onKey(CalcKey.Percent) }, btnFill, KeyVisualStyle.UTILITY, fontSize = fontSize, cornerRadius = cornerRadius, accessibilityLabel = keyPercentCd, testTag = "${tagPrefix}_percent")
      TactileCalcButton("÷", { onKey(CalcKey.Operator('÷')) }, btnFill, KeyVisualStyle.OPERATOR, fontSize = opFontSize, cornerRadius = cornerRadius, accessibilityLabel = keyDivideCd, testTag = "${tagPrefix}_divide")
    }
    Row(modifier = eachRowMod, horizontalArrangement = Arrangement.spacedBy(gap)) {
      TactileCalcButton("7", { onKey(CalcKey.Digit('7')) }, btnFill, KeyVisualStyle.DIGIT, fontSize = fontSize, cornerRadius = cornerRadius, testTag = "${tagPrefix}_7")
      TactileCalcButton("8", { onKey(CalcKey.Digit('8')) }, btnFill, KeyVisualStyle.DIGIT, fontSize = fontSize, cornerRadius = cornerRadius, testTag = "${tagPrefix}_8")
      TactileCalcButton("9", { onKey(CalcKey.Digit('9')) }, btnFill, KeyVisualStyle.DIGIT, fontSize = fontSize, cornerRadius = cornerRadius, testTag = "${tagPrefix}_9")
      TactileCalcButton("×", { onKey(CalcKey.Operator('×')) }, btnFill, KeyVisualStyle.OPERATOR, fontSize = opFontSize, cornerRadius = cornerRadius, accessibilityLabel = keyMultiplyCd, testTag = "${tagPrefix}_multiply")
    }
    Row(modifier = eachRowMod, horizontalArrangement = Arrangement.spacedBy(gap)) {
      TactileCalcButton("4", { onKey(CalcKey.Digit('4')) }, btnFill, KeyVisualStyle.DIGIT, fontSize = fontSize, cornerRadius = cornerRadius, testTag = "${tagPrefix}_4")
      TactileCalcButton("5", { onKey(CalcKey.Digit('5')) }, btnFill, KeyVisualStyle.DIGIT, fontSize = fontSize, cornerRadius = cornerRadius, testTag = "${tagPrefix}_5")
      TactileCalcButton("6", { onKey(CalcKey.Digit('6')) }, btnFill, KeyVisualStyle.DIGIT, fontSize = fontSize, cornerRadius = cornerRadius, testTag = "${tagPrefix}_6")
      TactileCalcButton("−", { onKey(CalcKey.Operator('−')) }, btnFill, KeyVisualStyle.OPERATOR, fontSize = opFontSize, cornerRadius = cornerRadius, accessibilityLabel = keySubtractCd, testTag = "${tagPrefix}_subtract")
    }
    Row(modifier = eachRowMod, horizontalArrangement = Arrangement.spacedBy(gap)) {
      TactileCalcButton("1", { onKey(CalcKey.Digit('1')) }, btnFill, KeyVisualStyle.DIGIT, fontSize = fontSize, cornerRadius = cornerRadius, testTag = "${tagPrefix}_1")
      TactileCalcButton("2", { onKey(CalcKey.Digit('2')) }, btnFill, KeyVisualStyle.DIGIT, fontSize = fontSize, cornerRadius = cornerRadius, testTag = "${tagPrefix}_2")
      TactileCalcButton("3", { onKey(CalcKey.Digit('3')) }, btnFill, KeyVisualStyle.DIGIT, fontSize = fontSize, cornerRadius = cornerRadius, testTag = "${tagPrefix}_3")
      TactileCalcButton("+", { onKey(CalcKey.Operator('+')) }, btnFill, KeyVisualStyle.OPERATOR, fontSize = opFontSize, cornerRadius = cornerRadius, accessibilityLabel = keyAddCd, testTag = "${tagPrefix}_add")
    }
    Row(modifier = eachRowMod, horizontalArrangement = Arrangement.spacedBy(gap)) {
      TactileCalcButton("0", { onKey(CalcKey.Digit('0')) }, btnFill, KeyVisualStyle.DIGIT, fontSize = fontSize, cornerRadius = cornerRadius, testTag = "${tagPrefix}_0")
      TactileCalcButton(".", { onKey(CalcKey.Decimal) }, btnFill, KeyVisualStyle.DIGIT, fontSize = opFontSize, cornerRadius = cornerRadius, accessibilityLabel = keyDecimalCd, testTag = "${tagPrefix}_decimal")
      TactileCalcButton("", { onKey(CalcKey.Backspace) }, btnFill, KeyVisualStyle.UTILITY, cornerRadius = cornerRadius, isBackspace = true, accessibilityLabel = keyBackspaceCd, testTag = "${tagPrefix}_backspace")
      TactileCalcButton("=", { onKey(CalcKey.Equals) }, btnFill, KeyVisualStyle.EQUALS, accentColor = equalsAccent, fontSize = opFontSize, cornerRadius = cornerRadius, accessibilityLabel = keyEqualsCd, testTag = "${tagPrefix}_equals")
    }
  }
}

private fun Modifier.weightOrNull(): Modifier = this
