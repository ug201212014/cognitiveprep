package com.cognitiveprep.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cognitiveprep.app.R
import com.cognitiveprep.app.model.AppLanguage
import com.cognitiveprep.app.model.Concept
import com.cognitiveprep.app.ui.theme.CognitiveTeal
import com.cognitiveprep.app.ui.theme.GrowthGold
import com.cognitiveprep.app.ui.theme.LocalIsDarkTheme
import com.cognitiveprep.app.ui.theme.MidnightNavy
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun PillBadge(
  text: String,
  bgColor: Color,
  textColor: Color,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier = modifier
      .clip(RoundedCornerShape(50))
      .background(bgColor)
      .padding(horizontal = 10.dp, vertical = 4.dp),
  ) {
    Text(
      text = text,
      color = textColor,
      fontSize = 10.5.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 0.3.sp,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Returns true if the concept was verified/added in the last 3 days (powers the live "✨ New" pulse).
 */
fun isFreshConcept(verifiedAt: String): Boolean {
  if (verifiedAt.isBlank()) return false
  return runCatching {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }
    val verified = fmt.parse(verifiedAt.take(10)) ?: return false
    val diffDays = (Date().time - verified.time) / (24L * 60 * 60 * 1000)
    diffDays in -1..3
  }.getOrDefault(false)
}

@Composable
fun AnimatedAudioWaveform(
  modifier: Modifier = Modifier,
  color: Color = CognitiveTeal,
) {
  val transition = rememberInfiniteTransition(label = "wave")
  val b1 by transition.animateFloat(0.35f, 1f, infiniteRepeatable(tween(420, easing = LinearEasing), RepeatMode.Reverse), label = "b1")
  val b2 by transition.animateFloat(1f, 0.3f, infiniteRepeatable(tween(340, easing = LinearEasing), RepeatMode.Reverse), label = "b2")
  val b3 by transition.animateFloat(0.45f, 0.95f, infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse), label = "b3")
  Canvas(modifier = modifier.height(14.dp).padding(horizontal = 2.dp)) {
    val barW = 2.6.dp.toPx()
    val gap = 2.6.dp.toPx()
    listOf(b1, b2, b3).forEachIndexed { idx, frac ->
      val h = size.height * frac
      drawRoundRect(
        color = color,
        topLeft = Offset(idx * (barW + gap), (size.height - h) / 2f),
        size = Size(barW, h),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f),
      )
    }
  }
}

/**
 * Smooth circular daily progress ring (Zeigarnik Effect) with centered counter label.
 */
@Composable
fun AnimatedProgressRing(
  done: Int,
  total: Int,
  modifier: Modifier = Modifier,
  sizeDp: Dp = 36.dp,
  trackColor: Color = Color.White.copy(alpha = 0.2f),
  progressColor: Color = GrowthGold,
) {
  val target = if (total <= 0) 0f else (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)
  val animated by animateFloatAsState(
    targetValue = target,
    animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
    label = "ring_prog",
  )
  Box(modifier = modifier.size(sizeDp), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val stroke = if (sizeDp <= 36.dp) 3.dp.toPx() else 3.5.dp.toPx()
      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = stroke, cap = StrokeCap.Round),
      )
      if (animated > 0f) {
        drawArc(
          color = progressColor,
          startAngle = -90f,
          sweepAngle = 360f * animated,
          useCenter = false,
          style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
      }
    }
    Text(
      text = "$done/$total",
      fontSize = if (total >= 10 || done >= 10) 8.sp else 9.5.sp,
      letterSpacing = (-0.2).sp,
      maxLines = 1,
      fontWeight = FontWeight.ExtraBold,
      color = Color.White,
    )
  }
}

/**
 * Compact Nano Banana brain companion badge for celebration & empty states.
 */
@Composable
fun MascotCompanionAvatar(
  sizeDp: Dp = 44.dp,
  ringColor: Color = CognitiveTeal,
  modifier: Modifier = Modifier,
) {
  Image(
    painter = painterResource(id = R.drawable.hero_cognitive_prep),
    contentDescription = null,
    contentScale = ContentScale.Crop,
    modifier = modifier
      .size(sizeDp)
      .clip(CircleShape)
      .border(2.dp, ringColor, CircleShape),
  )
}

private data class ConfettiParticle(
  val angleRad: Float,
  val distanceFactor: Float,
  val sizeDp: Float,
  val color: Color,
  val initialRot: Float,
)

/**
 * Non-blocking Peak-End confetti burst overlay in CognitivePrep brand colors.
 */
