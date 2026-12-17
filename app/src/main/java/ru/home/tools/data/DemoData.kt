package ru.home.tools.data

import androidx.room.withTransaction
import ru.home.tools.data.db.AppDatabase
import ru.home.tools.data.db.BookingEntity
import ru.home.tools.data.db.EntranceCodeEntity
import ru.home.tools.data.db.ListingEntity
import ru.home.tools.data.db.MessageEntity
import ru.home.tools.data.db.PhotoFixationEntity
import ru.home.tools.data.db.UserEntity
import ru.home.tools.model.BookingStatus
import ru.home.tools.model.Category
import ru.home.tools.model.FixationType
import ru.home.tools.model.ListingStatus
import ru.home.tools.model.MediaKind
import ru.home.tools.model.Role
import ru.home.tools.model.UserStatus
import java.time.LocalDate
import java.time.ZoneId

/** First-launch content: neighbours, their tools, rentals in every state and a few conversations. */
object DemoData {
    const val GUEST_LOGIN = "anna"
    const val PASSWORD = "sosed123"
    const val ADMIN_LOGIN = "admin"
    const val ADMIN_PASSWORD = "admin123"

    // Hardcoded entrance codes: building -> codes of entrances 1..4
    private val codes = mapOf(
        1 to listOf("1137", "4821", "7390", "2056"),
        2 to listOf("3418", "6627", "9013", "1584"),
        3 to listOf("5260", "8841", "2973", "6105"),
        4 to listOf("7712", "3349", "4486", "9531"),
        5 to listOf("2618", "5094", "8370", "1729"),
        6 to listOf("6943", "2207", "7558", "3861"),
    )

    suspend fun seedIfNeeded(db: AppDatabase, session: SessionStore) {
        db.codes().insertAll(codes.flatMap { (b, list) -> list.mapIndexed { i, c -> EntranceCodeEntity(c, b, i + 1) } })
        if (session.isSeeded()) return
        db.withTransaction { seed(db) }
        session.markSeeded()
    }

