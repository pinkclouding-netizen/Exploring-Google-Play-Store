package com.example.calc

import androidx.compose.runtime.Immutable
import java.math.BigDecimal

sealed interface CalcKey {
  data class Digit(val char: Char) : CalcKey

  data object Decimal : CalcKey

  data class Operator(val symbol: Char) : CalcKey // '+', '−', '×', '÷'

  data object Percent : CalcKey

  data object Negate : CalcKey

  data object Clear : CalcKey

  data object Backspace : CalcKey

  data object Equals : CalcKey
}

enum class KeypadMode {
  SHARED,
  SPLIT,
}

enum class SummaryMetric {
  SUM,
  AVG,
  DIFF,
}

@Immutable
data class HistoryEntry(
  val id: Long,
  val paneIndex: Int = 0,
  val expression: String,
  val formattedExpression: String,
  val resultPlain: String,
  val resultFormatted: String,
  val timestampMillis: Long = System.currentTimeMillis(),
)

@Immutable
data class CalcPaneState(
  val index: Int,
  val code: String,
  val label: String,
  val isCustomLabel: Boolean = false,
  val expression: String = "",
  val result: EvalResult = EvalResult.Empty,
  val justEvaluated: Boolean = false,
  val history: List<HistoryEntry> = emptyList(),
) {
  val displayExpression: String
    get() = CalcEngine.formatExpressionForDisplay(expression)

  val primaryValueText: String
    get() =
      when (val r = result) {
        is EvalResult.Empty -> "0"
        is EvalResult.Value -> r.formatted
        is EvalResult.Error ->
          when (r.kind) {
            CalcErrorKind.DIVIDE_BY_ZERO -> "÷ 0"
            CalcErrorKind.INVALID -> "Error"
          }
      }

  val numericValue: BigDecimal?
    get() = (result as? EvalResult.Value)?.number

  val isError: Boolean
    get() = result is EvalResult.Error

  val hasContent: Boolean
    get() = expression.isNotEmpty()
}

@Immutable
data class SummaryStats(
  val count: Int,
  val sum: BigDecimal,
  val sumFormatted: String,
  val avg: BigDecimal,
  val avgFormatted: String,
  val diffAB: BigDecimal?,
  val diffABFormatted: String?,
  val range: BigDecimal?,
  val rangeFormatted: String?,
)

enum class ThemePreference {
  SYSTEM,
  LIGHT,
  DARK,
}

@Immutable
data class MultiCalcUiState(
  val panes: List<CalcPaneState> = defaultPanes(),
  val visibleCount: Int = 2,
  val activePaneIndex: Int = 0,
  val syncAll: Boolean = false,
  val keypadMode: KeypadMode = KeypadMode.SHARED,
  val keypadHeightFraction: Float = DEFAULT_KEYPAD_FRACTION,
  val selectedSummaryMetric: SummaryMetric = SummaryMetric.SUM,
  val themePreference: ThemePreference = ThemePreference.LIGHT,
  val showSummarySheet: Boolean = false,
  val showResetConfirmDialog: Boolean = false,
  val showHistorySheet: Boolean = false,
  val showClearHistoryConfirmDialog: Boolean = false,
  val showFirstTimeGuide: Boolean = false,
  val hasToggledLayoutOnce: Boolean = false,
  val renamingPaneIndex: Int? = null,
  val sendSourcePaneIndex: Int? = null,
  val historyPaneIndex: Int? = null,
) {
  val visiblePanes: List<CalcPaneState>
    get() = panes.take(visibleCount)

  val activePane: CalcPaneState
    get() = panes.getOrElse(activePaneIndex) { panes.first() }

  val allHistoryCount: Int
    get() = panes.sumOf { it.history.size }

  val filteredHistory: List<HistoryEntry>
    get() =
      if (historyPaneIndex == null) {
        panes.flatMap { it.history }.sortedByDescending { it.id }
      } else {
        panes.getOrNull(historyPaneIndex)?.history.orEmpty().sortedByDescending { it.id }
      }

  val summaryStats: SummaryStats?
    get() {
      val numericValues = visiblePanes.mapNotNull { it.numericValue }
      if (numericValues.isEmpty()) return null
      val sum = numericValues.fold(BigDecimal.ZERO) { acc, v -> acc.add(v) }
      val avg =
        sum.divide(
          BigDecimal(numericValues.size),
          java.math.MathContext(16, java.math.RoundingMode.HALF_UP),
        )
      val a = panes.getOrNull(0)?.numericValue
      val b = panes.getOrNull(1)?.numericValue
      val diffAB = if (a != null && b != null) a.subtract(b) else null
      val max = numericValues.maxOrNull()
      val min = numericValues.minOrNull()
      val range =
        if (numericValues.size >= 2 && max != null && min != null) max.subtract(min) else null

      return SummaryStats(
        count = numericValues.size,
        sum = sum,
        sumFormatted = CalcEngine.formatNumber(sum),
        avg = avg,
        avgFormatted = CalcEngine.formatNumber(avg),
        diffAB = diffAB,
        diffABFormatted = diffAB?.let { CalcEngine.formatNumber(it) },
        range = range,
        rangeFormatted = range?.let { CalcEngine.formatNumber(it) },
      )
    }

  companion object {
    const val DEFAULT_KEYPAD_FRACTION = 0.54f
    const val MIN_KEYPAD_FRACTION = 0.36f
    const val MAX_KEYPAD_FRACTION = 0.72f

    fun defaultPanes(): List<CalcPaneState> =
      listOf(
        CalcPaneState(index = 0, code = "A", label = "Calc A"),
        CalcPaneState(index = 1, code = "B", label = "Calc B"),
        CalcPaneState(index = 2, code = "C", label = "Calc C"),
        CalcPaneState(index = 3, code = "D", label = "Calc D"),
      )
  }
}

sealed interface UiEvent {
  data class CopyToClipboard(val text: String, val message: String) : UiEvent

  data class ShowMessage(val message: String) : UiEvent

  data class ShowMessageWithUndo(val message: String, val actionLabel: String = "Undo") : UiEvent
}
