package com.alvarorevilla.showscout.image

import com.alvarorevilla.showscout.core.architecture.presentation.ImagePreloader
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Image bindings of the composition root: Coil stays out of the features. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class ImageModule {
    @Binds
    abstract fun bindImagePreloader(impl: CoilImagePreloader): ImagePreloader
}
