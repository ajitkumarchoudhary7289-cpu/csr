package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.GalleryPhoto
import com.example.filters.FilterCatalog
import com.example.filters.FilterCategory
import com.example.ui.components.FilterPreviewCard
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MidnightDeep
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftLavender

@Composable
fun SavedScreen(
    favoriteFilterIds: Set<String>,
    galleryPhotos: List<GalleryPhoto>,
    onSelectFilter: (filterId: String, category: FilterCategory) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenGallery: () -> Unit,
    onEditPhoto: (Uri) -> Unit,
) {
    val savedFilters = remember(favoriteFilterIds) {
        FilterCatalog.allFilters.filter { favoriteFilterIds.contains(it.id) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF130E2E), MidnightBg, MidnightDeep)))
            .statusBarsPadding()
            .padding(bottom = 96.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
                text = "Saved & Favorites",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = PureWhite,
            )
            Text(
                text = "${savedFilters.size} favorite filters • ${galleryPhotos.size} creations",
                style = MaterialTheme.typography.bodyMedium,
                color = SoftLavender,
            )
        }

        if (savedFilters.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 20.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF171333))
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Outlined.FavoriteBorder, contentDescription = null, tint = NeonHotPink, modifier = Modifier.size(36.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No favorite filters yet", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Text("Tap the heart icon on any filter to pin it here.", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                }
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(savedFilters, key = { it.id }) { filter ->
                    FilterPreviewCard(
                        filter = filter,
                        isFavorite = true,
                        showFavoriteHeart = true,
                        onClick = { onSelectFilter(filter.id, filter.category) },
                        onToggleFavorite = { onToggleFavorite(filter.id) },
                        modifier = Modifier.size(width = 112.dp, height = 146.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Recent Creations",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = PureWhite,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { onOpenGallery() }.padding(6.dp),
            ) {
                Text("View All", style = MaterialTheme.typography.labelLarge, color = CyanAccent)
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = CyanAccent, modifier = Modifier.size(16.dp))
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 104.dp),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(galleryPhotos.take(12), key = { it.id }) { photo ->
                AsyncImage(
                    model = photo.uri,
                    contentDescription = photo.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .aspectRatio(0.8f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onEditPhoto(photo.uri) },
                )
            }
        }
    }
}
