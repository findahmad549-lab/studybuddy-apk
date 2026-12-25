package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.model.ChatMessage
import com.example.model.FormulaSubject
import com.example.model.StudyChatSession
import com.example.model.StudyFormula
import com.example.model.StudyHubView
import com.example.model.StudyTopic
import com.example.ui.StudyHubUiState
import com.example.ui.components.FormattedStudyText
import com.example.ui.theme.AcademicIndigo
import com.example.ui.theme.AcademicSky
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.RoseError
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateCard
import com.example.ui.theme.SlateSurface
import kotlinx.coroutines.launch
import java.io.File
import java.text.DateFormat
import java.util.Date

@Composable
fun StudyHubScreen(
    uiState: StudyHubUiState,
    onTopicSelected: (StudyTopic) -> Unit,
    onChatInputChanged: (String) -> Unit,
    onToggleImageMode: () -> Unit,
    onSendMessage: () -> Unit,
    onPreviewGeneratedImage: (String?) -> Unit,
    onExportGeneratedImage: (String) -> Unit,
    onSelectStudyView: (StudyHubView) -> Unit,
    onFindChatsQueryChanged: (String) -> Unit,
    onNewChat: (StudyTopic?) -> Unit,
    onSelectChat: (String) -> Unit,
    onDeleteChat: (String) -> Unit,
    onSelectFormulaSubject: (FormulaSubject?) -> Unit,
    onFormulaSearchQueryChanged: (String) -> Unit,
    onFindFormulaQueryChanged: (String) -> Unit,
    onFindFormulaWithAi: () -> Unit,
    onClearFindFormula: () -> Unit,
    onSaveFoundFormula: () -> Unit,
    onDeleteCustomFormula: (String) -> Unit,
    onAskAiExampleForFormula: (StudyFormula) -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        modifier = modifier,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = SlateSurface,
                drawerContentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .widthIn(max = 310.dp)
                    .fillMaxHeight()
            ) {
                StudyHubDrawerContent(
                    uiState = uiState,
                    onClose = { scope.launch { drawerState.close() } },
                    onNewChat = {
                        onNewChat(uiState.selectedTopic)
                        scope.launch { drawerState.close() }
                    },
                    onOpenStudyChat = {
                        onSelectStudyView(StudyHubView.CHAT)
                        scope.launch { drawerState.close() }
                    },
                    onOpenFormulaVault = {
                        onSelectStudyView(StudyHubView.FORMULA_VAULT)
                        scope.launch { drawerState.close() }
                    },
                    onQueryChanged = onFindChatsQueryChanged,
                    onSelectChat = { id ->
                        onSelectChat(id)
                        scope.launch { drawerState.close() }
                    },
                    onDeleteChat = onDeleteChat
                )
            }
        }
    ) {
        when (uiState.activeStudyView) {
            StudyHubView.CHAT -> {
                StudyChatMainContent(
                    uiState = uiState,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onTopicSelected = onTopicSelected,
                    onChatInputChanged = onChatInputChanged,
                    onToggleImageMode = onToggleImageMode,
                    onSendMessage = onSendMessage,
                    onPreviewGeneratedImage = onPreviewGeneratedImage,
                    onExportGeneratedImage = onExportGeneratedImage,
                    onNewChat = onNewChat
                )
            }

            StudyHubView.FORMULA_VAULT -> {
                FormulaVaultScreen(
                    uiState = uiState,
                    onOpenDrawer = { scope.launch { drawerState.open() } },
                    onBackToChat = { onSelectStudyView(StudyHubView.CHAT) },
                    onSelectSubject = onSelectFormulaSubject,
                    onSearchQueryChanged = onFormulaSearchQueryChanged,
                    onFindFormulaQueryChanged = onFindFormulaQueryChanged,
                    onFindFormulaWithAi = onFindFormulaWithAi,
                    onClearFindFormula = onClearFindFormula,
                    onSaveFoundFormula = onSaveFoundFormula,
                    onDeleteCustomFormula = onDeleteCustomFormula,
                    onAskAiExample = onAskAiExampleForFormula,
                    onCopyToast = onShowToast
                )
            }
        }
    }

    uiState.previewImagePath?.let { path ->
        GeneratedImageLightbox(
            imagePath = path,
            onDismiss = { onPreviewGeneratedImage(null) },
            onDownload = { onExportGeneratedImage(path) }
        )
    }
}

