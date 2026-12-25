package com.rahabi.ytdownloader.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahabi.ytdownloader.R
import com.rahabi.ytdownloader.ui.theme.TabularNumberStyle
import com.rahabi.ytdownloader.ui.theme.rahabiColors

@Composable
fun RahabiCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.rahabiColors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (!colors.isDark) {
                    Modifier.shadow(4.dp, RoundedCornerShape(20.dp), ambientColor = Color.Black.copy(alpha = 0.06f))
                } else Modifier
            ),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, borderColor ?: colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

@Composable
fun RahabiSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.rahabiColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.elevatedSurface)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            val bgColor by animateColorAsState(
                targetValue = if (selected) colors.emerald else Color.Transparent,
                animationSpec = tween(200),
                label = "segBg"
            )
            val txtColor by animateColorAsState(
                targetValue = if (selected) colors.onEmerald else colors.textMuted,
                animationSpec = tween(200),
                label = "segTxt"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(bgColor)
                    .clickable { onSelect(index) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = txtColor,
                    style = TabularNumberStyle.copy(
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    ),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                )
            }
        }
    }
}

@Composable
fun EmeraldGradientButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    minHeight: Dp = 52.dp,
    isLoading: Boolean = false,
    enabled: Boolean = true
) {
    val colors = MaterialTheme.rahabiColors
    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(colors.emerald, colors.emeraldEnd))
    } else {
        Brush.horizontalGradient(listOf(colors.elevatedSurface, colors.elevatedSurface))
    }
    val contentColor = if (enabled) colors.onEmerald else colors.textMuted

    Button(
        onClick = onClick,
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .then(
                if (enabled) {
                    Modifier.shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(16.dp),
                        ambientColor = colors.emerald.copy(alpha = 0.35f),
                        spotColor = colors.emerald.copy(alpha = 0.45f)
                    )
                } else Modifier
            )
            .clip(RoundedCornerShape(16.dp))
            .background(brush)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.2.dp,
                    color = contentColor
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = text,
                color = contentColor,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmeraldProgressBar(
    progress: Float?,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp
) {
    val colors = MaterialTheme.rahabiColors
    if (progress == null) {
        LinearProgressIndicator(
            modifier = modifier
                .fillMaxWidth()
                .height(height)
                .clip(RoundedCornerShape(height / 2)),
            color = colors.emerald,
            trackColor = colors.trackBg,
            strokeCap = StrokeCap.Round
        )
        return
    }

    val animatedFraction by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(220),
        label = "emeraldProg"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height / 2))
            .background(colors.trackBg)
    ) {
        if (animatedFraction > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedFraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(height / 2))
                    .background(
                        Brush.horizontalGradient(
                            listOf(colors.emerald, colors.cyanGlow)
                        )
                    )
            )
        }
    }
}

@Composable
fun RahabiTopBar(
    title: String,
    langLabel: String,
    darkTheme: Boolean,
    hasUpdateAvailable: Boolean,
    aboutContentDesc: String,
    horizontalPadding: Dp = 16.dp,
    compact: Boolean = false,
    onToggleLang: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val colors = MaterialTheme.rahabiColors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .statusBarsPadding()
            .padding(horizontal = horizontalPadding, vertical = if (compact) 8.dp else 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Start: App Icon + Bold Brand Title
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Image(
                painter = painterResource(id = R.drawable.brand_logo),
                contentDescription = title,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .border(1.dp, colors.emeraldBorder, RoundedCornerShape(9.dp))
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // End: Language Pill + Theme + Engine Update
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = onToggleLang,
                shape = CircleShape,
                color = colors.elevatedSurface,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = langLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.textPrimary
                    )
                    Icon(
                        imageVector = Icons.Default.Language,
                        contentDescription = "Language",
                        tint = colors.emerald,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            CircularIconAction(
                icon = if (darkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                contentDescription = "Toggle theme",
                tint = colors.textPrimary,
                containerColor = colors.elevatedSurface,
                borderColor = colors.cardBorder,
                size = 34.dp,
                onClick = onToggleTheme
            )

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(colors.elevatedSurface)
                    .border(
                        1.dp,
                        if (hasUpdateAvailable) colors.emeraldBorder else colors.cardBorder,
                        CircleShape
                    )
                    .clickable(onClick = onOpenAbout),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = aboutContentDesc,
                    tint = if (hasUpdateAvailable) colors.emerald else colors.textPrimary,
                    modifier = Modifier.size(18.dp)
                )
                if (hasUpdateAvailable) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(colors.emerald)
                    )
                }
            }
        }
    }
}

