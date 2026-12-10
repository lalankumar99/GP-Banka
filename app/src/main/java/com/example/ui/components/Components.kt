package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.Architecture
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PrecisionManufacturing
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Terminal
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.Branch
import com.example.model.HomeTab
import com.example.model.Semester
import com.example.ui.theme.GPBankaThemeTokens
import com.example.ui.theme.IceWhite
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// ============================================================================
// Core Atmospheric & Micro-Interaction Primitives
// ============================================================================

@Composable
fun AmbientCyberBackground(modifier: Modifier = Modifier) {
    val tokens = GPBankaThemeTokens.colors
    Canvas(modifier = modifier.fillMaxSize()) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.ambientGlowIndigo, Color.Transparent),
                center = Offset(size.width * 0.14f, size.height * 0.08f),
                radius = size.width * 0.85f,
            ),
            radius = size.width * 0.85f,
            center = Offset(size.width * 0.14f, size.height * 0.08f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.ambientGlowCyan, Color.Transparent),
                center = Offset(size.width * 0.90f, size.height * 0.36f),
                radius = size.width * 0.70f,
            ),
            radius = size.width * 0.70f,
            center = Offset(size.width * 0.90f, size.height * 0.36f),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(tokens.ambientGlowAmber, Color.Transparent),
                center = Offset(size.width * 0.22f, size.height * 0.78f),
                radius = size.width * 0.62f,
            ),
            radius = size.width * 0.62f,
            center = Offset(size.width * 0.22f, size.height * 0.78f),
        )
    }
}

@Composable
fun StaggeredSectionReveal(
    delayMillis: Long,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(delayMillis)
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)) +
            slideInVertically(
                initialOffsetY = { (it * 0.12f).toInt() },
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            ),
    ) {
        content()
    }
}

@Composable
fun BouncyGlassSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    pressedScale: Float = 0.97f,
    backgroundBrush: Brush,
    borderBrush: Brush = GPBankaThemeTokens.colors.gradientBorderBrush,
    borderWidth: Dp = 1.dp,
    glowColor: Color = Color.Transparent,
    testTag: String? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "bouncy_scale",
    )

    Box(
        modifier = modifier
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (glowColor != Color.Transparent) {
                    Modifier.drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowColor, Color.Transparent),
                                center = Offset(size.width * 0.5f, size.height * 0.55f),
                                radius = size.maxDimension * 0.72f,
                            ),
                            radius = size.maxDimension * 0.72f,
                            center = Offset(size.width * 0.5f, size.height * 0.55f),
                        )
                    }
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(brush = backgroundBrush, shape = shape)
            .border(width = borderWidth, brush = borderBrush, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            ),
        content = content,
    )
}

// ============================================================================
// Compact Floating Header & Search Bar
// ============================================================================