@Composable
private fun StudyHubDrawerContent(
    uiState: StudyHubUiState,
    onClose: () -> Unit,
    onNewChat: () -> Unit,
    onOpenStudyChat: () -> Unit,
    onOpenFormulaVault: () -> Unit,
    onQueryChanged: (String) -> Unit,
    onSelectChat: (String) -> Unit,
    onDeleteChat: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Brand Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, SlateBorder, RoundedCornerShape(8.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.app_icon_art,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Close sidebar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Primary New Chat CTA (Gemini / ChatGPT style)
        Button(
            onClick = onNewChat,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = AcademicSky,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .testTag("drawer_new_chat_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("New Chat", style = MaterialTheme.typography.labelLarge)
        }

        // Primary Destinations
        NavigationDrawerItem(
            selected = uiState.activeStudyView == StudyHubView.CHAT,
            onClick = onOpenStudyChat,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            label = {
                Text(
                    text = "AI Study Chat",
                    style = MaterialTheme.typography.labelLarge
                )
            },
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = AcademicSky.copy(alpha = 0.14f),
                selectedIconColor = AcademicSky,
                selectedTextColor = AcademicSky,
                unselectedContainerColor = Color.Transparent,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurface
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("drawer_study_chat_item")
        )

        NavigationDrawerItem(
            selected = uiState.activeStudyView == StudyHubView.FORMULA_VAULT,
            onClick = onOpenFormulaVault,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Functions,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            },
            label = {
                Text(
                    text = "Class 10 Formula Vault",
                    style = MaterialTheme.typography.labelLarge
                )
            },
            badge = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(AcademicIndigo.copy(alpha = 0.16f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "10th",
                        style = MaterialTheme.typography.labelSmall,
                        color = AcademicIndigo
                    )
                }
            },
            colors = NavigationDrawerItemDefaults.colors(
                selectedContainerColor = AcademicIndigo.copy(alpha = 0.16f),
                selectedIconColor = AcademicIndigo,
                selectedTextColor = AcademicIndigo,
                unselectedContainerColor = Color.Transparent,
                unselectedIconColor = AcademicIndigo,
                unselectedTextColor = MaterialTheme.colorScheme.onSurface
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("drawer_formula_vault_item")
        )

        HorizontalDivider(color = SlateBorder.copy(alpha = 0.55f))

        // My Chats / Find Chats Section
        Text(
            text = stringResource(R.string.study_chats_sheet_title),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        OutlinedTextField(
            value = uiState.findChatsQuery,
            onValueChange = onQueryChanged,
            placeholder = {
                Text(
                    text = stringResource(R.string.study_find_chats_placeholder),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = AcademicSky,
                    modifier = Modifier.size(16.dp)
                )
            },
            trailingIcon = {
                if (uiState.findChatsQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChanged("") }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Clear search",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = SlateCard,
                unfocusedContainerColor = SlateCard,
                focusedBorderColor = AcademicSky,
                unfocusedBorderColor = SlateBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("drawer_find_chats_input")
        )

        val sessions = uiState.filteredChatSessions.distinctBy { it.id }
        if (sessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No matching study chats.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(sessions, key = { it.id }) { session ->
                    val isActive = session.id == uiState.activeChatId &&
                        uiState.activeStudyView == StudyHubView.CHAT
                    val updatedLabel = DateFormat.getDateTimeInstance(
                        DateFormat.SHORT,
                        DateFormat.SHORT
                    ).format(Date(session.updatedAt))

                    Surface(
                        color = if (isActive) AcademicSky.copy(alpha = 0.14f) else SlateCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = if (isActive) AcademicSky.copy(alpha = 0.55f) else SlateBorder.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectChat(session.id) }
                            .testTag("chat_session_${session.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = session.topic?.let { topicIcon(it) }
                                    ?: Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = if (isActive) AcademicSky else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = session.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${session.messages.size} msgs • $updatedLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onDeleteChat(session.id) },
                                modifier = Modifier
                                    .size(28.dp)
                                    .testTag("delete_chat_${session.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Delete chat",
                                    tint = RoseError.copy(alpha = 0.85f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyChatMainContent(
    uiState: StudyHubUiState,
    onOpenDrawer: () -> Unit,
    onTopicSelected: (StudyTopic) -> Unit,
    onChatInputChanged: (String) -> Unit,
    onToggleImageMode: () -> Unit,
    onSendMessage: () -> Unit,
    onPreviewGeneratedImage: (String?) -> Unit,
    onExportGeneratedImage: (String) -> Unit,
    onNewChat: (StudyTopic?) -> Unit
) {
    val listState = rememberLazyListState()
    val messages = uiState.chatMessages

    LaunchedEffect(uiState.activeChatId, messages.size) {
        if (messages.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(messages.lastIndex) }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightBg)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AcademicSky.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.08f),
                        radius = size.maxDimension * 0.55f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AcademicIndigo.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.88f, size.height * 0.25f),
                        radius = size.maxDimension * 0.45f
                    )
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .align(Alignment.Center)
                .widthIn(max = 860.dp)
        ) {
            // Header with Sidebar Menu + App Logo + New Chat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onOpenDrawer,
                        modifier = Modifier
                            .size(36.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("study_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = stringResource(R.string.study_drawer_cd),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .border(
                                width = 1.dp,
                                color = SlateBorder,
                                shape = RoundedCornerShape(9.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AsyncImage(
                            model = R.drawable.app_icon_art,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = uiState.activeSession?.title?.takeIf { messages.isNotEmpty() }
                                ?: stringResource(R.string.study_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { onNewChat(uiState.selectedTopic) },
                    modifier = Modifier
                        .size(34.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(SlateCard)
                        .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                        .testTag("study_new_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddComment,
                        contentDescription = stringResource(R.string.study_new_chat_cd),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // Quick Study Topic Chips
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(StudyTopic.entries) { topic ->
                    val selected = uiState.selectedTopic == topic
                    FilterChip(
                        selected = selected,
                        onClick = { onTopicSelected(topic) },
                        label = {
                            Text(
                                text = topic.label,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = topicIcon(topic),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SlateSurface,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            iconColor = AcademicSky,
                            selectedContainerColor = AcademicSky.copy(alpha = 0.16f),
                            selectedLabelColor = AcademicSky,
                            selectedLeadingIconColor = AcademicSky
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = SlateBorder,
                            selectedBorderColor = AcademicSky.copy(alpha = 0.55f)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag("topic_chip_${topic.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            HorizontalDivider(color = SlateBorder.copy(alpha = 0.4f))

            // Main Chat Workspace
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (messages.isEmpty()) {
                    StudyEmptyState(
                        selectedTopic = uiState.selectedTopic,
                        isImageMode = uiState.isImageMode,
                        onTopicPromptClick = onTopicSelected,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp)
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(messages.distinctBy { it.id }, key = { it.id }) { msg ->
                            StudyChatBubble(
                                message = msg,
                                onImageClick = { path -> onPreviewGeneratedImage(path) },
                                onDownloadImage = { path -> onExportGeneratedImage(path) }
                            )
                        }
                    }
                }
            }

            // Bottom Input Bar (Secret trigger code + Image Creation Mode toggle)
            Surface(
                color = SlateSurface.copy(alpha = 0.96f),
                tonalElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    HorizontalDivider(color = SlateBorder.copy(alpha = 0.5f))
                    if (uiState.isImageMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(AcademicIndigo.copy(alpha = 0.12f))
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = null,
                                    tint = AcademicIndigo,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "AI Image Creation Mode — describe a diagram or visual",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AcademicIndigo
                                )
                            }
                            Text(
                                text = "Turn Off",
                                style = MaterialTheme.typography.labelSmall,
                                color = AcademicSky,
                                modifier = Modifier
                                    .clickable { onToggleImageMode() }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = onToggleImageMode,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (uiState.isImageMode) AcademicIndigo.copy(alpha = 0.2f) else SlateCard
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (uiState.isImageMode) AcademicIndigo else SlateBorder,
                                    shape = CircleShape
                                )
                                .testTag("study_image_mode_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = stringResource(R.string.study_image_mode_cd),
                                tint = if (uiState.isImageMode) {
                                    AcademicIndigo
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        OutlinedTextField(
                            value = uiState.chatInput,
                            onValueChange = onChatInputChanged,
                            placeholder = {
                                Text(
                                    text = stringResource(
                                        if (uiState.isImageMode) R.string.study_image_input_placeholder
                                        else R.string.study_input_placeholder
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            maxLines = 4,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Send
                            ),
                            keyboardActions = KeyboardActions(
                                onSend = { onSendMessage() }
                            ),
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SlateCard,
                                unfocusedContainerColor = SlateCard,
                                focusedBorderColor = if (uiState.isImageMode) {
                                    AcademicIndigo.copy(alpha = 0.8f)
                                } else {
                                    AcademicSky.copy(alpha = 0.7f)
                                },
                                unfocusedBorderColor = SlateBorder,
                                cursorColor = if (uiState.isImageMode) AcademicIndigo else AcademicSky
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown &&
                                        (event.key == Key.Enter || event.key == Key.NumPadEnter) &&
                                        !event.isShiftPressed
                                    ) {
                                        onSendMessage()
                                        true
                                    } else {
                                        false
                                    }
                                }
                                .testTag("study_chat_input")
                        )

                        val hasText = uiState.chatInput.isNotBlank()
                        val sendTint = if (uiState.isImageMode) AcademicIndigo else AcademicSky
                        val canClickSend = hasText && !uiState.isGenerating
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canClickSend) sendTint else SlateCard
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (canClickSend || uiState.isGenerating) sendTint else SlateBorder,
                                    shape = CircleShape
                                )
                                .clickable(enabled = hasText) {
                                    onSendMessage()
                                }
                                .testTag("study_send_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (uiState.isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = sendTint
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = stringResource(R.string.study_send_cd),
                                    tint = if (hasText) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyEmptyState(
    selectedTopic: StudyTopic?,
    isImageMode: Boolean,
    onTopicPromptClick: (StudyTopic) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(SlateCard)
                .border(1.dp, SlateBorder, RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isImageMode) Icons.Outlined.Image else Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = if (isImageMode) AcademicIndigo else AcademicSky,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = when {
                isImageMode -> "AI Image Studio"
                selectedTopic != null -> "${selectedTopic.label} Study Mode"
                else -> "Ready when you are"
            },
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = when {
                isImageMode -> "Describe a scientific diagram, map, or study illustration to generate with Gemini."
                selectedTopic != null -> selectedTopic.subtitle
                else -> "Select a subject chip, open the sidebar for Class 10 Formula Vault, or ask any question."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(max = 420.dp)
        )
        Spacer(modifier = Modifier.height(18.dp))
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.widthIn(max = 460.dp)
        ) {
            StudyTopic.entries.forEach { topic ->
                Surface(
                    color = SlateCard.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(13.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SlateBorder.copy(alpha = 0.7f), RoundedCornerShape(13.dp))
                        .clip(RoundedCornerShape(13.dp))
                        .clickable { onTopicPromptClick(topic) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = topicIcon(topic),
                            contentDescription = null,
                            tint = AcademicSky,
                            modifier = Modifier.size(17.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = topic.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = topic.starterPrompt,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyChatBubble(
    message: ChatMessage,
    onImageClick: (String) -> Unit,
    onDownloadImage: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.isUser) Arrangement.End else Arrangement.Start
    ) {
        val bubbleBg = when {
            message.isError -> MaterialTheme.colorScheme.errorContainer
            message.isUser -> MaterialTheme.colorScheme.primaryContainer
            else -> SlateCard
        }
        val bubbleBorder = when {
            message.isError -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
            message.isUser -> AcademicSky.copy(alpha = 0.35f)
            else -> SlateBorder
        }
        val textColor = when {
            message.isError -> MaterialTheme.colorScheme.onErrorContainer
            message.isUser -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        }

        Column(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 15.dp,
                        topEnd = 15.dp,
                        bottomStart = if (message.isUser) 15.dp else 5.dp,
                        bottomEnd = if (message.isUser) 5.dp else 15.dp
                    )
                )
                .background(bubbleBg)
                .border(
                    width = 1.dp,
                    color = bubbleBorder,
                    shape = RoundedCornerShape(
                        topStart = 15.dp,
                        topEnd = 15.dp,
                        bottomStart = if (message.isUser) 15.dp else 5.dp,
                        bottomEnd = if (message.isUser) 5.dp else 15.dp
                    )
                )
                .padding(horizontal = 13.dp, vertical = 9.dp)
        ) {
            if (!message.topicLabel.isNullOrBlank() && message.isUser) {
                Text(
                    text = message.topicLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = AcademicSky,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(3.dp))
            }

            if (message.isStreaming && message.text.isBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = if (message.isImageGeneration) AcademicIndigo else AcademicSky
                    )
                    Text(
                        text = if (message.isImageGeneration) {
                            "Generating image (may take 30–60s)…"
                        } else {
                            "Thinking…"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else if (!message.isUser && !message.imagePath.isNullOrBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AsyncImage(
                        model = File(message.imagePath),
                        contentDescription = message.text.ifBlank { "Generated AI study image" },
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 320.dp)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .border(1.dp, SlateBorder, RoundedCornerShape(10.dp))
                            .clickable { onImageClick(message.imagePath) }
                            .testTag("generated_chat_image_${message.id}")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = message.text.ifBlank { "Generated Image" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onDownloadImage(message.imagePath) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = "Save generated image",
                                tint = AcademicSky,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            } else if (message.isUser || message.isError) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = textColor
                )
            } else {
                FormattedStudyText(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = textColor,
                    headingColor = AcademicSky,
                    fractionColor = AcademicSky
                )
                if (message.isStreaming) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Streaming…",
                        style = MaterialTheme.typography.labelSmall,
                        color = AcademicSky.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GeneratedImageLightbox(
    imagePath: String,
    onDismiss: () -> Unit,
    onDownload: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MidnightBg.copy(alpha = 0.96f))
                .padding(16.dp)
        ) {
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(SlateCard)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Close preview",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            AsyncImage(
                model = File(imagePath),
                contentDescription = "Generated AI image preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 64.dp)
                    .align(Alignment.Center)
            )

            Button(
                onClick = onDownload,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AcademicSky,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Download,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save to Gallery")
            }
        }
    }
}

private fun topicIcon(topic: StudyTopic): ImageVector = when (topic) {
    StudyTopic.MATH -> Icons.Outlined.Calculate
    StudyTopic.SCIENCE -> Icons.Outlined.Science
    StudyTopic.HISTORY -> Icons.Outlined.HistoryEdu
    StudyTopic.SUMMARIES -> Icons.Outlined.Summarize
}