    private suspend fun seed(db: AppDatabase) {
        val hash = PasswordHasher.hash(PASSWORD)
        fun user(login: String, name: String, b: Int, e: Int, apt: String, phone: String?, year: Int, role: Role = Role.RESIDENT, status: UserStatus = UserStatus.ACTIVE, pwd: String = hash) =
            UserEntity(login = login, passwordHash = pwd, name = name, building = b, entrance = e, apartment = apt, phone = phone, photoUri = null, role = role.name, status = status.name, registeredYear = year, demo = true)

        val u = db.users()
        val anna = u.insert(user(GUEST_LOGIN, "Анна Смирнова", 1, 2, "45", "+7 900 123-45-67", 2023))
        val ivan = u.insert(user("ivan", "Иван Петров", 2, 3, "112", "+7 916 555-12-34", 2024))
        val oleg = u.insert(user("oleg", "Олег Ким", 4, 1, "17", "+7 925 310-77-08", 2022))
        val maria = u.insert(user("maria", "Мария Орлова", 3, 4, "88", "+7 903 404-21-90", 2024))
        val dmitry = u.insert(user("dmitry", "Дмитрий Соколов", 5, 2, "61", "+7 977 218-63-15", 2025))
        val elena = u.insert(user("elena", "Елена Васильева", 6, 1, "9", "+7 915 862-40-11", 2023))
        u.insert(user(ADMIN_LOGIN, "Сергей Николаев", 1, 1, "2", "+7 495 120-36-36", 2022, role = Role.ADMIN, pwd = PasswordHasher.hash(ADMIN_PASSWORD)))
        u.insert(user("pavel", "Павел Громов", 6, 3, "140", null, 2025, status = UserStatus.BLOCKED))

        val today = LocalDate.now()
        val l = db.listings()
        fun listing(owner: Long, title: String, cat: Category, price: Int?, kind: String, photo: String?, text: String, ago: Long, status: ListingStatus = ListingStatus.PUBLISHED) =
            ListingEntity(
                ownerId = owner, title = title, category = cat.name, description = text,
                pricePerDay = price?.toDouble(), priceKind = kind, photos = listOfNotNull(photo?.let { "demo:$it" }),
                status = status.name, createdAt = today.minusDays(ago),
            )
        val perforator = l.insert(listing(ivan, "Перфоратор Bosch GBH 2-24", Category.POWER, 300, "PER_DAY", "perforator_bosch", "SDS-plus, 800 Вт, три режима. В комплекте сверло 8 мм и зубило. После работы протрите от пыли, пожалуйста.", 30))
        val perforator2 = l.insert(listing(oleg, "Перфоратор DeWalt D25103", Category.POWER, 350, "PER_DAY", "perforator_dewalt", "Лёгкий, 2,4 Дж. Для штроб и отверстий под розетки. Отдаю в кейсе.", 3))
        val hammerDrill = l.insert(listing(maria, "Дрель ударная Makita HP1501", Category.POWER, 150, "PER_DAY", "hammer_drill_makita", "Патрон ключевой 13 мм, есть набор свёрл по бетону и дереву.", 12))
        val drill = l.insert(listing(anna, "Дрель Makita 6408", Category.POWER, null, "FREE", "drill_makita", "Обычная безударная дрель, быстрозажимной патрон. Берите, если нужно повесить полку.", 40))
        l.insert(listing(dmitry, "Дрель DeWalt DW235G", Category.POWER, 120, "PER_DAY", "drill_dewalt", "Мощная, с боковой ручкой. Подойдёт и как миксер для краски.", 8))
        val screwdriver = l.insert(listing(elena, "Шуруповёрт сетевой DeWalt DW268", Category.POWER, null, "NEGOTIABLE", "screwdriver_dewalt", "Для гипсокартона: регулировка глубины, заряжать не нужно.", 15))
        val jigsaw = l.insert(listing(ivan, "Лобзик Bosch 1590EVS", Category.POWER, 200, "PER_DAY", "jigsaw_bosch", "Маятниковый ход, плавная регулировка оборотов. Пилки по дереву — 3 шт.", 50))
        val saw = l.insert(listing(oleg, "Циркулярная пила DeWalt DW364", Category.POWER, 400, "PER_DAY", "circular_saw_dewalt", "Диск 185 мм, пропил до 65 мм. Только для тех, кто умеет с ней работать.", 20))
        l.insert(listing(dmitry, "Сабельная пила Makita JR3030T", Category.POWER, 350, "PER_DAY", "recip_saw_makita", "Режет дерево, металл и старые трубы. Две пилки в комплекте.", 6))
        val sander = l.insert(listing(anna, "Шлифмашина Makita BO4552", Category.POWER, 100, "PER_DAY", "sander_makita", "Вибрационная, под 1/4 листа. Шкурка 120 и 240 — пачка в комплекте.", 25))
        l.insert(listing(maria, "Строительный фен", Category.POWER, 100, "PER_DAY", "heat_gun", "Два режима, до 600 °C. Снять старую краску, усадить термоусадку.", 2))
        val ladder = l.insert(listing(elena, "Стремянка алюминиевая, 5 ступеней", Category.LADDERS, null, "FREE", "ladder", "Высота площадки 1,1 м. Лёгкая, помещается в лифт.", 60))
        val vacuum = l.insert(listing(ivan, "Моющий пылесос Numatic George", Category.CLEANING, 500, "PER_DAY", "vacuum", "Сухая и влажная уборка, мойка ковров и диванов. Все насадки в коробке.", 9))
        l.insert(listing(anna, "Набор отвёрток и ключей", Category.HAND, null, "FREE", null, "Отвёртки, шестигранники, разводной ключ — всё в одном кейсе.", 18))
        l.insert(listing(maria, "Лазерный уровень", Category.MEASURE, 150, "PER_DAY", null, "Три луча, держатель на стену. Временно не сдаю — уехал на дачу.", 70, ListingStatus.PAUSED))
        l.insert(listing(dmitry, "Бензопила Partner", Category.GARDEN, 600, "PER_DAY", null, "Для дачи, цепь заточена.", 4, ListingStatus.BLOCKED))

        val zone = ZoneId.systemDefault()
        fun at(daysFromToday: Long, hour: Int, minute: Int = 0) = today.plusDays(daysFromToday).atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
        val b = db.bookings()
        val m = db.messages()
        val f = db.fixations()
        fun booking(listing: Long, renter: Long, from: Long?, to: Long?, status: BookingStatus, created: Long, renterRead: Long = created, ownerRead: Long = created) =
            BookingEntity(
                listingId = listing, renterId = renter, startDate = from?.let(today::plusDays), endDate = to?.let(today::plusDays),
                status = status.name, createdAt = created, renterReadAt = renterRead, ownerReadAt = ownerRead,
            )
        fun msg(chat: Long, from: Long?, text: String, ts: Long) = MessageEntity(chatId = chat, senderId = from, text = text, timestamp = ts)

        // Anna rents a perforator right now: handed over yesterday, the owner wrote after that
        val b1 = b.insert(booking(perforator, anna, -1, 1, BookingStatus.ACTIVE, at(-3, 20), renterRead = at(-1, 19, 30), ownerRead = at(-1, 21)))
        m.insertAll(
            listOf(
                msg(b1, anna, "Иван, добрый вечер! Перфоратор нужен на пару дней — повесить кухню.", at(-3, 20)),
                msg(b1, ivan, "Без проблем, заходите завтра после 19:00. 36к2, третий подъезд.", at(-3, 20, 14)),
                msg(b1, null, "Анна Смирнова просит в аренду на ${BookingRepository.range(today.minusDays(1), today.plusDays(1))}", at(-3, 20, 20)),
                msg(b1, null, "Иван Петров подтвердил(а) аренду", at(-2, 9, 5)),
                msg(b1, null, "Инструмент передан — фото «до» сохранены", at(-1, 19, 20)),
                msg(b1, ivan, "Сверло на 8 мм в кейсе, зубило там же. Удачного ремонта!", at(-1, 21, 40)),
            ),
        )
        f.insert(PhotoFixationEntity(bookingId = b1, type = FixationType.BEFORE.name, uri = "demo:perforator_bosch", kind = MediaKind.PHOTO.name, timestamp = at(-1, 19, 18)))

        // Confirmed for the weekend, nothing photographed yet -> "фото не сделано"
        val b2 = b.insert(booking(hammerDrill, anna, 5, 7, BookingStatus.CONFIRMED, at(-1, 12), renterRead = at(-1, 12)))
        m.insertAll(
            listOf(
                msg(b2, null, "Анна Смирнова просит в аренду на ${BookingRepository.range(today.plusDays(5), today.plusDays(7))}", at(-1, 12)),
                msg(b2, null, "Мария Орлова подтвердил(а) аренду", at(-1, 13, 10)),
                msg(b2, maria, "Подтвердила! Заберёте в субботу утром?", at(-1, 13, 11)),
            ),
        )

        // Finished rentals with photos before and after
        val b3 = b.insert(booking(jigsaw, anna, -12, -10, BookingStatus.COMPLETED, at(-14, 18), renterRead = at(-10, 21), ownerRead = at(-10, 21)))
        m.insertAll(
            listOf(
                msg(b3, anna, "Здравствуйте! Лобзик свободен на эти дни?", at(-14, 18)),
                msg(b3, ivan, "Да, берите. Пилки в коробке.", at(-14, 18, 30)),
                msg(b3, null, "Инструмент возвращён — аренда завершена", at(-10, 20)),
                msg(b3, anna, "Спасибо большое, всё отлично распилила!", at(-10, 20, 5)),
            ),
        )
        f.insert(PhotoFixationEntity(bookingId = b3, type = FixationType.BEFORE.name, uri = "demo:jigsaw_bosch", kind = MediaKind.PHOTO.name, timestamp = at(-12, 19)))
        f.insert(PhotoFixationEntity(bookingId = b3, type = FixationType.AFTER.name, uri = "demo:jigsaw_bosch", kind = MediaKind.PHOTO.name, timestamp = at(-10, 20)))
        b.insert(booking(ladder, anna, -20, -19, BookingStatus.COMPLETED, at(-21, 10)))

        // Incoming request to Anna: she can confirm or decline it
        val b5 = b.insert(booking(drill, dmitry, 2, 3, BookingStatus.REQUESTED, at(0, 8, 40), renterRead = at(0, 8, 45), ownerRead = at(-1, 0)))
        m.insertAll(
            listOf(
                msg(b5, null, "Дмитрий Соколов просит в аренду на ${BookingRepository.range(today.plusDays(2), today.plusDays(3))}", at(0, 8, 40)),
                msg(b5, dmitry, "Анна, привет! Нужно повесить карниз, верну в четверг вечером.", at(0, 8, 42)),
            ),
        )
        b.insert(booking(sander, oleg, -6, -5, BookingStatus.COMPLETED, at(-7, 15)))

        // Busy tools in the catalog
        b.insert(booking(saw, maria, 0, 2, BookingStatus.ACTIVE, at(-2, 11)))
        b.insert(booking(vacuum, elena, -1, 0, BookingStatus.ACTIVE, at(-4, 17)))
        b.insert(booking(screwdriver, dmitry, 1, 2, BookingStatus.CONFIRMED, at(-1, 18)))

        // Just a question, no dates yet
        val b9 = b.insert(booking(perforator2, anna, null, null, BookingStatus.INQUIRY, at(-1, 21), renterRead = at(-1, 21, 2), ownerRead = at(0, 7, 30)))
        m.insertAll(
            listOf(
                msg(b9, anna, "Здравствуйте! Перфоратор свободен на выходных?", at(-1, 21)),
                msg(b9, oleg, "Добрый день! В субботу занят, а в воскресенье берите.", at(0, 7, 30)),
            ),
        )
    }
}
