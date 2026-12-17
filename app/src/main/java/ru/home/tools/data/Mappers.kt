package ru.home.tools.data

import ru.home.tools.data.db.BookingEntity
import ru.home.tools.data.db.EntranceCodeEntity
import ru.home.tools.data.db.ListingEntity
import ru.home.tools.data.db.MessageEntity
import ru.home.tools.data.db.PhotoFixationEntity
import ru.home.tools.data.db.UserEntity
import ru.home.tools.model.Booking
import ru.home.tools.model.BookingStatus
import ru.home.tools.model.Building
import ru.home.tools.model.Category
import ru.home.tools.model.EntranceCode
import ru.home.tools.model.FixationType
import ru.home.tools.model.ListingStatus
import ru.home.tools.model.MediaKind
import ru.home.tools.model.Message
import ru.home.tools.model.PhotoFixation
import ru.home.tools.model.Price
import ru.home.tools.model.Role
import ru.home.tools.model.ToolListing
import ru.home.tools.model.User
import ru.home.tools.model.UserStatus

fun UserEntity.toModel() = User(
    id = id,
    login = login,
    name = name,
    building = Building.of(building),
    entrance = entrance,
    apartment = apartment,
    phone = phone,
    photoUri = photoUri,
    role = Role.valueOf(role),
    status = UserStatus.valueOf(status),
    registeredYear = registeredYear,
)

fun ListingEntity.toModel() = ToolListing(
    id = id,
    ownerId = ownerId,
    title = title,
    category = Category.valueOf(category),
    description = description,
    price = when (priceKind) {
        "FREE" -> Price.Free
        "NEGOTIABLE" -> Price.Negotiable
        else -> pricePerDay?.let { Price.PerDay(it.toInt()) } ?: Price.Negotiable
    },
    photos = photos,
    status = ListingStatus.valueOf(status),
    createdAt = createdAt,
)

fun ToolListing.toEntity() = ListingEntity(
    id = id,
    ownerId = ownerId,
    title = title,
    category = category.name,
    description = description,
    pricePerDay = (price as? Price.PerDay)?.rubles?.toDouble(),
    priceKind = when (price) {
        is Price.PerDay -> "PER_DAY"
        Price.Negotiable -> "NEGOTIABLE"
        Price.Free -> "FREE"
    },
    photos = photos,
    status = status.name,
    createdAt = createdAt,
)

fun BookingEntity.toModel() = Booking(
    id = id,
    listingId = listingId,
    renterId = renterId,
    start = startDate,
    end = endDate,
    status = BookingStatus.valueOf(status),
    createdAt = createdAt,
)

fun MessageEntity.toModel() = Message(id, chatId, senderId, text, timestamp)

fun PhotoFixationEntity.toModel() = PhotoFixation(
    id = id,
    bookingId = bookingId,
    type = FixationType.valueOf(type),
    uri = uri,
    kind = MediaKind.valueOf(kind),
    timestamp = timestamp,
)

fun EntranceCodeEntity.toModel() = EntranceCode(code, Building.of(building), entrance)
