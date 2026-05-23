package com.example.data.local

import androidx.room.*
import com.example.data.model.ChatMessage
import com.example.data.model.StartupIdea
import kotlinx.coroutines.flow.Flow

@Dao
interface IdeaDao {
    @Query("SELECT * FROM startup_ideas ORDER BY createdAt DESC")
    fun getAllStartupIdeas(): Flow<List<StartupIdea>>

    @Query("SELECT * FROM startup_ideas WHERE id = :id LIMIT 1")
    fun getStartupIdeaById(id: Int): Flow<StartupIdea?>

    @Query("SELECT * FROM startup_ideas WHERE id = :id LIMIT 1")
    suspend fun getStartupIdeaByIdSync(id: Int): StartupIdea?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStartupIdea(idea: StartupIdea): Long

    @Update
    suspend fun updateStartupIdea(idea: StartupIdea)

    @Query("DELETE FROM startup_ideas WHERE id = :id")
    suspend fun deleteStartupIdeaById(id: Int)

    @Query("SELECT * FROM chat_messages WHERE ideaId = :ideaId ORDER BY timestamp ASC")
    fun getChatMessages(ideaId: Int): Flow<List<ChatMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessage)

    @Query("DELETE FROM chat_messages WHERE ideaId = :ideaId")
    suspend fun deleteChatMessagesForIdea(ideaId: Int)
}
