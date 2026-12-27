package com.example.calc

import androidx.lifecycle.ViewModel
import java.math.BigDecimal
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class MultiCalcViewModel : ViewModel() {
  private val _uiState = MutableStateFlow(MultiCalcUiState())
  val uiState: StateFlow<MultiCalcUiState> = _uiState.asStateFlow()

  private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
  val events: SharedFlow<UiEvent> = _events.asSharedFlow()

  private var nextHistoryId = 1L
  private var lastDeletedHistoryEntry: HistoryEntry? = null

  fun selectPane(index: Int) {
    _uiState.update { state ->
      if (index in 0 until state.visibleCount) {
        state.copy(activePaneIndex = index)
      } else {
        state
      }
    }
  }

  fun setVisibleCount(count: Int) {
    val clamped = count.coerceIn(1, 4)
    _uiState.update { state ->
      val nextActive = state.activePaneIndex.coerceAtMost(clamped - 1)
      state.copy(
        visibleCount = clamped,
        activePaneIndex = nextActive,
        syncAll = if (clamped < 2) false else state.syncAll,
      )
    }
  }

  fun setKeypadMode(mode: KeypadMode) {
    _uiState.update { it.copy(keypadMode = mode, hasToggledLayoutOnce = true) }
  }

  fun setShowFirstTimeGuide(show: Boolean) {
    _uiState.update { it.copy(showFirstTimeGuide = show) }
  }

  fun dismissFirstTimeGuide() {
    _uiState.update { it.copy(showFirstTimeGuide = false) }
  }

  fun setKeypadHeightFraction(fraction: Float) {
    val clamped =
      fraction.coerceIn(
        MultiCalcUiState.MIN_KEYPAD_FRACTION,
        MultiCalcUiState.MAX_KEYPAD_FRACTION,
      )
    _uiState.update { it.copy(keypadHeightFraction = clamped) }
  }

  fun resetSplitRatio() {
    _uiState.update { it.copy(keypadHeightFraction = MultiCalcUiState.DEFAULT_KEYPAD_FRACTION) }
  }

  fun cycleSplitRatio() {
    _uiState.update { state ->
      val current = state.keypadHeightFraction
      val next =
        when {
          current < 0.48f -> 0.54f
          current < 0.61f -> 0.66f
          else -> 0.42f
        }
      state.copy(keypadHeightFraction = next)
    }
  }

  fun toggleSyncAll() {
    _uiState.update { it.copy(syncAll = !it.syncAll) }
  }

  fun cycleSummaryMetric() {
    _uiState.update { state ->
      val next =
        when (state.selectedSummaryMetric) {
          SummaryMetric.SUM -> SummaryMetric.AVG
          SummaryMetric.AVG -> SummaryMetric.DIFF
          SummaryMetric.DIFF -> SummaryMetric.SUM
        }
      state.copy(selectedSummaryMetric = next)
    }
  }

  fun cycleThemePreference(currentlyDark: Boolean) {
    _uiState.update { state ->
      val next =
        when (state.themePreference) {
          ThemePreference.SYSTEM -> if (currentlyDark) ThemePreference.LIGHT else ThemePreference.DARK
          ThemePreference.LIGHT -> ThemePreference.DARK
          ThemePreference.DARK -> ThemePreference.LIGHT
        }
      state.copy(themePreference = next)
    }
  }

  fun onSharedKey(key: CalcKey) {
    _uiState.update { state ->
      val targets =
        if (state.syncAll) {
          (0 until state.visibleCount).toSet()
        } else {
          setOf(state.activePaneIndex)
        }
      val updated =
        state.panes.mapIndexed { idx, pane ->
          if (idx in targets) applyKeyToPane(pane, key) else pane
        }
      state.copy(panes = updated)
    }
  }

  fun onPaneKey(paneIndex: Int, key: CalcKey) {
    _uiState.update { state ->
      val updated =
        state.panes.mapIndexed { idx, pane ->
          if (idx == paneIndex) applyKeyToPane(pane, key) else pane
        }
      state.copy(panes = updated, activePaneIndex = paneIndex.coerceIn(0, state.visibleCount - 1))
    }
  }

  fun clearPane(paneIndex: Int) {
    _uiState.update { state ->
      val updated =
        state.panes.mapIndexed { idx, pane ->
          if (idx == paneIndex) {
            pane.copy(expression = "", result = EvalResult.Empty, justEvaluated = false)
          } else {
            pane
          }
        }
      state.copy(panes = updated)
    }
  }

  fun requestResetAll() {
    val hasAny = _uiState.value.visiblePanes.any { it.hasContent }
    if (hasAny) {
      _uiState.update { it.copy(showResetConfirmDialog = true) }
    }
  }

  fun dismissResetAll() {
    _uiState.update { it.copy(showResetConfirmDialog = false) }
  }

  fun confirmResetAll() {
    _uiState.update { state ->
      val updated =
        state.panes.map { pane ->
          pane.copy(expression = "", result = EvalResult.Empty, justEvaluated = false)
        }
      state.copy(panes = updated, showResetConfirmDialog = false)
    }
    _events.tryEmit(UiEvent.ShowMessage("All calculators cleared"))
  }

  fun openRenameDialog(paneIndex: Int) {
    _uiState.update { it.copy(renamingPaneIndex = paneIndex) }
  }

  fun dismissRenameDialog() {
    _uiState.update { it.copy(renamingPaneIndex = null) }
  }

  fun savePaneLabel(paneIndex: Int, newLabel: String) {
    val cleaned = newLabel.trim().take(18)
    _uiState.update { state ->
      val updated =
        state.panes.mapIndexed { idx, pane ->
          if (idx == paneIndex) {
            if (cleaned.isEmpty()) {
              pane.copy(label = "Calc ${pane.code}", isCustomLabel = false)
            } else {
              pane.copy(label = cleaned, isCustomLabel = true)
            }
          } else {
            pane
          }
        }
      state.copy(panes = updated, renamingPaneIndex = null)
    }
  }

  fun openSendDialog(sourcePaneIndex: Int) {
    val source = _uiState.value.panes.getOrNull(sourcePaneIndex) ?: return
    if (source.numericValue == null) return
    _uiState.update { it.copy(sendSourcePaneIndex = sourcePaneIndex) }
  }

  fun dismissSendDialog() {
    _uiState.update { it.copy(sendSourcePaneIndex = null) }
  }

  fun sendPaneValue(sourceIndex: Int, targetIndex: Int, addToExisting: Boolean) {
    val state = _uiState.value
    val source = state.panes.getOrNull(sourceIndex) ?: return
    val value = source.numericValue ?: return
    val plain = CalcEngine.toPlainToken(value)
    val formatted = CalcEngine.formatNumber(value)
    val targetLabel = state.panes.getOrNull(targetIndex)?.label ?: return

    _uiState.update { s ->
      val updated =
        s.panes.mapIndexed { idx, pane ->
          if (idx != targetIndex) {
            pane
          } else {
            val nextExpr =
              if (addToExisting && pane.expression.isNotEmpty() && !pane.isError) {
                val trimmed = pane.expression
                if (trimmed.last() in BINARY_OPS) {
                  "$trimmed$plain"
                } else {
                  "$trimmed+$plain"
                }
              } else {
                plain
              }
            pane.copy(
              expression = nextExpr,
              result = CalcEngine.evaluate(nextExpr),
              justEvaluated = !addToExisting,
            )
          }
        }
      s.copy(
        panes = updated,
        activePaneIndex = targetIndex.coerceIn(0, s.visibleCount - 1),
        sendSourcePaneIndex = null,
      )
    }
    _events.tryEmit(UiEvent.ShowMessage("Sent $formatted to $targetLabel"))
  }

  fun copyPaneResult(paneIndex: Int) {
    val pane = _uiState.value.panes.getOrNull(paneIndex) ?: return
    val value = pane.numericValue ?: return
    val plain = CalcEngine.toPlainToken(value)
    val formatted = CalcEngine.formatNumber(value)
    _events.tryEmit(UiEvent.CopyToClipboard(text = plain, message = "Copied $formatted"))
  }

  fun openSummarySheet() {
    if (_uiState.value.summaryStats != null) {
      _uiState.update { it.copy(showSummarySheet = true) }
    }
  }

  fun dismissSummarySheet() {
    _uiState.update { it.copy(showSummarySheet = false) }
  }

  fun copyValue(value: BigDecimal) {
    val plain = CalcEngine.toPlainToken(value)
    val formatted = CalcEngine.formatNumber(value)
    _events.tryEmit(UiEvent.CopyToClipboard(text = plain, message = "Copied $formatted"))
  }

  fun insertValueIntoActivePane(value: BigDecimal) {
    val plain = CalcEngine.toPlainToken(value)
    val formatted = CalcEngine.formatNumber(value)
    val active = _uiState.value.activePane
    _uiState.update { s ->
      val updated =
        s.panes.mapIndexed { idx, pane ->
          if (idx == s.activePaneIndex) {
            val nextExpr =
              if (pane.expression.isNotEmpty() && pane.expression.last() in BINARY_OPS && !pane.justEvaluated) {
                pane.expression + plain
              } else {
                plain
              }
            pane.copy(
              expression = nextExpr,
              result = CalcEngine.evaluate(nextExpr),
              justEvaluated = true,
            )
          } else {
            pane
          }
        }
      s.copy(panes = updated, showSummarySheet = false)
    }
    _events.tryEmit(UiEvent.ShowMessage("Inserted $formatted into ${active.label}"))
  }

  fun openGlobalHistory() {
    _uiState.update { it.copy(showHistorySheet = true, historyPaneIndex = null) }
  }

  fun openHistorySheet(paneIndex: Int) {
    _uiState.update { it.copy(showHistorySheet = true, historyPaneIndex = paneIndex) }
  }

  fun setHistoryFilter(paneIndex: Int?) {
    _uiState.update { it.copy(historyPaneIndex = paneIndex) }
  }

  fun dismissHistorySheet() {
    _uiState.update { it.copy(showHistorySheet = false) }
  }

  fun deleteHistoryEntry(entry: HistoryEntry) {
    lastDeletedHistoryEntry = entry
    _uiState.update { state ->
      val updated =
        state.panes.mapIndexed { idx, pane ->
          if (idx == entry.paneIndex) {
            pane.copy(history = pane.history.filterNot { it.id == entry.id })
          } else {
            pane
          }
        }
      state.copy(panes = updated)
    }
    _events.tryEmit(UiEvent.ShowMessageWithUndo("Deleted ${entry.formattedExpression}"))
  }

  fun undoLastDeletedHistory() {
    val restored = lastDeletedHistoryEntry ?: return
    lastDeletedHistoryEntry = null
    _uiState.update { state ->
      val updated =
        state.panes.mapIndexed { idx, pane ->
          if (idx == restored.paneIndex) {
            val next = (pane.history + restored).sortedByDescending { it.id }.take(MAX_HISTORY_ITEMS)
            pane.copy(history = next)
          } else {
            pane
          }
        }
      state.copy(panes = updated)
    }
  }

  fun requestClearHistory() {
    if (_uiState.value.filteredHistory.isNotEmpty()) {
      _uiState.update { it.copy(showClearHistoryConfirmDialog = true) }
    }
  }

  fun dismissClearHistoryDialog() {
    _uiState.update { it.copy(showClearHistoryConfirmDialog = false) }
  }

  fun confirmClearHistory() {
    val filter = _uiState.value.historyPaneIndex
    val clearedLabel =
      if (filter == null) {
        "All calculation history cleared"
      } else {
        "${_uiState.value.panes.getOrNull(filter)?.label ?: "Pane"} history cleared"
      }
    lastDeletedHistoryEntry = null
    _uiState.update { state ->
      val updated =
        state.panes.mapIndexed { idx, pane ->
          if (filter == null || idx == filter) pane.copy(history = emptyList()) else pane
        }
      state.copy(panes = updated, showClearHistoryConfirmDialog = false)
    }
    _events.tryEmit(UiEvent.ShowMessage(clearedLabel))
  }

  fun clearHistory(paneIndex: Int) {
    lastDeletedHistoryEntry = null
    _uiState.update { state ->
      val updated =
        state.panes.mapIndexed { idx, pane ->
          if (idx == paneIndex) pane.copy(history = emptyList()) else pane
        }
      state.copy(panes = updated)
    }
  }

  fun reuseHistoryEntry(entry: HistoryEntry) {
    val targetIndex = entry.paneIndex.coerceIn(0, _uiState.value.panes.lastIndex)
    _uiState.update { state ->
      val updated =
        state.panes.mapIndexed { idx, pane ->
          if (idx != targetIndex) {
            pane
          } else {
            val nextExpr =
              if (pane.expression.isNotEmpty() && pane.expression.last() in BINARY_OPS && !pane.justEvaluated) {
                pane.expression + entry.resultPlain
              } else {
                entry.resultPlain
              }
            pane.copy(
              expression = nextExpr,
              result = CalcEngine.evaluate(nextExpr),
              justEvaluated = false,
            )
          }
        }
      state.copy(
        panes = updated,
        activePaneIndex = targetIndex.coerceIn(0, state.visibleCount - 1),
        showHistorySheet = false,
      )
    }
  }

  private fun applyKeyToPane(pane: CalcPaneState, key: CalcKey): CalcPaneState {
    if (key is CalcKey.Clear) {
      return pane.copy(expression = "", result = EvalResult.Empty, justEvaluated = false)
    }

    return when (key) {
      is CalcKey.Digit -> {
        val base = if (pane.justEvaluated || pane.isError) "" else pane.expression
        val lastSeg = currentNumberSegment(base)
        // Avoid leading zeros like "00"
        val nextExpr =
          when {
            base.length >= MAX_EXPR_LENGTH -> base
            lastSeg == "0" && key.char == '0' -> base
            lastSeg == "0" && key.char != '0' -> base.dropLast(1) + key.char
            base.endsWith("%") -> "$base×${key.char}"
            else -> base + key.char
          }
        pane.copy(
          expression = nextExpr,
          result = CalcEngine.evaluate(nextExpr),
          justEvaluated = false,
        )
      }

      is CalcKey.Decimal -> {
        val base = if (pane.justEvaluated || pane.isError) "" else pane.expression
        val lastSeg = currentNumberSegment(base)
        val nextExpr =
          when {
            lastSeg.contains('.') -> base
            base.isEmpty() || base.last() in BINARY_OPS || base.last() == '(' -> "${base}0."
            base.endsWith("%") -> "$base×0."
            else -> "$base."
          }
        pane.copy(
          expression = nextExpr,
          result = CalcEngine.evaluate(nextExpr),
          justEvaluated = false,
        )
      }

      is CalcKey.Operator -> {
        val sym = key.symbol
        val base =
          when {
            pane.isError -> return pane
            pane.expression.isEmpty() -> {
              // Allow starting with negative sign only
              if (sym == '−') "−" else return pane
            }
            else -> pane.expression
          }
        val nextExpr =
          when {
            base == "−" && sym != '−' -> return pane.copy(expression = "", result = EvalResult.Empty)
            base.last() in BINARY_OPS -> base.dropLast(1) + sym
            else -> base + sym
          }
        pane.copy(
          expression = nextExpr,
          result = CalcEngine.evaluate(nextExpr),
          justEvaluated = false,
        )
      }

      is CalcKey.Percent -> {
        if (pane.isError || pane.expression.isEmpty()) return pane
        val last = pane.expression.last()
        if (last in BINARY_OPS || last == '%' || last == '(' || last == '.') return pane
        val nextExpr = pane.expression + "%"
        pane.copy(
          expression = nextExpr,
          result = CalcEngine.evaluate(nextExpr),
          justEvaluated = false,
        )
      }

      is CalcKey.Negate -> {
        if (pane.isError) return pane
        if (pane.expression.isEmpty()) {
          return pane.copy(expression = "−", result = EvalResult.Empty, justEvaluated = false)
        }
        val nextExpr =
          if (pane.justEvaluated) {
            val v = pane.numericValue ?: return pane
            CalcEngine.toPlainToken(v.negate()).replace('-', '−')
          } else {
            toggleSignOfLastNumber(pane.expression)
          }
        pane.copy(
          expression = nextExpr,
          result = CalcEngine.evaluate(nextExpr),
          justEvaluated = false,
        )
      }

      is CalcKey.Backspace -> {
        if (pane.isError) {
          return pane.copy(expression = "", result = EvalResult.Empty, justEvaluated = false)
        }
        if (pane.expression.isEmpty()) return pane
        val nextExpr =
          if (pane.expression.endsWith("(-")) {
            pane.expression.dropLast(2)
          } else {
            pane.expression.dropLast(1)
          }
        pane.copy(
          expression = nextExpr,
          result = CalcEngine.evaluate(nextExpr),
          justEvaluated = false,
        )
      }

      is CalcKey.Equals -> {
        if (pane.expression.isEmpty()) return pane
        val eval = CalcEngine.evaluate(pane.expression)
        when (eval) {
          is EvalResult.Empty -> pane
          is EvalResult.Error -> pane.copy(result = eval, justEvaluated = false)
          is EvalResult.Value -> {
            val plain = CalcEngine.toPlainToken(eval.number)
            val displayExpr = CalcEngine.formatExpressionForDisplay(pane.expression)
            val shouldRecord =
              pane.expression.any { it in BINARY_OPS || it == '%' } &&
                pane.history.firstOrNull()?.let {
                  it.expression == pane.expression && it.resultPlain == plain
                } != true
            val nextHistory =
              if (shouldRecord) {
                (listOf(
                  HistoryEntry(
                    id = nextHistoryId++,
                    paneIndex = pane.index,
                    expression = pane.expression,
                    formattedExpression = displayExpr,
                    resultPlain = plain,
                    resultFormatted = eval.formatted,
                    timestampMillis = System.currentTimeMillis(),
                  )
                ) + pane.history).take(MAX_HISTORY_ITEMS)
              } else {
                pane.history
              }
            pane.copy(
              expression = plain.replace('-', '−'),
              result = eval,
              justEvaluated = true,
              history = nextHistory,
            )
          }
        }
      }

      is CalcKey.Clear -> pane
    }
  }

  private fun currentNumberSegment(expr: String): String {
    var i = expr.length - 1
    while (i >= 0 && (expr[i].isDigit() || expr[i] == '.')) {
      i--
    }
    return expr.substring(i + 1)
  }

  private fun toggleSignOfLastNumber(expr: String): String {
    if (expr.isEmpty()) return "−"
    if (expr == "−") return ""
    // Unwrap trailing (−number) cleanly when toggling sign again
    val wrappedMatch = WRAPPED_NEGATIVE_REGEX.find(expr)
    if (wrappedMatch != null) {
      return expr.removeRange(wrappedMatch.range) + wrappedMatch.groupValues[1]
    }
    var i = expr.length - 1
    while (i >= 0 && (expr[i].isDigit() || expr[i] == '.' || expr[i] == '%')) {
      i--
    }
    // Trailing operator with no number after it -> append unary minus
    if (i == expr.length - 1) {
      return if (expr.endsWith("−") && (expr.length == 1 || expr[expr.length - 2] in BINARY_OPS || expr[expr.length - 2] == '(')) {
        expr.dropLast(1)
      } else {
        expr + "−"
      }
    }
    val prefix = expr.substring(0, i + 1)
    val numPart = expr.substring(i + 1)
    return when {
      prefix == "−" -> numPart
      prefix.endsWith("(−") -> prefix.dropLast(2) + numPart
      prefix.endsWith("−") && prefix.length >= 2 && prefix[prefix.length - 2] in BINARY_OPS -> {
        prefix.dropLast(1) + numPart
      }
      prefix.isEmpty() -> "−$numPart"
      else -> "$prefix(−$numPart)"
    }
  }

  companion object {
    private const val MAX_EXPR_LENGTH = 48
    private const val MAX_HISTORY_ITEMS = 25
    private val BINARY_OPS = setOf('+', '−', '-', '×', '*', '÷', '/')
    private val WRAPPED_NEGATIVE_REGEX = Regex("\\(−([0-9.%]+)\\)$")
  }
}
