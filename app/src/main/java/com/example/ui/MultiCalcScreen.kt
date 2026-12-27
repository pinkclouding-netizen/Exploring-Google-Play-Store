package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import com.example.R
import com.example.calc.CalcPaneState
import com.example.calc.KeypadMode
import com.example.calc.MultiCalcUiState
import com.example.calc.MultiCalcViewModel
import com.example.ui.components.CalcKeypadGrid
import com.example.ui.components.CalcPaneCard
import com.example.ui.components.ClearHistoryConfirmDialog
import com.example.ui.components.CombinedReadoutSheet
import com.example.ui.components.CombinedSummaryBar
import com.example.ui.components.FirstTimeGuideOverlay
import com.example.ui.components.HistorySheet
import com.example.ui.components.RenamePaneDialog
import com.example.ui.components.ResetAllConfirmDialog
import com.example.ui.components.SharedCalcKeypad
import com.example.ui.theme.MultiCalcTheme

@Composable
fun MultiCalcScreen(
  state: MultiCalcUiState,
  viewModel: MultiCalcViewModel,
  isDarkTheme: Boolean,
  snackbarHostState: SnackbarHostState,
  modifier: Modifier = Modifier,
) {
  val colors = MultiCalcTheme.colors
  val hasAnyContent = state.visiblePanes.any { it.hasContent }
  val effectiveMode = if (state.visibleCount == 1) KeypadMode.SHARED else state.keypadMode

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = colors.canvas,
    contentWindowInsets = WindowInsets.safeDrawing,
    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
  ) { innerPadding ->
    Column(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
    ) {
      SimpleTopBar(
        isDarkTheme = isDarkTheme,
        hasAnyContent = hasAnyContent,
        hasHistory = state.allHistoryCount > 0,
        onOpenHistory = viewModel::openGlobalHistory,
        onResetAll = viewModel::requestResetAll,
        onToggleTheme = { viewModel.cycleThemePreference(isDarkTheme) },
      )

      CalculatorCountBar(
        visibleCount = state.visibleCount,
        keypadMode = effectiveMode,
        pulseLayoutToggle = state.showFirstTimeGuide || !state.hasToggledLayoutOnce,
        onSelectCount = viewModel::setVisibleCount,
        onToggleMode = {
          val next = if (state.keypadMode == KeypadMode.SHARED) KeypadMode.SPLIT else KeypadMode.SHARED
          viewModel.setKeypadMode(next)
          if (state.showFirstTimeGuide) {
            viewModel.dismissFirstTimeGuide()
          }
        },
      )

      BoxWithConstraints(
        modifier = Modifier.fillMaxSize().weight(1f),
      ) {
        val isWide = maxWidth >= 600.dp

        AnimatedContent(
          targetState = Pair(effectiveMode, isWide),
          transitionSpec = {
            if (targetState.first == KeypadMode.SPLIT) {
              (slideInVertically(tween(280)) { it / 6 } + fadeIn(tween(240))) togetherWith
                fadeOut(tween(180))
            } else {
              (scaleIn(initialScale = 0.94f, animationSpec = tween(260)) + fadeIn(tween(240))) togetherWith
                (slideOutVertically(tween(200)) { it / 8 } + fadeOut(tween(160)))
            }
          },
          label = "layout_transition",
          modifier = Modifier.fillMaxSize(),
        ) { (mode, wide) ->
          when {
            wide && mode == KeypadMode.SPLIT -> {
              WideSplitCalculatorsLayout(state = state, viewModel = viewModel)
            }
            mode == KeypadMode.SPLIT -> {
              CompactSplitCalculatorsLayout(state = state, viewModel = viewModel)
            }
            else -> {
              SharedCalculatorsLayout(
                state = state,
                viewModel = viewModel,
                isWide = wide,
              )
            }
          }
        }

        // First-time visual guide positioned right below the 1-4 tabs and Box/List icon
        androidx.compose.animation.AnimatedVisibility(
          visible = state.showFirstTimeGuide,
          enter = fadeIn(tween(260)),
          exit = fadeOut(tween(200)),
          modifier = Modifier.fillMaxSize(),
        ) {
          FirstTimeGuideOverlay(
            onDismiss = viewModel::dismissFirstTimeGuide,
            onTryListMode = {
              viewModel.dismissFirstTimeGuide()
              viewModel.setKeypadMode(KeypadMode.SPLIT)
            },
          )
        }
      }
    }
  }

  // Sheets & Dialogs
  if (state.showSummarySheet && state.summaryStats != null) {
    CombinedReadoutSheet(
      stats = state.summaryStats!!,
      activePaneLabel = state.activePane.label,
      onCopy = viewModel::copyValue,
      onInsert = viewModel::insertValueIntoActivePane,
      onDismiss = viewModel::dismissSummarySheet,
    )
  }

  state.renamingPaneIndex?.let { idx ->
    state.panes.getOrNull(idx)?.let { pane ->
      RenamePaneDialog(
        pane = pane,
        onSave = { label -> viewModel.savePaneLabel(idx, label) },
        onDismiss = viewModel::dismissRenameDialog,
      )
    }
  }

  if (state.showHistorySheet) {
    HistorySheet(
      panes = state.panes,
      selectedPaneIndex = state.historyPaneIndex,
      entries = state.filteredHistory,
      onSelectFilter = viewModel::setHistoryFilter,
      onReuseEntry = viewModel::reuseHistoryEntry,
      onDeleteEntry = viewModel::deleteHistoryEntry,
      onRequestClear = viewModel::requestClearHistory,
      onDismiss = viewModel::dismissHistorySheet,
    )
  }

  if (state.showClearHistoryConfirmDialog) {
    ClearHistoryConfirmDialog(
      paneLabel = state.historyPaneIndex?.let { state.panes.getOrNull(it)?.label },
      onConfirm = viewModel::confirmClearHistory,
      onDismiss = viewModel::dismissClearHistoryDialog,
    )
  }

  if (state.showResetConfirmDialog) {
    ResetAllConfirmDialog(
      onConfirm = viewModel::confirmResetAll,
      onDismiss = viewModel::dismissResetAll,
    )
  }
}

