package com.example.data.local

import androidx.room.TypeConverter
import com.example.data.model.ChapterStatus
import com.example.data.model.ConfidenceLevel
import com.example.data.model.EnergyLevel
import com.example.data.model.NovelShelf
import com.example.data.model.PyqFrequency
import com.example.data.model.StudyBlockType

class Converters {
    @TypeConverter fun fromChapterStatus(v: ChapterStatus): String = v.name
    @TypeConverter fun toChapterStatus(v: String): ChapterStatus =
        runCatching { ChapterStatus.valueOf(v) }.getOrDefault(ChapterStatus.UNREAD)

    @TypeConverter fun fromConfidence(v: ConfidenceLevel?): String? = v?.name
    @TypeConverter fun toConfidence(v: String?): ConfidenceLevel? =
        v?.let { runCatching { ConfidenceLevel.valueOf(it) }.getOrNull() }

    @TypeConverter fun fromEnergy(v: EnergyLevel): String = v.name
    @TypeConverter fun toEnergy(v: String): EnergyLevel =
        runCatching { EnergyLevel.valueOf(v) }.getOrDefault(EnergyLevel.MEDIUM)

    @TypeConverter fun fromPyq(v: PyqFrequency): String = v.name
    @TypeConverter fun toPyq(v: String): PyqFrequency =
        runCatching { PyqFrequency.valueOf(v) }.getOrDefault(PyqFrequency.NONE)

    @TypeConverter fun fromNovelShelf(v: NovelShelf): String = v.name
    @TypeConverter fun toNovelShelf(v: String): NovelShelf =
        runCatching { NovelShelf.valueOf(v) }.getOrDefault(NovelShelf.CURRENTLY_READING)

    @TypeConverter fun fromStudyBlockType(v: StudyBlockType): String = v.name
    @TypeConverter fun toStudyBlockType(v: String): StudyBlockType =
        runCatching { StudyBlockType.valueOf(v) }.getOrDefault(StudyBlockType.NEW_READING)
}
