package ru.home.tools.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.time.LocalDate

class Converters {
    private val uris = ListSerializer(String.serializer())

    @TypeConverter
    fun urisToJson(list: List<String>): String = Json.encodeToString(uris, list)

    @TypeConverter
    fun jsonToUris(json: String): List<String> = runCatching { Json.decodeFromString(uris, json) }.getOrDefault(emptyList())

    @TypeConverter
    fun dateToDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun dayToDate(day: Long?): LocalDate? = day?.let(LocalDate::ofEpochDay)
}

@Database(
    entities = [
        UserEntity::class, EntranceCodeEntity::class, ListingEntity::class,
        BookingEntity::class, MessageEntity::class, PhotoFixationEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun users(): UserDao
    abstract fun codes(): EntranceCodeDao
    abstract fun listings(): ListingDao
    abstract fun bookings(): BookingDao
    abstract fun messages(): MessageDao
    abstract fun fixations(): FixationDao

    companion object {
        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "home_tools.db")
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
