package ru.home.tools.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import ru.home.tools.data.db.AppDatabase
import ru.home.tools.data.db.UserEntity
import ru.home.tools.model.EntranceCode
import ru.home.tools.model.Role
import ru.home.tools.model.User
import ru.home.tools.model.UserStatus
import java.time.LocalDate

sealed interface AuthResult {
    data class Success(val user: User) : AuthResult
    data class Error(val message: String) : AuthResult
}

data class Registration(
    val name: String,
    val login: String,
    val password: String,
    val code: String,
    val apartment: String,
    val phone: String,
    val rulesAccepted: Boolean,
)

class UserRepository(private val db: AppDatabase, private val session: SessionStore) {

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentUser: Flow<User?> = session.userId.flatMapLatest { id ->
        if (id == null) flowOf(null) else db.users().observe(id).map { it?.toModel() }
    }

    fun observeAll(): Flow<List<User>> = db.users().observeAll().map { list -> list.map { it.toModel() } }

    fun codes(): Flow<List<EntranceCode>> = db.codes().observeAll().map { list -> list.map { it.toModel() } }

    suspend fun findCode(code: String): EntranceCode? = db.codes().find(code.trim())?.toModel()

    suspend fun login(login: String, password: String): AuthResult {
        val user = db.users().byLogin(login.trim()) ?: return AuthResult.Error("Нет такого логина")
        if (!PasswordHasher.verify(password, user.passwordHash)) return AuthResult.Error("Неверный пароль")
        if (user.status == UserStatus.BLOCKED.name) return AuthResult.Error("Аккаунт заблокирован администратором дома")
        session.signIn(user.id)
        return AuthResult.Success(user.toModel())
    }

    suspend fun demoLogin(): AuthResult {
        val anna = db.users().byLogin(DemoData.GUEST_LOGIN) ?: return AuthResult.Error("Демо-данные ещё не готовы")
        session.signIn(anna.id)
        return AuthResult.Success(anna.toModel())
    }

    suspend fun register(form: Registration): AuthResult {
        val login = form.login.trim().lowercase()
        when {
            form.name.isBlank() -> return AuthResult.Error("Укажите имя")
            !LOGIN.matches(login) -> return AuthResult.Error("Логин: латиница, цифры, точка или _, от 3 символов")
            form.password.length < 6 -> return AuthResult.Error("Пароль — минимум 6 символов")
            !form.rulesAccepted -> return AuthResult.Error("Нужно принять правила аренды")
        }
        val code = findCode(form.code) ?: return AuthResult.Error("Такого кода подъезда нет — уточните у администратора")
        if (db.users().byLogin(login) != null) return AuthResult.Error("Логин уже занят")
        val id = db.users().insert(
            UserEntity(
                login = login,
                passwordHash = PasswordHasher.hash(form.password),
                name = form.name.trim(),
                building = code.building.number,
                entrance = code.entrance,
                apartment = form.apartment.trim().ifBlank { null },
                phone = form.phone.trim().ifBlank { null },
                photoUri = null,
                role = Role.RESIDENT.name,
                status = UserStatus.ACTIVE.name,
                registeredYear = LocalDate.now().year,
            ),
        )
        session.signIn(id)
        return AuthResult.Success(db.users().get(id)!!.toModel())
    }

    suspend fun logout() = session.signOut()

    suspend fun demoAccounts(): List<User> = db.users().demoUsers().map { it.toModel() }

    suspend fun switchTo(userId: Long) = session.signIn(userId)

    suspend fun updateProfile(id: Long, name: String, apartment: String, phone: String, photoUri: String?) {
        val user = db.users().get(id) ?: return
        db.users().update(
            user.copy(
                name = name.trim().ifBlank { user.name },
                apartment = apartment.trim().ifBlank { null },
                phone = phone.trim().ifBlank { null },
                photoUri = photoUri,
            ),
        )
    }

    suspend fun setBlocked(id: Long, blocked: Boolean) =
        db.users().setStatus(id, if (blocked) UserStatus.BLOCKED.name else UserStatus.ACTIVE.name)

    private companion object {
        val LOGIN = Regex("^[a-z0-9_.]{3,24}$")
    }
}
