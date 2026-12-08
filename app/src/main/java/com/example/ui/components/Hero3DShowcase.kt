package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.model.ListingEntity
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.MetricStyleSmall
import com.example.ui.theme.SSTheme
import com.example.ui.theme.ShareSpaceTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class HeroObjectSpec(
    val id: String,
    val label: String,
    val subtitle: String,
    val imageKey: String,
    val fallbackRate: String,
    val categorySlug: String
)

private val HeroShareableObjects = listOf(
    HeroObjectSpec("dslr", "DSLR Camera", "24–70mm f/2.8 full-frame kit", "photo_dslr", "₹1,450 / day", "cameras"),
    HeroObjectSpec("laptop", "Laptop", "14-inch anodized workstation", "photo_laptop", "₹950 / day", "electronics"),
    HeroObjectSpec("drill", "Drill Machine", "18V brushless + 16-pc steel bits", "photo_drill", "₹120 / hr", "tools"),
    HeroObjectSpec("headphones", "Headphones", "Reference ANC studio audio", "photo_headphones", "₹320 / day", "electronics"),
    HeroObjectSpec("guitar", "Instrument", "Solid spruce & walnut acoustic", "photo_guitar", "₹280 / day", "music"),
    HeroObjectSpec("books", "Books", "Design & typography hardcover set", "vector_books", "Free share", "books"),
    HeroObjectSpec("sports", "Sports & Camp", "Racquets & all-weather shelter", "photo_tent", "₹420 / day", "travel")
)

/**
 * Interactive 3D-perspective hero showcase presenting all 7 core shareable objects
 * from the SHARESPACE marketplace brief.
 *
 * Features:
 * - Natural perspective & layered depth via hardware-accelerated graphicsLayer transforms
 * - Touch-drag parallax & carousel orbit with smooth spring damping
 * - Slow restrained ambient drift (disabled automatically when reducedMotion is true)
 * - Clean static 2D fallback toggle for accessibility and low-power devices
 */
