package com.jhendefr.pixelupia.domain.repository

import kotlinx.coroutines.flow.Flow

interface FavoritesRepository {
    fun observeFavoriteIds(): Flow<Set<Long>>
    fun toggleFavorite(photoId: Long): Boolean
    fun isFavorite(photoId: Long): Boolean
}
