package com.iamfocused.app.ui.lockscreen

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.iamfocused.app.ui.components.bi
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

private data class SnowParticle(
    var x: Float,
    var y: Float,
    val radiusDp: Float,
    val speedY: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val phase: Float,
    val alpha: Float,
    val tint: Color
)

private data class LeafParticle(
    var x: Float,
    var y: Float,
    val sizeDp: Float,
    val speedY: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val phase: Float,
    var rotationDeg: Float,
    val spinSpeed: Float,
    val color: Color,
    val alpha: Float
)

private val LEAF_PALETTE = listOf(
    Color(0xFF34D399), // Emerald
    Color(0xFFFBBF24), // Amber Gold
    Color(0xFFFB7185), // Coral Rose
    Color(0xFFF97316), // Warm Orange
    Color(0xFF38BDF8), // Sky Teal
    Color(0xFFA78BFA)  // Soft Violet
)

private val SNOW_TINTS = listOf(
    Color(0xFFFFFFFF),
    Color(0xFFE0F2FE),
    Color(0xFFD1FAE5)
)

@Composable
fun AuroraSnowAndLeavesBackground(modifier: Modifier = Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val transition = rememberInfiniteTransition(label = "aurora")

    val driftA by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(22000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "driftA"
    )
    val driftB by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(28000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "driftB"
    )

    val snowParticles = remember {
        val rng = Random(4701)
        List(32) {
            SnowParticle(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                radiusDp = 1.8f + rng.nextFloat() * 3.4f,
                speedY = 0.035f + rng.nextFloat() * 0.055f,
                swayAmp = 0.008f + rng.nextFloat() * 0.015f,
                swayFreq = 1.2f + rng.nextFloat() * 1.8f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                alpha = 0.28f + rng.nextFloat() * 0.55f,
                tint = SNOW_TINTS[it % SNOW_TINTS.size]
            )
        }
    }

    val leafParticles = remember {
        val rng = Random(9137)
        List(16) {
            LeafParticle(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                sizeDp = 9f + rng.nextFloat() * 7f,
                speedY = 0.045f + rng.nextFloat() * 0.055f,
                swayAmp = 0.018f + rng.nextFloat() * 0.025f,
                swayFreq = 1.0f + rng.nextFloat() * 1.4f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                rotationDeg = rng.nextFloat() * 360f,
                spinSpeed = (if (rng.nextBoolean()) 1f else -1f) * (22f + rng.nextFloat() * 38f),
                color = LEAF_PALETTE[it % LEAF_PALETTE.size],
                alpha = 0.55f + rng.nextFloat() * 0.35f
            )
        }
    }

    var frameTickNanos by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var lastNanos = 0L
            while (true) {
                kotlinx.coroutines.delay(33L)
                withFrameNanos { nowNanos ->
                    if (lastNanos == 0L) lastNanos = nowNanos
                    val dt = ((nowNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.08f)
                    lastNanos = nowNanos

                    for (s in snowParticles) {
                        s.y += s.speedY * dt
                        if (s.y > 1.05f) {
                            s.y = -0.04f
                            s.x = Random.nextFloat()
                        }
                    }

                    for (leaf in leafParticles) {
                        leaf.y += leaf.speedY * dt
                        leaf.rotationDeg = (leaf.rotationDeg + leaf.spinSpeed * dt) % 360f
                        if (leaf.y > 1.08f) {
                            leaf.y = -0.06f
                            leaf.x = Random.nextFloat()
                        }
                    }

                    frameTickNanos = nowNanos
                }
            }
        }
    }

    val leafPath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        // Base deep colorful night gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF090D1F),
                    Color(0xFF0E1D2B),
                    Color(0xFF17122B),
                    Color(0xFF0A0F1A)
                )
            )
        )

        // Drifting soft aurora glows
        val w = size.width
        val h = size.height

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x442DD4BF), Color.Transparent),
                center = Offset(w * (0.18f + 0.22f * driftA), h * (0.20f + 0.08f * driftB)),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * (0.18f + 0.22f * driftA), h * (0.20f + 0.08f * driftB))
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x3D818CF8), Color.Transparent),
                center = Offset(w * (0.85f - 0.24f * driftB), h * (0.45f + 0.12f * driftA)),
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = Offset(w * (0.85f - 0.24f * driftB), h * (0.45f + 0.12f * driftA))
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x33FB7185), Color.Transparent),
                center = Offset(w * (0.30f + 0.35f * driftB), h * (0.82f - 0.10f * driftA)),
                radius = w * 0.65f
            ),
            radius = w * 0.65f,
            center = Offset(w * (0.30f + 0.35f * driftB), h * (0.82f - 0.10f * driftA))
        )

        val timeSec = frameTickNanos / 1_000_000_000f

        // Snowflakes
        for (s in snowParticles) {
            val swayX = sin(timeSec * s.swayFreq + s.phase) * s.swayAmp
            val cx = ((s.x + swayX).coerceIn(-0.05f, 1.05f)) * w
            val cy = s.y * h
            val r = s.radiusDp.dp.toPx()

            drawCircle(
                color = s.tint.copy(alpha = s.alpha * 0.35f),
                radius = r * 1.9f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = s.tint.copy(alpha = s.alpha),
                radius = r,
                center = Offset(cx, cy)
            )
        }

        // Colorful falling leaves
        for (leaf in leafParticles) {
            val swayX = sin(timeSec * leaf.swayFreq + leaf.phase) * leaf.swayAmp
            val cx = ((leaf.x + swayX).coerceIn(-0.08f, 1.08f)) * w
            val cy = leaf.y * h
            val len = leaf.sizeDp.dp.toPx()
            val halfW = len * 0.44f

            rotate(degrees = leaf.rotationDeg, pivot = Offset(cx, cy)) {
                leafPath.reset()
                leafPath.moveTo(cx, cy - len * 0.55f)
                leafPath.cubicTo(
                    cx + halfW, cy - len * 0.25f,
                    cx + halfW, cy + len * 0.25f,
                    cx, cy + len * 0.55f
                )
                leafPath.cubicTo(
                    cx - halfW, cy + len * 0.25f,
                    cx - halfW, cy - len * 0.25f,
                    cx, cy - len * 0.55f
                )
                leafPath.close()

                drawPath(
                    path = leafPath,
                    color = leaf.color.copy(alpha = leaf.alpha)
                )
                drawLine(
                    color = Color.White.copy(alpha = leaf.alpha * 0.45f),
                    start = Offset(cx, cy - len * 0.42f),
                    end = Offset(cx, cy + len * 0.62f),
                    strokeWidth = 1.1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun ColorfulCircularTimer(
    clockText: String,
    unlockTimeText: String,
    remainingRatio: Float,
    isLongHours: Boolean,
    isBangla: Boolean,
    modifier: Modifier = Modifier
) {
    val sweepAngle = 360f * remainingRatio.coerceIn(0f, 1f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(292.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 12.dp.toPx()
            val glowStrokePx = 24.dp.toPx()
            val arcColors = listOf(
                Color(0xFF2DD4BF),
                Color(0xFF38BDF8),
                Color(0xFF818CF8),
                Color(0xFFF472B6),
                Color(0xFFFBBF24),
                Color(0xFF2DD4BF)
            )
            val sweepBrush = Brush.sweepGradient(colors = arcColors)

            // Frosted inner glass disc
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x20FFFFFF), Color(0x08FFFFFF)),
                    center = center,
                    radius = size.minDimension * 0.44f
                ),
                radius = size.minDimension * 0.44f
            )

            // Track ring
            drawArc(
                color = Color.White.copy(alpha = 0.10f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (sweepAngle > 0.5f) {
                // Soft colorful halo
                rotate(degrees = -90f) {
                    drawArc(
                        brush = sweepBrush,
                        startAngle = 0f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        alpha = 0.25f,
                        style = Stroke(width = glowStrokePx, cap = StrokeCap.Round)
                    )
                    drawArc(
                        brush = sweepBrush,
                        startAngle = 0f,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }

                // Glowing leading dot at tip of remaining arc
                val tipRad = Math.toRadians((-90f + sweepAngle).toDouble())
                val radius = (size.minDimension - strokePx) / 2f
                val tipX = center.x + (radius * cos(tipRad)).toFloat()
                val tipY = center.y + (radius * sin(tipRad)).toFloat()
                drawCircle(
                    color = Color.White,
                    radius = strokePx * 0.42f,
                    center = Offset(tipX, tipY)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 26.dp)
        ) {
            ColoredSandTimer(
                remainingRatio = remainingRatio,
                modifier = Modifier.size(width = 50.dp, height = 64.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = clockText,
                fontSize = if (isLongHours) 30.sp else 36.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                letterSpacing = 1.5.sp
            )
            Text(
                text = bi(isBangla, "Unlocks $unlockTimeText", "আনলক $unlockTimeText"),
                color = Color(0xFFCBD5E1),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
fun ColoredSandTimer(
    remainingRatio: Float,
    modifier: Modifier = Modifier
) {
    val clampedRemaining = remainingRatio.coerceIn(0f, 1f)
    val elapsedRatio = 1f - clampedRemaining

    val infiniteTransition = rememberInfiniteTransition(label = "sand_fall")
    val fallPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "fallPhase"
    )

    val topBulbPath = remember { Path() }
    val bottomBulbPath = remember { Path() }
    val moundPath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val capYTop = h * 0.06f
        val capYBot = h * 0.94f
        val leftX = w * 0.16f
        val rightX = w * 0.84f
        val cx = w * 0.5f
        val cy = h * 0.5f
        val neckHalf = w * 0.055f

        topBulbPath.reset()
        topBulbPath.moveTo(leftX, capYTop)
        topBulbPath.lineTo(rightX, capYTop)
        topBulbPath.cubicTo(
            rightX, cy - h * 0.12f,
            cx + neckHalf * 2.2f, cy - h * 0.06f,
            cx + neckHalf, cy
        )
        topBulbPath.lineTo(cx - neckHalf, cy)
        topBulbPath.cubicTo(
            cx - neckHalf * 2.2f, cy - h * 0.06f,
            leftX, cy - h * 0.12f,
            leftX, capYTop
        )
        topBulbPath.close()

        bottomBulbPath.reset()
        bottomBulbPath.moveTo(cx - neckHalf, cy)
        bottomBulbPath.lineTo(cx + neckHalf, cy)
        bottomBulbPath.cubicTo(
            cx + neckHalf * 2.2f, cy + h * 0.06f,
            rightX, cy + h * 0.12f,
            rightX, capYBot
        )
        bottomBulbPath.lineTo(leftX, capYBot)
        bottomBulbPath.cubicTo(
            leftX, cy + h * 0.12f,
            cx - neckHalf * 2.2f, cy + h * 0.06f,
            cx - neckHalf, cy
        )
        bottomBulbPath.close()

        // Top bulb sand (drains downward proportional to sqrt(remainingRatio))
        if (clampedRemaining > 0.005f) {
            val topSandHeight = (cy - capYTop) * sqrt(clampedRemaining)
            val topSurfaceY = (cy - topSandHeight).coerceIn(capYTop, cy)
            clipPath(topBulbPath) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFBBF24),
                            Color(0xFFF97316),
                            Color(0xFFFB7185)
                        ),
                        startY = topSurfaceY,
                        endY = cy
                    ),
                    topLeft = Offset(0f, topSurfaceY),
                    size = androidx.compose.ui.geometry.Size(w, cy - topSurfaceY + 2f)
                )
            }
        }

        // Bottom bulb sand (piles up as a colorful conical mound)
        val botHeightMax = capYBot - cy
        val pileHeight = botHeightMax * (0.08f + 0.80f * elapsedRatio)
        val pilePeakY = (capYBot - pileHeight).coerceIn(cy + 3f, capYBot)
        val pileEdgeY = (capYBot - pileHeight * 0.58f).coerceIn(cy + 3f, capYBot)

        if (elapsedRatio > 0.005f) {
            clipPath(bottomBulbPath) {
                moundPath.reset()
                moundPath.moveTo(leftX, capYBot + 2f)
                moundPath.lineTo(leftX, pileEdgeY)
                moundPath.quadraticTo(cx, pilePeakY - pileHeight * 0.15f, rightX, pileEdgeY)
                moundPath.lineTo(rightX, capYBot + 2f)
                moundPath.close()

                drawPath(
                    path = moundPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF2DD4BF),
                            Color(0xFF38BDF8),
                            Color(0xFFA78BFA)
                        ),
                        startY = pilePeakY,
                        endY = capYBot
                    )
                )
            }
        }

        // Falling sand stream & sparkling sand grains while time remains
        if (clampedRemaining > 0.002f) {
            val streamEndY = pilePeakY.coerceAtLeast(cy + 4f)
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFBBF24), Color(0xFFFB7185), Color(0xFF2DD4BF)),
                    startY = cy,
                    endY = streamEndY
                ),
                start = Offset(cx, cy),
                end = Offset(cx, streamEndY),
                strokeWidth = 1.6.dp.toPx(),
                cap = StrokeCap.Round
            )

            val streamSpan = (streamEndY - cy).coerceAtLeast(4f)
            val grainColors = listOf(Color(0xFFFDE047), Color(0xFFFB7185), Color(0xFF5EEAD4), Color(0xFF38BDF8))
            for (i in 0 until 4) {
                val p = (fallPhase + i * 0.25f) % 1f
                val gy = cy + streamSpan * p
                val gxOffset = if (i % 2 == 0) -0.8f else 0.8f
                drawCircle(
                    color = grainColors[i],
                    radius = 1.3.dp.toPx(),
                    center = Offset(cx + gxOffset, gy)
                )
            }
        }

        // Glass outline
        val glassStroke = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round)
        drawPath(topBulbPath, color = Color(0xAAFFFFFF), style = glassStroke)
        drawPath(bottomBulbPath, color = Color(0xAAFFFFFF), style = glassStroke)

        // Glowing top & bottom frame bars
        val capStroke = 2.6.dp.toPx()
        drawLine(
            color = Color(0xFF67E8F9),
            start = Offset(leftX - w * 0.04f, capYTop),
            end = Offset(rightX + w * 0.04f, capYTop),
            strokeWidth = capStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF67E8F9),
            start = Offset(leftX - w * 0.04f, capYBot),
            end = Offset(rightX + w * 0.04f, capYBot),
            strokeWidth = capStroke,
            cap = StrokeCap.Round
        )
    }
}
