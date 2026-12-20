package com.jhendefr.pixelupia.data.local

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.provider.MediaStore
import android.util.Base64
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.VaultAuthMethod
import com.jhendefr.pixelupia.domain.model.VaultConfig
import com.jhendefr.pixelupia.domain.model.VaultPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Fuente de datos de la Carpeta Privada (Espacio Seguro):
 * - Almacena imagenes dentro de `filesDir/private_vault` (completamente aislado e invisible
 *   para MediaStore, otras galerias y gestores de archivos del telefono).
 * - Protege el PIN o Patron con PBKDF2WithHmacSHA256 + salt aleatorio de 16 bytes.
 */
class PrivateVaultDataSource(private val context: Context) {

    private val prefs = context.getSharedPreferences("pixelup_private_vault_prefs", Context.MODE_PRIVATE)
    private val vaultDir: File = File(context.filesDir, "private_vault").apply {
        mkdirs()
        runCatching { File(this, ".nomedia").createNewFile() }
    }
    private val indexFile: File = File(vaultDir, "vault_index.json")

    private val _config = MutableStateFlow(loadConfig())
    val config: StateFlow<VaultConfig> = _config.asStateFlow()

    private val _vaultPhotos = MutableStateFlow(loadVaultPhotos())
    val vaultPhotos: StateFlow<List<VaultPhoto>> = _vaultPhotos.asStateFlow()