@Composable
fun GPBankaFloatingHeader(
    isDarkTheme: Boolean,
    hasUnreadNotices: Boolean,
    onToggleTheme: () -> Unit,
    onNotificationClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val infiniteTransition = rememberInfiniteTransition(label = "header_pulse")
    val livePulseScale by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "live_ring_scale",
    )
    val livePulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.75f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "live_ring_alpha",
    )
    val bellHaloAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.60f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bell_halo",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            GPBankaGeometricEmblem(modifier = Modifier.size(44.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = tokens.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(tokens.emeraldLive.copy(alpha = 0.14f))
                            .border(
                                width = 0.9.dp,
                                color = tokens.emeraldLive.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(50),
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .graphicsLayer {
                                        scaleX = livePulseScale
                                        scaleY = livePulseScale
                                        alpha = livePulseAlpha
                                    }
                                    .clip(CircleShape)
                                    .background(tokens.emeraldLive),
                            )
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(tokens.emeraldLive),
                            )
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = stringResource(R.string.status_sbte_live),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                            ),
                            color = tokens.emeraldLive,
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.institute_full_name),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val themeCd = stringResource(R.string.cd_theme_toggle)
            BouncyGlassSurface(
                onClick = onToggleTheme,
                shape = CircleShape,
                pressedScale = 0.92f,
                backgroundBrush = Brush.linearGradient(
                    listOf(tokens.cardSurfaceElevated, tokens.cardSurface),
                ),
                borderBrush = tokens.gradientBorderBrush,
                testTag = "theme_toggle_button",
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = themeCd },
            ) {
                Icon(
                    imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = null,
                    tint = if (isDarkTheme) tokens.amberAccent else tokens.primaryAccent,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(20.dp),
                )
            }

            val notifCd = stringResource(R.string.cd_notifications)
            BouncyGlassSurface(
                onClick = onNotificationClick,
                shape = CircleShape,
                pressedScale = 0.92f,
                backgroundBrush = Brush.linearGradient(
                    listOf(
                        tokens.primaryAccent.copy(alpha = 0.20f),
                        tokens.cyanAccent.copy(alpha = 0.14f),
                    ),
                ),
                borderBrush = Brush.linearGradient(
                    listOf(
                        tokens.primaryAccent.copy(alpha = 0.65f),
                        tokens.cyanAccent.copy(alpha = 0.55f),
                    ),
                ),
                glowColor = tokens.cyanAccent.copy(alpha = bellHaloAlpha * 0.45f),
                testTag = "notification_bell_button",
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = notifCd },
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = tokens.primaryText,
                        modifier = Modifier.size(21.dp),
                    )
                    if (hasUnreadNotices) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 10.dp, end = 10.dp)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(tokens.amberAccent)
                                .border(1.5.dp, tokens.cardSurface, CircleShape),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GPBankaGeometricEmblem(modifier: Modifier = Modifier) {
    val tokens = GPBankaThemeTokens.colors
    val emblemCd = stringResource(R.string.cd_gp_banka_emblem)

    Box(
        modifier = modifier
            .semantics { contentDescription = emblemCd }
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(listOf(tokens.heroCardStart, tokens.heroCardEnd)),
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        tokens.primaryAccent.copy(alpha = 0.85f),
                        tokens.cyanAccent.copy(alpha = 0.75f),
                    ),
                ),
                shape = RoundedCornerShape(14.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension * 0.44f

            val hexPath = Path()
            for (i in 0 until 6) {
                val angle = (60.0 * i - 30.0) * PI / 180.0
                val px = cx + (r * cos(angle)).toFloat()
                val py = cy + (r * sin(angle)).toFloat()
                if (i == 0) hexPath.moveTo(px, py) else hexPath.lineTo(px, py)
            }
            hexPath.close()

            drawPath(
                path = hexPath,
                brush = Brush.linearGradient(
                    listOf(tokens.cyanAccent, tokens.primaryAccent, tokens.amberAccent),
                ),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )

            val prismPath = Path().apply {
                moveTo(cx - r * 0.52f, cy - r * 0.16f)
                lineTo(cx, cy + r * 0.36f)
                lineTo(cx + r * 0.52f, cy - r * 0.16f)
            }
            drawPath(
                path = prismPath,
                color = IceWhite.copy(alpha = 0.92f),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
            )

            drawCircle(
                color = tokens.amberAccent,
                radius = r * 0.2f,
                center = Offset(cx, cy - r * 0.24f),
            )
        }
    }
}

@Composable
fun FrostedSearchBar(
    query: String,
    onQueryChanged: (String) -> Unit,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val pillShape = RoundedCornerShape(50)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .heightIn(min = 52.dp)
            .clip(pillShape)
            .background(tokens.cardSurface)
            .border(
                width = 1.1.dp,
                brush = Brush.linearGradient(
                    listOf(
                        tokens.primaryAccent.copy(alpha = 0.48f),
                        tokens.cyanAccent.copy(alpha = 0.42f),
                    ),
                ),
                shape = pillShape,
            )
            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = stringResource(R.string.cd_search_icon),
            tint = tokens.cyanAccent,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChanged,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = tokens.primaryText,
                    fontWeight = FontWeight.Medium,
                ),
                cursorBrush = SolidColor(tokens.cyanAccent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
            )
        }

        if (query.isNotEmpty()) {
            val clearCd = stringResource(R.string.clear_search)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(
                        role = Role.Button,
                        onClick = { onQueryChanged("") },
                    )
                    .testTag("${testTag}_clear")
                    .semantics { contentDescription = clearCd },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = tokens.secondaryText,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

// ============================================================================
// Fluid Branch Selector & Compact Semester Switcher
// ============================================================================

@Composable
fun FluidBranchSelector(
    selectedBranch: Branch,
    onBranchSelected: (Branch) -> Unit,
    showHeader: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors

    Column(modifier = modifier.fillMaxWidth()) {
        if (showHeader) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.section_select_branch),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = tokens.primaryText,
                )
                Text(
                    text = "${Branch.entries.size - 1} DEPTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.mutedText,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(Branch.entries, key = { it.code }) { branch ->
                BranchPillChip(
                    branch = branch,
                    isSelected = branch == selectedBranch,
                    onClick = { onBranchSelected(branch) },
                )
            }
        }
    }
}

