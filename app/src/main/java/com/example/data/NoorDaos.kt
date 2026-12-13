package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkedVerseDao {
    @Query("SELECT * FROM bookmarked_verses ORDER BY timestamp DESC")
    fun getAllBookmarks(): Flow<List<BookmarkedVerse>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(bookmark: BookmarkedVerse)

    @Query("DELETE FROM bookmarked_verses WHERE surahNumber = :surahNum AND verseNumber = :verseNum")
    suspend fun deleteBookmark(surahNum: Int, verseNum: Int)

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarked_verses WHERE surahNumber = :surahNum AND verseNumber = :verseNum)")
    fun isBookmarked(surahNum: Int, verseNum: Int): Flow<Boolean>
}

@Dao
interface TasbeehDao {
    @Query("SELECT * FROM tasbeeh_logs ORDER BY timestamp DESC")
    fun getAllTasbeehs(): Flow<List<TasbeehLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasbeeh(tasbeeh: TasbeehLog)

    @Update
    suspend fun updateTasbeeh(tasbeeh: TasbeehLog)

    @Query("DELETE FROM tasbeeh_logs WHERE id = :id")
    suspend fun deleteTasbeeh(id: Int)
}

@Dao
interface QuizDao {
    @Query("SELECT * FROM quiz_records ORDER BY timestamp DESC")
    fun getQuizHistory(): Flow<List<QuizRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuizRecord(record: QuizRecord)

    @Query("SELECT * FROM quiz_records ORDER BY score DESC LIMIT 10")
    fun getTopScores(): Flow<List<QuizRecord>>
}
