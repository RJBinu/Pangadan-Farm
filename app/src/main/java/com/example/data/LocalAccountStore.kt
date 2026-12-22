package com.example.data

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class LocalAccount(
    val uid: String,
    val displayName: String,
    val username: String,
    val role: FarmRole,
    val ownerUid: String,
    val saltBase64: String,
    val passwordHashBase64: String
)

data class LocalSession(
    val uid: String,
    val displayName: String,
    val username: String,
    val role: FarmRole,
    val ownerUid: String
) {
    val pseudoEmail: String get() = "$username@local.pangadan"
}

class LocalAccountStore(private val context: Context) {
    private val accountsFile: File get() = File(context.filesDir, "local_accounts.json")
    private val sessionFile: File get() = File(context.filesDir, "local_session.json")
    private val random = SecureRandom()

    fun getActiveSession(): LocalSession? {
        return try {
            if (!sessionFile.exists()) return null
            val json = JSONObject(sessionFile.readText())
            val uid = json.optString("uid")
            if (uid.isBlank()) return null
            LocalSession(
                uid = uid,
                displayName = json.optString("displayName"),
                username = json.optString("username"),
                role = safeEnum(json.optString("role"), FarmRole.OWNER),
                ownerUid = json.optString("ownerUid", uid)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun hasAnyAccounts(): Boolean = loadAccounts().isNotEmpty()

    fun getManagedAccounts(ownerUid: String): List<LocalAccount> =
        loadAccounts().filter { it.ownerUid == ownerUid && it.role == FarmRole.MANAGER }

    fun registerOwnerAccount(
        displayName: String,
        usernameRaw: String,
        password: String
    ): Result<LocalSession> = runCatching {
        val cleanName = displayName.trim().take(80)
        val cleanUser = normalizeUsername(usernameRaw)
        require(cleanName.isNotEmpty()) { "Full name is required" }
        require(cleanUser.length >= 3) { "Username must be at least 3 characters" }
        require(password.length >= 4) { "Password / PIN must be at least 4 characters" }

        val accounts = loadAccounts().toMutableList()
        require(accounts.none { it.username == cleanUser }) { "Username is already taken on this device" }

        val uid = "local_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val hash = hashPassword(password, salt)

        val account = LocalAccount(
            uid = uid,
            displayName = cleanName,
            username = cleanUser,
            role = FarmRole.OWNER,
            ownerUid = uid,
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            passwordHashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP)
        )
        accounts.add(account)
        saveAccounts(accounts)

        val session = account.toSession()
        saveSession(session)
        session
    }

    fun registerManagerAccount(
        ownerUid: String,
        displayName: String,
        usernameRaw: String,
        password: String
    ): Result<LocalAccount> = runCatching {
        val cleanName = displayName.trim().take(80)
        val cleanUser = normalizeUsername(usernameRaw)
        require(cleanName.isNotEmpty()) { "Manager name is required" }
        require(cleanUser.length >= 3) { "Username must be at least 3 characters" }
        require(password.length >= 4) { "Password / PIN must be at least 4 characters" }

        val accounts = loadAccounts().toMutableList()
        require(accounts.none { it.username == cleanUser }) { "Username is already taken on this device" }

        val uid = "local_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val hash = hashPassword(password, salt)

        val account = LocalAccount(
            uid = uid,
            displayName = cleanName,
            username = cleanUser,
            role = FarmRole.MANAGER,
            ownerUid = ownerUid,
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            passwordHashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP)
        )
        accounts.add(account)
        saveAccounts(accounts)
        account
    }

    fun removeManagerAccount(ownerUid: String, managerUid: String): Result<Unit> = runCatching {
        val updated = loadAccounts().filterNot {
            it.ownerUid == ownerUid && it.uid == managerUid && it.role == FarmRole.MANAGER
        }
        saveAccounts(updated)
    }

    fun signIn(usernameRaw: String, password: String): Result<LocalSession> = runCatching {
        val cleanUser = normalizeUsername(usernameRaw)
        require(cleanUser.isNotEmpty()) { "Enter your username" }
        require(password.isNotEmpty()) { "Enter your password or PIN" }

        val account = loadAccounts().firstOrNull { it.username == cleanUser }
            ?: throw IllegalArgumentException("Account not found on this device")
        val salt = Base64.decode(account.saltBase64, Base64.NO_WRAP)
        val expected = Base64.decode(account.passwordHashBase64, Base64.NO_WRAP)
        val actual = hashPassword(password, salt)
        require(MessageDigest.isEqual(expected, actual)) { "Incorrect password or PIN" }

        val session = account.toSession()
        saveSession(session)
        session
    }

    fun signOut() {
        if (sessionFile.exists()) {
            sessionFile.delete()
        }
    }

    private fun LocalAccount.toSession() = LocalSession(
        uid = uid,
        displayName = displayName,
        username = username,
        role = role,
        ownerUid = ownerUid
    )

    private fun normalizeUsername(raw: String): String =
        raw.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9._-]"), "")

    private fun hashPassword(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 10_000, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun loadAccounts(): List<LocalAccount> {
        return try {
            if (!accountsFile.exists()) return emptyList()
            val arr = JSONArray(accountsFile.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        LocalAccount(
                            uid = obj.getString("uid"),
                            displayName = obj.getString("displayName"),
                            username = obj.getString("username"),
                            role = safeEnum(obj.getString("role"), FarmRole.OWNER),
                            ownerUid = obj.optString("ownerUid", obj.getString("uid")),
                            saltBase64 = obj.getString("saltBase64"),
                            passwordHashBase64 = obj.getString("passwordHashBase64")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveAccounts(accounts: List<LocalAccount>) {
        val arr = JSONArray()
        accounts.forEach { acc ->
            arr.put(
                JSONObject().apply {
                    put("uid", acc.uid)
                    put("displayName", acc.displayName)
                    put("username", acc.username)
                    put("role", acc.role.name)
                    put("ownerUid", acc.ownerUid)
                    put("saltBase64", acc.saltBase64)
                    put("passwordHashBase64", acc.passwordHashBase64)
                }
            )
        }
        atomicWrite(accountsFile, arr.toString())
    }

    private fun saveSession(session: LocalSession) {
        val obj = JSONObject().apply {
            put("uid", session.uid)
            put("displayName", session.displayName)
            put("username", session.username)
            put("role", session.role.name)
            put("ownerUid", session.ownerUid)
        }
        atomicWrite(sessionFile, obj.toString())
    }

    private fun atomicWrite(target: File, content: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content)
        if (!tmp.renameTo(target)) {
            target.writeText(content)
            tmp.delete()
        }
    }
}
