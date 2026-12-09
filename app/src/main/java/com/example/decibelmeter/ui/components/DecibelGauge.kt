package com.example.decibelmeter.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.decibelmeter.ui.theme.CautionAmber
import com.example.decibelmeter.ui.theme.DangerRed
import com.example.decibelmeter.ui.theme.InstrumentOutline
import com.example.decibelmeter.ui.theme.InstrumentSurfaceVariant
import com.example.decibelmeter.ui.theme.SafeGreen
import com.example.decibelmeter.ui.theme.TextPrimary
import com.example.decibelmeter.ui.theme.TextSecondary
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private const val MIN_DB = 0f
private const val MAX_DB = 110f
private const val START_ANGLE = 150f
private const val SWEEP_ANGLE = 240f

/**
 * 根据分贝值返回对应的语义化状态色。
 */
fun decibelStatusColor(db: Float): Color = when {
    db < 60f -> SafeGreen
    db < 80f -> CautionAmber
    else -> DangerRed
}

/**
 * 高精度自定义 Canvas 分贝仪表盘组件。
 *
 * @param currentDb 当前实时分贝值
 * @param isMonitoring 是否处于监测中（暂停时指针保持最后读数，颜色略微柔和）
 */
@Composable
fun DecibelGauge(
    currentDb: Float,
    isMonitoring: Boolean,
    modifier: Modifier = Modifier
) {
    val clampedDb = currentDb.coerceIn(MIN_DB, MAX_DB)
    val animatedDb by animateFloatAsState(
        targetValue = clampedDb,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "decibel_needle_anim"
    )

    val activeColor = decibelStatusColor(animatedDb)
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = TextSecondary.toArgb()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.MONOSPACE
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        val gaugeWidthDp = maxWidth.value
        val valueFontSize = (gaugeWidthDp * 0.13f).coerceIn(26f, 48f).sp
        val unitFontSize = (gaugeWidthDp * 0.038f).coerceIn(11f, 14f).sp
        val bottomPadding = (gaugeWidthDp * 0.035f).dp

        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val diameter = size.minDimension
            val radius = diameter / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            val arcRadius = radius * 0.90f
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
            val arcStrokeWidth = diameter * 0.032f

            // 1. 底层背景圆弧轨道
            drawArc(
                color = InstrumentSurfaceVariant,
                startAngle = START_ANGLE,
                sweepAngle = SWEEP_ANGLE,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStrokeWidth, cap = StrokeCap.Round)
            )

            // 2. 分段彩色背景弧（低/中/高音量区段）
            val greenSweep = (60f / MAX_DB) * SWEEP_ANGLE
            val amberSweep = (20f / MAX_DB) * SWEEP_ANGLE
            val redSweep = (30f / MAX_DB) * SWEEP_ANGLE

            drawArc(
                color = SafeGreen.copy(alpha = 0.28f),
                startAngle = START_ANGLE,
                sweepAngle = greenSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStrokeWidth, cap = StrokeCap.Butt)
            )
            drawArc(
                color = CautionAmber.copy(alpha = 0.28f),
                startAngle = START_ANGLE + greenSweep,
                sweepAngle = amberSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStrokeWidth, cap = StrokeCap.Butt)
            )
            drawArc(
                color = DangerRed.copy(alpha = 0.28f),
                startAngle = START_ANGLE + greenSweep + amberSweep,
                sweepAngle = redSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStrokeWidth, cap = StrokeCap.Butt)
            )

            // 3. 实时进度高亮弧
            val currentSweep = ((animatedDb - MIN_DB) / (MAX_DB - MIN_DB)) * SWEEP_ANGLE
            if (currentSweep > 0.5f) {
                drawArc(
                    color = if (isMonitoring) activeColor else activeColor.copy(alpha = 0.55f),
                    startAngle = START_ANGLE,
                    sweepAngle = currentSweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = arcStrokeWidth, cap = StrokeCap.Round)
                )
            }

            // 4. 刻度线与主刻度数字标签（0 ~ 110 dB）
            labelPaint.textSize = diameter * 0.044f
            val outerTickRadius = radius * 0.82f
            val labelRadius = radius * 0.65f

            for (dbStep in 0..110 step 2) {
                val fraction = dbStep / MAX_DB
                val angleDeg = START_ANGLE + fraction * SWEEP_ANGLE
                val angleRad = Math.toRadians(angleDeg.toDouble())
                val cosA = cos(angleRad).toFloat()
                val sinA = sin(angleRad).toFloat()

                val isMajor = dbStep % 10 == 0
                val isMedium = dbStep % 5 == 0 && !isMajor

                val tickLength = when {
                    isMajor -> radius * 0.085f
                    isMedium -> radius * 0.055f
                    else -> radius * 0.032f
                }
                val tickWidth = when {
                    isMajor -> 3.2f
                    isMedium -> 2.0f
                    else -> 1.2f
                }
                val tickColor = when {
                    isMajor -> TextPrimary.copy(alpha = 0.85f)
                    isMedium -> TextSecondary.copy(alpha = 0.65f)
                    else -> InstrumentOutline
                }

                val startOffset = Offset(
                    center.x + outerTickRadius * cosA,
                    center.y + outerTickRadius * sinA
                )
                val endOffset = Offset(
                    center.x + (outerTickRadius - tickLength) * cosA,
                    center.y + (outerTickRadius - tickLength) * sinA
                )

                drawLine(
                    color = tickColor,
                    start = startOffset,
                    end = endOffset,
                    strokeWidth = tickWidth,
                    cap = StrokeCap.Round
                )

                if (isMajor) {
                    val textX = center.x + labelRadius * cosA
                    val textY = center.y + labelRadius * sinA + labelPaint.textSize * 0.35f
                    drawContext.canvas.nativeCanvas.drawText(
                        dbStep.toString(),
                        textX,
                        textY,
                        labelPaint
                    )
                }
            }

            // 5. 动态指针
            val needleAngleDeg = START_ANGLE + ((animatedDb - MIN_DB) / (MAX_DB - MIN_DB)) * SWEEP_ANGLE
            val needleRad = Math.toRadians(needleAngleDeg.toDouble())
            val cosN = cos(needleRad).toFloat()
            val sinN = sin(needleRad).toFloat()
            val perpCos = -sinN
            val perpSin = cosN

            val tipRadius = radius * 0.76f
            val tailRadius = radius * 0.14f
            val baseHalfWidth = diameter * 0.014f

            val tip = Offset(center.x + tipRadius * cosN, center.y + tipRadius * sinN)
            val tail = Offset(center.x - tailRadius * cosN, center.y - tailRadius * sinN)
            val leftBase = Offset(center.x + baseHalfWidth * perpCos, center.y + baseHalfWidth * perpSin)
            val rightBase = Offset(center.x - baseHalfWidth * perpCos, center.y - baseHalfWidth * perpSin)

            val needlePath = Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(leftBase.x, leftBase.y)
                lineTo(tail.x, tail.y)
                lineTo(rightBase.x, rightBase.y)
                close()
            }

            drawPath(
                path = needlePath,
                brush = Brush.linearGradient(
                    colors = listOf(activeColor, TextPrimary),
                    start = tail,
                    end = tip
                )
            )

            // 6. 中心枢轴圆环
            drawCircle(
                color = InstrumentSurfaceVariant,
                radius = diameter * 0.052f,
                center = center
            )
            drawCircle(
                color = activeColor,
                radius = diameter * 0.026f,
                center = center
            )
        }

        // 底部开口处显示实时等宽数字与单位
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = bottomPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = String.format(Locale.US, "%.1f", animatedDb),
                color = TextPrimary,
                fontSize = valueFontSize,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = if (isMonitoring) "dB · 实时估算" else "dB · 已暂停",
                color = if (isMonitoring) activeColor else TextSecondary,
                fontSize = unitFontSize,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