@Composable
fun Hero3DShowcase(
    listings: List<ListingEntity>,
    reducedMotion: Boolean,
    staticFallback: Boolean,
    onToggleStatic: () -> Unit,
    onInspectObject: (listingId: Long?, categorySlug: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SSTheme.colors
    var selectedIdx by remember { mutableIntStateOf(0) }
    var dragTiltX by remember { mutableFloatStateOf(0f) }
    var dragTiltY by remember { mutableFloatStateOf(0f) }
    var dragAccumX by remember { mutableFloatStateOf(0f) }

    val smoothTiltX by animateFloatAsState(
        targetValue = if (reducedMotion || staticFallback) 0f else dragTiltX,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.72f),
        label = "tiltX"
    )
    val smoothTiltY by animateFloatAsState(
        targetValue = if (reducedMotion || staticFallback) 0f else dragTiltY,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.72f),
        label = "tiltY"
    )

    val ambientTransition = rememberInfiniteTransition(label = "hero_ambient")
    val ambientPhase by ambientTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val driftY = if (reducedMotion || staticFallback) 0f else sin(ambientPhase) * 3.5f
    val driftRot = if (reducedMotion || staticFallback) 0f else cos(ambientPhase) * 2.2f

    val activeSpec = HeroShareableObjects[selectedIdx]
    val matchedListing = remember(listings, activeSpec) {
        listings.firstOrNull { it.imageKey == activeSpec.imageKey }
    }
    val liveRate = matchedListing?.primaryPriceLabel() ?: activeSpec.fallbackRate
    val liveArea = matchedListing?.approxLocation ?: "Pune"
    val density = LocalDensity.current.density

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Architectural studio stage container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(292.dp)
                .clip(RoundedCornerShape(ShareSpaceTokens.RadiusLg))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF141B21), Color(0xFF0E1419), Color(0xFF1A232B))
                    )
                )
                .border(1.dp, Color(0xFF28343E), RoundedCornerShape(ShareSpaceTokens.RadiusLg))
                .pointerInput(staticFallback) {
                    if (staticFallback) return@pointerInput
                    detectDragGestures(
                        onDragEnd = {
                            if (dragAccumX > 65f) {
                                selectedIdx = (selectedIdx - 1 + HeroShareableObjects.size) % HeroShareableObjects.size
                            } else if (dragAccumX < -65f) {
                                selectedIdx = (selectedIdx + 1) % HeroShareableObjects.size
                            }
                            dragAccumX = 0f
                            dragTiltX = 0f
                            dragTiltY = 0f
                        },
                        onDragCancel = {
                            dragAccumX = 0f
                            dragTiltX = 0f
                            dragTiltY = 0f
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            dragAccumX += dragAmount.x
                            dragTiltY = (dragTiltY + dragAmount.x * 0.14f).coerceIn(-16f, 16f)
                            dragTiltX = (dragTiltX - dragAmount.y * 0.10f).coerceIn(-10f, 10f)
                        }
                    )
                }
        ) {
            // Subtle architectural perspective floor grid & warm key-light glow
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val horizonY = h * 0.64f

                // Soft studio softbox highlight behind focal object (not neon)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFF3EFE6).copy(alpha = 0.13f), Color.Transparent),
                        center = Offset(w * 0.5f + smoothTiltY * 2.5f, h * 0.42f),
                        radius = w * 0.48f
                    ),
                    radius = w * 0.48f,
                    center = Offset(w * 0.5f + smoothTiltY * 2.5f, h * 0.42f)
                )

                // Restrained emerald rim tint from lower right
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AccentEmerald.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(w * 0.80f, h * 0.78f),
                        radius = w * 0.40f
                    ),
                    radius = w * 0.40f,
                    center = Offset(w * 0.80f, h * 0.78f)
                )

                // Perspective plinth lines
                val lineColor = Color.White.copy(alpha = 0.055f)
                drawLine(lineColor, Offset(0f, horizonY), Offset(w, horizonY), 1.2f)
                val vanish = Offset(w * 0.5f - smoothTiltY * 3f, horizonY - h * 0.14f)
                for (i in -4..4) {
                    val bx = w * 0.5f + i * (w * 0.19f)
                    drawLine(lineColor, vanish, Offset(bx, h), 1f)
                }
                listOf(0.73f, 0.83f, 0.94f).forEach { frac ->
                    drawLine(lineColor, Offset(0f, h * frac), Offset(w, h * frac), 1f)
                }

                // Soft grounded contact shadow under center showcase plate
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Black.copy(alpha = 0.52f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.77f),
                        radius = w * 0.28f
                    ),
                    topLeft = Offset(w * 0.22f, h * 0.72f),
                    size = androidx.compose.ui.geometry.Size(w * 0.56f, h * 0.10f)
                )
            }

            if (staticFallback) {
                // Clean Static 2D Fallback Mode (accessible / zero-3D)
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 32.dp)
                        .width(228.dp)
                        .height(170.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                        .clickable { onInspectObject(matchedListing?.id, activeSpec.categorySlug) }
                ) {
                    ListingMedia(
                        imageKey = activeSpec.imageKey,
                        contentDescription = activeSpec.label,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                // Layered 3D Carousel Stage — back neighbors + midground wings + primary focal plate
                val count = HeroShareableObjects.size
                val slots = listOf(-2, 2, -1, 1, 0) // draw back-to-front

                slots.forEach { relOffset ->
                    val itemIndex = (selectedIdx + relOffset + count * 2) % count
                    val spec = HeroShareableObjects[itemIndex]
                    val isCenter = relOffset == 0
                    val absOff = kotlin.math.abs(relOffset)

                    val targetScale = when (absOff) {
                        0 -> 1f
                        1 -> 0.72f
                        else -> 0.52f
                    }
                    val targetX = when (relOffset) {
                        0 -> 0f
                        -1 -> -116f
                        1 -> 116f
                        -2 -> -178f
                        else -> 178f
                    }
                    val targetY = when (absOff) {
                        0 -> -18f + driftY
                        1 -> -8f - driftY * 0.6f
                        else -> 4f + driftY * 0.35f
                    }
                    val targetRotY = when (relOffset) {
                        0 -> smoothTiltY + driftRot
                        -1 -> 28f + smoothTiltY * 0.6f
                        1 -> -28f + smoothTiltY * 0.6f
                        -2 -> 42f + smoothTiltY * 0.3f
                        else -> -42f + smoothTiltY * 0.3f
                    }
                    val targetAlpha = when (absOff) {
                        0 -> 1f
                        1 -> 0.80f
                        else -> 0.38f
                    }

                    val animScale by animateFloatAsState(targetScale, spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.78f), label = "s$relOffset")
                    val animX by animateFloatAsState(targetX + smoothTiltY * (if (isCenter) 1.6f else if (absOff == 1) 0.9f else 0.4f), spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.78f), label = "x$relOffset")
                    val animAlpha by animateFloatAsState(targetAlpha, tween(260), label = "a$relOffset")

                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .zIndex((10 - absOff).toFloat())
                            .offset { IntOffset((animX * density).roundToInt(), (targetY * density).roundToInt()) }
                            .width(214.dp)
                            .height(160.dp)
                            .graphicsLayer {
                                scaleX = animScale
                                scaleY = animScale
                                rotationY = targetRotY
                                rotationX = if (isCenter) smoothTiltX + 2.5f else smoothTiltX * 0.5f + 4f
                                cameraDistance = 14f * density
                                alpha = animAlpha
                            }
                            .shadow(
                                elevation = if (isCenter) 18.dp else 6.dp,
                                shape = RoundedCornerShape(10.dp),
                                ambientColor = Color.Black,
                                spotColor = Color.Black
                            )
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = if (isCenter) 1.5.dp else 1.dp,
                                color = if (isCenter) Color.White.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                if (isCenter) {
                                    onInspectObject(matchedListing?.id, spec.categorySlug)
                                } else {
                                    selectedIdx = itemIndex
                                }
                            }
                    ) {
                        ListingMedia(
                            imageKey = spec.imageKey,
                            contentDescription = spec.label,
                            modifier = Modifier.fillMaxSize()
                        )
                        // Subtle architectural specular edge vignette
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = if (isCenter) 0.08f else 0f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = if (isCenter) 0.18f else 0.38f)
                                        )
                                    )
                                )
                        )
                    }
                }
            }

            // Top bar inside stage: quiet 3D / Static toggle
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF0E1419).copy(alpha = 0.78f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
                    .clickable(onClick = onToggleStatic)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = if (staticFallback) Icons.Rounded.ViewAgenda else Icons.Rounded.ViewInAr,
                    contentDescription = "Toggle 3D stage mode",
                    tint = Color(0xFFDDE3E7),
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = if (staticFallback) "Static view" else "Drag to tilt",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color(0xFFDDE3E7),
                    maxLines = 1
                )
            }

            // Bottom focused object bar (clean dark caption bar, clickable to inspect)
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xFF0C1217).copy(alpha = 0.88f))
                    .clickable { onInspectObject(matchedListing?.id, activeSpec.categorySlug) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = activeSpec.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFF3F2EE),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${activeSpec.subtitle} · $liveArea",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9EA8B2),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = liveRate,
                        style = MetricStyleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                        color = Color(0xFF6CD1BE),
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Rounded.ArrowOutward,
                        contentDescription = "View item",
                        tint = Color(0xFFF3F2EE),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Interactive 7-object selector rail (functional buttons, NOT static pills)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HeroShareableObjects.forEachIndexed { idx, spec ->
                val selected = idx == selectedIdx
                Surface(
                    onClick = { selectedIdx = idx },
                    color = if (selected) colors.inkPrimary else colors.surface,
                    border = BorderStroke(1.dp, if (selected) colors.inkPrimary else colors.borderSubtle),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = spec.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) colors.canvas else colors.inkSecondary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}
