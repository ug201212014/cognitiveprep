package com.cognitiveprep.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cognitiveprep.app.ui.theme.CognitiveTeal
import com.cognitiveprep.app.ui.theme.CognitiveTealAccessibleLight
import com.cognitiveprep.app.ui.theme.GrowthGold
import com.cognitiveprep.app.ui.theme.GrowthGoldAccessibleLight
import com.cognitiveprep.app.ui.theme.LocalIsDarkTheme

/**
 * Geometric low-poly brain + upward growth arrow logo inspired directly
 * by the Cognitive Prep Facebook brand mark.
 */
@Composable
fun CognitivePrepBrainIcon(
  modifier: Modifier = Modifier,
  size: Dp = 36.dp,
) {
  Canvas(modifier = modifier.size(size)) {
    val sx = this.size.width / 64f
    val sy = this.size.height / 64f
    fun pt(x: Float, y: Float) = Offset(x * sx, y * sy)

    // Left brain hemisphere (warm gold facets)
    val leftBase = Path().apply {
      moveTo(30f * sx, 9f * sy)
      lineTo(17f * sx, 16f * sy)
      lineTo(12f * sx, 30f * sy)
      lineTo(20f * sx, 43f * sy)
      lineTo(30f * sx, 50f * sy)
      close()
    }
    drawPath(leftBase, color = GrowthGold)

    val leftTop = Path().apply {
      moveTo(30f * sx, 9f * sy)
      lineTo(21f * sx, 24f * sy)
      lineTo(30f * sx, 31f * sy)
      close()
    }
    drawPath(leftTop, color = Color(0xFFF3CB71))

    val leftLow = Path().apply {
      moveTo(12f * sx, 30f * sy)
      lineTo(21f * sx, 24f * sy)
      lineTo(20f * sx, 43f * sy)
      close()
    }
    drawPath(leftLow, color = Color(0xFFC49230))

    // Right brain hemisphere (cognitive teal facets)
    val rightBase = Path().apply {
      moveTo(34f * sx, 9f * sy)
      lineTo(47f * sx, 16f * sy)
      lineTo(52f * sx, 30f * sy)
      lineTo(44f * sx, 43f * sy)
      lineTo(34f * sx, 50f * sy)
      close()
    }
    drawPath(rightBase, color = CognitiveTeal)

    val rightTop = Path().apply {
      moveTo(34f * sx, 9f * sy)
      lineTo(43f * sx, 24f * sy)
      lineTo(34f * sx, 31f * sy)
      close()
    }
    drawPath(rightTop, color = Color(0xFF7AD3DC))

    val rightLow = Path().apply {
      moveTo(52f * sx, 30f * sy)
      lineTo(43f * sx, 24f * sy)
      lineTo(44f * sx, 43f * sy)
      close()
    }
    drawPath(rightLow, color = Color(0xFF2A8B98))

    // Upward zigzag growth arrow
    val arrowPath = Path().apply {
      moveTo(11f * sx, 49f * sy)
      lineTo(25f * sx, 35f * sy)
      lineTo(32f * sx, 42f * sy)
      lineTo(51f * sx, 19f * sy)
    }
    drawPath(
      path = arrowPath,
      color = Color.White,
      style = Stroke(width = 5.2f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawLine(
      color = Color.White,
      start = pt(41f, 19f),
      end = pt(51f, 19f),
      strokeWidth = 5.2f * sx,
      cap = StrokeCap.Round,
    )
    drawLine(
      color = Color.White,
      start = pt(51f, 19f),
      end = pt(51f, 29f),
      strokeWidth = 5.2f * sx,
      cap = StrokeCap.Round,
    )
  }
}

@Composable
fun CognitivePrepWordmark(
  fontSize: TextUnit = 19.sp,
  letterSpacing: TextUnit = (-0.3).sp,
  onDarkBackground: Boolean = LocalIsDarkTheme.current,
) {
  val leftColor = if (onDarkBackground) CognitiveTeal else CognitiveTealAccessibleLight
  val rightColor = if (onDarkBackground) GrowthGold else GrowthGoldAccessibleLight
  Text(
    text = buildAnnotatedString {
      withStyle(SpanStyle(color = leftColor, fontWeight = FontWeight.ExtraBold)) {
        append("COGNITIVE")
      }
      withStyle(SpanStyle(color = rightColor, fontWeight = FontWeight.ExtraBold)) {
        append("PREP")
      }
    },
    fontSize = fontSize,
    letterSpacing = letterSpacing,
  )
}

@Composable
fun CognitivePrepBrandRow(
  iconSize: Dp = 32.dp,
  fontSize: TextUnit = 18.sp,
  onDarkBackground: Boolean = LocalIsDarkTheme.current,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    CognitivePrepBrainIcon(size = iconSize)
    CognitivePrepWordmark(fontSize = fontSize, onDarkBackground = onDarkBackground)
  }
}
