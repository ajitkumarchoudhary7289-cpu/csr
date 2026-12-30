package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DashboardCustomize
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CosmicCardBorder
import com.example.ui.theme.MidnightDeep
import com.example.ui.theme.MutedSilver
import com.example.ui.theme.NeonCoralOrange
import com.example.ui.theme.NeonElectricBlue
import com.example.ui.theme.NeonHotPink
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.PureWhite

enum class HomeTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home),
    EXPLORE("Explore", Icons.Rounded.Explore, Icons.Outlined.Explore),
    SAVED("Saved", Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
    TOOLS("Tools", Icons.Rounded.DashboardCustomize, Icons.Outlined.DashboardCustomize),
}

/**
 * Floating cosmic bottom navigation bar matching the attached mockup,
 * with a prominent glowing circular center Camera button.
 */
@Composable
fun GlowBottomBar(
    selectedTab: HomeTab,
    onSelectTab: (HomeTab) -> Unit,
    onOpenCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, MidnightDeep.copy(alpha = 0.92f), MidnightDeep)
                )
            )
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Glass bar surface
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xE8131026))
                .border(1.dp, CosmicCardBorder.copy(alpha = 0.85f), RoundedCornerShape(26.dp))
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomNavItem(HomeTab.HOME, selectedTab == HomeTab.HOME) { onSelectTab(HomeTab.HOME) }
            BottomNavItem(HomeTab.EXPLORE, selectedTab == HomeTab.EXPLORE) { onSelectTab(HomeTab.EXPLORE) }
            // Space reserved for floating center camera button
            Spacer(modifier = Modifier.size(64.dp))
            BottomNavItem(HomeTab.SAVED, selectedTab == HomeTab.SAVED) { onSelectTab(HomeTab.SAVED) }
            BottomNavItem(HomeTab.TOOLS, selectedTab == HomeTab.TOOLS) { onSelectTab(HomeTab.TOOLS) }
        }

        // Floating glowing center Camera button
        Box(
            modifier = Modifier
                .offset(y = (-14).dp)
                .size(68.dp)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                NeonHotPink.copy(alpha = 0.55f),
                                NeonElectricBlue.copy(alpha = 0.25f),
                                Color.Transparent,
                            )
                        ),
                        radius = size.minDimension * 0.72f,
                    )
                }
                .clip(CircleShape)
                .background(
                    Brush.sweepGradient(
                        listOf(NeonElectricBlue, NeonViolet, NeonHotPink, NeonCoralOrange, NeonElectricBlue)
                    )
                )
                .padding(3.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(listOf(NeonElectricBlue, NeonViolet, NeonHotPink))
                )
                .clickable { onOpenCamera() }
                .testTag("bottom_nav_camera_fab"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PhotoCamera,
                contentDescription = "Open Camera",
                tint = PureWhite,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    tab: HomeTab,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) Color(0xFF28214F) else Color.Transparent
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .testTag("bottom_tab_${tab.name.lowercase()}"),
    ) {
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = tab.label,
            tint = if (selected) PureWhite else MutedSilver,
            modifier = Modifier.size(22.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) PureWhite else MutedSilver,
        )
    }
}
