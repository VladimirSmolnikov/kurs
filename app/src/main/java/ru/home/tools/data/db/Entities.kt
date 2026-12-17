package ru.home.tools.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "users", indices = [Index(value = ["login"], unique = true)])
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val login: String,
    val passwordHash: String,
    val name: String,
    val building: Int,
    val entrance: Int,
    val apartment: String?,
    val phone: String?,
    val photoUri: String?,
    val role: String,
    val status: String,
    val registeredYear: Int,
    val demo: Boolean = false,
)

@Entity(tableName = "entrance_codes")
data class EntranceCodeEntity(
    @PrimaryKey val code: String,
    val building: Int,
    val entrance: Int,
)

@Entity(
    tableName = "listings",
    foreignKeys = [ForeignKey(UserEntity::class, ["id"], ["ownerId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("ownerId")],
)
data class ListingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerId: Long,
    val title: String,
    val category: String,
    val description: String,
    val pricePerDay: Double?,
    val priceKind: String,
    val photos: List<String>,
    val status: String,
    val createdAt: LocalDate,
)

@Entity(
    tableName = "bookings",
    foreignKeys = [
        ForeignKey(ListingEntity::class, ["id"], ["listingId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(UserEntity::class, ["id"], ["renterId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("listingId"), Index("renterId")],
)
data class BookingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val listingId: Long,
    val renterId: Long,
    val startDate: LocalDate?,
    val endDate: LocalDate?,
    val status: String,
    val createdAt: Long,
    val renterReadAt: Long = 0,
    val ownerReadAt: Long = 0,
)

@Entity(
    tableName = "messages",
    foreignKeys = [ForeignKey(BookingEntity::class, ["id"], ["chatId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("chatId")],
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val chatId: Long,
    val senderId: Long?,
    val text: String,
    val timestamp: Long,
)

@Entity(
    tableName = "photo_fixations",
    foreignKeys = [ForeignKey(BookingEntity::class, ["id"], ["bookingId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("bookingId")],
)
data class PhotoFixationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bookingId: Long,
    val type: String,
    val uri: String,
    val kind: String,
    val timestamp: Long,
)