@Composable
private fun SimpleTopBar(
  isDarkTheme: Boolean,
  hasAnyContent: Boolean,
  hasHistory: Boolean,
  onOpenHistory: () -> Unit,
  onResetAll: () -> Unit,
  onToggleTheme: () -> Unit,
) {
  val colors = MultiCalcTheme.colors
  Row(
    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.weight(1f, fill = false),
    ) {
      Surface(
        shape = RoundedCornerShape(7.dp),
        border = BorderStroke(0.75.dp, colors.divider),
      ) {
        Image(
          painter = painterResource(R.drawable.multicalc_brown_logo),
          contentDescription = null,
          modifier = Modifier.size(26.dp),
        )
      }
      Text(
        text = stringResource(R.string.brand_wordmark),
        style = MaterialTheme.typography.headlineSmall,
        color = colors.ink,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      if (hasAnyContent) {
        IconButton(
          onClick = onResetAll,
          modifier = Modifier.testTag("reset_all_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.RestartAlt,
            contentDescription = stringResource(R.string.reset_all_cd),
            tint = colors.inkMuted,
            modifier = Modifier.size(21.dp),
          )
        }
      }

      IconButton(
        onClick = onOpenHistory,
        modifier = Modifier.testTag("global_history_button"),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.History,
            contentDescription = stringResource(R.string.history_global_cd),
            tint = if (hasHistory) colors.ink else colors.inkMuted,
            modifier = Modifier.size(21.dp),
          )
          if (hasHistory) {
            Box(
              modifier =
                Modifier
                  .align(Alignment.TopEnd)
                  .size(7.dp)
                  .clip(CircleShape)
                  .background(colors.equalsFill),
            )
          }
        }
      }

      IconButton(
        onClick = onToggleTheme,
        modifier = Modifier.testTag("theme_toggle_button"),
      ) {
        Icon(
          imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
          contentDescription = stringResource(R.string.theme_toggle_cd),
          tint = colors.ink,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun CalculatorCountBar(
  visibleCount: Int,
  keypadMode: KeypadMode,
  pulseLayoutToggle: Boolean,
  onSelectCount: (Int) -> Unit,
  onToggleMode: () -> Unit,
) {
  val colors = MultiCalcTheme.colors
  val counts =
    listOf(
      1 to stringResource(R.string.pane_count_one),
      2 to stringResource(R.string.pane_count_two),
      3 to stringResource(R.string.pane_count_three),
      4 to stringResource(R.string.pane_count_four),
    )

  Row(
    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 6.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = stringResource(R.string.calculators_selector_label),
        style = MaterialTheme.typography.titleSmall,
        color = colors.inkMuted,
      )

      Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (colors.isDark) colors.surfaceElevated else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, colors.divider),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          counts.forEach { (count, label) ->
            PaneCountSegment(
              count = count,
              label = label,
              selected = visibleCount == count,
              onClick = { onSelectCount(count) },
              testTag = "pane_count_$count",
            )
          }
        }
      }
    }

    if (visibleCount >= 2) {
      val pulseTransition = rememberInfiniteTransition(label = "layout_toggle_pulse")
      val haloAlpha by pulseTransition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
          animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
          repeatMode = RepeatMode.Reverse,
        ),
        label = "halo_alpha",
      )

      Box(contentAlignment = Alignment.Center) {
        if (pulseLayoutToggle) {
          Box(
            modifier =
              Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.equalsFill.copy(alpha = haloAlpha)),
          )
        }
        IconButton(
          onClick = onToggleMode,
          modifier = Modifier.testTag("mode_toggle_button"),
        ) {
          Icon(
            imageVector =
              if (keypadMode == KeypadMode.SHARED) {
                Icons.Rounded.GridView
              } else {
                Icons.Rounded.ViewAgenda
              },
            contentDescription =
              stringResource(
                if (keypadMode == KeypadMode.SHARED) {
                  R.string.mode_toggle_split_cd
                } else {
                  R.string.mode_toggle_shared_cd
                },
              ),
            tint =
              if (keypadMode == KeypadMode.SPLIT || pulseLayoutToggle) {
                colors.equalsFill
              } else {
                colors.inkMuted
              },
            modifier = Modifier.size(21.dp),
          )
        }
      }
    } else {
      Spacer(Modifier.size(48.dp))
    }
  }
}

