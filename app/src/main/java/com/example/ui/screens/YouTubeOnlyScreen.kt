package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.VaultConfig
import com.example.ui.theme.AcademicIndigo
import com.example.ui.theme.AcademicSky
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.RoseError
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import kotlin.math.roundToInt

@Composable
fun YouTubeOnlyScreen(
    onLockAndReturn: () -> Unit,
    modifier: Modifier = Modifier
) {
    var targetUrl by remember { mutableStateOf(VaultConfig.DEFAULT_YOUTUBE_URL) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var backNonce by remember { mutableIntStateOf(0) }
    var forwardNonce by remember { mutableIntStateOf(0) }
    var muteNonce by remember { mutableIntStateOf(0) }
    var isMuted by remember { mutableStateOf(false) }
    var isDesktopMode by remember { mutableStateOf(false) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var showMoreControls by remember { mutableStateOf(false) }
    var isMiniMode by remember { mutableStateOf(false) }

    BackHandler {
        if (canGoBack) {
            backNonce++
        } else {
            onLockAndReturn()
        }
    }

    val density = LocalDensity.current
    val marginPx = with(density) { 10.dp.toPx() }
    var hasInitializedOffset by remember { mutableStateOf(false) }
    var offsetX by remember { mutableFloatStateOf(marginPx) }
    var offsetY by remember { mutableFloatStateOf(marginPx) }
    var pillWidthPx by remember { mutableFloatStateOf(0f) }
    var pillHeightPx by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MidnightBg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        val containerWidthPx = with(density) { maxWidth.toPx() }
        val containerHeightPx = with(density) { maxHeight.toPx() }
        val maxOffsetX = (containerWidthPx - pillWidthPx - marginPx).coerceAtLeast(marginPx)
        val maxOffsetY = (containerHeightPx - pillHeightPx - marginPx).coerceAtLeast(marginPx)

        LaunchedEffect(containerWidthPx, containerHeightPx, pillWidthPx, pillHeightPx) {
            if (!hasInitializedOffset && pillWidthPx > 0f) {
                offsetX = marginPx
                offsetY = marginPx
                hasInitializedOffset = true
            } else {
                offsetX = offsetX.coerceIn(marginPx, maxOffsetX)
                offsetY = offsetY.coerceIn(marginPx, maxOffsetY)
            }
        }

        VaultWebView(
            url = targetUrl,
            reloadTrigger = reloadNonce,
            backTrigger = backNonce,
            forwardTrigger = forwardNonce,
            isDesktopMode = isDesktopMode,
            isMuted = isMuted,
            muteTrigger = muteNonce,
            onCanGoBackChanged = { canGoBack = it },
            onCanGoForwardChanged = { canGoForward = it },
            modifier = Modifier.fillMaxSize()
        )

        // Freely draggable control pill for YouTube-only space
        Surface(
            color = SlateSurface.copy(alpha = 0.90f),
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 8.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .onSizeChanged { size ->
                    pillWidthPx = size.width.toFloat()
                    pillHeightPx = size.height.toFloat()
                }
                .pointerInput(containerWidthPx, containerHeightPx, pillWidthPx, pillHeightPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val boundX = (containerWidthPx - pillWidthPx - marginPx).coerceAtLeast(marginPx)
                        val boundY = (containerHeightPx - pillHeightPx - marginPx).coerceAtLeast(marginPx)
                        offsetX = (offsetX + dragAmount.x).coerceIn(marginPx, boundX)
                        offsetY = (offsetY + dragAmount.y).coerceIn(marginPx, boundY)
                    }
                }
                .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
                .testTag("youtube_only_draggable_controls")
        ) {
            if (isMiniMode) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DragIndicator,
                        contentDescription = "Drag controls",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    IconButton(
                        onClick = { isMiniMode = false },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.UnfoldMore,
                            contentDescription = "Expand YouTube controls",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = onLockAndReturn,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("youtube_only_lock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Lock and return to Study Hub",
                            tint = AcademicSky,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = "Drag YouTube controls anywhere",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            modifier = Modifier
                                .padding(start = 2.dp, end = 2.dp)
                                .size(17.dp)
                        )

                        IconButton(
                            onClick = { if (canGoBack) backNonce++ },
                            enabled = canGoBack,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Back",
                                tint = if (canGoBack) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                },
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = { reloadNonce++ },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Reload YouTube",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                isMuted = !isMuted
                                muteNonce++
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isMuted) RoseError.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.0f)
                                )
                        ) {
                            Icon(
                                imageVector = if (isMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = if (isMuted) "Unmute YouTube" else "Mute YouTube",
                                tint = if (isMuted) RoseError else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = { showMoreControls = !showMoreControls },
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (showMoreControls) AcademicIndigo.copy(alpha = 0.18f)
                                    else MaterialTheme.colorScheme.surface.copy(alpha = 0.0f)
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreHoriz,
                                contentDescription = "More YouTube controls",
                                tint = if (showMoreControls) AcademicIndigo else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = onLockAndReturn,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("youtube_only_lock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Lock,
                                contentDescription = "Lock and return to Study Hub",
                                tint = AcademicSky,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showMoreControls) {
                        Column {
                            HorizontalDivider(
                                color = SlateBorder.copy(alpha = 0.6f),
                                modifier = Modifier.width(196.dp)
                            )
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = { if (canGoForward) forwardNonce++ },
                                    enabled = canGoForward,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                        contentDescription = "Forward",
                                        tint = if (canGoForward) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                        },
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        targetUrl = VaultConfig.DEFAULT_YOUTUBE_URL
                                        reloadNonce++
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Home,
                                        contentDescription = "YouTube Home",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { isDesktopMode = !isDesktopMode },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isDesktopMode) AcademicSky.copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.0f)
                                        )
                                ) {
                                    Icon(
                                        imageVector = if (isDesktopMode) {
                                            Icons.Outlined.DesktopWindows
                                        } else {
                                            Icons.Outlined.Smartphone
                                        },
                                        contentDescription = if (isDesktopMode) "Mobile YouTube" else "Desktop YouTube",
                                        tint = if (isDesktopMode) AcademicSky else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        showMoreControls = false
                                        isMiniMode = true
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.UnfoldLess,
                                        contentDescription = "Collapse controls bar",
                                        tint = AcademicSky,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
