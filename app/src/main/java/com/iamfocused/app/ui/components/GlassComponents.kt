package com.iamfocused.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.iamfocused.app.ui.theme.LocalIsDarkGlass
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AppGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDark = LocalIsDarkGlass.current

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            if (isDark) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF070C18),
                            Color(0xFF0B1924),
                            Color(0xFF141026),
                            Color(0xFF090E17)
                        )
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x362DD4BF), Color.Transparent),
                        center = Offset(w * 0.16f, h * 0.15f),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * 0.16f, h * 0.15f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x30818CF8), Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.42f),
                        radius = w * 0.75f
                    ),
                    radius = w * 0.75f,
                    center = Offset(w * 0.88f, h * 0.42f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x28FB7185), Color.Transparent),
                        center = Offset(w * 0.25f, h * 0.85f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.25f, h * 0.85f)
                )
            } else {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFF0F9F6),
                            Color(0xFFEEF4FB),
                            Color(0xFFF5F0FA),
                            Color(0xFFF4F8F6)
                        )
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x2E34D399), Color.Transparent),
                        center = Offset(w * 0.18f, h * 0.12f),
                        radius = w * 0.70f
                    ),
                    radius = w * 0.70f,
                    center = Offset(w * 0.18f, h * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x2838BDF8), Color.Transparent),
                        center = Offset(w * 0.88f, h * 0.45f),
                        radius = w * 0.72f
                    ),
                    radius = w * 0.72f,
                    center = Offset(w * 0.88f, h * 0.45f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0x24A78BFA), Color.Transparent),
                        center = Offset(w * 0.22f, h * 0.86f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.22f, h * 0.86f)
                )
            }
        }
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
            content()
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    accentTint: Color = MaterialTheme.colorScheme.primary,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalIsDarkGlass.current

    val fillColor = when {
        isDark && highlighted -> accentTint.copy(alpha = 0.18f)
        isDark -> Color(0x16FFFFFF)
        highlighted -> accentTint.copy(alpha = 0.14f)
        else -> Color(0xAAFFFFFF)
    }

    val borderBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                if (highlighted) accentTint.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.26f),
                Color.White.copy(alpha = 0.06f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f),
                if (highlighted) accentTint.copy(alpha = 0.35f) else accentTint.copy(alpha = 0.12f)
            )
        )
    }

    val cardColors = CardDefaults.cardColors(
        containerColor = fillColor,
        contentColor = MaterialTheme.colorScheme.onSurface
    )
    val border = BorderStroke(1.dp, borderBrush)

    if (onClick != null) {
        Card(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            colors = cardColors,
            border = border,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            content = content
        )
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            colors = cardColors,
            border = border,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            content = content
        )
    }
}

@Composable
fun GradientGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 58.dp,
    shape: Shape = RoundedCornerShape(18.dp),
    padding: PaddingValues = PaddingValues(horizontal = 16.dp),
    content: @Composable RowScope.() -> Unit
) {
    val brush = Brush.horizontalGradient(
        colors = listOf(
            Color(0xFF0D9488),
            Color(0xFF059669),
            Color(0xFF2563EB)
        )
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(brush)
            .clickable { onClick() }
            .padding(padding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun PreLockCountdownDialog(
    subjectLabel: String,
    durationLabel: String,
    isBangla: Boolean,
    onLockNow: () -> Unit,
    onCancel: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(5) }
    val ringProgress = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        val animJob = launch {
            ringProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 5000, easing = LinearEasing)
            )
        }
        for (sec in 5 downTo 1) {
            secondsLeft = sec
            delay(1000L)
        }
        animJob.join()
        onLockNow()
    }

    Dialog(onDismissRequest = onCancel) {
        GlassCard(
            shape = RoundedCornerShape(26.dp),
            accentTint = Color(0xFF2DD4BF),
            highlighted = true,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = bi(isBangla, "Starting Focus Lock", "ফোকাস লক শুরু হচ্ছে"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "$subjectLabel • $durationLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(138.dp)
                ) {
                    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 10.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color(0xFF2DD4BF),
                                    Color(0xFF38BDF8),
                                    Color(0xFF818CF8),
                                    Color(0xFF2DD4BF)
                                )
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * ringProgress.value,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "$secondsLeft",
                        fontSize = 46.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = bi(
                        isBangla,
                        "Get your books ready. Phone locks in ${secondsLeft}s.",
                        "বই প্রস্তুত করুন। ${secondsLeft} সেকেন্ডে ফোন লক হবে।"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(bi(isBangla, "Cancel", "বাতিল"))
                    }
                    Button(
                        onClick = onLockNow,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(bi(isBangla, "Lock Now", "এখনই লক"))
                    }
                }
            }
        }
    }
}