@Composable
private fun PaneCountSegment(
  count: Int,
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val colors = MultiCalcTheme.colors
  val lane = colors.laneFor(count - 1)
  val bg by animateColorAsState(
    targetValue = if (selected) lane.accent else lane.wash,
    label = "seg_bg",
  )
  val fg by animateColorAsState(
    targetValue = if (selected) lane.onAccent else lane.accent,
    label = "seg_fg",
  )
  val borderColor by animateColorAsState(
    targetValue =
      if (selected) lane.accent else lane.accent.copy(alpha = if (colors.isDark) 0.45f else 0.28f),
    label = "seg_border",
  )
  val cd = "${stringResource(R.string.pane_count_cd)}: $label"

  Surface(
    modifier =
      Modifier
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(999.dp))
        .clickable(role = Role.RadioButton, onClick = onClick)
        .semantics { contentDescription = cd }
        .testTag(testTag),
    shape = RoundedCornerShape(999.dp),
    color = bg,
    border = BorderStroke(if (selected) 0.dp else 1.dp, borderColor),
    shadowElevation = if (selected) 2.dp else 0.dp,
  ) {
    Box(
      modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = fg,
      )
    }
  }
}

@Composable
private fun SharedCalculatorsLayout(
  state: MultiCalcUiState,
  viewModel: MultiCalcViewModel,
  isWide: Boolean,
) {
  val colors = MultiCalcTheme.colors
  val panes = state.visiblePanes
  val gap = if (isWide) 12.dp else 8.dp
  val hPad = if (isWide) 16.dp else 12.dp
  val density = LocalDensity.current
  val haptics = LocalHapticFeedback.current

  var isDragging by remember { mutableStateOf(false) }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val totalHeight = maxHeight
    val summaryReserve = if (state.visibleCount >= 2) 58.dp else 6.dp
    val adjustableHeight = (totalHeight - summaryReserve).coerceAtLeast(360.dp)

    val minKeypadDp = 288.dp.coerceAtMost(adjustableHeight * 0.62f)
    val minBoardDp =
      when (state.visibleCount) {
        3, 4 -> 182.dp
        2 -> 148.dp
        else -> 112.dp
      }.coerceAtMost(adjustableHeight - minKeypadDp)

    val maxKeypadDp = (adjustableHeight - minBoardDp).coerceAtLeast(minKeypadDp)
    val minFraction = (minKeypadDp / adjustableHeight).coerceIn(0.32f, 0.72f)
    val maxFraction = (maxKeypadDp / adjustableHeight).coerceIn(minFraction, 0.76f)

    val effectiveKeypadDp = (adjustableHeight * state.keypadHeightFraction).coerceIn(minKeypadDp, maxKeypadDp)
    val effectiveFraction = (effectiveKeypadDp / adjustableHeight).coerceIn(minFraction, maxFraction)
    val adjustablePx = with(density) { adjustableHeight.toPx() }.coerceAtLeast(1f)

    val currentFraction by rememberUpdatedState(effectiveFraction)
    val boardPercent = ((1f - effectiveFraction) * 100f).roundToInt()
    val keysPercent = (effectiveFraction * 100f).roundToInt()

    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // Adaptive calculation board region (resizes smoothly with drag handle)
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .weight(1f)
            .padding(horizontal = hPad, vertical = 4.dp),
      ) {
        when {
          isWide && panes.size <= 3 -> {
            Row(
              modifier = Modifier.fillMaxSize(),
              horizontalArrangement = Arrangement.spacedBy(gap),
            ) {
              panes.forEach { pane ->
                PaneItem(
                  pane = pane,
                  state = state,
                  viewModel = viewModel,
                  isCompactHeight = false,
                  isNarrowGrid = false,
                  modifier = Modifier.weight(1f).fillMaxHeight(),
                )
              }
            }
          }
          panes.size == 1 -> {
            PaneItem(
              pane = panes[0],
              state = state,
              viewModel = viewModel,
              isCompactHeight = false,
              isNarrowGrid = false,
              modifier = Modifier.fillMaxSize(),
            )
          }
          panes.size == 2 -> {
            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.spacedBy(gap),
            ) {
              panes.forEach { pane ->
                PaneItem(
                  pane = pane,
                  state = state,
                  viewModel = viewModel,
                  isCompactHeight = true,
                  isNarrowGrid = false,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
          panes.size == 3 -> {
            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.spacedBy(gap),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
              ) {
                PaneItem(panes[0], state, viewModel, isCompactHeight = true, isNarrowGrid = !isWide, modifier = Modifier.weight(1f).fillMaxHeight())
                PaneItem(panes[1], state, viewModel, isCompactHeight = true, isNarrowGrid = !isWide, modifier = Modifier.weight(1f).fillMaxHeight())
              }
              PaneItem(panes[2], state, viewModel, isCompactHeight = true, isNarrowGrid = false, modifier = Modifier.weight(1f))
            }
          }
          else -> {
            Column(
              modifier = Modifier.fillMaxSize(),
              verticalArrangement = Arrangement.spacedBy(gap),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
              ) {
                PaneItem(panes[0], state, viewModel, isCompactHeight = true, isNarrowGrid = !isWide, modifier = Modifier.weight(1f).fillMaxHeight())
                PaneItem(panes[1], state, viewModel, isCompactHeight = true, isNarrowGrid = !isWide, modifier = Modifier.weight(1f).fillMaxHeight())
              }
              Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(gap),
              ) {
                PaneItem(panes[2], state, viewModel, isCompactHeight = true, isNarrowGrid = !isWide, modifier = Modifier.weight(1f).fillMaxHeight())
                PaneItem(panes[3], state, viewModel, isCompactHeight = true, isNarrowGrid = !isWide, modifier = Modifier.weight(1f).fillMaxHeight())
              }
            }
          }
        }

        // Subtle live ratio pill floating above handle while resizing
        androidx.compose.animation.AnimatedVisibility(
          visible = isDragging,
          enter = fadeIn(),
          exit = fadeOut(),
          modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
        ) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.ink,
            shadowElevation = 4.dp,
          ) {
            Text(
              text = stringResource(R.string.resize_ratio_label, boardPercent, keysPercent),
              style = MaterialTheme.typography.labelMedium,
              color = colors.canvas,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
          }
        }
      }

      if (state.visibleCount >= 2) {
        CombinedSummaryBar(
          stats = state.summaryStats,
          metric = state.selectedSummaryMetric,
          onCycleMetric = viewModel::cycleSummaryMetric,
          onOpenSheet = viewModel::openSummarySheet,
          modifier = Modifier.padding(horizontal = hPad, vertical = 5.dp),
        )
      } else {
        Spacer(Modifier.height(6.dp))
      }

      SharedCalcKeypad(
        activePane = state.activePane,
        visibleCount = state.visibleCount,
        syncAll = state.syncAll,
        onToggleSyncAll = viewModel::toggleSyncAll,
        onKey = viewModel::onSharedKey,
        fillHeight = true,
        modifier = Modifier.height(effectiveKeypadDp),
        topHandle = {
          SplitResizeHandle(
            isDragging = isDragging,
            onTapCycle = {
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              viewModel.cycleSplitRatio()
            },
            modifier =
              Modifier
                .fillMaxWidth()
                .pointerInput(adjustablePx, minFraction, maxFraction) {
                  var dragStartFraction = 0.5f
                  var totalDragPx = 0f
                  detectVerticalDragGestures(
                    onDragStart = {
                      isDragging = true
                      dragStartFraction = currentFraction
                      totalDragPx = 0f
                      haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                    onVerticalDrag = { change, dragAmount ->
                      change.consume()
                      totalDragPx += dragAmount
                      // Dragging UP (negative delta) gives more height to the keyboard
                      val next =
                        (dragStartFraction - (totalDragPx / adjustablePx))
                          .coerceIn(minFraction, maxFraction)
                      viewModel.setKeypadHeightFraction(next)
                    },
                    onDragEnd = { isDragging = false },
                    onDragCancel = { isDragging = false },
                  )
                },
          )
        },
      )
    }
  }
}

