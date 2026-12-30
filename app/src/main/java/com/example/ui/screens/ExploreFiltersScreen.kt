package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.filters.FilterCatalog
import com.example.filters.FilterCategory
import com.example.ui.components.FilterPreviewCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicPill
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MidnightDeep
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonElectricBlue
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftLavender

@Composable
fun ExploreFiltersScreen(
    initialCategory: FilterCategory,
    favoriteFilterIds: Set<String>,
    onSelectFilter: (filterId: String, category: FilterCategory) -> Unit,
    onToggleFavorite: (String) -> Unit,
) {
    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var query by remember { mutableStateOf("") }

    val filters = remember(selectedCategory, query) {
        val base = FilterCatalog.filtersFor(selectedCategory).filter { it.id != "original" }
        val q = query.trim().lowercase()
        if (q.isEmpty()) base
        else base.filter {
            it.name.lowercase().contains(q) || it.category.displayName.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF130E2E), MidnightBg, MidnightDeep)))
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
                text = "Explore Filters & FX",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = PureWhite,
            )
            Text(
                text = "${filters.size} real-time camera filters • Tap to try live",
                style = MaterialTheme.typography.bodyMedium,
                color = SoftLavender,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .background(CosmicPill)
                    .border(1.dp, CosmicCardBorder, RoundedCornerShape(23.dp))
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = SoftLavender, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("Search 60 live filters…", style = MaterialTheme.typography.bodyMedium, color = MutedSilver)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = PureWhite),
                        cursorBrush = SolidColor(NeonHotPink),
                        modifier = Modifier.fillMaxWidth().testTag("explore_search_input"),
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear", tint = MutedSilver, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(FilterCategory.entries) { cat ->
                val active = cat == selectedCategory
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            if (active) Brush.linearGradient(listOf(NeonElectricBlue, NeonViolet, NeonHotPink))
                            else Brush.linearGradient(listOf(CosmicPill, CosmicPill))
                        )
                        .border(1.dp, if (active) Color.Transparent else CosmicCardBorder, RoundedCornerShape(18.dp))
                        .clickable { selectedCategory = cat }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("explore_cat_${cat.name.lowercase()}"),
                ) {
                    Text(
                        text = cat.displayName,
                        style = MaterialTheme.typography.labelLarge,
                        color = PureWhite,
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(filters, key = { it.id }) { filter ->
                FilterPreviewCard(
                    filter = filter,
                    isFavorite = favoriteFilterIds.contains(filter.id),
                    showFavoriteHeart = true,
                    nameBelowThumbnail = true,
                    onClick = { onSelectFilter(filter.id, filter.category) },
                    onToggleFavorite = { onToggleFavorite(filter.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_filter_${filter.id}"),
                )
            }
        }
    }
}
