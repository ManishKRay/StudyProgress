package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ExamProfile
import com.example.data.model.MockTestEntry
import com.example.data.model.NovelBook
import com.example.data.model.ParkingLotNote
import com.example.data.model.RevisionLog
import com.example.data.model.StudyActivityDay
import com.example.data.model.StudyBlock

@Database(
    entities = [
        ExamProfile::class,
        Book::class,
        Chapter::class,
        RevisionLog::class,
        MockTestEntry::class,
        StudyActivityDay::class,
        NovelBook::class,
        StudyBlock::class,
        ParkingLotNote::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class StudyDatabase : RoomDatabase() {
    abstract fun studyDao(): StudyDao

    companion object {
        @Volatile
        private var INSTANCE: StudyDatabase? = null

        fun getInstance(context: Context): StudyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StudyDatabase::class.java,
                    "revise147_study.db"
                ).fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
