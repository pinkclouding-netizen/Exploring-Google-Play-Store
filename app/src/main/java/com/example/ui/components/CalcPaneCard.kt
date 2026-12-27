package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calc.CalcErrorKind
import com.example.calc.CalcPaneState
import com.example.calc.EvalResult
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MultiCalcTheme

@Composable
fun CalcPaneCard(
  pane: CalcPaneState,
  isSelected: Boolean,
  isSynced: Boolean,
  isCompactHeight: Boolean,
  onSelect: () -> Unit,
  onClear: () -> Unit,
  onCopy: () -> Unit,
  onRename: () -> Unit,
  onOpenHistory: () -> Unit,
  modifier: Modifier = Modifier,
  isNarrowGrid: Boolean = false,
  embeddedKeypad: (@Composable () -> Unit)? = null,
) {
  val colors = MultiCalcTheme.colors
  val lane = colors.laneFor(pane.index)
  val highlighted = isSelected || isSynced

  val borderColor by animateColorAsState(
    targetValue =
      when {
        isSynced -> colors.equalsFill.copy(alpha = 0.72f)
        isSelected -> lane.accent
        else -> colors.divider
      },
    label = "pane_border",
  )
  val borderWidth by animateDpAsState(
    targetValue = if (highlighted) 2.dp else 1.dp,
    label = "pane_border_width",
  )
  val cardColor by animateColorAsState(
    targetValue =
      when {
        isSynced -> colors.equalsSoft.copy(alpha = if (colors.isDark) 0.34f else 0.28f)
        isSelected -> lane.wash.copy(alpha = if (colors.isDark) 0.50f else 0.46f)
        else -> MaterialTheme.colorScheme.surface
      },
    label = "pane_bg",
  )

  val exprScrollState = rememberScrollState()
  LaunchedEffect(pane.displayExpression) {
    exprScrollState.animateScrollTo(exprScrollState.maxValue)
  }

  val selectCd = stringResource(R.string.pane_select_cd, pane.label)
  val hasResult = pane.numericValue != null
  val resultText = pane.primaryValueText
  val resultFontSize =
    when {
      isNarrowGrid ->
        when {
          resultText.length > 11 -> 18.sp
          resultText.length > 8 -> 21.sp
          else -> 26.sp
        }
      isCompactHeight ->
        when {
          resultText.length > 14 -> 20.sp
          resultText.length > 10 -> 24.sp
          else -> 30.sp
        }
      else ->
        when {
          resultText.length > 14 -> 24.sp
          resultText.length > 10 -> 30.sp
          else -> 40.sp
        }
    }

  val startPad = if (isNarrowGrid) 10.dp else 14.dp
  val endPad = if (isNarrowGrid) 4.dp else 6.dp
  val readoutEndPad = if (isNarrowGrid) 8.dp else 12.dp

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(20.dp))
        .clickable(role = Role.Button, onClick = onSelect)
        .semantics { contentDescription = selectCd }
        .testTag("calc_pane_${pane.code.lowercase()}"),
    shape = RoundedCornerShape(20.dp),
    color = cardColor,
    border = BorderStroke(borderWidth, borderColor),
    tonalElevation = if (highlighted) 1.dp else 0.dp,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .then(if (embeddedKeypad == null) Modifier.fillMaxHeight() else Modifier)
          .padding(start = startPad, end = endPad, top = 2.dp, bottom = 10.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Minimal header: lane badge + editable label + optional clear button
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier =
            Modifier
              .weight(1f)
              .minimumInteractiveComponentSize()
              .clip(RoundedCornerShape(10.dp))
              .clickable(onClick = onRename)
              .padding(end = 4.dp)
              .semantics { contentDescription = "Rename ${pane.label}" }
              .testTag("pane_rename_${pane.code.lowercase()}"),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier =
              Modifier
                .size(22.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(if (isSynced) colors.equalsFill else lane.accent),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = pane.code,
              color = if (isSynced) Color.White else lane.onAccent,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          Spacer(Modifier.width(7.dp))
          Text(
            text = pane.label,
            style = MaterialTheme.typography.titleSmall,
            color = if (highlighted) colors.ink else colors.inkMuted,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
          if (!isNarrowGrid && pane.history.isNotEmpty()) {
            IconButton(
              onClick = onOpenHistory,
              modifier = Modifier.testTag("pane_history_${pane.code.lowercase()}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = stringResource(R.string.pane_history_cd, pane.label),
                tint = colors.inkMuted,
                modifier = Modifier.size(18.dp),
              )
            }
          }
          if (pane.hasContent) {
            IconButton(
              onClick = onClear,
              modifier = Modifier.testTag("pane_clear_${pane.code.lowercase()}"),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.pane_clear_cd, pane.label),
                tint = colors.inkMuted,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      // Clean right-aligned readout (tap result to copy)
      val errorState = pane.result as? EvalResult.Error
      val expressionLabel =
        when {
          errorState != null ->
            stringResource(
              when (errorState.kind) {
                CalcErrorKind.DIVIDE_BY_ZERO -> R.string.pane_error_div_zero
                CalcErrorKind.INVALID -> R.string.pane_error_invalid
              },
            )
          pane.justEvaluated && pane.history.isNotEmpty() ->
            "${pane.history.first().formattedExpression} ="
          pane.expression.isNotEmpty() -> pane.displayExpression
          else -> " "
        }

      if (embeddedKeypad == null) {
        androidx.compose.foundation.layout.BoxWithConstraints(
          modifier = Modifier.fillMaxWidth().padding(end = readoutEndPad),
        ) {
          val readoutMaxHeight = maxHeight
          val heightBoost =
            when {
              readoutMaxHeight >= 150.dp -> 10f
              readoutMaxHeight >= 110.dp -> 5f
              readoutMaxHeight >= 75.dp -> 1f
              else -> -3f
            }
          val adaptiveResultSp = (resultFontSize.value + heightBoost).coerceIn(17f, 48f).sp
          val adaptiveExprSp =
            (if (isNarrowGrid) 12f else if (isCompactHeight) 14f else 16f)
              .let { base -> (base + (heightBoost * 0.2f)).coerceIn(11f, 18f) }
              .sp

          Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End,
          ) {
            Box(
              modifier = Modifier.fillMaxWidth().horizontalScroll(exprScrollState),
              contentAlignment = Alignment.CenterEnd,
            ) {
              Text(
                text = expressionLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = adaptiveExprSp,
                color = if (pane.isError) colors.equalsFill else colors.inkMuted,
                maxLines = 1,
                textAlign = TextAlign.End,
              )
            }

            Spacer(Modifier.height(if (readoutMaxHeight < 64.dp) 0.dp else 2.dp))

            Text(
              text = resultText,
              fontFamily = JetBrainsMonoFontFamily,
              fontWeight = FontWeight.SemiBold,
              fontSize = adaptiveResultSp,
              lineHeight = (adaptiveResultSp.value + 4f).sp,
              letterSpacing = (-0.8).sp,
              color =
                when {
                  pane.isError -> colors.equalsFill
                  pane.expression.isEmpty() -> colors.inkSubtle
                  else -> if (highlighted) colors.ink else colors.inkMuted
                },
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              textAlign = TextAlign.End,
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(enabled = hasResult, onClick = onCopy)
                  .testTag("pane_result_${pane.code.lowercase()}"),
            )
          }
        }
      } else {
        Column(
          modifier = Modifier.fillMaxWidth().padding(end = readoutEndPad),
          horizontalAlignment = Alignment.End,
        ) {
          Box(
            modifier = Modifier.fillMaxWidth().horizontalScroll(exprScrollState),
            contentAlignment = Alignment.CenterEnd,
          ) {
            Text(
              text = expressionLabel,
              fontFamily = JetBrainsMonoFontFamily,
              fontSize = if (isNarrowGrid) 12.sp else if (isCompactHeight) 14.sp else 16.sp,
              color = if (pane.isError) colors.equalsFill else colors.inkMuted,
              maxLines = 1,
              textAlign = TextAlign.End,
            )
          }

          Spacer(Modifier.height(if (isCompactHeight || isNarrowGrid) 1.dp else 4.dp))

          Text(
            text = resultText,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = resultFontSize,
            lineHeight = (resultFontSize.value + 4).sp,
            letterSpacing = (-0.8).sp,
            color =
              when {
                pane.isError -> colors.equalsFill
                pane.expression.isEmpty() -> colors.inkSubtle
                else -> if (highlighted) colors.ink else colors.inkMuted
              },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.End,
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable(enabled = hasResult, onClick = onCopy)
                .testTag("pane_result_${pane.code.lowercase()}"),
          )
        }
      }

      if (embeddedKeypad != null) {
        Spacer(Modifier.height(8.dp))
        Box(modifier = Modifier.fillMaxWidth().padding(end = 6.dp)) {
          embeddedKeypad()
        }
      }
    }
  }
}
