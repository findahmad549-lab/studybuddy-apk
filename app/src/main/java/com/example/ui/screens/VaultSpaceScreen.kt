package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AddLink
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DesktopWindows
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.model.MediaSubTab
import com.example.model.VaultConfig
import com.example.model.VaultLink
import com.example.model.VaultPhoto
import com.example.model.VaultTab
import com.example.ui.StudyHubUiState
import com.example.ui.theme.AcademicIndigo
import com.example.ui.theme.AcademicSky
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.RoseError
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VaultEmerald
import kotlin.math.roundToInt

@Composable
fun VaultSpaceScreen(
    uiState: StudyHubUiState,
    onSelectTab: (VaultTab) -> Unit,
    onSetWebFullscreen: (Boolean) -> Unit,
    onSelectMediaSubTab: (MediaSubTab) -> Unit,
    onLockAndReturn: () -> Unit,
    onOpenSettings: (Boolean) -> Unit,
    onUpdateSecretCode: (String) -> Unit,
    onUpdateYoutubeCode: (String) -> Unit,
    onUpdateStudyWebUrl: (String) -> Unit,
    onResetRegistration: () -> Unit,
    onAddCustomLink: (title: String, url: String) -> Unit,
    onDeleteCustomLink: (String) -> Unit,
    onPreviewLink: (VaultLink?) -> Unit,
    onImportPhotos: (List<Uri>) -> Unit,
    onOpenLightbox: (VaultPhoto?) -> Unit,
    onExportPhoto: (VaultPhoto) -> Unit,
    onDeletePhoto: (VaultPhoto) -> Unit,
    onSaveNote: (existingId: String?, title: String, content: String) -> Unit,
    onDeleteNote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showEditUrlDialog by remember { mutableStateOf(false) }
    var studyWebResumeUrl by remember(uiState.vaultConfig.studyWebUrl) {
        mutableStateOf(uiState.vaultConfig.studyWebUrl)
    }
    var studyWebLiveUrl by remember(uiState.vaultConfig.studyWebUrl) {
        mutableStateOf(uiState.vaultConfig.studyWebUrl)
    }
    var whatsAppResumeUrl by remember {
        mutableStateOf(VaultConfig.DEFAULT_WHATSAPP_WEB_URL)
    }
    var whatsAppLiveUrl by remember {
        mutableStateOf(VaultConfig.DEFAULT_WHATSAPP_WEB_URL)
    }
    var previewResumeUrl by remember(uiState.activePreviewLink?.id, uiState.activePreviewLink?.url) {
        mutableStateOf(uiState.activePreviewLink?.url)
    }
    var previewLiveUrl by remember(uiState.activePreviewLink?.id, uiState.activePreviewLink?.url) {
        mutableStateOf(uiState.activePreviewLink?.url)
    }

    // Snapshot the URL once when entering fullscreen so SPA URL updates (e.g. Telegram/Instagram/WhatsApp)
    // never feed back into InAppFullscreenWebScreen and cause an infinite refresh loop.
    val studyWebKey = if (uiState.activeVaultTab == VaultTab.STUDY_WEB) {
        uiState.vaultConfig.studyWebUrl
    } else {
        ""
    }
    val fullscreenUrl = remember(
        uiState.isWebFullscreen,
        uiState.activeVaultTab,
        uiState.activePreviewLink?.id,
        studyWebKey
    ) {
        when {
            uiState.isWebFullscreen && uiState.activeVaultTab == VaultTab.STUDY_WEB ->
                studyWebLiveUrl
            uiState.isWebFullscreen && uiState.activeVaultTab == VaultTab.WHATSAPP ->
                whatsAppLiveUrl
            uiState.isWebFullscreen && uiState.activeVaultTab == VaultTab.LINKS &&
                uiState.activePreviewLink != null ->
                previewLiveUrl ?: uiState.activePreviewLink.url
            else -> null
        }
    }

    BackHandler {
        when {
            showEditUrlDialog -> showEditUrlDialog = false
            uiState.showSettingsDialog -> onOpenSettings(false)
            uiState.lightboxPhoto != null -> onOpenLightbox(null)
            uiState.isWebFullscreen -> {
                when (uiState.activeVaultTab) {
                    VaultTab.STUDY_WEB -> studyWebResumeUrl = studyWebLiveUrl
                    VaultTab.WHATSAPP -> whatsAppResumeUrl = whatsAppLiveUrl
                    VaultTab.LINKS -> previewResumeUrl = previewLiveUrl
                    VaultTab.MEDIA_NOTES -> Unit
                }
                onSetWebFullscreen(false)
            }
            uiState.activePreviewLink != null -> onPreviewLink(null)
            else -> onLockAndReturn()
        }
    }

    if (fullscreenUrl != null) {
        InAppFullscreenWebScreen(
            url = fullscreenUrl,
            defaultDesktopMode = uiState.activeVaultTab == VaultTab.WHATSAPP,
            onCurrentUrlChanged = { navigatedUrl ->
                when (uiState.activeVaultTab) {
                    VaultTab.STUDY_WEB -> studyWebLiveUrl = navigatedUrl
                    VaultTab.WHATSAPP -> whatsAppLiveUrl = navigatedUrl
                    VaultTab.LINKS -> previewLiveUrl = navigatedUrl
                    VaultTab.MEDIA_NOTES -> Unit
                }
            },
            onExitFullscreen = { latestUrl ->
                when (uiState.activeVaultTab) {
                    VaultTab.STUDY_WEB -> {
                        studyWebLiveUrl = latestUrl
                        studyWebResumeUrl = latestUrl
                    }
                    VaultTab.WHATSAPP -> {
                        whatsAppLiveUrl = latestUrl
                        whatsAppResumeUrl = latestUrl
                    }
                    VaultTab.LINKS -> {
                        previewLiveUrl = latestUrl
                        previewResumeUrl = latestUrl
                    }
                    VaultTab.MEDIA_NOTES -> Unit
                }
                onSetWebFullscreen(false)
            },
            onEditUrl = if (uiState.activeVaultTab == VaultTab.STUDY_WEB) {
                { showEditUrlDialog = true }
            } else {
                null
            },
            onOpenExternal = { externalUrl -> openUrlInExternalBrowser(context, externalUrl) },
            modifier = modifier
        )
    } else {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .background(MidnightBg)
                .statusBarsPadding()
        ) {
            val isWide = maxWidth >= 700.dp
            val isImeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0

            Column(modifier = Modifier.fillMaxSize()) {
                VaultHeader(
                    username = uiState.vaultConfig.username,
                    onSettingsClick = { onOpenSettings(true) },
                    onLockBackClick = onLockAndReturn
                )
                HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))

                if (isWide) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                    ) {
                        NavigationRail(
                            containerColor = SlateSurface,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            VaultTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = uiState.activeVaultTab == tab,
                                    onClick = { onSelectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = vaultTabIcon(tab),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = AcademicSky,
                                        selectedTextColor = AcademicSky,
                                        indicatorColor = AcademicSky.copy(alpha = 0.16f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("vault_tab_${tab.name.lowercase()}")
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            VaultTabContent(
                                uiState = uiState,
                                studyWebUrlToLoad = studyWebResumeUrl,
                                whatsAppUrlToLoad = whatsAppResumeUrl,
                                previewUrlToLoad = previewResumeUrl,
                                onEnterFullscreen = { onSetWebFullscreen(true) },
                                onOpenEditStudyUrl = { showEditUrlDialog = true },
                                onStudyWebUrlChanged = { studyWebLiveUrl = it },
                                onWhatsAppUrlChanged = { whatsAppLiveUrl = it },
                                onPreviewUrlChanged = { previewLiveUrl = it },
                                onAddCustomLink = onAddCustomLink,
                                onDeleteCustomLink = onDeleteCustomLink,
                                onPreviewLink = onPreviewLink,
                                onOpenExternal = { url -> openUrlInExternalBrowser(context, url) },
                                onSelectMediaSubTab = onSelectMediaSubTab,
                                onImportPhotos = onImportPhotos,
                                onOpenLightbox = onOpenLightbox,
                                onExportPhoto = onExportPhoto,
                                onDeletePhoto = onDeletePhoto,
                                onSaveNote = onSaveNote,
                                onDeleteNote = onDeleteNote
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .then(if (isImeOpen) Modifier.imePadding() else Modifier)
                    ) {
                        VaultTabContent(
                            uiState = uiState,
                            studyWebUrlToLoad = studyWebResumeUrl,
                            whatsAppUrlToLoad = whatsAppResumeUrl,
                            previewUrlToLoad = previewResumeUrl,
                            onEnterFullscreen = { onSetWebFullscreen(true) },
                            onOpenEditStudyUrl = { showEditUrlDialog = true },
                            onStudyWebUrlChanged = { studyWebLiveUrl = it },
                            onWhatsAppUrlChanged = { whatsAppLiveUrl = it },
                            onPreviewUrlChanged = { previewLiveUrl = it },
                            onAddCustomLink = onAddCustomLink,
                            onDeleteCustomLink = onDeleteCustomLink,
                            onPreviewLink = onPreviewLink,
                            onOpenExternal = { url -> openUrlInExternalBrowser(context, url) },
                            onSelectMediaSubTab = onSelectMediaSubTab,
                            onImportPhotos = onImportPhotos,
                            onOpenLightbox = onOpenLightbox,
                            onExportPhoto = onExportPhoto,
                            onDeletePhoto = onDeletePhoto,
                            onSaveNote = onSaveNote,
                            onDeleteNote = onDeleteNote
                        )
                    }

                    if (!isImeOpen) {
                        HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))
                        NavigationBar(
                            containerColor = SlateSurface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            VaultTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = uiState.activeVaultTab == tab,
                                    onClick = { onSelectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = vaultTabIcon(tab),
                                            contentDescription = tab.label,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = tab.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = AcademicSky,
                                        selectedTextColor = AcademicSky,
                                        indicatorColor = AcademicSky.copy(alpha = 0.16f),
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("vault_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditUrlDialog) {
        EditStudyWebUrlDialog(
            currentUrl = uiState.vaultConfig.studyWebUrl,
            onDismiss = { showEditUrlDialog = false },
            onSave = { newUrl ->
                onUpdateStudyWebUrl(newUrl)
                showEditUrlDialog = false
            }
        )
    }

    if (uiState.showSettingsDialog) {
        VaultSettingsDialog(
            currentSecretCode = uiState.vaultConfig.secretCode,
            currentYoutubeCode = uiState.vaultConfig.youtubeCode,
            currentStudyWebUrl = uiState.vaultConfig.studyWebUrl,
            onDismiss = { onOpenSettings(false) },
            onSaveSecretCode = onUpdateSecretCode,
            onSaveYoutubeCode = onUpdateYoutubeCode,
            onSaveStudyWebUrl = onUpdateStudyWebUrl,
            onResetRegistration = onResetRegistration
        )
    }
}

@Composable
private fun InAppFullscreenWebScreen(
    url: String,
    defaultDesktopMode: Boolean = false,
    onCurrentUrlChanged: (String) -> Unit,
    onExitFullscreen: (String) -> Unit,
    onEditUrl: (() -> Unit)?,
    onOpenExternal: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var reloadNonce by remember { mutableIntStateOf(0) }
    var backNonce by remember { mutableIntStateOf(0) }
    var forwardNonce by remember { mutableIntStateOf(0) }
    var muteNonce by remember { mutableIntStateOf(0) }
    var isMuted by remember { mutableStateOf(false) }
    var isDesktopMode by remember(defaultDesktopMode) { mutableStateOf(defaultDesktopMode) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var activeUrl by remember { mutableStateOf(url) }
    var showMoreControls by remember { mutableStateOf(false) }
    var isMiniMode by remember { mutableStateOf(false) }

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

        // Default at TopStart (away from Instagram's top-right Mute/Unmute button) and clamp on resize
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
            url = url,
            reloadTrigger = reloadNonce,
            backTrigger = backNonce,
            forwardTrigger = forwardNonce,
            isDesktopMode = isDesktopMode,
            isMuted = isMuted,
            muteTrigger = muteNonce,
            onCanGoBackChanged = { canGoBack = it },
            onCanGoForwardChanged = { canGoForward = it },
            onCurrentUrlChanged = { updated ->
                activeUrl = updated
                onCurrentUrlChanged(updated)
            },
            onEditUrlClick = onEditUrl,
            onOpenExternal = onOpenExternal,
            modifier = Modifier.fillMaxSize()
        )

        // Freely draggable floating control pill — drag anywhere so it never covers Instagram's buttons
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
                .testTag("fullscreen_draggable_controls")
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
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("fullscreen_expand_controls_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.UnfoldMore,
                            contentDescription = "Show fullscreen controls",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = { onExitFullscreen(activeUrl) },
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("exit_in_app_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FullscreenExit,
                            contentDescription = "Exit Fullscreen",
                            tint = AcademicSky,
                            modifier = Modifier.size(18.dp)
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
                            contentDescription = "Drag controls anywhere",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            modifier = Modifier
                                .padding(start = 2.dp, end = 2.dp)
                                .size(17.dp)
                        )

                        IconButton(
                            onClick = { if (canGoBack) backNonce++ },
                            enabled = canGoBack,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("fullscreen_back_button")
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
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("fullscreen_reload_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "Reload",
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
                                .testTag("fullscreen_mute_button")
                        ) {
                            Icon(
                                imageVector = if (isMuted) {
                                    Icons.AutoMirrored.Rounded.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Rounded.VolumeUp
                                },
                                contentDescription = if (isMuted) "Unmute video" else "Mute video",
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
                                .testTag("fullscreen_more_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreHoriz,
                                contentDescription = "More controls",
                                tint = if (showMoreControls) AcademicIndigo else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        IconButton(
                            onClick = { onExitFullscreen(activeUrl) },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("exit_in_app_fullscreen_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FullscreenExit,
                                contentDescription = "Exit Fullscreen",
                                tint = AcademicSky,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    AnimatedVisibility(visible = showMoreControls) {
                        Column {
                            HorizontalDivider(
                                color = SlateBorder.copy(alpha = 0.6f),
                                modifier = Modifier.width(210.dp)
                            )
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                IconButton(
                                    onClick = { if (canGoForward) forwardNonce++ },
                                    enabled = canGoForward,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("fullscreen_forward_button")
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
                                    onClick = { isDesktopMode = !isDesktopMode },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isDesktopMode) AcademicSky.copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.0f)
                                        )
                                        .testTag("fullscreen_desktop_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = if (isDesktopMode) {
                                            Icons.Outlined.DesktopWindows
                                        } else {
                                            Icons.Outlined.Smartphone
                                        },
                                        contentDescription = if (isDesktopMode) "Switch to mobile site" else "Switch to desktop site",
                                        tint = if (isDesktopMode) AcademicSky else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                if (onEditUrl != null) {
                                    IconButton(
                                        onClick = {
                                            showMoreControls = false
                                            onEditUrl()
                                        },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("fullscreen_edit_url_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Edit,
                                            contentDescription = "Edit URL",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = { onOpenExternal(activeUrl) },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("fullscreen_external_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = "Open in external browser",
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        showMoreControls = false
                                        isMiniMode = true
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .testTag("fullscreen_mini_mode_button")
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

@Composable
private fun VaultHeader(
    username: String,
    onSettingsClick: () -> Unit,
    onLockBackClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SlateSurface)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(VaultEmerald.copy(alpha = 0.14f))
                    .border(1.dp, VaultEmerald.copy(alpha = 0.35f), RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = VaultEmerald,
                    modifier = Modifier.size(15.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Private Space",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                if (username.isNotBlank()) {
                    Text(
                        text = "@$username",
                        style = MaterialTheme.typography.labelSmall,
                        color = VaultEmerald,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier
                    .size(36.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("vault_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.vault_settings_cd),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }

            OutlinedButton(
                onClick = onLockBackClick,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = AcademicSky
                ),
                modifier = Modifier
                    .height(32.dp)
                    .testTag("vault_lock_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(R.string.vault_lock_back),
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun VaultTabContent(
    uiState: StudyHubUiState,
    studyWebUrlToLoad: String,
    whatsAppUrlToLoad: String,
    previewUrlToLoad: String?,
    onEnterFullscreen: () -> Unit,
    onOpenEditStudyUrl: () -> Unit,
    onStudyWebUrlChanged: (String) -> Unit,
    onWhatsAppUrlChanged: (String) -> Unit,
    onPreviewUrlChanged: (String) -> Unit,
    onAddCustomLink: (title: String, url: String) -> Unit,
    onDeleteCustomLink: (String) -> Unit,
    onPreviewLink: (VaultLink?) -> Unit,
    onOpenExternal: (String) -> Unit,
    onSelectMediaSubTab: (MediaSubTab) -> Unit,
    onImportPhotos: (List<Uri>) -> Unit,
    onOpenLightbox: (VaultPhoto?) -> Unit,
    onExportPhoto: (VaultPhoto) -> Unit,
    onDeletePhoto: (VaultPhoto) -> Unit,
    onSaveNote: (existingId: String?, title: String, content: String) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    when (uiState.activeVaultTab) {
        VaultTab.STUDY_WEB -> {
            StudyWebTab(
                studyWebUrl = studyWebUrlToLoad,
                onCurrentUrlChanged = onStudyWebUrlChanged,
                onEnterFullscreen = onEnterFullscreen,
                onEditUrl = onOpenEditStudyUrl
            )
        }

        VaultTab.WHATSAPP -> {
            WhatsAppWebTab(
                whatsAppUrl = whatsAppUrlToLoad,
                onCurrentUrlChanged = onWhatsAppUrlChanged,
                onEnterFullscreen = onEnterFullscreen
            )
        }

        VaultTab.LINKS -> {
            LinksTab(
                links = uiState.allLinks,
                activePreviewLink = uiState.activePreviewLink,
                previewUrlToLoad = previewUrlToLoad,
                onPreviewUrlChanged = onPreviewUrlChanged,
                onAddLink = onAddCustomLink,
                onDeleteLink = onDeleteCustomLink,
                onPreviewLink = onPreviewLink,
                onEnterFullscreen = onEnterFullscreen,
                onOpenExternal = onOpenExternal
            )
        }

        VaultTab.MEDIA_NOTES -> {
            VaultMediaNotesTab(
                activeSubTab = uiState.activeMediaSubTab,
                photos = uiState.photos,
                isImportingPhotos = uiState.isImportingPhotos,
                lightboxPhoto = uiState.lightboxPhoto,
                notes = uiState.notes,
                onSelectSubTab = onSelectMediaSubTab,
                onImportPhotos = onImportPhotos,
                onOpenLightbox = onOpenLightbox,
                onExportPhoto = onExportPhoto,
                onDeletePhoto = onDeletePhoto,
                onSaveNote = onSaveNote,
                onDeleteNote = onDeleteNote
            )
        }
    }
}

@Composable
private fun WhatsAppWebTab(
    whatsAppUrl: String,
    onCurrentUrlChanged: (String) -> Unit,
    onEnterFullscreen: () -> Unit
) {
    var reloadNonce by remember { mutableIntStateOf(0) }
    var backNonce by remember { mutableIntStateOf(0) }
    var forwardNonce by remember { mutableIntStateOf(0) }
    var isDesktopMode by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SlateCard.copy(alpha = 0.72f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (canGoBack) {
                    IconButton(
                        onClick = { backNonce++ },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back in WhatsApp",
                            tint = VaultEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (canGoForward) {
                    IconButton(
                        onClick = { forwardNonce++ },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "Forward in WhatsApp",
                            tint = VaultEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(VaultEmerald)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WhatsApp Web",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Desktop mode • Scan QR via Linked Devices",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { isDesktopMode = !isDesktopMode },
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(if (isDesktopMode) VaultEmerald.copy(alpha = 0.16f) else SlateCard)
                ) {
                    Icon(
                        imageVector = if (isDesktopMode) {
                            Icons.Outlined.DesktopWindows
                        } else {
                            Icons.Outlined.Smartphone
                        },
                        contentDescription = "Toggle Desktop Mode",
                        tint = if (isDesktopMode) VaultEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
                IconButton(
                    onClick = { reloadNonce++ },
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("whatsapp_web_reload_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Reload WhatsApp Web",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Button(
                    onClick = onEnterFullscreen,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VaultEmerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("whatsapp_web_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fullscreen,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Full", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        VaultWebView(
            url = whatsAppUrl,
            reloadTrigger = reloadNonce,
            backTrigger = backNonce,
            forwardTrigger = forwardNonce,
            isDesktopMode = isDesktopMode,
            onCanGoBackChanged = { canGoBack = it },
            onCanGoForwardChanged = { canGoForward = it },
            onCurrentUrlChanged = onCurrentUrlChanged,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }
}

@Composable
private fun StudyWebTab(
    studyWebUrl: String,
    onCurrentUrlChanged: (String) -> Unit,
    onEnterFullscreen: () -> Unit,
    onEditUrl: () -> Unit
) {
    var reloadNonce by remember { mutableIntStateOf(0) }
    var backNonce by remember { mutableIntStateOf(0) }
    var forwardNonce by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(SlateCard.copy(alpha = 0.65f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onEditUrl)
                    .padding(horizontal = 4.dp, vertical = 3.dp)
            ) {
                if (canGoBack) {
                    IconButton(
                        onClick = { backNonce++ },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back in Study Web",
                            tint = AcademicSky,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                if (canGoForward) {
                    IconButton(
                        onClick = { forwardNonce++ },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = "Forward in Study Web",
                            tint = AcademicSky,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = studyWebUrl.removePrefix("https://").removePrefix("http://"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit URL",
                    tint = AcademicSky,
                    modifier = Modifier.size(13.dp)
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { reloadNonce++ },
                    modifier = Modifier
                        .size(30.dp)
                        .testTag("study_web_reload_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "Reload",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Button(
                    onClick = onEnterFullscreen,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AcademicSky,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .height(30.dp)
                        .testTag("study_web_fullscreen_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fullscreen,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Fullscreen", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        VaultWebView(
            url = studyWebUrl,
            reloadTrigger = reloadNonce,
            backTrigger = backNonce,
            forwardTrigger = forwardNonce,
            onCanGoBackChanged = { canGoBack = it },
            onCanGoForwardChanged = { canGoForward = it },
            onCurrentUrlChanged = onCurrentUrlChanged,
            onEditUrlClick = onEditUrl,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        )
    }
}

@Composable
private fun LinksTab(
    links: List<VaultLink>,
    activePreviewLink: VaultLink?,
    previewUrlToLoad: String?,
    onPreviewUrlChanged: (String) -> Unit,
    onAddLink: (title: String, url: String) -> Unit,
    onDeleteLink: (String) -> Unit,
    onPreviewLink: (VaultLink?) -> Unit,
    onEnterFullscreen: () -> Unit,
    onOpenExternal: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var previewReloadNonce by remember { mutableIntStateOf(0) }
    var previewBackNonce by remember { mutableIntStateOf(0) }
    var previewForwardNonce by remember { mutableIntStateOf(0) }
    var previewCanGoBack by remember { mutableStateOf(false) }
    var previewCanGoForward by remember { mutableStateOf(false) }
    var isDesktopMode by remember(activePreviewLink?.id) {
        mutableStateOf(isWhatsAppWebUrl(activePreviewLink?.url))
    }
    val startUrl = previewUrlToLoad ?: activePreviewLink?.url.orEmpty()
    var liveUrl by remember(activePreviewLink?.id, previewUrlToLoad) {
        mutableStateOf(startUrl)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Quick Launch & Private Links",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Preview inside the app or launch in a full browser window.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = { showAddDialog = true },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AcademicIndigo,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("add_link_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddLink,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add URL")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (activePreviewLink != null) {
            Surface(
                color = SlateSurface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SlateCard)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = activePreviewLink.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = liveUrl.ifBlank { activePreviewLink.url },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (previewCanGoBack) previewBackNonce++ },
                                enabled = previewCanGoBack,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Back",
                                    tint = if (previewCanGoBack) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    },
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(
                                onClick = { if (previewCanGoForward) previewForwardNonce++ },
                                enabled = previewCanGoForward,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                    contentDescription = "Forward",
                                    tint = if (previewCanGoForward) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    },
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(
                                onClick = { previewReloadNonce++ },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "Reload preview",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            IconButton(
                                onClick = { isDesktopMode = !isDesktopMode },
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isDesktopMode) AcademicSky.copy(alpha = 0.16f)
                                        else SlateCard
                                    )
                                    .testTag("links_preview_desktop_toggle_button")
                            ) {
                                Icon(
                                    imageVector = if (isDesktopMode) {
                                        Icons.Outlined.DesktopWindows
                                    } else {
                                        Icons.Outlined.Smartphone
                                    },
                                    contentDescription = if (isDesktopMode) "Switch to mobile site" else "Switch to desktop site",
                                    tint = if (isDesktopMode) AcademicSky else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = onEnterFullscreen,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("links_preview_fullscreen_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Fullscreen,
                                    contentDescription = "Fullscreen in app",
                                    tint = AcademicSky,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onOpenExternal(liveUrl.ifBlank { activePreviewLink.url }) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                    contentDescription = "Open external",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { onPreviewLink(null) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "Close preview",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    VaultWebView(
                        url = startUrl,
                        reloadTrigger = previewReloadNonce,
                        backTrigger = previewBackNonce,
                        forwardTrigger = previewForwardNonce,
                        isDesktopMode = isDesktopMode,
                        onCanGoBackChanged = { previewCanGoBack = it },
                        onCanGoForwardChanged = { previewCanGoForward = it },
                        onCurrentUrlChanged = { updated ->
                            liveUrl = updated
                            onPreviewUrlChanged(updated)
                        },
                        onOpenExternal = onOpenExternal,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(links.distinctBy { it.id }, key = { it.id }) { link ->
                    Surface(
                        color = SlateCard,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SlateBorder, RoundedCornerShape(16.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = link.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = link.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AcademicSky,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (!link.isPinnedDefault) {
                                    IconButton(
                                        onClick = { onDeleteLink(link.id) },
                                        modifier = Modifier.testTag("delete_link_${link.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Delete link",
                                            tint = RoseError
                                        )
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onPreviewLink(link)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("link_preview_${link.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Visibility,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Open In-App")
                                }

                                Button(
                                    onClick = { onOpenExternal(link.url) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = AcademicSky,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("link_external_${link.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("External Tab")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddCustomLinkDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, url ->
                onAddLink(title, url)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun EditStudyWebUrlDialog(
    currentUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var urlInput by remember(currentUrl) { mutableStateOf(currentUrl) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Study Web URL",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Web App URL") },
                    placeholder = { Text(VaultConfig.DEFAULT_STUDY_WEB_URL) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SlateCard,
                        unfocusedContainerColor = SlateCard,
                        focusedBorderColor = AcademicSky,
                        unfocusedBorderColor = SlateBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { urlInput = VaultConfig.DEFAULT_STUDY_WEB_URL }
                    ) {
                        Text("Reset Default")
                    }
                    Row {
                        TextButton(onClick = onDismiss) { Text("Cancel") }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onSave(urlInput) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Load URL")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCustomLinkDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, url: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Add Private Link",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Label") },
                    placeholder = { Text("e.g. Private Reading") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SlateCard,
                        unfocusedContainerColor = SlateCard,
                        focusedBorderColor = AcademicSky,
                        unfocusedBorderColor = SlateBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_link_title_input")
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SlateCard,
                        unfocusedContainerColor = SlateCard,
                        focusedBorderColor = AcademicSky,
                        unfocusedBorderColor = SlateBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_link_url_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(title, url) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("add_link_save_button")
                    ) {
                        Text("Save Link")
                    }
                }
            }
        }
    }
}

@Composable
private fun VaultSettingsDialog(
    currentSecretCode: String,
    currentYoutubeCode: String,
    currentStudyWebUrl: String,
    onDismiss: () -> Unit,
    onSaveSecretCode: (String) -> Unit,
    onSaveYoutubeCode: (String) -> Unit,
    onSaveStudyWebUrl: (String) -> Unit,
    onResetRegistration: () -> Unit
) {
    var codeInput by remember(currentSecretCode) { mutableStateOf(currentSecretCode) }
    var youtubeCodeInput by remember(currentYoutubeCode) { mutableStateOf(currentYoutubeCode) }
    var webUrlInput by remember(currentStudyWebUrl) { mutableStateOf(currentStudyWebUrl) }
    var confirmReset by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = SlateSurface,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SlateBorder, RoundedCornerShape(22.dp))
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Vault Settings",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it },
                    label = { Text("Main Vault Code (All Features)") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelSmall.copy(
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SlateCard,
                        unfocusedContainerColor = SlateCard,
                        focusedBorderColor = AcademicSky,
                        unfocusedBorderColor = SlateBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_secret_code_input")
                )

                Button(
                    onClick = { onSaveSecretCode(codeInput) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AcademicSky,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_update_code_button")
                ) {
                    Text("Update Main Vault Code")
                }

                OutlinedTextField(
                    value = youtubeCodeInput,
                    onValueChange = { youtubeCodeInput = it },
                    label = { Text("2nd Code (YouTube Only)") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelSmall.copy(
                        fontSize = MaterialTheme.typography.bodyMedium.fontSize,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SlateCard,
                        unfocusedContainerColor = SlateCard,
                        focusedBorderColor = AcademicIndigo,
                        unfocusedBorderColor = SlateBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_youtube_code_input")
                )

                Button(
                    onClick = { onSaveYoutubeCode(youtubeCodeInput) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AcademicIndigo,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_update_youtube_code_button")
                ) {
                    Text("Update 2nd YouTube Code")
                }

                OutlinedTextField(
                    value = webUrlInput,
                    onValueChange = { webUrlInput = it },
                    label = { Text("Study Web URL") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SlateCard,
                        unfocusedContainerColor = SlateCard,
                        focusedBorderColor = AcademicSky,
                        unfocusedBorderColor = SlateBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { onSaveStudyWebUrl(webUrlInput) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Update Study Web URL")
                }

                HorizontalDivider(color = SlateBorder)

                if (!confirmReset) {
                    OutlinedButton(
                        onClick = { confirmReset = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_reset_prompt_button")
                    ) {
                        Text("Reset Device Registration")
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "This resets your saved username and restores default codes (#STUDY#2026 & #YT#2026).",
                            style = MaterialTheme.typography.bodySmall,
                            color = RoseError
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { confirmReset = false },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel")
                            }
                            Button(
                                onClick = onResetRegistration,
                                colors = ButtonDefaults.buttonColors(containerColor = RoseError),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_confirm_reset_button")
                            ) {
                                Text("Confirm Reset")
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close")
                    }
                }
            }
        }
    }
}

private fun vaultTabIcon(tab: VaultTab): ImageVector = when (tab) {
    VaultTab.STUDY_WEB -> Icons.Outlined.ChatBubbleOutline
    VaultTab.WHATSAPP -> Icons.Outlined.Forum
    VaultTab.LINKS -> Icons.Outlined.Language
    VaultTab.MEDIA_NOTES -> Icons.Outlined.PhotoLibrary
}
