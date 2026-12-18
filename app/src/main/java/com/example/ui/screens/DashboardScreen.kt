package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Functions
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.AppModule
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.CrimsonRedBorder
import com.example.ui.theme.CrimsonRedSoft
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceElevated
import com.example.ui.theme.MathFontFamily
import com.example.ui.theme.NearBlack
import com.example.ui.theme.NeutralGray
import com.example.ui.theme.PureBlack
import com.example.ui.theme.PureWhite

private data class DashboardModuleDescriptor(
    val module: AppModule,
    val englishTitle: String,
    val persianSubtitle: String,
    val icon: ImageVector,
    val badgeSymbol: String,
)

@Composable
fun DashboardScreen(
    onOpenModule: (AppModule) -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val modules = listOf(
        DashboardModuleDescriptor(
            module = AppModule.CALCULATOR,
            englishTitle = stringResource(R.string.module_calc_en),
            persianSubtitle = stringResource(R.string.module_calc_fa),
            icon = Icons.Default.Calculate,
            badgeSymbol = "π  √",
        ),
        DashboardModuleDescriptor(
            module = AppModule.ALGEBRA,
            englishTitle = stringResource(R.string.module_algebra_en),
            persianSubtitle = stringResource(R.string.module_algebra_fa),
            icon = Icons.Default.Functions,
            badgeSymbol = "ax+b",
        ),
        DashboardModuleDescriptor(
            module = AppModule.SETS,
            englishTitle = stringResource(R.string.module_sets_en),
            persianSubtitle = stringResource(R.string.module_sets_fa),
            icon = Icons.Default.Timeline,
            badgeSymbol = "∪  ∩",
        ),
        DashboardModuleDescriptor(
            module = AppModule.REPEATING_DECIMAL,
            englishTitle = stringResource(R.string.module_repeating_en),
            persianSubtitle = stringResource(R.string.module_repeating_fa),
            icon = Icons.Default.Repeat,
            badgeSymbol = "0.3̄",
        ),
        DashboardModuleDescriptor(
            module = AppModule.RATIONALIZE,
            englishTitle = stringResource(R.string.module_rationalize_en),
            persianSubtitle = stringResource(R.string.module_rationalize_fa),
            icon = Icons.Default.SquareFoot,
            badgeSymbol = "1/√a",
        ),
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(PureBlack)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .testTag("dashboard_screen"),
    ) {
        val columnCount = when {
            maxWidth >= 820.dp -> 3
            else -> 2
        }
        val compactScreen = maxWidth < 360.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
                .align(Alignment.TopCenter),
        ) {
            // Top Minimal Utility Header (EMOM Brand + Offline History)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CrimsonRedBorder),
                        color = NearBlack,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_emom_launcher_1797587562415),
                            contentDescription = stringResource(R.string.brand_emom_en),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.brand_emom_en),
                                fontFamily = MathFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = PureWhite,
                            )
                            Text(
                                text = "•",
                                color = CrimsonRed,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.brand_emom_fa),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = CrimsonRed,
                            )
                        }
                        Text(
                            text = stringResource(R.string.brand_version),
                            fontFamily = MathFontFamily,
                            fontSize = 11.sp,
                            color = NeutralGray,
                        )
                    }
                }

                IconButton(
                    onClick = onOpenHistory,
                    modifier = Modifier.testTag("open_history_button"),
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = stringResource(R.string.action_history),
                        tint = PureWhite,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            HorizontalDivider(color = DarkBorder)

            LazyVerticalGrid(
                columns = GridCells.Fixed(columnCount),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("dashboard_grid"),
                contentPadding = PaddingValues(
                    horizontal = if (compactScreen) 12.dp else 16.dp,
                    vertical = 14.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(if (compactScreen) 10.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(if (compactScreen) 10.dp else 14.dp),
            ) {
                // Hero EMOM Brand Card spanning full width
                item(span = { GridItemSpan(columnCount) }) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = DarkSurface,
                        border = BorderStroke(1.dp, CrimsonRedBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            CrimsonRedSoft.copy(alpha = 0.45f),
                                            DarkSurface,
                                            NearBlack,
                                        )
                                    )
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.brand_emom_desc_fa),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = PureWhite,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = CrimsonRedSoft,
                                        border = BorderStroke(1.dp, CrimsonRed),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.dashboard_offline_badge),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = PureWhite,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = stringResource(R.string.brand_emom_full_en),
                                        fontFamily = MathFontFamily,
                                        fontSize = 12.sp,
                                        color = NeutralGray,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }

                // Section label
                item(span = { GridItemSpan(columnCount) }) {
                    Text(
                        text = stringResource(R.string.dashboard_modules_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = NeutralGray,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }

                // 5 Square Module Cards
                items(modules, key = { it.module.name }) { item ->
                    DashboardSquareCard(
                        item = item,
                        compact = compactScreen,
                        onClick = { onOpenModule(item.module) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DashboardSquareCard(
    item: DashboardModuleDescriptor,
    compact: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .testTag("dashboard_card_${item.module.name}"),
        shape = RoundedCornerShape(18.dp),
        color = DarkSurface,
        border = BorderStroke(1.dp, DarkBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(if (compact) 12.dp else 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrimsonRedSoft,
                    border = BorderStroke(1.dp, CrimsonRedBorder),
                    modifier = Modifier.size(if (compact) 40.dp else 44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.persianSubtitle,
                            tint = CrimsonRed,
                            modifier = Modifier.size(if (compact) 22.dp else 24.dp),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = DarkSurfaceElevated,
                    border = BorderStroke(1.dp, DarkBorder),
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = item.badgeSymbol,
                            fontFamily = MathFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = if (compact) 10.sp else 11.sp,
                            color = NeutralGray,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.persianSubtitle,
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = item.englishTitle,
                        fontFamily = MathFontFamily,
                        fontSize = if (compact) 10.sp else 11.sp,
                        lineHeight = 14.sp,
                        color = NeutralGray,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}
