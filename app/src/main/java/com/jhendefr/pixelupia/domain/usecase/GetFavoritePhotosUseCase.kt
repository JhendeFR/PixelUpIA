package com.jhendefr.pixelupia.domain.usecase

import com.jhendefr.pixelupia.domain.model.Album
import com.jhendefr.pixelupia.domain.model.Photo
import com.jhendefr.pixelupia.domain.repository.FavoritesRepository
import com.jhendefr.pixelupia.domain.repository.MediaRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * Provee las fotos marcadas como favoritas y el metadato listo para el
 * futuro album virtual de Favoritos (sin exponerlo todavia en la pantalla de albumes).
 */
class GetFavoritePhotosUseCase(
    private val mediaRepository: MediaRepository,
    private val favoritesRepository: FavoritesRepository
) {
    operator fun invoke(): Flow<List<Photo>> {
        return combine(
            mediaRepository.getPhotos(),
            favoritesRepository.observeFavoriteIds()
        ) { allPhotos, favoriteIds ->
            if (favoriteIds.isEmpty()) emptyList()
            else allPhotos
                .filter { favoriteIds.contains(it.id) }
                .sortedByDescending { it.dateTaken }
        }
    }

    fun observeVirtualAlbum(): Flow<Album?> {
        return invoke().combine(favoritesRepository.observeFavoriteIds()) { favPhotos, _ ->
            if (favPhotos.isEmpty()) {
                null
            } else {
                Album(
                    name = VIRTUAL_FAVORITES_ALBUM_NAME,
                    coverUri = favPhotos.first().uri,
                    photoCount = favPhotos.size,
                    lastModified = favPhotos.maxOfOrNull { it.dateTaken } ?: 0L,
                    totalSize = favPhotos.sumOf { it.size }
                )
            }
        }
    }

    companion object {
        const val VIRTUAL_FAVORITES_COLLECTION_ID = "favorites"
        const val VIRTUAL_FAVORITES_ALBUM_NAME = "Favoritos"
    }
}
