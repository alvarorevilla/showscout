package com.alvarorevilla.showscout.image

import com.alvarorevilla.showscout.core.architecture.presentation.loading.ImagePreloader
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Coil stays out of the features. */
@Module
@InstallIn(SingletonComponent::class)
internal interface ImageModule {
    @Binds
    fun bindImagePreloader(impl: CoilImagePreloader): ImagePreloader
}
