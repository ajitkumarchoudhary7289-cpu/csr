package com.example.ui.screens

import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FaceRetouchingNatural
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GalleryPhoto
import com.example.filters.FilterCatalog
import com.example.filters.FilterCategory
import com.example.filters.SnapFilter
import com.example.ui.components.FilterPreviewCard
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.CosmicPill
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.MidnightDeep
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonCoralOrange
import com.example.ui.theme.NeonElectricBlue
import com.example.ui.theme.NeonGold
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftLavender
import java.util.Calendar

private data class HeroSlide(
    val badge: String,
    val titleTop: String,
    val titleHighlight: String,
    val subtitle: String,
    val ctaLabel: String,
    val onAction: () -> Unit,
)

@Composable
fun HomeScreen(
    galleryPhotos: List<GalleryPhoto>,
    favoriteFilterIds: Set<String>,
    selectedFilterId: String,
    onOpenCamera: (filterId: String?, category: FilterCategory?) -> Unit,
    onOpenExplore: (initialCategory: FilterCategory) -> Unit,
    onOpenCollage: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenUpscaler: (Uri?) -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }

    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good Morning"
            hour < 17 -> "Good Afternoon"
            else -> "Good Evening"
        }
    }

    val searchResults = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else FilterCatalog.allFilters.filter {
            it.id != "original" && (
                it.name.lowercase().contains(q) ||
                    it.category.displayName.lowercase().contains(q)
                )
        }
    }

    val heroSlides = remember(galleryPhotos.size) {
        listOf(
            HeroSlide(
                badge = "NEW",
                titleTop = "Capture. Edit.",
                titleHighlight = "Shine Brighter!",
                subtitle = "Pro filters & AR face FX for stunning photos",
                ctaLabel = "Open Camera",
                onAction = { onOpenCamera(null, null) },
            ),
            HeroSlide(
                badge = "8K AI",
                titleTop = "Crystal Clear",
                titleHighlight = "8K AI Upscaler",
                subtitle = "On-device tiled super-resolution & denoise",
                ctaLabel = "Enhance Photo",
                onAction = { onOpenUpscaler(galleryPhotos.firstOrNull()?.uri) },
            ),
            HeroSlide(
                badge = "PRO",
                titleTop = "Create Stylish",
                titleHighlight = "Photo Collages",
                subtitle = "Combine 2–4 snaps in clean custom grids",
                ctaLabel = "Make Collage",
                onAction = onOpenCollage,
            ),
        )
    }

    val pagerState = rememberPagerState(pageCount = { heroSlides.size })

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF130E2E), MidnightBg, MidnightDeep)
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(NeonViolet.copy(alpha = 0.2f), Color.Transparent)
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                    radius = size.width * 0.65f,
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(NeonElectricBlue.copy(alpha = 0.14f), Color.Transparent)
                    ),
                    center = Offset(size.width * 0.15f, size.height * 0.55f),
                    radius = size.width * 0.7f,
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(bottom = 108.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // 1. Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .border(
                                1.5.dp,
                                Brush.linearGradient(listOf(NeonElectricBlue, NeonHotPink, NeonGold)),
                                RoundedCornerShape(13.dp),
                            ),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.snap_fx_icon_fg_1798614069151),
                            contentDescription = "SNAP FX PRO",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = SoftLavender,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Snap ",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = PureWhite,
                            )
                            Text(
                                text = "FX ",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold,
                                    brush = Brush.linearGradient(listOf(CyanAccent, NeonHotPink)),
                                ),
                            )
                            Text(
                                text = "Pro",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.Bold,
                                    brush = Brush.linearGradient(listOf(NeonGold, NeonCoralOrange)),
                                ),
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    // 8K AI Shortcut Ring Button
                    IconButton(
                        onClick = { onOpenUpscaler(galleryPhotos.firstOrNull()?.uri) },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(CosmicPill)
                            .border(
                                1.5.dp,
                                Brush.linearGradient(listOf(NeonViolet, NeonElectricBlue)),
                                CircleShape,
                            )
                            .testTag("home_upscale_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = "8K AI Upscaler",
                            tint = NeonGold,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    // Settings Ring Button
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(CosmicPill)
                            .border(
                                1.5.dp,
                                Brush.linearGradient(listOf(NeonHotPink, NeonViolet)),
                                CircleShape,
                            )
                            .testTag("home_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = PureWhite,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }

            // 2. Glowing Search Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(CosmicPill.copy(alpha = 0.92f))
                        .border(1.dp, CosmicCardBorder, RoundedCornerShape(24.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = SoftLavender,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search filters, effects…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MutedSilver,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = PureWhite),
                            cursorBrush = SolidColor(NeonHotPink),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_search_input"),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                        ) {
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Clear search",
                                tint = MutedSilver,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Filter explorer icon pill
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(NeonElectricBlue, NeonViolet, NeonHotPink)))
                        .clickable { onOpenExplore(FilterCategory.ALL) }
                        .testTag("home_filter_browse_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = "Browse filters",
                        tint = PureWhite,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // Instant live search results strip
            AnimatedVisibility(visible = searchQuery.isNotBlank()) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (searchResults.isEmpty()) "No matching filters" else "${searchResults.size} matches found",
                        style = MaterialTheme.typography.labelLarge,
                        color = SoftLavender,
                    )
                    if (searchResults.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(searchResults, key = { it.id }) { filter ->
                                FilterPreviewCard(
                                    filter = filter,
                                    isSelected = filter.id == selectedFilterId,
                                    isFavorite = favoriteFilterIds.contains(filter.id),
                                    showFavoriteHeart = true,
                                    onClick = { onOpenCamera(filter.id, filter.category) },
                                    onToggleFavorite = { onToggleFavorite(filter.id) },
                                    modifier = Modifier
                                        .width(108.dp)
                                        .height(142.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 3. Cosmic Hero Banner Carousel
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    pageSpacing = 12.dp,
                ) { page ->
                    val slide = heroSlides[page]
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(186.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(
                                1.2.dp,
                                Brush.linearGradient(listOf(NeonViolet.copy(alpha = 0.7f), NeonElectricBlue.copy(alpha = 0.5f), NeonHotPink.copy(alpha = 0.6f))),
                                RoundedCornerShape(24.dp),
                            )
                            .clickable { slide.onAction() }
                            .testTag("home_hero_card_$page"),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.home_hero_bg_1798615871672),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        // Subtle left scrim for ultra-crisp text
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xD90A071E),
                                            Color(0x880A071E),
                                            Color.Transparent,
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.linearGradient(listOf(NeonHotPink, NeonCoralOrange)))
                                    .padding(horizontal = 10.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = slide.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                    ),
                                    color = PureWhite,
                                )
                            }

                            Column {
                                Text(
                                    text = slide.titleTop,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 27.sp,
                                    ),
                                    color = PureWhite,
                                )
                                Text(
                                    text = slide.titleHighlight,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 27.sp,
                                        brush = Brush.linearGradient(listOf(CyanAccent, SoftLavender, NeonHotPink)),
                                    ),
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = slide.subtitle,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = PureWhite.copy(alpha = 0.82f),
                                )
                            }

                            // Gradient CTA Pill
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(
                                        Brush.linearGradient(listOf(NeonElectricBlue, NeonHotPink, NeonCoralOrange))
                                    )
                                    .clickable { slide.onAction() }
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                                    .testTag("home_hero_cta_$page"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = null,
                                    tint = PureWhite,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = slide.ctaLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = PureWhite,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                // Pager Dots
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(heroSlides.size) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 20.dp else 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(
                                    if (active) PureWhite else PureWhite.copy(alpha = 0.32f)
                                )
                        )
                    }
                }
            }

            // 4. Five Glowing Circular Quick Actions (Camera, Filters, Effects, Beautify, Collage)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                GlowingQuickAction(
                    label = "Camera",
                    icon = Icons.Rounded.PhotoCamera,
                    ringColors = listOf(NeonElectricBlue, NeonViolet),
                    testTag = "quick_action_camera",
                    onClick = { onOpenCamera(null, null) },
                )
                GlowingQuickAction(
                    label = "Filters",
                    icon = Icons.Rounded.AutoFixHigh,
                    ringColors = listOf(NeonHotPink, NeonViolet),
                    testTag = "quick_action_filters",
                    onClick = { onOpenExplore(FilterCategory.ALL) },
                )
                GlowingQuickAction(
                    label = "Effects",
                    icon = Icons.Rounded.Star,
                    ringColors = listOf(NeonGold, NeonCoralOrange),
                    testTag = "quick_action_effects",
                    onClick = { onOpenCamera("neon_face", FilterCategory.CREATIVE) },
                )
                GlowingQuickAction(
                    label = "Beautify",
                    icon = Icons.Rounded.FaceRetouchingNatural,
                    ringColors = listOf(NeonViolet, NeonElectricBlue),
                    testTag = "quick_action_beautify",
                    onClick = { onOpenCamera("soft_portrait", FilterCategory.BEAUTY) },
                )
                GlowingQuickAction(
                    label = "Collage",
                    icon = Icons.Rounded.GridView,
                    ringColors = listOf(CyanAccent, NeonElectricBlue),
                    testTag = "quick_action_collage",
                    onClick = onOpenCollage,
                )
            }

            // 5. Popular Filters Section
            SectionHeader(
                title = "Popular Filters",
                actionLabel = "See All",
                onAction = { onOpenExplore(FilterCategory.MOOD) },
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(FilterCatalog.popularFilters, key = { it.id }) { filter ->
                    FilterPreviewCard(
                        filter = filter,
                        isSelected = filter.id == selectedFilterId || (selectedFilterId == "original" && filter.id == "vivid"),
                        showCheckmark = true,
                        onClick = { onOpenCamera(filter.id, filter.category) },
                        modifier = Modifier
                            .width(104.dp)
                            .height(136.dp)
                            .testTag("popular_filter_${filter.id}"),
                    )
                }
            }

            // 6. Trending Effects Section (with live Favorite Heart toggle)
            SectionHeader(
                title = "Trending Effects",
                actionLabel = "See All",
                onAction = { onOpenExplore(FilterCategory.CREATIVE) },
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(FilterCatalog.trendingEffects, key = { it.id }) { filter ->
                    FilterPreviewCard(
                        filter = filter,
                        isFavorite = favoriteFilterIds.contains(filter.id),
                        showFavoriteHeart = true,
                        onClick = { onOpenCamera(filter.id, filter.category) },
                        onToggleFavorite = { onToggleFavorite(filter.id) },
                        modifier = Modifier
                            .width(104.dp)
                            .height(136.dp)
                            .testTag("trending_effect_${filter.id}"),
                    )
                }
            }

            // 7. My Creations Card (real live MediaStore count & fanned photo stack)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(106.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1D1840), Color(0xFF281948), Color(0xFF162044))
                        )
                    )
                    .border(1.dp, CosmicCardBorder, RoundedCornerShape(22.dp))
                    .clickable { onOpenGallery() }
                    .testTag("home_my_creations_card"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "My Creations",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = PureWhite,
                        )
                        Text(
                            text = if (galleryPhotos.isEmpty()) "Ready for your first snap"
                            else "${galleryPhotos.size} photos saved offline",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftLavender,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "View Gallery",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = CyanAccent,
                            )
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = CyanAccent,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    // Fanned photo stack preview
                    Box(modifier = Modifier.width(126.dp).height(82.dp), contentAlignment = Alignment.Center) {
                        val previewCount = minOf(3, galleryPhotos.size)
                        if (previewCount == 0) {
                            // Subtle sample cards when gallery is empty
                            listOf(-12f to (-28).dp, 0f to 0.dp, 12f to 28.dp).forEachIndexed { idx, (rot, off) ->
                                Image(
                                    painter = painterResource(id = R.drawable.filter_sample_portrait_1798615872946),
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .offset(x = off)
                                        .rotate(rot)
                                        .size(width = 52.dp, height = 68.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.5.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(10.dp)),
                                )
                            }
                        } else {
                            galleryPhotos.take(3).reversed().forEachIndexed { idx, photo ->
                                val rot = (idx - 1) * 10f
                                val off = ((idx - 1) * 24).dp
                                AsyncImage(
                                    model = photo.uri,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .offset(x = off)
                                        .rotate(rot)
                                        .size(width = 52.dp, height = 68.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.5.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(10.dp)),
                                )
                            }
                        }
                    }
                }
            }

            // Subtle offline brand footer
            Text(
                text = "SNAP FX PRO • Powered by AJIT TECHNOLOGIES",
                style = MaterialTheme.typography.labelSmall,
                color = MutedSilver.copy(alpha = 0.7f),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 4.dp),
            )
        }
    }
}

@Composable
private fun GlowingQuickAction(
    label: String,
    icon: ImageVector,
    ringColors: List<Color>,
    testTag: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 2.dp)
            .testTag(testTag),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(ringColors.first().copy(alpha = 0.45f), Color.Transparent)
                        ),
                        radius = size.minDimension * 0.72f,
                    )
                }
                .clip(CircleShape)
                .background(Brush.linearGradient(ringColors))
                .padding(2.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(ringColors.first().copy(alpha = 0.65f), Color(0xFF141030))
                    )
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = PureWhite,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = PureWhite.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = PureWhite,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .clickable { onAction() }
                .padding(horizontal = 6.dp, vertical = 4.dp),
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = SoftLavender,
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = actionLabel,
                tint = SoftLavender,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
