package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class ConversationSummary(
    val id: Long,
    val title: String,
    val modeId: String,
    val createdAt: Long,
    val updatedAt: Long,
    val messageCount: Int,
    val lastMessage: String?
)

data class BookmarkWithChat(
    val messageId: Long,
    val conversationId: Long,
    val conversationTitle: String,
    val content: String,
    val modeId: String,
    val timestamp: Long
)

@Dao
interface AraiDao {
    @Query(
        """
        SELECT c.id, c.title, c.modeId, c.createdAt, c.updatedAt,
               COUNT(m.id) AS messageCount,
               (SELECT m2.content FROM messages m2 WHERE m2.conversationId = c.id ORDER BY m2.timestamp DESC, m2.id DESC LIMIT 1) AS lastMessage
        FROM conversations c
        LEFT JOIN messages m ON c.id = m.conversationId
        GROUP BY c.id
        ORDER BY c.updatedAt DESC
        """
    )
    fun observeConversationSummaries(): Flow<List<ConversationSummary>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC, id ASC")
    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC, id ASC")
    suspend fun getMessagesOnce(conversationId: Long): List<MessageEntity>

    @Query("SELECT * FROM conversations WHERE id = :id LIMIT 1")
    suspend fun getConversation(id: Long): ConversationEntity?

    @Query(
        """
        SELECT m.id AS messageId, m.conversationId, c.title AS conversationTitle,
               m.content, m.modeId, m.timestamp
        FROM messages m
        INNER JOIN conversations c ON c.id = m.conversationId
        WHERE m.isBookmarked = 1
        ORDER BY m.timestamp DESC
        """
    )
    fun observeBookmarks(): Flow<List<BookmarkWithChat>>

    @Query("SELECT COUNT(*) FROM conversations")
    fun observeConversationCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM messages WHERE isBookmarked = 1")
    fun observeBookmarkCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM messages")
    fun observeMessageCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conversation: ConversationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Query("UPDATE conversations SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renameConversation(id: Long, title: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE conversations SET modeId = :modeId, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateConversationMode(id: Long, modeId: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE conversations SET updatedAt = :updatedAt WHERE id = :id")
    suspend fun touchConversation(id: Long, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE messages SET content = :content WHERE id = :id")
    suspend fun updateMessageContent(id: Long, content: String)

    @Query("UPDATE messages SET isBookmarked = :bookmarked WHERE id = :id")
    suspend fun setBookmark(id: Long, bookmarked: Boolean)

    @Query("DELETE FROM messages WHERE id = :id")
    suspend fun deleteMessage(id: Long)

    @Query("DELETE FROM conversations WHERE id = :id")
    suspend fun deleteConversation(id: Long)

    @Query("DELETE FROM conversations")
    suspend fun clearAllConversations()
}
