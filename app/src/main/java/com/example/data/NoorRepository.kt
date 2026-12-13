package com.example.data

import kotlinx.coroutines.flow.Flow

class NoorRepository(private val database: NoorDatabase) {
    private val bookmarkedVerseDao = database.bookmarkedVerseDao()
    private val tasbeehDao = database.tasbeehDao()
    private val quizDao = database.quizDao()

    // Bookmarks
    val allBookmarks: Flow<List<BookmarkedVerse>> = bookmarkedVerseDao.getAllBookmarks()
    
    suspend fun insertBookmark(bookmark: BookmarkedVerse) {
        bookmarkedVerseDao.insertBookmark(bookmark)
    }

    suspend fun deleteBookmark(surahNumber: Int, verseNumber: Int) {
        bookmarkedVerseDao.deleteBookmark(surahNumber, verseNumber)
    }

    fun isBookmarked(surahNumber: Int, verseNumber: Int): Flow<Boolean> {
        return bookmarkedVerseDao.isBookmarked(surahNumber, verseNumber)
    }

    // Tasbeeh
    val allTasbeehs: Flow<List<TasbeehLog>> = tasbeehDao.getAllTasbeehs()

    suspend fun insertTasbeeh(tasbeeh: TasbeehLog) {
        tasbeehDao.insertTasbeeh(tasbeeh)
    }

    suspend fun updateTasbeeh(tasbeeh: TasbeehLog) {
        tasbeehDao.updateTasbeeh(tasbeeh)
    }

    suspend fun deleteTasbeeh(id: Int) {
        tasbeehDao.deleteTasbeeh(id)
    }

    // Quiz
    val quizHistory: Flow<List<QuizRecord>> = quizDao.getQuizHistory()
    val topScores: Flow<List<QuizRecord>> = quizDao.getTopScores()

    suspend fun insertQuizRecord(record: QuizRecord) {
        quizDao.insertQuizRecord(record)
    }
}
