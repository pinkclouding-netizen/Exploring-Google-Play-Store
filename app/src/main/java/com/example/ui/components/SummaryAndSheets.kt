package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.calc.CalcPaneState
import com.example.calc.HistoryEntry
import com.example.calc.SummaryMetric
import com.example.calc.SummaryStats
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MultiCalcTheme
import java.math.BigDecimal

@Composable
fun CombinedSummaryBar(
  stats: SummaryStats?,
  metric: SummaryMetric,
  onCycleMetric: () -> Unit,
  onOpenSheet: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MultiCalcTheme.colors
  val activeMetricLabel =
    when (metric) {
      SummaryMetric.SUM -> stringResource(R.string.summary_bar_sum)
      SummaryMetric.AVG -> stringResource(R.string.summary_bar_avg)
      SummaryMetric.DIFF -> stringResource(R.string.summary_bar_diff)
    }
  val activeValue =
    when {
      stats == null -> "—"
      metric == SummaryMetric.SUM -> stats.sumFormatted
      metric == SummaryMetric.AVG -> stats.avgFormatted
      else -> stats.diffABFormatted ?: "—"
    }

  val barCd = stringResource(R.string.summary_bar_cd)
  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .clip(RoundedCornerShape(14.dp))
        .clickable(enabled = stats != null, role = Role.Button, onClick = onOpenSheet)
        .semantics { contentDescription = barCd }
        .testTag("summary_bar"),
    shape = RoundedCornerShape(14.dp),
    color = if (colors.isDark) colors.surfaceElevated else MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, colors.divider),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
          Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.keyUtility)
            .clickable(onClick = onCycleMetric)
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag("summary_metric_cycle"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Functions,
          contentDescription = null,
          tint = colors.ink,
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(4.dp))
        Text(
          text = activeMetricLabel,
          style = MaterialTheme.typography.labelMedium,
          color = colors.ink,
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = activeValue,
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 18.sp,
          color = if (stats != null) colors.ink else colors.inkSubtle,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.testTag("summary_bar_value"),
        )
        if (stats != null) {
          Icon(
            imageVector = Icons.Rounded.KeyboardArrowUp,
            contentDescription = null,
            tint = colors.inkMuted,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CombinedReadoutSheet(
  stats: SummaryStats,
  activePaneLabel: String,
  onCopy: (BigDecimal) -> Unit,
  onInsert: (BigDecimal) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MultiCalcTheme.colors
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column {
        Text(
          text = stringResource(R.string.summary_sheet_title),
          style = MaterialTheme.typography.headlineSmall,
          color = colors.ink,
        )
        Text(
          text = stringResource(R.string.summary_sheet_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.inkMuted,
        )
      }

      SummaryMetricRow(
        label = stringResource(R.string.summary_total),
        formatted = stats.sumFormatted,
        onCopy = { onCopy(stats.sum) },
        onInsert = { onInsert(stats.sum) },
        insertLabel = activePaneLabel,
        testTag = "summary_row_sum",
      )
      SummaryMetricRow(
        label = stringResource(R.string.summary_average),
        formatted = stats.avgFormatted,
        onCopy = { onCopy(stats.avg) },
        onInsert = { onInsert(stats.avg) },
        insertLabel = activePaneLabel,
        testTag = "summary_row_avg",
      )
      stats.diffAB?.let { diff ->
        SummaryMetricRow(
          label = stringResource(R.string.summary_diff_ab),
          formatted = stats.diffABFormatted ?: "",
          onCopy = { onCopy(diff) },
          onInsert = { onInsert(diff) },
          insertLabel = activePaneLabel,
          testTag = "summary_row_diff",
        )
      }
      stats.range?.let { range ->
        SummaryMetricRow(
          label = stringResource(R.string.summary_spread),
          formatted = stats.rangeFormatted ?: "",
          onCopy = { onCopy(range) },
          onInsert = { onInsert(range) },
          insertLabel = activePaneLabel,
          testTag = "summary_row_range",
        )
      }

      Spacer(Modifier.height(12.dp))
    }
  }
}

@Composable
private fun SummaryMetricRow(
  label: String,
  formatted: String,
  onCopy: () -> Unit,
  onInsert: () -> Unit,
  insertLabel: String,
  testTag: String,
) {
  val colors = MultiCalcTheme.colors
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = colors.surfaceElevated,
    border = BorderStroke(1.dp, colors.divider),
    modifier = Modifier.fillMaxWidth().testTag(testTag),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = colors.inkMuted,
        )
        Text(
          text = formatted,
          fontFamily = JetBrainsMonoFontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 22.sp,
          color = colors.ink,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onCopy) {
          Icon(
            imageVector = Icons.Rounded.ContentCopy,
            contentDescription = "${stringResource(R.string.summary_copy)} $label",
            tint = colors.inkMuted,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(onClick = onInsert) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "${stringResource(R.string.summary_insert_active)} $insertLabel",
            tint = colors.equalsFill,
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistorySheet(
  panes: List<CalcPaneState>,
  selectedPaneIndex: Int?,
  entries: List<HistoryEntry>,
  onSelectFilter: (Int?) -> Unit,
  onReuseEntry: (HistoryEntry) -> Unit,
  onDeleteEntry: (HistoryEntry) -> Unit,
  onRequestClear: () -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MultiCalcTheme.colors
  val timeFormat = remember { java.text.SimpleDateFormat("h:mm a", java.util.Locale.getDefault()) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = stringResource(R.string.history_global_title),
          style = MaterialTheme.typography.headlineSmall,
          color = colors.ink,
        )

        if (entries.isNotEmpty()) {
          TextButton(
            onClick = onRequestClear,
            colors = ButtonDefaults.textButtonColors(contentColor = colors.equalsFill),
            modifier = Modifier.testTag("history_clear_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteOutline,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              if (selectedPaneIndex == null) {
                stringResource(R.string.history_clear_all)
              } else {
                stringResource(R.string.history_clear)
              },
            )
          }
        }
      }

      Spacer(Modifier.height(8.dp))

      // Color-coded filter chips: All | A | B | C | D
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        HistoryFilterPill(
          label = stringResource(R.string.history_filter_all),
          selected = selectedPaneIndex == null,
          accent = colors.ink,
          wash = colors.keyUtility,
          onAccent = colors.canvas,
          onClick = { onSelectFilter(null) },
          testTag = "history_filter_all",
        )
        panes.forEach { pane ->
          val lane = colors.laneFor(pane.index)
          HistoryFilterPill(
            label = pane.code,
            selected = selectedPaneIndex == pane.index,
            accent = lane.accent,
            wash = lane.wash,
            onAccent = lane.onAccent,
            onClick = { onSelectFilter(pane.index) },
            testTag = "history_filter_${pane.code.lowercase()}",
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      if (entries.isEmpty()) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.History,
            contentDescription = null,
            tint = colors.inkSubtle,
            modifier = Modifier.size(40.dp),
          )
          Text(
            text = stringResource(R.string.history_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
          )
          Text(
            text = stringResource(R.string.history_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.inkMuted,
          )
        }
      } else {
        Text(
          text = stringResource(R.string.history_tap_to_use),
          style = MaterialTheme.typography.bodyMedium,
          color = colors.inkMuted,
        )
        Spacer(Modifier.height(10.dp))
        LazyColumn(
          modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(entries, key = { it.id }) { entry ->
            val pane = panes.getOrNull(entry.paneIndex)
            val lane = colors.laneFor(entry.paneIndex)
            val timeText = remember(entry.timestampMillis) {
              timeFormat.format(java.util.Date(entry.timestampMillis))
            }

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = colors.surfaceElevated,
              border = BorderStroke(1.dp, colors.divider),
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(14.dp))
                  .clickable { onReuseEntry(entry) }
                  .testTag("history_item_${entry.id}"),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Box(
                      modifier =
                        Modifier
                          .size(20.dp)
                          .clip(RoundedCornerShape(6.dp))
                          .background(lane.accent),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = pane?.code ?: "?",
                        color = lane.onAccent,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                    Text(
                      text = pane?.label ?: "",
                      style = MaterialTheme.typography.labelMedium,
                      color = colors.inkMuted,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                      text = "· $timeText",
                      style = MaterialTheme.typography.labelSmall,
                      color = colors.inkSubtle,
                      maxLines = 1,
                    )
                  }
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = entry.formattedExpression,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 14.sp,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "= ${entry.resultFormatted}",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                IconButton(
                  onClick = { onDeleteEntry(entry) },
                  modifier = Modifier.testTag("history_delete_${entry.id}"),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.history_delete_entry_cd, entry.formattedExpression),
                    tint = colors.inkMuted,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }
        }
      }
      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun HistoryFilterPill(
  label: String,
  selected: Boolean,
  accent: androidx.compose.ui.graphics.Color,
  wash: androidx.compose.ui.graphics.Color,
  onAccent: androidx.compose.ui.graphics.Color,
  onClick: () -> Unit,
  testTag: String,
) {
  Surface(
    modifier =
      Modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(999.dp))
        .clickable(role = Role.RadioButton, onClick = onClick)
        .testTag(testTag),
    shape = RoundedCornerShape(999.dp),
    color = if (selected) accent else wash,
    border = BorderStroke(if (selected) 0.dp else 1.dp, accent.copy(alpha = 0.35f)),
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = if (selected) onAccent else accent,
      )
    }
  }
}

