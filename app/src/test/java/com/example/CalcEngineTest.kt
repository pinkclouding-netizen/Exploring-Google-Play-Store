package com.example

import com.example.calc.CalcErrorKind
import com.example.calc.CalcEngine
import com.example.calc.CalcKey
import com.example.calc.EvalResult
import com.example.calc.MultiCalcViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalcEngineTest {

  @Test
  fun `basic arithmetic and operator precedence`() {
    val result = CalcEngine.evaluate("12+4×3") as EvalResult.Value
    assertEquals("24", result.formatted)
  }

  @Test
  fun `exact decimal arithmetic avoids floating point error`() {
    val result = CalcEngine.evaluate("0.1+0.2") as EvalResult.Value
    assertEquals("0.3", result.formatted)
  }

  @Test
  fun `smart percent for add subtract and multiply`() {
    assertEquals("110", (CalcEngine.evaluate("100+10%") as EvalResult.Value).formatted)
    assertEquals("80", (CalcEngine.evaluate("100−20%") as EvalResult.Value).formatted)
    assertEquals("30", (CalcEngine.evaluate("200×15%") as EvalResult.Value).formatted)
    assertEquals("0.5", (CalcEngine.evaluate("50%") as EvalResult.Value).formatted)
  }

  @Test
  fun `division by zero returns error`() {
    val result = CalcEngine.evaluate("42÷0")
    assertTrue(result is EvalResult.Error && result.kind == CalcErrorKind.DIVIDE_BY_ZERO)
  }

  @Test
  fun `trailing operator gives calm live preview`() {
    val result = CalcEngine.evaluate("25+") as EvalResult.Value
    assertEquals("25", result.formatted)
  }

  @Test
  fun `sync all updates all visible calculators simultaneously`() {
    val vm = MultiCalcViewModel()
    vm.setVisibleCount(3)
    vm.onPaneKey(0, CalcKey.Digit('1'))
    vm.onPaneKey(0, CalcKey.Digit('0'))
    vm.onPaneKey(1, CalcKey.Digit('2'))
    vm.onPaneKey(1, CalcKey.Digit('0'))
    vm.onPaneKey(2, CalcKey.Digit('3'))
    vm.onPaneKey(2, CalcKey.Digit('0'))

    vm.toggleSyncAll()
    vm.onSharedKey(CalcKey.Operator('+'))
    vm.onSharedKey(CalcKey.Digit('5'))
    vm.onSharedKey(CalcKey.Equals)

    val panes = vm.uiState.value.visiblePanes
    assertEquals("15", panes[0].primaryValueText)
    assertEquals("25", panes[1].primaryValueText)
    assertEquals("35", panes[2].primaryValueText)
    assertEquals("75", vm.uiState.value.summaryStats?.sumFormatted)
    assertEquals("25", vm.uiState.value.summaryStats?.avgFormatted)
  }

  @Test
  fun `send value between panes adds cleanly`() {
    val vm = MultiCalcViewModel()
    vm.onPaneKey(0, CalcKey.Digit('1'))
    vm.onPaneKey(0, CalcKey.Digit('5'))
    vm.onPaneKey(1, CalcKey.Digit('1'))
    vm.onPaneKey(1, CalcKey.Digit('0'))

    vm.sendPaneValue(sourceIndex = 0, targetIndex = 1, addToExisting = true)
    assertEquals("25", vm.uiState.value.panes[1].primaryValueText)
  }

  @Test
  fun `toggle sign unwraps parenthesized negative cleanly`() {
    val vm = MultiCalcViewModel()
    vm.onPaneKey(0, CalcKey.Digit('1'))
    vm.onPaneKey(0, CalcKey.Digit('0'))
    vm.onPaneKey(0, CalcKey.Operator('+'))
    vm.onPaneKey(0, CalcKey.Digit('5'))
    vm.onPaneKey(0, CalcKey.Negate)
    assertEquals("5", vm.uiState.value.panes[0].primaryValueText)
    vm.onPaneKey(0, CalcKey.Negate)
    assertEquals("15", vm.uiState.value.panes[0].primaryValueText)
  }

  @Test
  fun `supports 1 to 4 calculators and clamps out-of-range counts`() {
    val vm = MultiCalcViewModel()
    vm.setVisibleCount(4)
    assertEquals(4, vm.uiState.value.visibleCount)
    assertEquals(4, vm.uiState.value.visiblePanes.size)

    vm.setVisibleCount(9)
    assertEquals(4, vm.uiState.value.visibleCount)

    vm.toggleSyncAll()
    vm.onSharedKey(CalcKey.Digit('5'))
    vm.onSharedKey(CalcKey.Operator('×'))
    vm.onSharedKey(CalcKey.Digit('2'))
    vm.onSharedKey(CalcKey.Equals)
    assertEquals("40", vm.uiState.value.summaryStats?.sumFormatted)

    vm.setVisibleCount(1)
    assertEquals(1, vm.uiState.value.visibleCount)
    assertEquals(false, vm.uiState.value.syncAll)
    assertEquals(0, vm.uiState.value.activePaneIndex)

    vm.setVisibleCount(0)
    assertEquals(1, vm.uiState.value.visibleCount)
  }

  @Test
  fun `split ratio clamps safely and cycles presets`() {
    val vm = MultiCalcViewModel()
    vm.setKeypadHeightFraction(0.95f)
    assertEquals(0.72f, vm.uiState.value.keypadHeightFraction, 0.001f)

    vm.setKeypadHeightFraction(0.10f)
    assertEquals(0.36f, vm.uiState.value.keypadHeightFraction, 0.001f)

    vm.cycleSplitRatio()
    assertEquals(0.54f, vm.uiState.value.keypadHeightFraction, 0.001f)
    vm.cycleSplitRatio()
    assertEquals(0.66f, vm.uiState.value.keypadHeightFraction, 0.001f)
    vm.cycleSplitRatio()
    assertEquals(0.42f, vm.uiState.value.keypadHeightFraction, 0.001f)

    vm.resetSplitRatio()
    assertEquals(0.54f, vm.uiState.value.keypadHeightFraction, 0.001f)
  }

  @Test
  fun `history tracks panes, supports single delete with undo, and clears cleanly`() {
    val vm = MultiCalcViewModel()
    vm.onPaneKey(0, CalcKey.Digit('6'))
    vm.onPaneKey(0, CalcKey.Operator('×'))
    vm.onPaneKey(0, CalcKey.Digit('7'))
    vm.onPaneKey(0, CalcKey.Equals)

    vm.onPaneKey(1, CalcKey.Digit('9'))
    vm.onPaneKey(1, CalcKey.Operator('+'))
    vm.onPaneKey(1, CalcKey.Digit('4'))
    vm.onPaneKey(1, CalcKey.Equals)

    vm.openGlobalHistory()
    assertEquals(2, vm.uiState.value.filteredHistory.size)

    // Filter to Calc A
    vm.setHistoryFilter(0)
    assertEquals(1, vm.uiState.value.filteredHistory.size)
    val entryA = vm.uiState.value.filteredHistory.first()
    assertEquals("42", entryA.resultFormatted)

    // Delete single entry and restore with undo
    vm.deleteHistoryEntry(entryA)
    assertEquals(0, vm.uiState.value.filteredHistory.size)
    assertEquals(1, vm.uiState.value.allHistoryCount)

    vm.undoLastDeletedHistory()
    assertEquals(1, vm.uiState.value.filteredHistory.size)
    assertEquals(2, vm.uiState.value.allHistoryCount)

    // Clear all
    vm.setHistoryFilter(null)
    vm.requestClearHistory()
    assertTrue(vm.uiState.value.showClearHistoryConfirmDialog)
    vm.confirmClearHistory()
    assertEquals(0, vm.uiState.value.allHistoryCount)
  }
}
