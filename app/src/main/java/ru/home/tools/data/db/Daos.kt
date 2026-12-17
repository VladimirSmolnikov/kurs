package ru.home.tools.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY name")
    fun observeAll(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE id = :id")
    fun observe(id: Long): Flow<UserEntity?>

    @Query("SELECT * FROM users WHERE id = :id")
    suspend fun get(id: Long): UserEntity?

    @Query("SELECT * FROM users WHERE login = :login COLLATE NOCASE")
    suspend fun byLogin(login: String): UserEntity?

    @Query("SELECT * FROM users WHERE demo = 1 ORDER BY id")
    suspend fun demoUsers(): List<UserEntity>

    @Insert
    suspend fun insert(user: UserEntity): Long

    @Update
    suspend fun update(user: UserEntity)

    @Query("UPDATE users SET status = :status WHERE id = :id")
    suspend fun setStatus(id: Long, status: String)
}

@Dao
interface EntranceCodeDao {
    @Query("SELECT * FROM entrance_codes WHERE code = :code")
    suspend fun find(code: String): EntranceCodeEntity?

    @Query("SELECT * FROM entrance_codes ORDER BY building, entrance")
    fun observeAll(): Flow<List<EntranceCodeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(codes: List<EntranceCodeEntity>)
}

@Dao
interface ListingDao {
    @Query("SELECT * FROM listings ORDER BY createdAt DESC, id DESC")
    fun observeAll(): Flow<List<ListingEntity>>

    @Query("SELECT * FROM listings WHERE id = :id")
    fun observe(id: Long): Flow<ListingEntity?>

    @Query("SELECT * FROM listings WHERE id = :id")
    suspend fun get(id: Long): ListingEntity?

    @Insert
    suspend fun insert(listing: ListingEntity): Long

    @Update
    suspend fun update(listing: ListingEntity)

    @Query("UPDATE listings SET status = :status WHERE id = :id")
    suspend fun setStatus(id: Long, status: String)

    @Query("DELETE FROM listings WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface BookingDao {
    @Query("SELECT * FROM bookings ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookingEntity>>

    @Query("SELECT * FROM bookings WHERE id = :id")
    fun observe(id: Long): Flow<BookingEntity?>

    @Query("SELECT * FROM bookings WHERE id = :id")
    suspend fun get(id: Long): BookingEntity?

    @Query("SELECT * FROM bookings WHERE listingId = :listingId AND renterId = :renterId AND status = 'INQUIRY' LIMIT 1")
    suspend fun inquiry(listingId: Long, renterId: Long): BookingEntity?

    @Insert
    suspend fun insert(booking: BookingEntity): Long

    @Update
    suspend fun update(booking: BookingEntity)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages ORDER BY timestamp")
    fun observeAll(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE chatId = :chatId ORDER BY timestamp")
    fun observeChat(chatId: Long): Flow<List<MessageEntity>>

    @Insert
    suspend fun insert(message: MessageEntity): Long

    @Insert
    suspend fun insertAll(messages: List<MessageEntity>)
}

@Dao
interface FixationDao {
    @Query("SELECT * FROM photo_fixations ORDER BY timestamp")
    fun observeAll(): Flow<List<PhotoFixationEntity>>

    @Insert
    suspend fun insert(fixation: PhotoFixationEntity): Long

    @Query("DELETE FROM photo_fixations WHERE id = :id")
    suspend fun delete(id: Long)
}
