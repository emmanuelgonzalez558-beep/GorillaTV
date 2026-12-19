package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.example.model.ContentKind

class GorillaConverters {
    @TypeConverter
    fun fromContentKind(kind: ContentKind): String = kind.name

    @TypeConverter
    fun toContentKind(value: String): ContentKind =
        runCatching { ContentKind.valueOf(value) }.getOrDefault(ContentKind.LIVE)
}

@Database(
    entities = [
        PlaylistEntity::class,
        ChannelEntity::class,
        WatchProgressEntity::class,
        EpgProgramEntity::class,
        ProgramReminderEntity::class,
    ],
    version = 4,
    exportSchema = false,
)
@TypeConverters(GorillaConverters::class)
abstract class GorillaDatabase : RoomDatabase() {
    abstract fun gorillaDao(): GorillaDao

    companion object {
        @Volatile
        private var INSTANCE: GorillaDatabase? = null

        fun getInstance(context: Context): GorillaDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    GorillaDatabase::class.java,
                    "gorillatv.db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