@Composable
private fun BranchPillChip(
    branch: Branch,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = GPBankaThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.94f
            isSelected -> 1.02f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "branch_chip_scale",
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected) IceWhite else tokens.secondaryText,
        animationSpec = tween(200),
        label = "branch_text_color",
    )
    val iconColor by animateColorAsState(
        targetValue = if (isSelected) IceWhite else branch.accentColor,
        animationSpec = tween(200),
        label = "branch_icon_color",
    )

    val pillShape = RoundedCornerShape(50)
    val backgroundBrush = if (isSelected) {
        Brush.linearGradient(
            listOf(tokens.primaryAccent, branch.accentColor.copy(alpha = 0.92f)),
        )
    } else {
        Brush.linearGradient(listOf(tokens.cardSurface, tokens.cardSurface))
    }

    Row(
        modifier = Modifier
            .testTag("branch_pill_${branch.code.lowercase()}")
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(pillShape)
            .background(backgroundBrush, pillShape)
            .border(
                width = if (isSelected) 1.2.dp else 1.dp,
                brush = if (isSelected) {
                    Brush.linearGradient(listOf(IceWhite.copy(alpha = 0.5f), branch.accentColor))
                } else {
                    tokens.gradientBorderBrush
                },
                shape = pillShape,
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(
            imageVector = branchIcon(branch),
            contentDescription = null,
            tint = iconColor,
            modifier = Modifier.size(17.dp),
        )
        Text(
            text = branch.displayName,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
            ),
            color = textColor,
            maxLines = 1,
        )
    }
}

private fun branchIcon(branch: Branch): ImageVector = when (branch) {
    Branch.ALL -> Icons.Rounded.GridView
    Branch.ELECTRICAL -> Icons.Rounded.Bolt
    Branch.CIVIL -> Icons.Rounded.Architecture
    Branch.MECHANICAL -> Icons.Rounded.PrecisionManufacturing
    Branch.ELECTRONICS -> Icons.Rounded.Memory
    Branch.CSE -> Icons.Rounded.Terminal
}