@Composable
fun ClearHistoryConfirmDialog(
  paneLabel: String?,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.history_clear_confirm_title)) },
    text = {
      Text(
        if (paneLabel == null) {
          stringResource(R.string.history_clear_confirm_all)
        } else {
          stringResource(R.string.history_clear_confirm_pane, paneLabel)
        },
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = MultiCalcTheme.colors.equalsFill),
        modifier = Modifier.testTag("history_clear_confirm_button"),
      ) {
        Text(stringResource(R.string.history_clear_confirm_button))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.rename_dialog_cancel))
      }
    },
  )
}

@Composable
fun RenamePaneDialog(
  pane: CalcPaneState,
  onSave: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var text by remember(pane.index, pane.label) {
    mutableStateOf(if (pane.isCustomLabel) pane.label else "")
  }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.rename_dialog_title, pane.code)) },
    text = {
      OutlinedTextField(
        value = text,
        onValueChange = { if (it.length <= 18) text = it },
        label = { Text(stringResource(R.string.rename_dialog_label)) },
        placeholder = { Text(stringResource(R.string.rename_dialog_hint)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("rename_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = { onSave(text) },
        modifier = Modifier.testTag("rename_save_button"),
      ) {
        Text(stringResource(R.string.rename_dialog_save))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.rename_dialog_cancel))
      }
    },
  )
}

