package com.example.data.local

import com.example.data.model.AraiMode
import kotlinx.coroutines.flow.Flow

class ChatRepository(private val dao: AraiDao) {
    val conversations: Flow<List<ConversationSummary>> = dao.observeConversationSummaries()
    val bookmarks: Flow<List<BookmarkWithChat>> = dao.observeBookmarks()
    val conversationCount: Flow<Int> = dao.observeConversationCount()
    val bookmarkCount: Flow<Int> = dao.observeBookmarkCount()
    val messageCount: Flow<Int> = dao.observeMessageCount()

    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        dao.observeMessages(conversationId)

    suspend fun getMessagesOnce(conversationId: Long): List<MessageEntity> =
        dao.getMessagesOnce(conversationId)

    suspend fun createConversation(title: String, mode: AraiMode): Long {
        val now = System.currentTimeMillis()
        return dao.insertConversation(
            ConversationEntity(
                title = title.trim().ifEmpty { "New Conversation" }.take(60),
                modeId = mode.id,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun addMessage(
        conversationId: Long,
        role: String,
        content: String,
        mode: AraiMode,
        imagePath: String? = null
    ): Long {
        val id = dao.insertMessage(
            MessageEntity(
                conversationId = conversationId,
                role = role,
                content = content,
                imagePath = imagePath,
                modeId = mode.id,
                timestamp = System.currentTimeMillis()
            )
        )
        dao.touchConversation(conversationId)
        return id
    }

    suspend fun updateMessageContent(messageId: Long, content: String) {
        dao.updateMessageContent(messageId, content)
    }

    suspend fun deleteMessage(messageId: Long) {
        dao.deleteMessage(messageId)
    }

    suspend fun toggleBookmark(messageId: Long, current: Boolean) {
        dao.setBookmark(messageId, !current)
    }

    suspend fun renameConversation(id: Long, title: String) {
        dao.renameConversation(id, title.trim().ifEmpty { "Untitled Chat" }.take(60))
    }

    suspend fun updateConversationMode(id: Long, mode: AraiMode) {
        dao.updateConversationMode(id, mode.id)
    }

    suspend fun deleteConversation(id: Long) {
        dao.deleteConversation(id)
    }

    suspend fun clearAll() {
        dao.clearAllConversations()
    }
}
