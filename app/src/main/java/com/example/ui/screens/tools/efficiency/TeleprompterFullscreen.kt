package com.example.ui.screens.tools.efficiency

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandIndigoLight
import com.example.ui.theme.JetBrainsMonoFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TeleprompterFullscreenView(
    scriptTitle: String,
    scriptBody: String,
    scrollState: ScrollState,
    fontSizeSp: Float,
    scrollSpeed: Float,
    mirrorMode: Boolean,
    darkStudioMode: Boolean,
    isScrolling: Boolean,
    countdownSec: Int,
    showControls: Boolean,
    onToggleControls: () -> Unit,
    onToggleMirror: () -> Unit,
    onToggleTheme: () -> Unit,
    onFontSizeChange: (Float) -> Unit,
    onScrollSpeedChange: (Float) -> Unit,
    onResetScroll: () -> Unit,
    onTogglePlay: () -> Unit,
    onExitFullscreen: () -> Unit
) {
    val bgColor = if (darkStudioMode) Color(0xFF0A0C12) else MaterialTheme.colorScheme.surface
    val textColor = if (darkStudioMode) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface
    val hudContainerColor = if (darkStudioMode) {
        Color(0xFF161B26).copy(alpha = 0.88f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f)
    }
    val hudTextColor = if (darkStudioMode) Color(0xFFF1F5F9) else MaterialTheme.colorScheme.onSurface
    val hudMutedColor = if (darkStudioMode) Color(0xFF94A3B8) else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleControls
            )
            .testTag("teleprompter_fullscreen_view")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .safeDrawingPadding()
                .padding(horizontal = 28.dp, vertical = 140.dp)
                .graphicsLayer {
                    scaleX = if (mirrorMode) -1f else 1f
                }
        ) {
            Text(
                text = scriptBody.ifBlank { "请先在常规界面编辑台本内容" },
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * 1.52f).sp,
                fontWeight = FontWeight.Medium,
                color = textColor,
                modifier = Modifier.testTag("teleprompter_fullscreen_text")
            )
            Spacer(modifier = Modifier.height(280.dp))
        }

        // Center reading eye-line marker
        HorizontalDivider(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
                .padding(horizontal = 12.dp),
            color = BrandIndigoLight.copy(alpha = 0.42f),
            thickness = 1.5.dp
        )

        if (isScrolling && countdownSec > 0) {
            Surface(
                modifier = Modifier.align(Alignment.Center),
                shape = RoundedCornerShape(24.dp),
                color = Color.Black.copy(alpha = 0.78f)
            ) {
                Text(
                    text = "$countdownSec",
                    fontSize = 64.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 36.dp, vertical = 16.dp)
                )
            }
        }

        // Top floating overlay bar
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = RoundedCornerShape(18.dp),
                color = hudContainerColor,
                border = BorderStroke(1.dp, Color.White.copy(alpha = if (darkStudioMode) 0.10f else 0.0f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = scriptTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = hudTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "轻触画面可隐藏或显示控制栏",
                            style = MaterialTheme.typography.labelSmall,
                            color = hudMutedColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onToggleMirror,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Flip,
                                contentDescription = "切换镜像",
                                tint = if (mirrorMode) BrandIndigoLight else hudTextColor
                            )
                        }
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Contrast,
                                contentDescription = "切换黑底或白底",
                                tint = hudTextColor
                            )
                        }
                        IconButton(
                            onClick = onExitFullscreen,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("teleprompter_exit_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FullscreenExit,
                                contentDescription = "退出全屏",
                                tint = hudTextColor
                            )
                        }
                    }
                }
            }
        }

        // Bottom floating playback & parameter bar
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = RoundedCornerShape(22.dp),
                color = hudContainerColor,
                border = BorderStroke(1.dp, Color.White.copy(alpha = if (darkStudioMode) 0.10f else 0.0f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "字号",
                                style = MaterialTheme.typography.labelMedium,
                                color = hudMutedColor
                            )
                            IconButton(
                                onClick = { onFontSizeChange((fontSizeSp - 2f).coerceAtLeast(18f)) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "减小字号", tint = hudTextColor)
                            }
                            Text(
                                text = "${fontSizeSp.toInt()}",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = hudTextColor
                            )
                            IconButton(
                                onClick = { onFontSizeChange((fontSizeSp + 2f).coerceAtMost(48f)) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "增大字号", tint = hudTextColor)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "语速",
                                style = MaterialTheme.typography.labelMedium,
                                color = hudMutedColor
                            )
                            IconButton(
                                onClick = { onScrollSpeedChange((scrollSpeed - 5f).coerceAtLeast(15f)) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "减慢语速", tint = hudTextColor)
                            }
                            Text(
                                text = "${scrollSpeed.toInt()}",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                color = hudTextColor
                            )
                            IconButton(
                                onClick = { onScrollSpeedChange((scrollSpeed + 5f).coerceAtMost(120f)) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "加快语速", tint = hudTextColor)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalIconButton(
                            onClick = onResetScroll,
                            modifier = Modifier.size(48.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (darkStudioMode) Color(0xFF242B3B) else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = hudTextColor
                            )
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "回到顶部")
                        }

                        Button(
                            onClick = onTogglePlay,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("teleprompter_fullscreen_play_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = if (isScrolling) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isScrolling) "暂停滚动" else "3秒倒数开播")
                        }
                    }
                }
            }
        }
    }
}
