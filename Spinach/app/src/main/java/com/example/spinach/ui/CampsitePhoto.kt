package com.example.spinach.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.example.spinach.Campsite
import com.example.spinach.CampsitePhotos

// This code was produced partly by Claude Opus 5.5, 30/11/2026 over the prompt "i want to see the photo instead of the campsite default"

/**
 * A campsite's photo, or its drawn scene when it has no photo (US 01.01.05, US 02.01.02).
 *
 * @param campsite The campsite to show.
 * @param description What TalkBack says once the photo is showing, or null to skip it.
 */
@Composable
fun CampsitePhoto(campsite: Campsite, modifier: Modifier = Modifier, description: String? = null) {
    LinkedPhoto(CampsitePhotos.linkFor(campsite), description, modifier) {
        CampScene(seed = campsite.id, modifier = Modifier.fillMaxSize())
    }
}

/**
 * The picture at a link. The placeholder shows while it loads, and stays when there is no
 * link or the picture can't be loaded.
 *
 * @param link An https link to a picture, or null when there is none.
 * @param description What TalkBack says once the photo is showing, or null to skip it.
 * @param placeholder What to show when the photo isn't showing.
 */
@Composable
fun LinkedPhoto(
    link: String?,
    description: String?,
    modifier: Modifier = Modifier,
    placeholder: @Composable () -> Unit,
) {
    // a changed link starts again from the placeholder
    key(link) {
        var loaded by remember { mutableStateOf(false) }
        Box(modifier = modifier) {
            if (!loaded) placeholder()
            if (link != null) {
                AsyncImage(
                    model = link,
                    contentDescription = description.takeIf { loaded },
                    contentScale = ContentScale.Crop,
                    onSuccess = { loaded = true },
                    onError = { loaded = false },
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
    }
}
