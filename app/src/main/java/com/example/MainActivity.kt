package com.example

import android.content.ClipData
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.calc.MultiCalcViewModel
import com.example.calc.ThemePreference
import com.example.calc.UiEvent
import com.example.ui.MultiCalcScreen
import com.example.ui.theme.MultiCalcTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val vm: MultiCalcViewModel = viewModel()
      val state by vm.uiState.collectAsStateWithLifecycle()
      val systemDark = isSystemInDarkTheme()
      val useDark =
        when (state.themePreference) {
          ThemePreference.SYSTEM -> systemDark
          ThemePreference.LIGHT -> false
          ThemePreference.DARK -> true
        }
      val snackbarHostState = remember { SnackbarHostState() }
      val clipboard = LocalClipboard.current
      val prefs = remember { getSharedPreferences("multicalc_prefs", MODE_PRIVATE) }
      val guideShownThisSession = remember { androidx.compose.runtime.mutableStateOf(false) }

      LaunchedEffect(Unit) {
        if (!prefs.getBoolean("has_seen_layout_guide", false)) {
          guideShownThisSession.value = true
          vm.setShowFirstTimeGuide(true)
        }
      }

      LaunchedEffect(state.showFirstTimeGuide) {
        if (guideShownThisSession.value && !state.showFirstTimeGuide) {
          prefs.edit().putBoolean("has_seen_layout_guide", true).apply()
        }
      }

      LaunchedEffect(vm) {
        vm.events.collect { event ->
          when (event) {
            is UiEvent.CopyToClipboard -> {
              val clip = ClipData.newPlainText("MultiCalc Result", event.text)
              clipboard.setClipEntry(ClipEntry(clip))
              snackbarHostState.showSnackbar(
                message = event.message,
                duration = SnackbarDuration.Short,
              )
            }
            is UiEvent.ShowMessage -> {
              snackbarHostState.showSnackbar(
                message = event.message,
                duration = SnackbarDuration.Short,
              )
            }
            is UiEvent.ShowMessageWithUndo -> {
              val res =
                snackbarHostState.showSnackbar(
                  message = event.message,
                  actionLabel = event.actionLabel,
                  duration = SnackbarDuration.Short,
                )
              if (res == SnackbarResult.ActionPerformed) {
                vm.undoLastDeletedHistory()
              }
            }
          }
        }
      }

      MultiCalcTheme(darkTheme = useDark) {
        MultiCalcScreen(
          state = state,
          viewModel = vm,
          isDarkTheme = useDark,
          snackbarHostState = snackbarHostState,
        )
      }
    }
  }
}
