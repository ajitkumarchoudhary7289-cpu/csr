package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.filters.BitmapFilterEngine
import com.example.filters.FilterCategory
import com.example.filters.FilterThumbnailCache
import com.example.filters.SnapFilter
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SnapYellow

@Composable
fun FilterCategoryTabs(
    selectedCategory: FilterCategory,
    onSelectCategory: (FilterCategory) -> Unit,
    onOpenGridDrawer: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onOpenGridDrawer != null) {
            Box(
                modifier = Modifier
                    .padding(start = 16.dp, end = 6.dp)
                    .size(34.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SnapYellow)
                    .clickable { onOpenGridDrawer() }
                    .testTag("open_filters_grid_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.GridView,
                    contentDescription = "Open 3-column filter grid",
                    tint = ObsidianBlack,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        LazyRow(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = if (onOpenGridDrawer != null) 6.dp else 16.dp),
        ) {
            items(FilterCategory.entries, key = { it.name }) { category ->
                val selected = category == selectedCategory
                val bg by animateColorAsState(
                    targetValue = if (selected) SnapYellow else Color.Black.copy(alpha = 0.56f),
                    label = "cat_bg",
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) ObsidianBlack else PureWhite,
                    label = "cat_fg",
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(bg)
                        .border(
                            width = if (selected) 0.dp else 1.dp,
                            color = Color.White.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(20.dp),
                        )
                        .clickable { onSelectCategory(category) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                        .testTag("filter_cat_${category.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = category.displayName,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = fg,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Image-based rounded thumbnail carousel replacing text-only buttons.
 * Every thumbnail renders the actual face warp/AR/shader effect via FilterThumbnailCache.
 */
@Composable
fun FilterCarousel(
    filters: List<SnapFilter>,
    selectedFilter: SnapFilter,
    onSelectFilter: (SnapFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()

    LazyRow(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(filters, key = { it.id }) { filter ->
            val selected = filter.id == selectedFilter.id
            val cardW by animateDpAsState(
                targetValue = if (selected) 68.dp else 58.dp,
                animationSpec = spring(dampingRatio = 0.72f),
                label = "filter_w",
            )
            val cardH by animateDpAsState(
                targetValue = if (selected) 78.dp else 66.dp,
                animationSpec = spring(dampingRatio = 0.72f),
                label = "filter_h",
            )

            var renderedBmp by remember(filter.id) {
                mutableStateOf<Bitmap?>(FilterThumbnailCache.getCached(filter.id))
            }
            LaunchedEffect(filter.id) {
                if (renderedBmp == null) {
                    renderedBmp = FilterThumbnailCache.getOrRender(context, filter)
                }
            }
            val fallbackFilter = remember(filter.id) {
                ColorFilter.colorMatrix(
                    ColorMatrix(BitmapFilterEngine.buildColorMatrix(filter.colorGrade, 1f).array)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(74.dp)
                    .clickable { onSelectFilter(filter) }
                    .testTag("filter_item_${filter.id}"),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = cardW, height = cardH)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF1A1826))
                        .border(
                            width = if (selected) 3.dp else 1.2.dp,
                            color = if (selected) SnapYellow else Color.White.copy(alpha = 0.42f),
                            shape = RoundedCornerShape(16.dp),
                        ),
                ) {
                    val bmp = renderedBmp
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = filter.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.filter_sample_portrait_1798615872946),
                            contentDescription = filter.name,
                            contentScale = ContentScale.Crop,
                            colorFilter = fallbackFilter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    if (selected) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(4.dp)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(SnapYellow),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = ObsidianBlack,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = filter.name,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 10.sp,
                    ),
                    color = if (selected) SnapYellow else PureWhite.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Modern 3-column visual face-filter grid overlay for the Camera screen.
 * Shows every filter's real rendered preview image + name below + yellow selection border.
 */
@Composable
fun FaceFiltersGridSheet(
    selectedCategory: FilterCategory,
    selectedFilter: SnapFilter,
    filters: List<SnapFilter>,
    onSelectCategory: (FilterCategory) -> Unit,
    onSelectFilter: (SnapFilter) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .background(MidnightBg.copy(alpha = 0.96f))
            .border(1.dp, CosmicCardBorder, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
            .navigationBarsPadding()
            .padding(top = 14.dp, bottom = 12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Face Filters & Effects",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = PureWhite,
                )
                Text(
                    text = "${filters.size} live visual effects • Tap to preview",
                    style = MaterialTheme.typography.labelSmall,
                    color = SnapYellow,
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("close_filters_grid_button"),
            ) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = PureWhite)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        FilterCategoryTabs(
            selectedCategory = selectedCategory,
            onSelectCategory = onSelectCategory,
        )
        Spacer(modifier = Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
        ) {
            items(filters, key = { it.id }) { filter ->
                FilterPreviewCard(
                    filter = filter,
                    isSelected = filter.id == selectedFilter.id,
                    showCheckmark = true,
                    useSnapYellowBorder = true,
                    nameBelowThumbnail = true,
                    onClick = {
                        onSelectFilter(filter)
                        onClose()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("grid_filter_${filter.id}"),
                )
            }
        }
    }
}