@Composable
fun ConfettiBurstOverlay(
  triggerKey: Int,
  modifier: Modifier = Modifier,
  onFinished: () -> Unit = {},
) {
  if (triggerKey <= 0) return
  val progress = remember(triggerKey) { Animatable(0f) }
  val particles = remember(triggerKey) {
    val palette = listOf(CognitiveTeal, GrowthGold, Color(0xFF60A5FA), Color(0xFFA78BFA), Color.White)
    List(36) { idx ->
      val rnd = Random(triggerKey * 97 + idx)
      ConfettiParticle(
        angleRad = (rnd.nextFloat() * 2f * PI).toFloat(),
        distanceFactor = 0.25f + rnd.nextFloat() * 0.75f,
        sizeDp = 5f + rnd.nextFloat() * 5f,
        color = palette[idx % palette.size],
        initialRot = rnd.nextFloat() * 360f,
      )
    }
  }

  LaunchedEffect(triggerKey) {
    progress.snapTo(0f)
    progress.animateTo(1f, animationSpec = tween(durationMillis = 1250))
    onFinished()
  }

  val t = progress.value
  if (t >= 1f) return

  Canvas(modifier = modifier.fillMaxSize()) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.32f
    val maxR = size.minDimension * 0.65f
    val alpha = (1f - t).coerceIn(0f, 1f)
    val gravityDrop = t * t * 180.dp.toPx()

    particles.forEach { p ->
      val dist = maxR * p.distanceFactor * kotlin.math.sqrt(t)
      val x = cx + cos(p.angleRad) * dist
      val y = cy + sin(p.angleRad) * dist + gravityDrop
      val sz = p.sizeDp.dp.toPx()
      rotate(degrees = p.initialRot + t * 240f, pivot = Offset(x, y)) {
        drawRoundRect(
          color = p.color.copy(alpha = alpha),
          topLeft = Offset(x - sz / 2f, y - sz * 0.35f),
          size = Size(sz, sz * 0.7f),
          cornerRadius = androidx.compose.ui.geometry.CornerRadius(2f),
        )
      }
    }
  }
}

@Composable
fun SubtleDotGridOverlay(modifier: Modifier = Modifier) {
  val isDark = LocalIsDarkTheme.current
  val dotColor = if (isDark) CognitiveTeal.copy(alpha = 0.05f) else MidnightNavy.copy(alpha = 0.035f)
  Canvas(modifier = modifier.fillMaxSize()) {
    val step = 28.dp.toPx()
    var x = step / 2f
    while (x < size.width) {
      var y = step / 2f
      while (y < size.height) {
        drawCircle(color = dotColor, radius = 1.4.dp.toPx(), center = Offset(x, y))
        y += step
      }
      x += step
    }
  }
}

@Composable
fun LanguageSelectorPill(
  selected: AppLanguage,
  onSelect: (AppLanguage) -> Unit,
  modifier: Modifier = Modifier,
) {
  SingleChoiceSegmentedButtonRow(modifier = modifier) {
    AppLanguage.entries.forEachIndexed { index, lang ->
      val active = lang == selected
      SegmentedButton(
        selected = active,
        onClick = { onSelect(lang) },
        shape = SegmentedButtonDefaults.itemShape(index = index, count = AppLanguage.entries.size),
        icon = {},
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
        colors = SegmentedButtonDefaults.colors(
          activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
          activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          activeBorderColor = CognitiveTeal.copy(alpha = 0.7f),
          inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
          inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
          inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
      ) {
        Text(
          text = lang.label,
          fontSize = 11.sp,
          fontWeight = if (active) FontWeight.ExtraBold else FontWeight.Medium,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

/**
 * Daily 1-Minute Recap Modal: fully bilingual EN/HI lightning review of today's or weak concepts!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecapBottomSheet(
  concepts: List<Concept>,
  language: AppLanguage,
  onDismiss: () -> Unit,
) {
  val isHindi = language == AppLanguage.HINDI
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .padding(horizontal = 20.dp)
        .padding(bottom = 18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .weight(1f, fill = false)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Text(
          text = if (isHindi) "1-मिनट क्विक रिवीज़न" else "Daily 1-Minute Recap",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = if (isHindi) "आज के ज़रूरी कॉन्सेप्ट की झटपट दोहराई।"
          else "Quick memory sweep of today's & key revision concepts.",
          fontSize = 12.sp,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (concepts.isEmpty()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Text(
              text = if (isHindi) "दोहराने के लिए अभी कोई कार्ड उपलब्ध नहीं है।"
              else "No recap cards ready yet — explore Today's batch to begin.",
              fontSize = 13.sp,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.padding(16.dp),
            )
          }
        }

        concepts.take(3).forEachIndexed { idx, c ->
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.Top,
            ) {
              PillBadge("${idx + 1}", MidnightNavy, GrowthGold)
              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (language != AppLanguage.HINDI) {
                  Text(c.termEn, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                  Text(c.takeawayEn, fontSize = 12.5.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (language != AppLanguage.ENGLISH) {
                  Text(
                    c.termHi,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = if (language == AppLanguage.BOTH) 14.sp else 16.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(c.takeawayHi, fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              }
            }
          }
        }
      }

      Button(
        onClick = onDismiss,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = CognitiveTeal,
          contentColor = MidnightNavy,
        ),
      ) {
        Text(if (isHindi) "सब याद हो गया ✓" else "All Locked In ✓", fontWeight = FontWeight.ExtraBold)
      }
    }
  }
}
