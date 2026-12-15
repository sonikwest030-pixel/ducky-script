package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.ConnectedDeviceInfo
import com.example.domain.model.ConnectionTransport
import com.example.domain.model.ExecutionPlan

import com.example.ui.theme.CyberBorder
import com.example.ui.theme.CyberObsidian
import com.example.ui.theme.CyberPanelDark
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonCrimson
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonGreen
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun CyberBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(CyberObsidian)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonCyan.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.1f),
                        radius = size.maxDimension * 0.55f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            NeonViolet.copy(alpha = 0.09f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.75f),
                        radius = size.maxDimension * 0.6f
                    )
                )
            }
    ) {
        content()
    }
}

@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    borderColor: Color = CyberBorder,
    containerColor: Color = CyberSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    } else {
        modifier
    }

    Surface(
        modifier = cardModifier,
        shape = RoundedCornerShape(16.dp),
        color = containerColor.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun AnimatedCyberLogo(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "cyberLogoGlow")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = modifier.size(64.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        NeonCyan.copy(alpha = 0.25f * pulse),
                        NeonViolet.copy(alpha = 0.15f * pulse),
                        Color.Transparent
                    )
                ),
                radius = w * 0.55f
            )
            // Microchip frame
            val pad = w * 0.18f
            drawRoundRect(
                brush = Brush.linearGradient(listOf(NeonCyan, NeonViolet)),
                topLeft = Offset(pad, pad),
                size = Size(w - pad * 2, h - pad * 2),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 3.5f)
            )
            // Terminal prompt >_
            val promptPath = Path().apply {
                moveTo(w * 0.34f, h * 0.39f)
                lineTo(w * 0.48f, h * 0.50f)
                lineTo(w * 0.34f, h * 0.61f)
            }
            drawPath(
                path = promptPath,
                color = NeonCyan,
                style = Stroke(width = 4f, cap = StrokeCap.Round)
            )
            drawLine(
                color = NeonViolet,
                start = Offset(w * 0.53f, h * 0.61f),
                end = Offset(w * 0.67f, h * 0.61f),
                strokeWidth = 4f,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
fun ConnectionStatusPill(
    connectedDevice: ConnectedDeviceInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "statusDot")
    val alpha by transition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotAlpha"
    )
    val isBroadcasting = connectedDevice.transport == ConnectionTransport.BLE_PERIPHERAL_SERVER &&
        !connectedDevice.isConnected
    val accent = when {
        connectedDevice.isConnected -> NeonGreen
        isBroadcasting -> NeonViolet
        else -> TextMuted
    }
    val borderColor = when {
        connectedDevice.isConnected -> NeonGreen.copy(alpha = 0.6f)
        isBroadcasting -> NeonViolet.copy(alpha = 0.65f)
        else -> CyberBorder
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag("connection_status_pill"),
        shape = RoundedCornerShape(50),
        color = CyberPanelDark,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(
                        accent.copy(
                            alpha = if (connectedDevice.isConnected || isBroadcasting) alpha else 0.7f
                        )
                    )
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = when {
                    connectedDevice.isConnected ->
                        "${connectedDevice.transport.label}: ${connectedDevice.name}"
                    isBroadcasting ->
                        "Точка: ${connectedDevice.name}"
                    else ->
                        "Нет подключения"
                },
                style = MaterialTheme.typography.labelLarge,
                color = when {
                    connectedDevice.isConnected -> NeonGreen
                    isBroadcasting -> NeonCyan
                    else -> TextSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ExecutionPlanConfirmDialog(
    plan: ExecutionPlan,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberPanelDark,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        icon = {
            Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = "Подтверждение запуска",
                tint = NeonCyan
            )
        },
        title = {
            Text(
                text = "План выполнения скрипта",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Файл: ${plan.scriptName} (${plan.language.displayName})",
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Usb,
                        contentDescription = null,
                        tint = if (plan.isHardwareConnected) NeonGreen else NeonCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = plan.targetLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (plan.isHardwareConnected) NeonGreen else NeonCyan
                    )
                }
                Text(
                    text = "Шагов: ${plan.steps.size} • Оценка времени: ~${plan.estimatedDurationMs} мс",
                    style = MaterialTheme.typography.bodySmall
                )

                if (plan.warnings.isNotEmpty()) {
                    Surface(
                        color = NeonAmber.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, NeonAmber.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = null,
                                    tint = NeonAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Предупреждения",
                                    color = NeonAmber,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            plan.warnings.forEach { warn ->
                                Text(
                                    text = "• $warn",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Последовательность действий:",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary
                )
                plan.steps.take(15).forEach { step ->
                    Text(
                        text = "${step.index}. [стр. ${step.line}] ${step.description}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = TextSecondary
                    )
                }
                if (plan.steps.size > 15) {
                    Text(
                        text = "... и ещё ${plan.steps.size - 15} шагов",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Вы подтверждаете выполнение этих действий на принадлежащем вам устройстве?",
                    style = MaterialTheme.typography.bodySmall,
                    color = NeonCyan
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_run_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonGreen,
                    contentColor = CyberObsidian
                )
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Запустить")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_run_button")
            ) {
                Text("Отмена")
            }
        }
    )
}

@Composable
fun OverwriteConfirmDialog(
    fileName: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CyberPanelDark,
        title = { Text("Перезаписать файл?", color = TextPrimary) },
        text = {
            Text(
                text = "Проект с именем «$fileName» уже существует. Заменить его текущим содержимым?",
                color = TextSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonCrimson,
                    contentColor = TextPrimary
                )
            ) {
                Text("Перезаписать")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
