package ru.home.tools.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.prefs by preferencesDataStore("session")

/** Key-value state only: who is signed in and a couple of flags. Everything structured lives in Room. */
class SessionStore(private val context: Context) {

    private val userKey = longPreferencesKey("user_id")
    private val seededKey = booleanPreferencesKey("demo_seeded")
    private val botKey = booleanPreferencesKey("neighbors_reply")

    val userId: Flow<Long?> = context.prefs.data.map { it[userKey] }
    val neighborsReply: Flow<Boolean> = context.prefs.data.map { it[botKey] ?: true }

    suspend fun currentUserId(): Long? = userId.first()

    suspend fun signIn(id: Long) {
        context.prefs.edit { it[userKey] = id }
    }

    suspend fun signOut() {
        context.prefs.edit { it.remove(userKey) }
    }

    suspend fun isSeeded() = context.prefs.data.first()[seededKey] ?: false

    suspend fun markSeeded() {
        context.prefs.edit { it[seededKey] = true }
    }

    suspend fun setNeighborsReply(on: Boolean) {
        context.prefs.edit { it[botKey] = on }
    }
}

/** SHA-256 with a random per-user salt, stored as "salt:hash". */
object PasswordHasher {
    private val random = SecureRandom()

    fun hash(password: String): String {
        val salt = ByteArray(16).also(random::nextBytes)
        return salt.hex() + ":" + digest(salt, password).hex()
    }

    fun verify(password: String, stored: String): Boolean {
        val parts = stored.split(":")
        if (parts.size != 2) return false
        val salt = parts[0].chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        return MessageDigest.isEqual(digest(salt, password).hex().toByteArray(), parts[1].toByteArray())
    }

    private fun digest(salt: ByteArray, password: String): ByteArray =
        MessageDigest.getInstance("SHA-256").run {
            update(salt)
            digest(password.toByteArray(Charsets.UTF_8))
        }

    private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
}
