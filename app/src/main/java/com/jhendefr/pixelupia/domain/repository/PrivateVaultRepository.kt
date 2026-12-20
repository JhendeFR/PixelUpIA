package com.jhendefr.pixelupia.domain.repository

import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.model.VaultAuthMethod
import com.jhendefr.pixelupia.domain.model.VaultConfig
import com.jhendefr.pixelupia.domain.model.VaultMoveResult
import com.jhendefr.pixelupia.domain.model.VaultPhoto
import kotlinx.coroutines.flow.StateFlow

interface PrivateVaultRepository {
    val config: StateFlow<VaultConfig>
    val vaultPhotos: StateFlow<List<VaultPhoto>>

    fun configureAuth(primaryMethod: VaultAuthMethod, secret: String, biometricEnabled: Boolean)
    fun verifySecret(secret: String): Boolean
    fun setBiometricEnabled(enabled: Boolean)

    suspend fun movePhotosToVault(photos: List<Photo>): VaultMoveResult
    suspend fun rollbackStagedMove(stagedVaultIds: List<String>)
    suspend fun restorePhotosToGallery(photos: List<VaultPhoto>): Result<Int>
    suspend fun deleteVaultPhotos(vaultIds: Set<String>): Result<Int>
}