    fun configureAuth(primaryMethod: VaultAuthMethod, secret: String, biometricEnabled: Boolean) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hashSecret(secret, salt)
        prefs.edit()
            .putBoolean(KEY_CONFIGURED, true)
            .putString(KEY_PRIMARY_METHOD, primaryMethod.name)
            .putBoolean(KEY_BIOMETRIC_ENABLED, biometricEnabled)
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
        _config.value = VaultConfig(
            isConfigured = true,
            primaryMethod = primaryMethod,
            biometricEnabled = biometricEnabled
        )
    }

    fun verifySecret(secret: String): Boolean {
        val saltB64 = prefs.getString(KEY_SALT, null) ?: return false
        val hashB64 = prefs.getString(KEY_HASH, null) ?: return false
        return runCatching {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val expected = Base64.decode(hashB64, Base64.NO_WRAP)
            val actual = hashSecret(secret, salt)
            MessageDigest.isEqual(expected, actual)
        }.getOrDefault(false)
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
        _config.value = _config.value.copy(biometricEnabled = enabled)
    }

    suspend fun stageCopyToVault(photos: List<Photo>): List<VaultPhoto> = withContext(Dispatchers.IO) {
        vaultDir.mkdirs()
        val added = mutableListOf<VaultPhoto>()
        for (photo in photos) {
            val id = UUID.randomUUID().toString().replace("-", "")
            val destFile = File(vaultDir, "$id.vault")
            val copied = runCatching {
                context.contentResolver.openInputStream(photo.uri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: throw IllegalStateException("No se pudo leer ${photo.name}")
                true
            }.getOrDefault(false)

            if (copied && destFile.exists() && destFile.length() > 0L) {
                added.add(
                    VaultPhoto(
                        id = id,
                        originalName = photo.name,
                        originalFolder = photo.folderName,
                        filePath = destFile.absolutePath,
                        dateTaken = photo.dateTaken,
                        size = destFile.length(),
                        mimeType = photo.mimeType.ifBlank { "image/jpeg" },
                        addedAt = System.currentTimeMillis()
                    )
                )
            } else {
                runCatching { destFile.delete() }
            }
        }
        if (added.isNotEmpty()) {
            val updated = (added + _vaultPhotos.value).sortedByDescending { it.addedAt }
            saveVaultPhotos(updated)
            _vaultPhotos.value = updated
        }
        added
    }

    suspend fun removeVaultEntries(vaultIds: Set<String>): Int = withContext(Dispatchers.IO) {
        if (vaultIds.isEmpty()) return@withContext 0
        val current = _vaultPhotos.value
        var removedCount = 0
        val remaining = mutableListOf<VaultPhoto>()
        for (item in current) {
            if (item.id in vaultIds) {
                runCatching { File(item.filePath).delete() }
                removedCount++
            } else {
                remaining.add(item)
            }
        }
        saveVaultPhotos(remaining)
        _vaultPhotos.value = remaining
        removedCount
    }

    suspend fun restoreToGallery(photos: List<VaultPhoto>): Int = withContext(Dispatchers.IO) {
        var restoredCount = 0
        val restoredIds = mutableSetOf<String>()

        for (vaultPhoto in photos) {
            val srcFile = File(vaultPhoto.filePath)
            if (!srcFile.exists()) continue

            val relativePath = resolveRelativePath(vaultPhoto.originalFolder)
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, vaultPhoto.originalName)
                put(MediaStore.Images.Media.MIME_TYPE, vaultPhoto.mimeType)
                if (vaultPhoto.dateTaken > 0L) {
                    put(MediaStore.Images.Media.DATE_TAKEN, vaultPhoto.dateTaken)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, relativePath)
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val insertedUri = runCatching {
                context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            }.getOrNull() ?: continue

            val success = runCatching {
                FileInputStream(srcFile).use { input ->
                    context.contentResolver.openOutputStream(insertedUri)?.use { output ->
                        input.copyTo(output)
                    } ?: throw IllegalStateException("No se pudo escribir en MediaStore")
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val doneValues = ContentValues().apply {
                        put(MediaStore.Images.Media.IS_PENDING, 0)
                    }
                    context.contentResolver.update(insertedUri, doneValues, null, null)
                }
                true
            }.getOrDefault(false)

            if (success) {
                restoredIds.add(vaultPhoto.id)
                restoredCount++
            } else {
                runCatching { context.contentResolver.delete(insertedUri, null, null) }
            }
        }

        if (restoredIds.isNotEmpty()) {
            removeVaultEntries(restoredIds)
        }
        restoredCount
    }

    private fun resolveRelativePath(folderName: String): String {
        val clean = folderName.trim().trim('/')
        return when {
            clean.isBlank() || clean.equals("Raiz", ignoreCase = true) -> "Pictures/PixelUpIA/"
            clean.equals("Camera", ignoreCase = true) -> "DCIM/Camera/"
            clean.equals("Screenshots", ignoreCase = true) -> "Pictures/Screenshots/"
            clean.startsWith("DCIM", ignoreCase = true) -> "$clean/"
            clean.startsWith("Pictures", ignoreCase = true) -> "$clean/"
            else -> "Pictures/$clean/"
        }
    }

    private fun loadConfig(): VaultConfig {
        val configured = prefs.getBoolean(KEY_CONFIGURED, false)
        val method = runCatching {
            VaultAuthMethod.valueOf(prefs.getString(KEY_PRIMARY_METHOD, VaultAuthMethod.PIN.name) ?: VaultAuthMethod.PIN.name)
        }.getOrDefault(VaultAuthMethod.PIN)
        val bio = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
        return VaultConfig(
            isConfigured = configured,
            primaryMethod = method,
            biometricEnabled = bio
        )
    }

    private fun loadVaultPhotos(): List<VaultPhoto> {
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val raw = indexFile.readText()
            val array = JSONArray(raw)
            val result = ArrayList<VaultPhoto>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val filePath = obj.optString("filePath")
                if (filePath.isBlank() || !File(filePath).exists()) continue
                result.add(
                    VaultPhoto(
                        id = obj.optString("id"),
                        originalName = obj.optString("originalName", "Imagen.jpg"),
                        originalFolder = obj.optString("originalFolder", "PixelUpIA"),
                        filePath = filePath,
                        dateTaken = obj.optLong("dateTaken", 0L),
                        size = obj.optLong("size", 0L),
                        mimeType = obj.optString("mimeType", "image/jpeg"),
                        addedAt = obj.optLong("addedAt", 0L)
                    )
                )
            }
            result.sortedByDescending { it.addedAt }
        }.getOrDefault(emptyList())
    }

    private fun saveVaultPhotos(photos: List<VaultPhoto>) {
        val array = JSONArray()
        for (item in photos) {
            val obj = JSONObject().apply {
                put("id", item.id)
                put("originalName", item.originalName)
                put("originalFolder", item.originalFolder)
                put("filePath", item.filePath)
                put("dateTaken", item.dateTaken)
                put("size", item.size)
                put("mimeType", item.mimeType)
                put("addedAt", item.addedAt)
            }
            array.put(obj)
        }
        runCatching {
            indexFile.writeText(array.toString())
        }
    }

    private fun hashSecret(secret: String, salt: ByteArray): ByteArray {
        return runCatching {
            val spec = PBEKeySpec(secret.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        }.getOrElse {
            val md = MessageDigest.getInstance("SHA-256")
            md.update(salt)
            md.digest(secret.toByteArray(Charsets.UTF_8))
        }
    }

    companion object {
        private const val PBKDF2_ITERATIONS = 100_000
        private const val KEY_CONFIGURED = "vault_configured"
        private const val KEY_PRIMARY_METHOD = "vault_primary_method"
        private const val KEY_BIOMETRIC_ENABLED = "vault_biometric_enabled"
        private const val KEY_SALT = "vault_secret_salt"
        private const val KEY_HASH = "vault_secret_hash"
    }
}
