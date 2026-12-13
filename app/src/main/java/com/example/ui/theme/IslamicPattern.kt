package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Liquid Glass emerald backdrop with subtle luminous refraction orbs and
 * drawWithCache-optimized Rub el Hizb geometric lattice for smooth 60fps scrolling.
 */
@Composable
fun IslamicGeometricBackground(
    modifier: Modifier = Modifier,
    patternAlpha: Float = 0.055f,
    content: @Composable BoxScope.() -> Unit
) {
    val bgTop = MaterialTheme.colorScheme.background
    val bgBottom = MaterialTheme.colorScheme.surface
    val goldLine = LuxuryGold.copy(alpha = patternAlpha)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(bgTop, bgBottom, bgTop)
                )
            )
    ) {
        // Soft ambient Liquid Glass refraction orbs behind the UI
        val orbModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(56.dp)
        } else {
            Modifier
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(orbModifier)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 64.dp, y = (-40).dp)
                    .size(260.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(GlassAmbientOrbGold, Color.Transparent)
                        ),
                        CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-72).dp, y = 48.dp)
                    .size(280.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(GlassAmbientOrbEmerald, Color.Transparent)
                        ),
                        CircleShape
                    )
            )
        }

        // Pre-cached geometric lattice (computed only when viewport dimensions change)
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val cellSize = 72.dp.toPx()
                    val strokePx = 1.dp.toPx()
                    val innerStrokePx = 0.75.dp.toPx()
                    val cols = (size.width / cellSize).toInt() + 2
                    val rows = (size.height / cellSize).toInt() + 2
                    val r = cellSize * 0.36f
                    val masterPath = Path()
                    val centers = ArrayList<Offset>(cols * rows)

                    for (row in 0..rows) {
                        for (col in 0..cols) {
                            val cx = col * cellSize + if (row % 2 == 1) cellSize / 2f else 0f
                            val cy = row * cellSize
                            centers.add(Offset(cx, cy))

                            for (i in 0 until 4) {
                                val a1 = Math.toRadians(i * 90.0)
                                val x1 = cx + (r * cos(a1)).toFloat()
                                val y1 = cy + (r * sin(a1)).toFloat()
                                if (i == 0) masterPath.moveTo(x1, y1) else masterPath.lineTo(x1, y1)
                            }
                            masterPath.close()

                            for (i in 0 until 4) {
                                val a2 = Math.toRadians(i * 90.0 + 45.0)
                                val x2 = cx + (r * cos(a2)).toFloat()
                                val y2 = cy + (r * sin(a2)).toFloat()
                                if (i == 0) masterPath.moveTo(x2, y2) else masterPath.lineTo(x2, y2)
                            }
                            masterPath.close()
                        }
                    }

                    onDrawBehind {
                        drawPath(masterPath, color = goldLine, style = Stroke(width = strokePx))
                        val centerRadius = r * 0.21f
                        for (i in centers.indices) {
                            drawCircle(
                                color = goldLine,
                                radius = centerRadius,
                                center = centers[i],
                                style = Stroke(width = innerStrokePx)
                            )
                        }
                    }
                }
        )
        content()
    }
}

/**
 * Apple-inspired Liquid Glass card preserving the deep emerald & luxury gold aesthetic:
 * translucent frosted fill, top-left luminous specular rim gradient, subtle inner top highlight,
 * and soft ambient shadow.
 */
@Composable
fun LuxuryIslamicCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    containerColor: Color = GlassSurfaceTranslucent,
    borderColor: Color = LuxuryGold.copy(alpha = 0.32f),
    elevation: Dp = 8.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val effectiveFillTop = if (containerColor == MaterialTheme.colorScheme.surface) {
        GlassSurfaceTranslucent
    } else {
        containerColor.copy(alpha = containerColor.alpha.coerceAtMost(0.86f))
    }
    val effectiveFillBottom = effectiveFillTop.copy(alpha = (effectiveFillTop.alpha - 0.10f).coerceAtLeast(0.55f))

    val specularBorder = Brush.linearGradient(
        colors = listOf(
            GlassSpecularWhite.copy(alpha = 0.42f),
            borderColor,
            GlassRimBottom
        )
    )

    Surface(
        modifier = modifier.shadow(
            elevation = elevation,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.48f),
            spotColor = LuxuryGold.copy(alpha = 0.18f)
        ),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, specularBorder)
    ) {
        Box(
            modifier = Modifier.background(
                Brush.verticalGradient(
                    colors = listOf(effectiveFillTop, effectiveFillBottom)
                )
            )
        ) {
            // Subtle inner glass top specular reflection line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .align(Alignment.TopCenter)
                    .padding(horizontal = cornerRadius)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                GlassSpecularWhite.copy(alpha = 0.5f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Column(content = content)
        }
    }
}

/**
 * Floating translucent Liquid Glass segmented pill bar used for sub-navigation tabs.
 */
@Composable
fun LiquidGlassTabBar(
    tabs: List<Triple<String, String, () -> Unit>>, // (label, testTag, onClick)
    selectedIndex: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(24.dp),
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = LuxuryGold.copy(alpha = 0.22f)
            ),
        shape = RoundedCornerShape(24.dp),
        color = GlassFloatingNavBg,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    GlassSpecularWhite.copy(alpha = 0.35f),
                    LuxuryGold.copy(alpha = 0.35f),
                    GlassRimBottom
                )
            )
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEachIndexed { index, (label, tag, onClick) ->
                val isSelected = selectedIndex == index
                val pillColor by animateColorAsState(
                    targetValue = if (isSelected) LuxuryGold else Color.Transparent,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "glass_tab_bg_$index"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) EmeraldMainBg else SoftCream,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "glass_tab_text_$index"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 42.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(pillColor)
                        .then(
                            if (isSelected) {
                                Modifier.border(
                                    0.8.dp,
                                    LuxuryGoldSoft.copy(alpha = 0.7f),
                                    RoundedCornerShape(19.dp)
                                )
                            } else Modifier
                        )
                        .clickable(onClick = onClick)
                        .padding(horizontal = 6.dp, vertical = 8.dp)
                        .testTag(tag),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = textColor
                        ),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