@Composable
private fun SplitResizeHandle(
  isDragging: Boolean,
  onTapCycle: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MultiCalcTheme.colors
  val pillColor by animateColorAsState(
    targetValue = if (isDragging) colors.equalsFill else colors.inkSubtle.copy(alpha = 0.55f),
    label = "handle_color",
  )
  val pillWidth = if (isDragging) 58.dp else 44.dp
  val handleCd = stringResource(R.string.resize_handle_cd)

  Box(
    modifier =
      modifier
        .minimumInteractiveComponentSize()
        .height(26.dp)
        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
        .clickable(role = Role.Button, onClick = onTapCycle)
        .semantics { contentDescription = handleCd }
        .testTag("split_resize_handle"),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier
          .width(pillWidth)
          .height(5.dp)
          .clip(RoundedCornerShape(999.dp))
          .background(pillColor),
    )
  }
}

@Composable
private fun CompactSplitCalculatorsLayout(
  state: MultiCalcUiState,
  viewModel: MultiCalcViewModel,
) {
  val colors = MultiCalcTheme.colors
  val scrollState = rememberScrollState()
  val scope = rememberCoroutineScope()

  Column(
    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    CombinedSummaryBar(
      stats = state.summaryStats,
      metric = state.selectedSummaryMetric,
      onCycleMetric = viewModel::cycleSummaryMetric,
      onOpenSheet = viewModel::openSummarySheet,
      modifier = Modifier.padding(top = 2.dp),
    )

    Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
      Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(bottom = 64.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        state.visiblePanes.forEach { pane ->
          val lane = colors.laneFor(pane.index)
          CalcPaneCard(
            pane = pane,
            isSelected = state.activePaneIndex == pane.index,
            isSynced = false,
            isCompactHeight = true,
            onSelect = { viewModel.selectPane(pane.index) },
            onClear = { viewModel.clearPane(pane.index) },
            onCopy = { viewModel.copyPaneResult(pane.index) },
            onRename = { viewModel.openRenameDialog(pane.index) },
            onOpenHistory = { viewModel.openHistorySheet(pane.index) },
            embeddedKeypad = {
              CalcKeypadGrid(
                onKey = { key -> viewModel.onPaneKey(pane.index, key) },
                equalsAccent = lane.accent,
                keyHeight = 48.dp,
                gap = 6.dp,
                fontSize = 18.sp,
                cornerRadius = 12.dp,
                tagPrefix = "pane_${pane.code.lowercase()}_key",
              )
            },
          )
        }
      }

      ScrollDownPromptPill(
        visible = scrollState.canScrollForward,
        onClick = {
          scope.launch {
            val nextTarget = (scrollState.value + 720).coerceAtMost(scrollState.maxValue)
            scrollState.animateScrollTo(nextTarget)
          }
        },
        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
      )
    }
  }
}

