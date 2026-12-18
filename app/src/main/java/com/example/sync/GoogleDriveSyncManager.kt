package com.example.sync

import android.app.Activity
import android.content.Context
import android.content.IntentSender
import com.example.data.repository.StudyRepository
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import kotlin.coroutines.resume

sealed class DriveAuthState {
    data class Authorized(val accessToken: String, val accountEmail: String?) : DriveAuthState()
    data class NeedsResolution(val intentSender: IntentSender) : DriveAuthState()
    data class Failed(val message: String) : DriveAuthState()
}

data class DriveSyncResult(
    val uploaded: Boolean,
    val mergedItems: Int,
    val syncedAtMillis: Long,
    val message: String
)

class GoogleDriveSyncManager(
    private val context: Context,
    private val repository: StudyRepository
) {
    private val client = OkHttpClient()
    private val scopes = listOf(
        Scope("https://www.googleapis.com/auth/drive.appdata"),
        Scope("https://www.googleapis.com/auth/drive.file")
    )

    companion object {
        private const val BACKUP_FILE_NAME = "revise147_sync_backup.json"
        private const val PREFS_NAME = "revise147_drive_prefs"
        private const val KEY_ACCESS_TOKEN = "cached_drive_token"
        private const val KEY_PASSPHRASE = "drive_sync_passphrase"
    }

    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getPassphrase(): String = prefs.getString(KEY_PASSPHRASE, "") ?: ""

    fun setPassphrase(passphrase: String) {
        prefs.edit().putString(KEY_PASSPHRASE, passphrase).apply()
    }

    fun cacheToken(token: String?) {
        prefs.edit().putString(KEY_ACCESS_TOKEN, token).apply()
    }

    fun getCachedToken(): String? = prefs.getString(KEY_ACCESS_TOKEN, null)

    suspend fun requestDriveAuthorization(activity: Activity): DriveAuthState =
        suspendCancellableCoroutine { cont ->
            val request = AuthorizationRequest.builder()
                .setRequestedScopes(scopes)
                .build()
            Identity.getAuthorizationClient(activity)
                .authorize(request)
                .addOnSuccessListener { result ->
                    if (result.hasResolution()) {
                        val pending = result.pendingIntent
                        if (pending != null && cont.isActive) {
                            cont.resume(DriveAuthState.NeedsResolution(pending.intentSender))
                        } else if (cont.isActive) {
                            cont.resume(DriveAuthState.Failed("Drive authorization resolution unavailable"))
                        }
                    } else {
                        val token = result.accessToken
                        if (!token.isNullOrBlank()) {
                            cacheToken(token)
                            if (cont.isActive) {
                                cont.resume(DriveAuthState.Authorized(token, result.toGoogleSignInAccount()?.email))
                            }
                        } else if (cont.isActive) {
                            cont.resume(DriveAuthState.Failed("No Drive access token returned"))
                        }
                    }
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) {
                        cont.resume(DriveAuthState.Failed(e.localizedMessage ?: "Google Drive authorization failed"))
                    }
                }
        }

    /**
     * Two-way multi-device Drive sync:
     * 1. Queries appDataFolder for revise147_sync_backup.json
     * 2. Downloads & decrypts remote file (if present) and merges with latest updatedAt wins
     * 3. Encrypts merged state & uploads back to Drive appDataFolder
     */
    suspend fun syncWithDrive(accessToken: String, passphrase: String = getPassphrase()): Result<DriveSyncResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existingFileId = findBackupFileId(accessToken)
                var mergedCount = 0
                if (existingFileId != null) {
                    val remoteRaw = downloadFileContent(accessToken, existingFileId)
                    if (!remoteRaw.isNullOrBlank()) {
                        val decrypted = if (BackupCrypto.isEncrypted(remoteRaw)) {
                            BackupCrypto.decrypt(remoteRaw, passphrase)
                        } else remoteRaw
                        mergedCount = repository.mergeBackupJson(decrypted, overwriteAll = false).getOrDefault(0)
                    }
                }

                val mergedLocalJson = repository.exportBackupJson()
                val encryptedPayload = BackupCrypto.encrypt(mergedLocalJson, passphrase)
                uploadOrUpdateBackup(accessToken, existingFileId, encryptedPayload)

                val now = System.currentTimeMillis()
                repository.settingsStore.updateSettings {
                    it.copy(driveLastSyncedAt = now)
                }
                DriveSyncResult(
                    uploaded = true,
                    mergedItems = mergedCount,
                    syncedAtMillis = now,
                    message = if (mergedCount > 0) "Synced & merged $mergedCount updated records" else "Backed up to encrypted Google Drive"
                )
            }
        }

    private fun findBackupFileId(accessToken: String): String? {
        val url = "https://www.googleapis.com/drive/v3/files?spaces=appDataFolder&q=name%3D%27$BACKUP_FILE_NAME%27&fields=files(id,name,modifiedTime)"
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Drive query failed (${resp.code})")
            val body = resp.body?.string() ?: return null
            val json = JSONObject(body)
            val files = json.optJSONArray("files") ?: return null
            return if (files.length() > 0) files.getJSONObject(0).optString("id").takeIf { it.isNotBlank() } else null
        }
    }

    private fun downloadFileContent(accessToken: String, fileId: String): String? {
        val url = "https://www.googleapis.com/drive/v3/files/$fileId?alt=media"
        val req = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $accessToken")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            return resp.body?.string()
        }
    }

    private fun uploadOrUpdateBackup(accessToken: String, existingFileId: String?, content: String) {
        val metadata = JSONObject().apply {
            put("name", BACKUP_FILE_NAME)
            if (existingFileId == null) {
                put("parents", org.json.JSONArray().put("appDataFolder"))
            }
        }.toString()

        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("metadata", null, metadata.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .addFormDataPart("file", BACKUP_FILE_NAME, content.toRequestBody("text/plain; charset=utf-8".toMediaType()))
            .build()

        val url = if (existingFileId == null) {
            "https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart"
        } else {
            "https://www.googleapis.com/upload/drive/v3/files/$existingFileId?uploadType=multipart"
        }

        val reqBuilder = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer $accessToken")

        val req = if (existingFileId == null) reqBuilder.post(multipart).build() else reqBuilder.patch(multipart).build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("Drive upload failed (${resp.code})")
        }
    }
}
