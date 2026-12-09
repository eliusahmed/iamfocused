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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableChipColors
import androidx.compose.material3.Surface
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
fun appFilterChipColors(): SelectableChipColors {
    val isDark = LocalIsDarkGlass.current
    return FilterChipDefaults.filterChipColors(
        containerColor = if (isDark) Color(0x14FFFFFF) else Color(0x88FFFFFF),
        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedContainerColor = if (isDark) Color(0x382DD4BF) else MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = if (isDark) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
        selectedLeadingIconColor = if (isDark) Color(0xFF5EEAD4) else MaterialTheme.colorScheme.primary
    )
}

@Composable
fun appFilterChipBorder(selected: Boolean, enabled: Boolean = true): BorderStroke {
    val isDark = LocalIsDarkGlass.current
    val color = when {
        !enabled -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        selected && isDark -> Color(0xFF2DD4BF)
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
    }
    return BorderStroke(if (selected) 1.5.dp else 1.dp, color)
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

    val isDark = LocalIsDarkGlass.current
    val titleColor = if (isDark) Color.White else Color(0xFF0F172A)
    val accentTextColor = if (isDark) Color(0xFF5EEAD4) else Color(0xFF0F766E)
    val subtitleColor = if (isDark) Color(0xFFB6C2CF) else Color(0xFF475569)
    val ringTrackColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFF0F172A).copy(alpha = 0.10f)
    val borderBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.24f),
                Color(0xFF2DD4BF).copy(alpha = 0.48f),
                Color.White.copy(alpha = 0.08f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White,
                Color(0xFF0D9488).copy(alpha = 0.35f),
                Color(0xFF38BDF8).copy(alpha = 0.28f)
            )
        )
    }

    Dialog(onDismissRequest = onCancel) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderBrush),
            shadowElevation = 24.dp,
            tonalElevation = 0.dp
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    if (isDark) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xF705070B),
                                    Color(0xF70A121C),
                                    Color(0xF706080E)
                                )
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x382DD4BF), Color.Transparent),
                                center = Offset(w * 0.20f, h * 0.16f),
                                radius = w * 0.72f
                            ),
                            radius = w * 0.72f,
                            center = Offset(w * 0.20f, h * 0.16f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x30818CF8), Color.Transparent),
                                center = Offset(w * 0.86f, h * 0.84f),
                                radius = w * 0.70f
                            ),
                            radius = w * 0.70f,
                            center = Offset(w * 0.86f, h * 0.84f)
                        )
                    } else {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFAFFFFFF),
                                    Color(0xFAF0F9F6),
                                    Color(0xFAEEF4FB)
                                )
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x2E34D399), Color.Transparent),
                                center = Offset(w * 0.20f, h * 0.16f),
                                radius = w * 0.72f
                            ),
                            radius = w * 0.72f,
                            center = Offset(w * 0.20f, h * 0.16f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x2638BDF8), Color.Transparent),
                                center = Offset(w * 0.86f, h * 0.84f),
                                radius = w * 0.70f
                            ),
                            radius = w * 0.70f,
                            center = Offset(w * 0.86f, h * 0.84f)
                        )
                    }
                }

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
                        color = titleColor,
                        fontWeight = FontWeight.Bold
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (isDark) Color(0xFF2DD4BF).copy(alpha = 0.14f)
                                else Color(0xFF0D9488).copy(alpha = 0.10f)
                            )
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "$subjectLabel • $durationLabel",
                            style = MaterialTheme.typography.bodyMedium,
                            color = accentTextColor,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(142.dp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = 10.dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        if (isDark) Color(0x242DD4BF) else Color(0x1C0D9488),
                                        Color.Transparent
                                    )
                                )
                            )
                            drawArc(
                                color = ringTrackColor,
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
                            fontSize = 48.sp,
                            fontWeight = FontWeight.Bold,
                            color = titleColor
                        )
                    }

                    Text(
                        text = bi(
                            isBangla,
                            "Get your books ready. Phone locks in ${secondsLeft}s.",
                            "বই প্রস্তুত করুন। ${secondsLeft} সেকেন্ডে ফোন লক হবে।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = subtitleColor,
                        textAlign = TextAlign.Center
                    )

                    Spacer(Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isDark) Color.White.copy(alpha = 0.24f) else Color(0xFF0F172A).copy(alpha = 0.20f)
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = titleColor)
                        ) {
                            Text(
                                text = bi(isBangla, "Cancel", "বাতিল"),
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        GradientGlassButton(
                            onClick = onLockNow,
                            modifier = Modifier.weight(1f),
                            height = 48.dp,
                            shape = RoundedCornerShape(14.dp),
                            padding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text(
                                text = bi(isBangla, "Lock Now", "এখনই লক"),
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