@Composable
fun FloatingGlassBottomBar(
    selectedTab: Int,
    labels: List<String>,
    statusCount: Int = 0,
    activeQueueCount: Int,
    hasFailedTasks: Boolean,
    libraryCount: Int,
    compact: Boolean = false,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.rahabiColors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 10.dp)
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = Color.Black.copy(alpha = 0.45f)
                ),
            shape = RoundedCornerShape(28.dp),
            color = colors.glassSurface,
            border = BorderStroke(1.dp, colors.glassBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = if (compact) 6.dp else 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavPillItem(
                    selected = selectedTab == 0,
                    icon = Icons.Default.Download,
                    label = labels.getOrElse(0) { "Download" },
                    badgeCount = 0,
                    badgeIsError = false,
                    compact = compact,
                    onClick = { onSelectTab(0) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavPillItem(
                    selected = selectedTab == 1,
                    icon = Icons.Default.AutoStories,
                    label = labels.getOrElse(1) { "Status" },
                    badgeCount = statusCount,
                    badgeIsError = false,
                    compact = compact,
                    onClick = { onSelectTab(1) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavPillItem(
                    selected = selectedTab == 2,
                    icon = Icons.Default.Queue,
                    label = labels.getOrElse(2) { "Queue" },
                    badgeCount = activeQueueCount,
                    badgeIsError = hasFailedTasks,
                    compact = compact,
                    onClick = { onSelectTab(2) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavPillItem(
                    selected = selectedTab == 3,
                    icon = Icons.Default.VideoLibrary,
                    label = labels.getOrElse(3) { "Library" },
                    badgeCount = libraryCount,
                    badgeIsError = false,
                    compact = compact,
                    onClick = { onSelectTab(3) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomNavPillItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    badgeCount: Int,
    badgeIsError: Boolean,
    compact: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.rahabiColors
    val capsuleBg by animateColorAsState(
        targetValue = if (selected) colors.emeraldTint else Color.Transparent,
        animationSpec = tween(200),
        label = "navCapsule"
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) colors.emerald else colors.textMuted,
        animationSpec = tween(200),
        label = "navTint"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(capsuleBg)
            .clickable(onClick = onClick)
            .padding(vertical = if (compact) 6.dp else 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentTint,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .size(20.dp)
            )
            if (badgeCount > 0) {
                val badgeBg = if (badgeIsError) colors.destructive else colors.emerald
                val badgeTxt = if (badgeIsError) Color.White else colors.onEmerald
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(badgeBg)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else "$badgeCount",
                        color = badgeTxt,
                        style = TabularNumberStyle.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
        Text(
            text = label,
            color = contentTint,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 10.5.sp
            ),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun EmeraldToastBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.rahabiColors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.emeraldTint,
        border = BorderStroke(1.dp, colors.emeraldBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = colors.emerald,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss",
                    tint = colors.textMuted,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
fun CircularIconAction(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    containerColor: Color,
    borderColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    iconSize: Dp = 17.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    ctaText: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.rahabiColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(colors.emeraldTint)
                .border(1.dp, colors.emeraldBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.emerald,
                modifier = Modifier.size(32.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textMuted,
            textAlign = TextAlign.Center
        )
        if (!ctaText.isNullOrBlank() && onCtaClick != null) {
            Spacer(Modifier.height(4.dp))
            EmeraldGradientButton(
                text = ctaText,
                icon = Icons.Default.Download,
                onClick = onCtaClick,
                minHeight = 48.dp,
                modifier = Modifier.widthIn(min = 180.dp, max = 260.dp)
            )
        }
    }
}
