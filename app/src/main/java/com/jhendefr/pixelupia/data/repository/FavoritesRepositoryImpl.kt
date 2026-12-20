package com.jhendefr.pixelupia.data.repository

import com.jhendefr.pixelupia.data.local.FavoritesLocalDataSource
import com.jhendefr.pixelupia.domain.repository.FavoritesRepository
import kotlinx.coroutines.flow.Flow

class FavoritesRepositoryImpl(
    private val localDataSource: FavoritesLocalDataSource
) : FavoritesRepository {
    override fun observeFavoriteIds(): Flow<Set<Long>> = localDataSource.favoritesFlow
    override fun toggleFavorite(photoId: Long): Boolean = localDataSource.toggleFavorite(photoId)
    override fun isFavorite(photoId: Long): Boolean = localDataSource.isFavorite(photoId)
    override fun removeFavorites(photoIds: Collection<Long>) = localDataSource.removeFavorites(photoIds)
    override fun pruneMissingIds(validPhotoIds: Set<Long>) = localDataSource.pruneMissingIds(validPhotoIds)
}
