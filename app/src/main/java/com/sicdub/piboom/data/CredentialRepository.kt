package com.sicdub.piboom.data

import android.app.Activity
import android.content.Context
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPasswordOption
import androidx.credentials.PasswordCredential
import com.sicdub.piboom.model.SavedAccount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.UUID

sealed class CredentialSyncResult {
    data object SavedToSystemAndVault : CredentialSyncResult()
    data class SavedToVaultOnly(val reason: String) : CredentialSyncResult()
}

data class RetrievedSystemCredential(
    val username: String,
    val password: String
)

/**
 * Encrypted local multi-account vault backed by Android Keystore AES-256-GCM,
 * plus optional Android Credential Manager integration for system password autofill.
 */
class CredentialRepository(
    context: Context,
    private val crypto: KeystoreCrypto = KeystoreCrypto()
) {
    private val appContext = context.applicationContext
    private val vaultFile = File(appContext.filesDir, "piboom_accounts.enc")
    private val json = Json { ignoreUnknownKeys = true }

    private val _accounts = MutableStateFlow(loadAccounts())
    val accounts: StateFlow<List<SavedAccount>> = _accounts.asStateFlow()

    private fun loadAccounts(): List<SavedAccount> {
        if (!vaultFile.exists()) return emptyList()
        return runCatching {
            val decrypted = crypto.decrypt(vaultFile.readBytes())
            json.decodeFromString<List<SavedAccount>>(String(decrypted, StandardCharsets.UTF_8))
                .sortedByDescending { it.lastUsedMillis }
        }.getOrDefault(emptyList())
    }

    private fun persist(list: List<SavedAccount>) {
        val sorted = list.sortedByDescending { it.lastUsedMillis }
        val raw = json.encodeToString(sorted).toByteArray(StandardCharsets.UTF_8)
        val encrypted = crypto.encrypt(raw)
        val tmp = File(appContext.filesDir, "piboom_accounts.enc.tmp")
        tmp.writeBytes(encrypted)
        if (!tmp.renameTo(vaultFile)) {
            vaultFile.writeBytes(encrypted)
            tmp.delete()
        }
        _accounts.value = sorted
    }

    fun addOrUpdateAccount(
        id: String? = null,
        label: String,
        username: String,
        password: String
    ): SavedAccount {
        val current = _accounts.value.toMutableList()
        val existingIdx = if (id != null) {
            current.indexOfFirst { it.id == id }
        } else {
            current.indexOfFirst { it.username.equals(username.trim(), ignoreCase = true) }
        }

        val updated = SavedAccount(
            id = if (existingIdx >= 0) current[existingIdx].id else (id ?: UUID.randomUUID().toString()),
            label = label.trim().ifBlank { username.trim() },
            username = username.trim(),
            password = password,
            lastUsedMillis = System.currentTimeMillis()
        )
        if (existingIdx >= 0) {
            current[existingIdx] = updated
        } else {
            current.add(0, updated)
        }
        persist(current)
        return updated
    }

    fun markAccountUsed(accountId: String) {
        val updated = _accounts.value.map {
            if (it.id == accountId) it.copy(lastUsedMillis = System.currentTimeMillis()) else it
        }
        persist(updated)
    }

    fun deleteAccount(accountId: String) {
        persist(_accounts.value.filterNot { it.id == accountId })
    }

    fun clearAllAccounts() {
        if (vaultFile.exists()) vaultFile.delete()
        _accounts.value = emptyList()
    }

    suspend fun saveWithAndroidCredentialManager(
        activity: Activity,
        label: String,
        username: String,
        password: String,
        id: String? = null
    ): Pair<SavedAccount, CredentialSyncResult> {
        val saved = withContext(Dispatchers.IO) {
            addOrUpdateAccount(id = id, label = label, username = username, password = password)
        }
        val syncResult = runCatching {
            val manager = CredentialManager.create(activity)
            val request = CreatePasswordRequest(id = username.trim(), password = password)
            manager.createCredential(activity, request)
            CredentialSyncResult.SavedToSystemAndVault
        }.getOrElse { err ->
            CredentialSyncResult.SavedToVaultOnly(err.localizedMessage ?: "System-Passwortmanager nicht verfügbar")
        }
        return saved to syncResult
    }

    suspend fun fetchFromAndroidCredentialManager(activity: Activity): Result<RetrievedSystemCredential> {
        return runCatching {
            val manager = CredentialManager.create(activity)
            val request = GetCredentialRequest(listOf(GetPasswordOption()))
            val response = manager.getCredential(activity, request)
            val cred = response.credential as? PasswordCredential
                ?: error("Kein Passwort-Eintrag ausgewählt.")
            RetrievedSystemCredential(username = cred.id, password = cred.password)
        }
    }

    /**
     * Generates a strictly user-triggered JS snippet to fill PonyIsland's login form fields
     * without submitting automatically unless the user clicks login themselves.
     */
    fun buildLoginAutofillScript(account: SavedAccount): String {
        val userJson = json.encodeToString(account.username)
        val passJson = json.encodeToString(account.password)
        return """
            (function() {
              try {
                var u = $userJson;
                var p = $passJson;
                var userEl = document.querySelector('input[name*="user" i], input[name*="login" i], input[name*="name" i], input[id*="user" i], input[type="text"]');
                var passEl = document.querySelector('input[type="password"]');
                if (!userEl || !passEl) {
                  return JSON.stringify({ ok: false, error: "Kein Login-Formular auf dieser Seite gefunden." });
                }
                userEl.focus();
                userEl.value = u;
                userEl.dispatchEvent(new Event('input', { bubbles: true }));
                userEl.dispatchEvent(new Event('change', { bubbles: true }));
                passEl.focus();
                passEl.value = p;
                passEl.dispatchEvent(new Event('input', { bubbles: true }));
                passEl.dispatchEvent(new Event('change', { bubbles: true }));
                return JSON.stringify({ ok: true });
              } catch (e) {
                return JSON.stringify({ ok: false, error: String(e) });
              }
            })();
        """.trimIndent()
    }
}
