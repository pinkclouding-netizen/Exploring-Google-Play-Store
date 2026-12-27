package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.MultiCalcTheme
import kotlinx.coroutines.delay

@Composable
fun FirstTimeGuideOverlay(
  onDismiss: () -> Unit,
  onTryListMode: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = MultiCalcTheme.colors
  val dismissInteraction = remember { MutableInteractionSource() }

  // Gently cycle mini-grid box count 1 -> 2 -> 3 -> 4 so users see how upper-left numbers divide the box
  var demoCount by remember { mutableIntStateOf(4) }
  LaunchedEffect(Unit) {
    val sequence = listOf(1, 2, 3, 4)
    var i = 0
    while (true) {
      demoCount = sequence[i % sequence.size]
      i++
      delay(1200L)
    }
  }

  val infinite = rememberInfiniteTransition(label = "guide_motion")
  val arrowBounceY by infinite.animateFloat(
    initialValue = -3f,
    targetValue = 4f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "arrow_bounce",
  )
  val pointerUpY by infinite.animateFloat(
    initialValue = 0f,
    targetValue = -5f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pointer_up",
  )
  val listScrollPhase by infinite.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 1600, easing = LinearEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "list_scroll_demo",
  )

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(Color.Black.copy(alpha = 0.56f))
        .clickable(
          interactionSource = dismissInteraction,
          indication = null,
          onClick = onDismiss,
        )
        .testTag("first_time_guide_overlay"),
  ) {
    // Top callout pointers aimed right under the 1-4 count bar and top-right Box/List toggle
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp, top = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.Top,
    ) {
      PointerChip(
        text = stringResource(R.string.guide_pointer_count),
        accent = colors.laneFor(demoCount - 1).accent,
        offsetY = pointerUpY,
      )
      PointerChip(
        text = stringResource(R.string.guide_pointer_layout),
        accent = colors.equalsFill,
        offsetY = pointerUpY,
      )
    }

    // Main clean guide card centered below the pointers
    Surface(
      modifier =
        Modifier
          .align(Alignment.Center)
          .padding(horizontal = 20.dp)
          .widthIn(max = 420.dp)
          .fillMaxWidth()
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {},
          )
          .testTag("first_time_guide_card"),
      shape = RoundedCornerShape(24.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, colors.divider),
      shadowElevation = 12.dp,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.guide_badge),
            style = MaterialTheme.typography.labelMedium,
            color = colors.equalsFill,
          )
          Text(
            text = stringResource(R.string.guide_title),
            style = MaterialTheme.typography.headlineSmall,
            color = colors.ink,
          )
        }

        // Animated Box / Grid demo card
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = colors.surfaceElevated,
          border = BorderStroke(1.dp, colors.divider),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            AnimatedBoxPreview(demoCount = demoCount)

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.GridView,
                  contentDescription = null,
                  tint = colors.ink,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = stringResource(R.string.guide_box_title),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = colors.ink,
                )
              }
              Text(
                text = stringResource(R.string.guide_box_desc),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.5.sp,
                lineHeight = 16.5.sp,
                color = colors.inkMuted,
              )
            }
          }
        }

        // Animated List / Scroll-down demo card
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = colors.surfaceElevated,
          border = BorderStroke(1.dp, colors.divider),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            AnimatedListPreview(scrollPhase = listScrollPhase, arrowOffsetY = arrowBounceY)

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ViewAgenda,
                  contentDescription = null,
                  tint = colors.equalsFill,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = stringResource(R.string.guide_list_title),
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                  color = colors.ink,
                )
              }
              Text(
                text = stringResource(R.string.guide_list_desc),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.5.sp,
                lineHeight = 16.5.sp,
                color = colors.inkMuted,
              )
            }

            Box(
              modifier =
                Modifier
                  .offset(y = arrowBounceY.dp)
                  .size(44.dp)
                  .clip(CircleShape)
                  .background(colors.equalsFill),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Rounded.ArrowDownward,
                contentDescription = stringResource(R.string.scroll_down_cd),
                tint = Color.White,
                modifier = Modifier.size(26.dp),
              )
            }
          }
        }

        // Action buttons
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = onTryListMode,
            modifier = Modifier.weight(1f).height(48.dp).testTag("guide_try_list_button"),
            border = BorderStroke(1.dp, colors.divider),
          ) {
            Text(
              text = stringResource(R.string.guide_try_list),
              color = colors.ink,
              style = MaterialTheme.typography.labelLarge,
            )
          }
          Button(
            onClick = onDismiss,
            modifier = Modifier.weight(1f).height(48.dp).testTag("guide_got_it_button"),
            colors = ButtonDefaults.buttonColors(containerColor = colors.equalsFill),
          ) {
            Text(
              text = stringResource(R.string.guide_got_it),
              color = Color.White,
              style = MaterialTheme.typography.labelLarge,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun PointerChip(
  text: String,
  accent: Color,
  offsetY: Float,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = Modifier.offset(y = offsetY.dp),
  ) {
    Icon(
      imageVector = Icons.Rounded.ArrowUpward,
      contentDescription = null,
      tint = accent,
      modifier = Modifier.size(20.dp),
    )
    Surface(
      shape = RoundedCornerShape(999.dp),
      color = accent,
      shadowElevation = 4.dp,
    ) {
      Text(
        text = text,
        color = Color.White,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      )
    }
  }
}

@Composable
private fun AnimatedBoxPreview(demoCount: Int) {
  val colors = MultiCalcTheme.colors
  Column(
    modifier = Modifier.width(68.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    // Mini 1-2-3-4 indicator row synced with the divided box below
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
      for (n in 1..4) {
        val active = n == demoCount
        val lane = colors.laneFor(n - 1)
        val bg by animateColorAsState(
          targetValue = if (active) lane.accent else lane.wash,
          label = "mini_tab_$n",
        )
        Box(
          modifier =
            Modifier
              .size(14.dp)
              .clip(CircleShape)
              .background(bg),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = n.toString(),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            color = if (active) lane.onAccent else lane.accent,
            lineHeight = 9.sp,
          )
        }
      }
    }

    // Mini screen divided into 1, 2, 3, or 4 color-coded boxes
    Box(
      modifier =
        Modifier
          .width(68.dp)
          .height(58.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(colors.canvas)
          .padding(4.dp),
    ) {
      when (demoCount) {
        1 -> {
          MiniPane(colors.laneA.accent, colors.laneA.wash, Modifier.fillMaxSize())
        }
        2 -> {
          Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxSize()) {
            MiniPane(colors.laneA.accent, colors.laneA.wash, Modifier.weight(1f).fillMaxWidth())
            MiniPane(colors.laneB.accent, colors.laneB.wash, Modifier.weight(1f).fillMaxWidth())
          }
        }
        3 -> {
          Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxSize()) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
              MiniPane(colors.laneA.accent, colors.laneA.wash, Modifier.weight(1f).fillMaxHeight())
              MiniPane(colors.laneB.accent, colors.laneB.wash, Modifier.weight(1f).fillMaxHeight())
            }
            MiniPane(colors.laneC.accent, colors.laneC.wash, Modifier.weight(1f).fillMaxWidth())
          }
        }
        else -> {
          Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxSize()) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
              MiniPane(colors.laneA.accent, colors.laneA.wash, Modifier.weight(1f).fillMaxHeight())
              MiniPane(colors.laneB.accent, colors.laneB.wash, Modifier.weight(1f).fillMaxHeight())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f).fillMaxWidth()) {
              MiniPane(colors.laneC.accent, colors.laneC.wash, Modifier.weight(1f).fillMaxHeight())
              MiniPane(colors.laneD.accent, colors.laneD.wash, Modifier.weight(1f).fillMaxHeight())
            }
          }
        }
      }
    }
  }
}

