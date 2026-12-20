package com.jhendefr.pixelupia.data.repository

import android.content.Context
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.jhendefr.pixelupia.data.local.PrivateVaultDataSource
import com.jhendefr.pixelupia.domain.model.MediaOperationResult
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.VaultAuthMethod
import com.jhendefr.pixelupia.domain.model.VaultConfig
import com.jhendefr.pixelupia.domain.model.VaultMoveResult
import com.jhendefr.pixelupia.domain.model.VaultPhoto
import com.jhendefr.pixelupia.domain.repository.FavoritesRepository
import com.jhendefr.pixelupia.domain.repository.MediaRepository
import com.jhendefr.pixelupia.domain.repository.PrivateVaultRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import java.io.File

class PrivateVaultRepositoryImpl(
    private val context: Context,
    private val vaultDataSource: PrivateVaultDataSource,
    private val mediaRepository: MediaRepository,
    private val favoritesRepository: FavoritesRepository? = null
) : PrivateVaultRepository {

    override val config: StateFlow<VaultConfig> = vaultDataSource.config
    override val vaultPhotos: StateFlow<List<VaultPhoto>> = vaultDataSource.vaultPhotos

    override fun configureAuth(primaryMethod: VaultAuthMethod, secret: String, biometricEnabled: Boolean) {
        vaultDataSource.configureAuth(primaryMethod, secret, biometricEnabled)
    }

    override fun verifySecret(secret: String): Boolean = vaultDataSource.verifySecret(secret)

    override fun setBiometricEnabled(enabled: Boolean) = vaultDataSource.setBiometricEnabled(enabled)

    override suspend fun movePhotosToVault(photos: List<Photo>): VaultMoveResult = withContext(Dispatchers.IO) {
        if (photos.isEmpty()) return@withContext VaultMoveResult.Success(0)

        val hasAllFilesAccess = Build.VERSION.SDK_INT < Build.VERSION_CODES.R || Environment.isExternalStorageManager()

        // 1. Copiar de forma segura al espacio aislado filesDir/private_vault
        val staged = vaultDataSource.stageCopyToVault(photos)
        if (staged.isEmpty()) {
            return@withContext VaultMoveResult.Failure("No se pudieron copiar las imágenes a la Carpeta privada")
        }
        val stagedIds = staged.map { it.id }

        // 2. Eliminar el original publico SIN disparar el dialogo de borrado del sistema Android
        if (hasAllFilesAccess) {
            var removedAll = true
            for (photo in photos) {
                val removed = deletePublicPhotoSilently(photo)
                if (!removed) {
                    removedAll = false
                }
            }
            if (removedAll) {
                favoritesRepository?.removeFavorites(photos.map { it.id })
                return@withContext VaultMoveResult.Success(staged.size)
            }
        }

        // 3. Si no tenemos acceso a todos los archivos en Android 11+, intentar borrado directo
        //    (funciona sin dialogo en fotos creadas por la propia app). Si falla por permisos de otra app,
        //    solicitar el permiso unico de "Acceso a todos los archivos" en lugar del dialogo de borrado.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            var needsAllFilesPermission = false
            val silentlyDeleted = mutableListOf<Photo>()
            for (photo in photos) {
                val deleted = runCatching {
                    context.contentResolver.delete(photo.uri, null, null) > 0
                }.getOrDefault(false)
                if (deleted) {
                    silentlyDeleted.add(photo)
                } else {
                    needsAllFilesPermission = true
                    break
                }
            }
            if (!needsAllFilesPermission) {
                favoritesRepository?.removeFavorites(photos.map { it.id })
                return@withContext VaultMoveResult.Success(staged.size)
            }
            // Revertir la copia temporal para no duplicar mientras el usuario concede el permiso unico
            if (silentlyDeleted.isEmpty()) {
                vaultDataSource.removeVaultEntries(stagedIds.toSet())
                return@withContext VaultMoveResult.RequiresAllFilesAccess
            }
        }

        // 4. Respaldo para Android < 11
        return@withContext when (val deleteResult = mediaRepository.deletePhotos(photos)) {
            is MediaOperationResult.Success -> {
                favoritesRepository?.removeFavorites(photos.map { it.id })
                VaultMoveResult.Success(staged.size)
            }
            is MediaOperationResult.RequiresIntentSender -> {
                VaultMoveResult.RequiresDeleteConfirmation(
                    intentSender = deleteResult.intentSender,
                    stagedVaultIds = stagedIds
                )
            }
            is MediaOperationResult.Failure -> {
                vaultDataSource.removeVaultEntries(stagedIds.toSet())
                VaultMoveResult.Failure(deleteResult.message)
            }
        }
    }

    private fun deletePublicPhotoSilently(photo: Photo): Boolean {
        val filePath = queryRealFilePath(photo)
        var fileDeleted = false
        if (!filePath.isNullOrBlank()) {
            val file = File(filePath)
            if (file.exists()) {
                fileDeleted = runCatching { file.delete() }.getOrDefault(false)
            }
        }
        val rowDeleted = runCatching {
            context.contentResolver.delete(photo.uri, null, null) > 0
        }.getOrDefault(false)

        if (fileDeleted && !filePath.isNullOrBlank()) {
            runCatching {
                MediaScannerConnection.scanFile(context, arrayOf(filePath), null, null)
            }
        }
        return fileDeleted || rowDeleted
    }

    @Suppress("DEPRECATION")
    private fun queryRealFilePath(photo: Photo): String? {
        return runCatching {
            val projection = arrayOf(MediaStore.Images.Media.DATA)
            context.contentResolver.query(photo.uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(MediaStore.Images.Media.DATA)
                    if (idx >= 0) cursor.getString(idx) else null
                } else null
            }
        }.getOrNull()
    }

    override suspend fun rollbackStagedMove(stagedVaultIds: List<String>) {
        if (stagedVaultIds.isNotEmpty()) {
            vaultDataSource.removeVaultEntries(stagedVaultIds.toSet())
        }
    }

    override suspend fun restorePhotosToGallery(photos: List<VaultPhoto>): Result<Int> {
        return runCatching { vaultDataSource.restoreToGallery(photos) }
    }

    override suspend fun deleteVaultPhotos(vaultIds: Set<String>): Result<Int> {
        return runCatching { vaultDataSource.removeVaultEntries(vaultIds) }
    }
}
