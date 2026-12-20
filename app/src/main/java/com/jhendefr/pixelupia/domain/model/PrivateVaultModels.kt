package com.jhendefr.pixelupia.domain.model

import android.content.IntentSender

enum class VaultAuthMethod(val label: String) {
    PIN("PIN numérico"),
    PATTERN("Patrón"),
    BIOMETRIC("Huella digital")
}

data class VaultConfig(
    val isConfigured: Boolean = false,
    val primaryMethod: VaultAuthMethod = VaultAuthMethod.PIN,
    val biometricEnabled: Boolean = false
)

data class VaultPhoto(
    val id: String,
    val originalName: String,
    val originalFolder: String,
    val filePath: String,
    val dateTaken: Long,
    val size: Long,
    val mimeType: String,
    val addedAt: Long
)

sealed interface VaultMoveResult {
    data class Success(val movedCount: Int) : VaultMoveResult
    data class RequiresDeleteConfirmation(
        val intentSender: IntentSender,
        val stagedVaultIds: List<String>
    ) : VaultMoveResult
    /** Android 11+ requiere acceso a todos los archivos para ocultar sin mostrar el dialogo de borrado del sistema. */
    object RequiresAllFilesAccess : VaultMoveResult
    data class Failure(val message: String) : VaultMoveResult
}