@Composable
private fun MiniPane(accent: Color, wash: Color, modifier: Modifier = Modifier) {
  Box(
    modifier =
      modifier
        .clip(RoundedCornerShape(4.dp))
        .background(wash)
        .padding(3.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(width = 8.dp, height = 3.dp)
          .clip(RoundedCornerShape(2.dp))
          .background(accent)
          .align(Alignment.TopStart),
    )
  }
}

@Composable
private fun AnimatedListPreview(scrollPhase: Float, arrowOffsetY: Float) {
  val colors = MultiCalcTheme.colors
  val listShift = (-18f * scrollPhase).dp

  Box(
    modifier =
      Modifier
        .width(68.dp)
        .height(74.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(colors.canvas)
        .padding(4.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().offset(y = listShift),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      MiniListCard(colors.laneA.accent, colors.laneA.wash)
      MiniListCard(colors.laneB.accent, colors.laneB.wash)
      MiniListCard(colors.laneC.accent, colors.laneC.wash)
    }

    // Big bouncing downward arrow inside the mini preview
    Box(
      modifier =
        Modifier
          .align(Alignment.BottomCenter)
          .offset(y = arrowOffsetY.dp)
          .size(30.dp)
          .clip(CircleShape)
          .background(colors.equalsFill),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.ArrowDownward,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}

@Composable
private fun MiniListCard(accent: Color, wash: Color) {
  Column(
    modifier =
      Modifier
        .fillMaxWidth()
        .height(26.dp)
        .clip(RoundedCornerShape(5.dp))
        .background(wash)
        .padding(4.dp),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Box(
      modifier =
        Modifier
          .size(width = 14.dp, height = 3.dp)
          .clip(RoundedCornerShape(2.dp))
          .background(accent),
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
      repeat(4) {
        Box(
          modifier =
            Modifier
              .weight(1f)
              .height(6.dp)
              .clip(RoundedCornerShape(2.dp))
              .background(Color.White.copy(alpha = 0.72f)),
        )
      }
    }
  }
}
