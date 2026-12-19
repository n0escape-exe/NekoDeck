/*
 * NekoDeck (2026)
 * GPL-3.0 License | Contributors: see git history
 */

@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.noescape.nekodeck.ui.screens.library

import android.os.Bundle
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.core.os.bundleOf
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import com.noescape.nekodeck.LocalAnimationsDisabled
import com.noescape.nekodeck.db.entities.Album
import com.noescape.nekodeck.ui.theme.LocalVisualEffects
import com.noescape.nekodeck.ui.theme.SonoraMotion
import com.noescape.nekodeck.ui.theme.VisualEffects
import com.noescape.nekodeck.ui.utils.navigateToAlbum

internal val LocalAlbumArtworkSharedScope = staticCompositionLocalOf<SharedTransitionScope?> { null }
internal val LocalAlbumArtworkVisibilityScope = staticCompositionLocalOf<AnimatedVisibilityScope?> { null }

internal data class LibraryAlbumArtworkPreview(val title: String, val thumbnailUrl: String?, val sharedKey: String)

private const val LibraryAlbumPreviewKey = "library_album_artwork_preview"

internal fun NavController.openLibraryAlbum(album: Album) =
    openLibraryAlbum(album.id, album.album.title, album.album.thumbnailUrl)

internal fun NavController.openLibraryAlbum(
    albumId: String,
    title: String,
    thumbnailUrl: String?,
    fromSpotlight: Boolean = false,
) {
    navigateToAlbum(albumId)
    val entry = currentBackStackEntry?.takeIf { it.arguments?.getString("albumId") == albumId } ?: return
    entry.savedStateHandle[LibraryAlbumPreviewKey] = bundleOf(
        "title" to title,
        "thumbnail" to thumbnailUrl,
        "sharedKey" to libraryAlbumArtworkKey(albumId, fromSpotlight),
    )
}

internal fun NavBackStackEntry.libraryAlbumArtworkPreview(): LibraryAlbumArtworkPreview? {
    val preview = savedStateHandle.get<Bundle>(LibraryAlbumPreviewKey) ?: return null
    val title = preview.getString("title") ?: return null
    val sharedKey = preview.getString("sharedKey") ?: return null
    return LibraryAlbumArtworkPreview(title, preview.getString("thumbnail"), sharedKey)
}

private fun libraryAlbumArtworkKey(albumId: String, fromSpotlight: Boolean): String =
    "library_album_artwork/${if (fromSpotlight) "spotlight" else "collection"}/$albumId"

@Composable
internal fun Modifier.libraryAlbumArtworkSource(albumId: String, fromSpotlight: Boolean = false): Modifier =
    libraryAlbumArtwork(remember(albumId, fromSpotlight) { libraryAlbumArtworkKey(albumId, fromSpotlight) })

@Composable
internal fun Modifier.libraryAlbumArtwork(sharedKey: String?): Modifier {
    if (sharedKey == null || LocalAnimationsDisabled.current || LocalVisualEffects.current == VisualEffects.Tonal) return this
    val sharedScope = LocalAlbumArtworkSharedScope.current ?: return this
    val visibilityScope = LocalAlbumArtworkVisibilityScope.current ?: return this
    return with(sharedScope) {
        this@libraryAlbumArtwork.sharedBounds(
            sharedContentState = rememberSharedContentState(sharedKey),
            animatedVisibilityScope = visibilityScope,
            enter = fadeIn(SonoraMotion.settleSpring()),
            exit = fadeOut(SonoraMotion.settleSpring()),
            boundsTransform = { _, _ -> SonoraMotion.sharedElementSpring() },
        )
    }
}
