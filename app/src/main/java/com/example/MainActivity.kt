package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ai.configureAppCheck
import com.example.data.model.MainTab
import com.example.ui.AraiViewModel
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.MakerSettingsScreen
import com.example.ui.screens.ToolsScreen
import com.example.ui.theme.AraiPlusPlusTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any UI, ViewModel, or AI operation.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: AraiViewModel = viewModel()
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            AraiPlusPlusTheme(themePreference = settings.themePreference) {
                AraiRootApp(viewModel = viewModel)
            }
        }
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean): ImageVector = when (tab) {
    MainTab.CHAT -> if (selected) Icons.Rounded.ChatBubble else Icons.Outlined.ChatBubbleOutline
    MainTab.TOOLS -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
    MainTab.HISTORY -> if (selected) Icons.Rounded.History else Icons.Outlined.History
    MainTab.MAKER -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
}

@Composable
private fun AraiRootApp(viewModel: AraiViewModel) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val activeMode by viewModel.activeMode.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val streamingText by viewModel.streamingText.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val pendingImagePath by viewModel.pendingImagePath.collectAsStateWithLifecycle()
    val isAttachingImage by viewModel.isAttachingImage.collectAsStateWithLifecycle()
    val toolState by viewModel.toolState.collectAsStateWithLifecycle()
    val speakingKey by viewModel.speakingKey.collectAsStateWithLifecycle()

    // Navigate back to Chat tab from other top-level tabs when no sub-screen consumes back.
    BackHandler(enabled = currentTab != MainTab.CHAT && toolState.selectedTool == null) {
        viewModel.selectTab(MainTab.CHAT)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    Crossfade(targetState = currentTab, label = "tab_crossfade") { tab ->
                        when (tab) {
                            MainTab.CHAT -> ChatScreen(
                                messages = messages,
                                activeMode = activeMode,
                                userName = settings.userName,
                                isGenerating = isGenerating,
                                streamingText = streamingText,
                                chatError = chatError,
                                pendingImagePath = pendingImagePath,
                                isAttachingImage = isAttachingImage,
                                speakingKey = speakingKey,
                                onSelectMode = viewModel::selectMode,
                                onNewChat = { viewModel.startNewChat() },
                                onSendMessage = viewModel::sendMessage,
                                onStopGeneration = viewModel::stopChatGeneration,
                                onRegenerate = viewModel::regenerateLastReply,
                                onAttachImage = viewModel::attachImage,
                                onClearPendingImage = viewModel::clearPendingImage,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onToggleSpeech = viewModel::toggleSpeech,
                                onDismissError = viewModel::dismissChatError
                            )
                            MainTab.TOOLS -> ToolsScreen(
                                toolState = toolState,
                                speakingKey = speakingKey,
                                onOpenTool = viewModel::openTool,
                                onCloseTool = viewModel::closeTool,
                                onRunTextTool = viewModel::runTextTool,
                                onRunQuizTool = viewModel::runQuizTool,
                                onSelectQuizAnswer = viewModel::selectQuizAnswer,
                                onSubmitQuiz = viewModel::submitQuiz,
                                onResetQuiz = viewModel::resetQuizAnswers,
                                onSaveToChat = viewModel::saveToolOutputToChat,
                                onToggleSpeech = viewModel::toggleSpeech
                            )
                            MainTab.HISTORY -> HistoryScreen(
                                conversations = conversations,
                                bookmarks = bookmarks,
                                onOpenConversation = viewModel::openConversation,
                                onRenameConversation = viewModel::renameConversation,
                                onDeleteConversation = viewModel::deleteConversation,
                                onRemoveBookmark = viewModel::removeBookmarkById,
                                onClearAll = viewModel::clearAllHistory
                            )
                            MainTab.MAKER -> MakerSettingsScreen(
                                settings = settings,
                                stats = stats,
                                onAskAboutMaker = viewModel::askAboutMaker,
                                onExploreInterest = { prompt, mode ->
                                    viewModel.startNewChat(mode)
                                    viewModel.sendMessage(prompt, mode)
                                },
                                onUpdateTheme = viewModel::updateTheme,
                                onUpdateDefaultMode = viewModel::updateDefaultMode,
                                onUpdateResponseStyle = viewModel::updateResponseStyle,
                                onUpdateSpeechRate = viewModel::updateSpeechRate,
                                onUpdateUserName = viewModel::updateUserName,
                                onClearAllHistory = viewModel::clearAllHistory
                            )
                        }
                    }
                }
            }
        }
    }
}