@Composable
private fun WideSplitCalculatorsLayout(
  state: MultiCalcUiState,
  viewModel: MultiCalcViewModel,
) {
  val colors = MultiCalcTheme.colors
  val panes = state.visiblePanes
  val scrollState = rememberScrollState()
  val scope = rememberCoroutineScope()

  Column(
    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 6.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (panes.size <= 3) {
      Row(
        modifier = Modifier.fillMaxWidth().weight(1f),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        panes.forEach { pane ->
          val lane = colors.laneFor(pane.index)
          CalcPaneCard(
            pane = pane,
            isSelected = state.activePaneIndex == pane.index,
            isSynced = false,
            isCompactHeight = panes.size == 3,
            onSelect = { viewModel.selectPane(pane.index) },
            onClear = { viewModel.clearPane(pane.index) },
            onCopy = { viewModel.copyPaneResult(pane.index) },
            onRename = { viewModel.openRenameDialog(pane.index) },
            onOpenHistory = { viewModel.openHistorySheet(pane.index) },
            modifier = Modifier.weight(1f).fillMaxHeight(),
            embeddedKeypad = {
              CalcKeypadGrid(
                onKey = { key -> viewModel.onPaneKey(pane.index, key) },
                equalsAccent = lane.accent,
                keyHeight = 48.dp,
                gap = 6.dp,
                fontSize = 18.sp,
                cornerRadius = 14.dp,
                tagPrefix = "pane_${pane.code.lowercase()}_key",
              )
            },
          )
        }
      }
    } else {
      // 4 calculators on wide screen: crisp 2x2 scrollable grid with full independent keypads
      Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
        Column(
          modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(bottom = 52.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          listOf(panes.subList(0, 2), panes.subList(2, 4)).forEach { rowPanes ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              rowPanes.forEach { pane ->
                val lane = colors.laneFor(pane.index)
                CalcPaneCard(
                  pane = pane,
                  isSelected = state.activePaneIndex == pane.index,
                  isSynced = false,
                  isCompactHeight = true,
                  onSelect = { viewModel.selectPane(pane.index) },
                  onClear = { viewModel.clearPane(pane.index) },
                  onCopy = { viewModel.copyPaneResult(pane.index) },
                  onRename = { viewModel.openRenameDialog(pane.index) },
                  onOpenHistory = { viewModel.openHistorySheet(pane.index) },
                  modifier = Modifier.weight(1f),
                  embeddedKeypad = {
                    CalcKeypadGrid(
                      onKey = { key -> viewModel.onPaneKey(pane.index, key) },
                      equalsAccent = lane.accent,
                      keyHeight = 48.dp,
                      gap = 6.dp,
                      fontSize = 18.sp,
                      cornerRadius = 14.dp,
                      tagPrefix = "pane_${pane.code.lowercase()}_key",
                    )
                  },
                )
              }
            }
          }
        }

        ScrollDownPromptPill(
          visible = scrollState.canScrollForward,
          onClick = {
            scope.launch {
              val nextTarget = (scrollState.value + 640).coerceAtMost(scrollState.maxValue)
              scrollState.animateScrollTo(nextTarget)
            }
          },
          modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
        )
      }
    }

    CombinedSummaryBar(
      stats = state.summaryStats,
      metric = state.selectedSummaryMetric,
      onCycleMetric = viewModel::cycleSummaryMetric,
      onOpenSheet = viewModel::openSummarySheet,
      modifier = Modifier.navigationBarsPadding(),
    )
  }
}