@Composable
fun TactileSemesterStrip(
    selectedSemester: Semester?,
    onSemesterSelected: (Semester) -> Unit,
    showHeader: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val stripShape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        if (showHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.section_select_semester),
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.secondaryText,
                )
                Text(
                    text = selectedSemester?.let { "SEM ${it.romanNumeral} ACTIVE" } ?: "ALL SEMESTERS",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (selectedSemester != null) tokens.cyanAccent else tokens.mutedText,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(stripShape)
                .background(tokens.cardSurface)
                .border(1.dp, tokens.gradientBorderBrush, stripShape)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Semester.entries.forEach { semester ->
                SemesterSegmentCapsule(
                    semester = semester,
                    isSelected = semester == selectedSemester,
                    onClick = { onSemesterSelected(semester) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun SemesterSegmentCapsule(
    semester: Semester,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.91f
            isSelected -> 1.0f
            else -> 0.98f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "sem_bounce",
    )

    val textColor by animateColorAsState(
        targetValue = if (isSelected) IceWhite else tokens.secondaryText,
        animationSpec = tween(180),
        label = "sem_text",
    )

    val capsuleShape = RoundedCornerShape(14.dp)

    Box(
        modifier = modifier
            .testTag("semester_chip_${semester.number}")
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(capsuleShape)
            .then(
                if (isSelected) {
                    Modifier
                        .background(
                            Brush.linearGradient(listOf(tokens.primaryAccent, tokens.cyanAccent)),
                            capsuleShape,
                        )
                        .border(0.8.dp, IceWhite.copy(alpha = 0.35f), capsuleShape)
                } else {
                    Modifier
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = semester.label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp,
                letterSpacing = 0.sp,
            ),
            color = textColor,
            maxLines = 1,
        )
    }
}

// ============================================================================
// Reusable Empty State Card
// ============================================================================

@Composable
fun EmptyStateGlassCard(
    title: String,
    subtitle: String,
    onResetClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val shape = RoundedCornerShape(24.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(shape)
            .background(tokens.cardSurface)
            .border(1.dp, tokens.gradientBorderBrush, shape)
            .padding(horizontal = 24.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(tokens.primaryAccent.copy(alpha = 0.16f))
                .border(1.dp, tokens.cyanAccent.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.SearchOff,
                contentDescription = null,
                tint = tokens.cyanAccent,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = tokens.primaryText,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = tokens.secondaryText,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(18.dp))
        BouncyGlassSurface(
            onClick = onResetClick,
            shape = RoundedCornerShape(50),
            pressedScale = 0.95f,
            backgroundBrush = tokens.primaryGradientBrush,
            borderBrush = Brush.linearGradient(listOf(IceWhite.copy(alpha = 0.45f), Color.Transparent)),
            testTag = "empty_reset_filters_button",
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(
                text = stringResource(R.string.action_reset_filters),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = IceWhite,
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
            )
        }
    }
}

// ============================================================================
// Signature Floating Island Bottom Navigation Bar
// ============================================================================

@Composable
fun FloatingIslandNavBar(
    activeTab: HomeTab,
    onTabSelected: (HomeTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val tabs = HomeTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)
    val islandShape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = if (tokens.isDark) 24.dp else 18.dp,
                    shape = islandShape,
                    ambientColor = tokens.primaryAccent.copy(alpha = 0.35f),
                    spotColor = tokens.cyanAccent.copy(alpha = 0.30f),
                )
                .clip(islandShape)
                .background(tokens.islandSurface, islandShape)
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            tokens.primaryAccent.copy(alpha = 0.55f),
                            tokens.cyanAccent.copy(alpha = 0.50f),
                            tokens.amberAccent.copy(alpha = 0.28f),
                        ),
                    ),
                    shape = islandShape,
                )
                .padding(6.dp),
        ) {
            val tabWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
                label = "island_gliding_pill",
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.linearGradient(listOf(tokens.primaryAccent, tokens.cyanAccent)),
                    )
                    .border(
                        width = 0.8.dp,
                        color = IceWhite.copy(alpha = 0.36f),
                        shape = RoundedCornerShape(50),
                    ),
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == activeTab
                    IslandNavTabItem(
                        tab = tab,
                        isSelected = isSelected,
                        onClick = { onTabSelected(tab) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun IslandNavTabItem(
    tab: HomeTab,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tokens = GPBankaThemeTokens.colors
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.14f else 0.96f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "nav_icon_bounce",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) IceWhite else tokens.secondaryText,
        animationSpec = tween(200),
        label = "nav_tab_color",
    )

    val labelText = when (tab) {
        HomeTab.HOME -> stringResource(R.string.nav_home)
        HomeTab.NOTES -> stringResource(R.string.nav_notes)
        HomeTab.VIDEOS -> stringResource(R.string.nav_videos)
        HomeTab.NOTICES -> stringResource(R.string.nav_notices)
    }

    val iconVector = when (tab) {
        HomeTab.HOME -> if (isSelected) Icons.Rounded.Home else Icons.Outlined.Home
        HomeTab.NOTES -> Icons.AutoMirrored.Rounded.MenuBook
        HomeTab.VIDEOS -> if (isSelected) Icons.Rounded.PlayCircle else Icons.Outlined.PlayCircle
        HomeTab.NOTICES -> if (isSelected) Icons.Rounded.Campaign else Icons.Outlined.Campaign
    }

    Column(
        modifier = modifier
            .testTag("nav_tab_${tab.routeKey}")
            .clip(RoundedCornerShape(50))
            .clickable(
                role = Role.Tab,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = iconVector,
            contentDescription = labelText,
            tint = contentColor,
            modifier = Modifier
                .size(21.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                },
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = labelText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 10.sp,
                letterSpacing = 0.2.sp,
            ),
            color = contentColor,
            maxLines = 1,
        )
    }
}