@Composable
fun SendValueDialog(
  sourcePane: CalcPaneState,
  targetPanes: List<CalcPaneState>,
  onSend: (targetIndex: Int, addToExisting: Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  val colors = MultiCalcTheme.colors
  val formattedValue = sourcePane.primaryValueText
  var addMode by remember { mutableStateOf(false) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.send_dialog_title, formattedValue)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { addMode = false },
            modifier = Modifier.weight(1f).testTag("send_mode_replace"),
            border = BorderStroke(if (!addMode) 2.dp else 1.dp, if (!addMode) colors.equalsFill else colors.divider),
            colors =
              ButtonDefaults.outlinedButtonColors(
                containerColor = if (!addMode) colors.equalsSoft else MaterialTheme.colorScheme.surface,
              ),
          ) {
            Text(stringResource(R.string.send_dialog_mode_replace), color = colors.ink)
          }
          OutlinedButton(
            onClick = { addMode = true },
            modifier = Modifier.weight(1f).testTag("send_mode_add"),
            border = BorderStroke(if (addMode) 2.dp else 1.dp, if (addMode) colors.equalsFill else colors.divider),
            colors =
              ButtonDefaults.outlinedButtonColors(
                containerColor = if (addMode) colors.equalsSoft else MaterialTheme.colorScheme.surface,
              ),
          ) {
            Text(stringResource(R.string.send_dialog_mode_add), color = colors.ink)
          }
        }
        HorizontalDivider(color = colors.divider)
        targetPanes.forEach { target ->
          val targetLane = colors.laneFor(target.index)
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = targetLane.wash,
            border = BorderStroke(1.dp, targetLane.accent.copy(alpha = 0.5f)),
            modifier =
              Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onSend(target.index, addMode) }
                .testTag("send_target_${target.code.lowercase()}"),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                  modifier = Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)).background(targetLane.accent),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(target.code, color = targetLane.onAccent, style = MaterialTheme.typography.labelMedium)
                }
                Text(target.label, style = MaterialTheme.typography.titleMedium, color = colors.ink)
              }
              Text(
                text = target.primaryValueText,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 14.sp,
                color = colors.inkMuted,
              )
            }
          }
        }
      }
    },
    confirmButton = {},
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.rename_dialog_cancel))
      }
    },
  )
}

@Composable
fun ResetAllConfirmDialog(
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(R.string.reset_all_title)) },
    text = { Text(stringResource(R.string.reset_all_confirm)) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors = ButtonDefaults.buttonColors(containerColor = MultiCalcTheme.colors.equalsFill),
        modifier = Modifier.testTag("reset_confirm_button"),
      ) {
        Text(stringResource(R.string.reset_all_button))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(stringResource(R.string.rename_dialog_cancel))
      }
    },
  )
}