@Composable
private fun ScrollDownPromptPill(
  visible: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MultiCalcTheme.colors
  val bounceTransition = rememberInfiniteTransition(label = "scroll_arrow_bounce")
  val offsetY by bounceTransition.animateFloat(
    initialValue = -2f,
    targetValue = 4f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "scroll_arrow_y",
  )
  val cd = stringResource(R.string.scroll_down_cd)

  androidx.compose.animation.AnimatedVisibility(
    visible = visible,
    enter = fadeIn(tween(200)),
    exit = fadeOut(tween(180)),
    modifier = modifier,
  ) {
    Surface(
      modifier =
        Modifier
          .offset(y = offsetY.dp)
          .size(52.dp)
          .clip(CircleShape)
          .clickable(role = Role.Button, onClick = onClick)
          .semantics { contentDescription = cd }
          .testTag("list_scroll_down_button"),
      shape = CircleShape,
      color = colors.equalsFill,
      shadowElevation = 6.dp,
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.Rounded.ArrowDownward,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(30.dp),
        )
      }
    }
  }
}

@Composable
private fun PaneItem(
  pane: CalcPaneState,
  state: MultiCalcUiState,
  viewModel: MultiCalcViewModel,
  isCompactHeight: Boolean,
  isNarrowGrid: Boolean,
  modifier: Modifier = Modifier,
) {
  CalcPaneCard(
    pane = pane,
    isSelected = !state.syncAll && state.activePaneIndex == pane.index,
    isSynced = state.syncAll,
    isCompactHeight = isCompactHeight,
    isNarrowGrid = isNarrowGrid,
    onSelect = { viewModel.selectPane(pane.index) },
    onClear = { viewModel.clearPane(pane.index) },
    onCopy = { viewModel.copyPaneResult(pane.index) },
    onRename = { viewModel.openRenameDialog(pane.index) },
    onOpenHistory = { viewModel.openHistorySheet(pane.index) },
    modifier = modifier,
  )
}
