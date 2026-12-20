package com.jhendefr.pixelupia.domain.repository

import kotlinx.coroutines.flow.Flow

interface FavoritesRepository {
    fun observeFavoriteIds(): Flow<Set<Long>>
    fun toggleFavorite(photoId: Long): Boolean
    fun isFavorite(photoId: Long): Boolean
    fun removeFavorites(photoIds: Collection<Long>)
    fun pruneMissingIds(validPhotoIds: Set<Long>)
}
