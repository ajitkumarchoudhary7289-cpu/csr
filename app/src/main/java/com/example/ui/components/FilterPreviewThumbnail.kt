package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.filters.BitmapFilterEngine
import com.example.filters.FilterThumbnailCache
import com.example.filters.SnapFilter
import com.example.ui.theme.CosmicCard
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SnapYellow

/**
 * Real visual filter preview card backed by FilterThumbnailCache.
 * Every card displays the ACTUAL rendered face warp, stylization FX, color grade,
 * and AR face overlay (ears, tears, angry brows, glasses, neon visor, comic, thermal, etc.).
 */
@Composable
fun FilterPreviewCard(
    filter: SnapFilter,
    isSelected: Boolean = false,
    isFavorite: Boolean = false,
    showFavoriteHeart: Boolean = false,
    showCheckmark: Boolean = false,
    useSnapYellowBorder: Boolean = false,
    nameBelowThumbnail: Boolean = false,
    onClick: () -> Unit,
    onToggleFavorite: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var renderedBmp by remember(filter.id) { mutableStateOf<Bitmap?>(FilterThumbnailCache.getCached(filter.id)) }

    LaunchedEffect(filter.id) {
        if (renderedBmp == null) {
            renderedBmp = FilterThumbnailCache.getOrRender(context, filter)
        }
    }

    // Instant ColorMatrix fallback while the exact warped/AR thumbnail renders (<15ms)
    val fallbackColorFilter = remember(filter.id) {
        val androidMatrix = BitmapFilterEngine.buildColorMatrix(filter.colorGrade, intensity = 1f)
        ColorFilter.colorMatrix(ColorMatrix(androidMatrix.array))
    }

    val borderBrush = when {
        isSelected && useSnapYellowBorder -> Brush.linearGradient(listOf(SnapYellow, SnapYellow))
        isSelected -> Brush.linearGradient(listOf(NeonHotPink, filter.swatchSecondary, Color(0xFF7B3FF2)))
        else -> Brush.linearGradient(listOf(CosmicCardBorder.copy(alpha = 0.9f), CosmicCardBorder.copy(alpha = 0.6f)))
    }

    if (nameBelowThumbnail) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .clickable { onClick() },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.86f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CosmicCard)
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        brush = borderBrush,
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
                        colorFilter = fallbackColorFilter,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                if (showCheckmark && isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (useSnapYellowBorder) SnapYellow else NeonHotPink),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = if (useSnapYellowBorder) Color.Black else PureWhite,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }

                if (showFavoriteHeart && onToggleFavorite != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                            .clickable { onToggleFavorite() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite ${filter.name}",
                            tint = if (isFavorite) NeonHotPink else PureWhite,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = filter.name,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (isSelected && useSnapYellowBorder) SnapYellow else PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
            )
        }
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(16.dp))
                .background(CosmicCard)
                .border(width = if (isSelected) 2.5.dp else 1.dp, brush = borderBrush, shape = RoundedCornerShape(16.dp))
                .clickable { onClick() },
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
                    colorFilter = fallbackColorFilter,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Crisp bottom label bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xCC0D0A22), Color(0xEE0D0A22))
                        )
                    )
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = filter.name,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = PureWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = if (showCheckmark) 20.dp else 0.dp),
                )
                if (showCheckmark && isSelected) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.CenterEnd)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFF7B3FF2), NeonHotPink))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }

            if (showFavoriteHeart && onToggleFavorite != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable { onToggleFavorite() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite ${filter.name}",
                        tint = if (isFavorite) NeonHotPink else PureWhite.copy(alpha = 0.9f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}
