package com.example.ui.components

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ListingEntity
import com.example.data.model.SharingType
import com.example.data.model.UserEntity
import com.example.data.model.estimateTravelMinutes
import com.example.data.model.haversineKm
import com.example.ui.theme.AccentEmerald
import com.example.ui.theme.DisplaySerifFamily
import com.example.ui.theme.MetricStyleSmall
import com.example.ui.theme.PriceStyleMedium
import com.example.ui.theme.SSTheme
import com.example.ui.theme.ShareSpaceTokens
import com.example.ui.theme.StageBrass
import com.example.ui.theme.StageOlive
import com.example.ui.theme.StageSlate
import com.example.ui.theme.StageStone
import com.example.ui.theme.StageWalnut
import com.example.ui.theme.StageWarmGrey
import com.example.ui.viewmodel.AppRoute

// ── Official Brand Emblem ───────────────────────────────────────────────────────────────────────

@Composable
fun ShareSpaceLogoMark(
    size: Dp = 28.dp,
    cornerRadius: Dp = 7.dp,
    modifier: Modifier = Modifier
) {
    val colors = SSTheme.colors
    Image(
        painter = painterResource(id = R.drawable.sharespace_brand_logo_1796707155461),
        contentDescription = "SHARESPACE logo",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF10151A))
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(cornerRadius))
    )
}

// ── Studio Media Resolver (6 generated high-res photos + 6 bespoke Canvas product renders + gallery URI) ─

@DrawableRes
fun resolveStudioDrawable(imageKey: String): Int? = when (imageKey) {
    "photo_dslr" -> R.drawable.listing_dslr_camera_1796700147286
    "photo_laptop" -> R.drawable.listing_laptop_pro_1796700149837
    "photo_drill" -> R.drawable.listing_cordless_drill_1796700149743
    "photo_headphones" -> R.drawable.listing_headphones_1796700150507
    "photo_guitar" -> R.drawable.listing_acoustic_guitar_1796700151215
    "photo_tent" -> R.drawable.listing_camping_tent_1796700152601
    else -> null
}

val StudioMediaPresets = listOf(
    "photo_dslr" to "DSLR Camera",
    "photo_laptop" to "Slate Laptop",
    "photo_drill" to "Cordless Drill",
    "photo_headphones" to "Studio Headphones",
    "photo_guitar" to "Acoustic Guitar",
    "photo_tent" to "Dome Tent",
    "vector_books" to "Book Bundle",
    "vector_projector" to "LED Projector",
    "vector_bicycle" to "Hybrid Bicycle",
    "vector_espresso" to "Espresso Press",
    "vector_sports" to "Badminton Set",
    "vector_furniture" to "Oak Table"
)

@Composable
fun ListingMedia(
    imageKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val drawableRes = resolveStudioDrawable(imageKey)
    Box(modifier = modifier.background(StageStone)) {
        when {
            drawableRes != null -> {
                Image(
                    painter = painterResource(id = drawableRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            imageKey.startsWith("content://") || imageKey.startsWith("file://") -> {
                AsyncImage(
                    model = Uri.parse(imageKey),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                StudioVectorProductArt(key = imageKey, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

/**
 * Architectural daylight studio vector product renders for listings beyond the 6 photo slots.
 * Uses soft stone gradients, grounded contact shadows, and restrained physical material palettes.
 */
@Composable
fun StudioVectorProductArt(key: String, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Travertine studio backdrop & horizon table line
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFECE9E2), Color(0xFFE3DFD6), Color(0xFFDAD5CA))
            )
        )
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFD5D0C5), Color(0xFFC8C2B6))
            ),
            topLeft = Offset(0f, h * 0.68f),
            size = Size(w, h * 0.32f)
        )
        // Subtle directional window beam
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                start = Offset(0f, 0f),
                end = Offset(w * 0.65f, h * 0.85f)
            )
        )

        // Contact shadow helper
        fun shadow(cx: Float, cy: Float, rx: Float, ry: Float, alpha: Float = 0.22f) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF1A1E22).copy(alpha = alpha), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = rx
                ),
                topLeft = Offset(cx - rx, cy - ry),
                size = Size(rx * 2, ry * 2)
            )
        }

        when (key) {
            "vector_books" -> {
                shadow(w * 0.50f, h * 0.74f, w * 0.32f, h * 0.06f)
                val colors = listOf(StageSlate, AccentEmerald, StageWalnut, Color(0xFF8C857B))
                val widths = listOf(0.54f, 0.50f, 0.46f, 0.41f)
                val bh = h * 0.105f
                colors.forEachIndexed { idx, col ->
                    val bw = w * widths[idx]
                    val left = w * 0.5f - bw * 0.5f + (idx - 1.5f) * w * 0.015f
                    val top = h * 0.63f - idx * (bh + h * 0.008f)
                    drawRoundRect(col, Offset(left, top), Size(bw, bh), CornerRadius(6f, 6f))
                    // Paper edge inset
                    drawRoundRect(
                        Color(0xFFF5F3EC),
                        Offset(left + bw * 0.08f, top + bh * 0.18f),
                        Size(bw * 0.86f, bh * 0.64f),
                        CornerRadius(3f, 3f)
                    )
                    // Spine band
                    drawRect(col, Offset(left, top), Size(bw * 0.16f, bh))
                    drawLine(
                        StageBrass.copy(alpha = 0.75f),
                        Offset(left + bw * 0.04f, top + bh * 0.32f),
                        Offset(left + bw * 0.12f, top + bh * 0.32f),
                        strokeWidth = 3f
                    )
                }
            }
            "vector_projector" -> {
                shadow(w * 0.50f, h * 0.74f, w * 0.30f, h * 0.06f)
                val bw = w * 0.48f
                val bh = h * 0.28f
                val left = w * 0.26f
                val top = h * 0.44f
                // Soft projector light cone
                val cone = Path().apply {
                    moveTo(left + bw * 0.25f, top + bh * 0.48f)
                    lineTo(0f, h * 0.22f)
                    lineTo(0f, h * 0.78f)
                    close()
                }
                drawPath(
                    cone,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.24f)),
                        startX = 0f,
                        endX = left + bw * 0.25f
                    )
                )
                // Main aluminum body
                drawRoundRect(StageSlate, Offset(left, top), Size(bw, bh), CornerRadius(18f, 18f))
                drawRoundRect(Color(0xFF28343E), Offset(left, top), Size(bw, bh * 0.22f), CornerRadius(14f, 14f))
                // Speaker grille lines
                for (i in 0..5) {
                    val x = left + bw * (0.56f + i * 0.06f)
                    drawLine(Color(0xFF475561), Offset(x, top + bh * 0.34f), Offset(x, top + bh * 0.76f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                }
                // Optical glass lens barrel
                val lx = left + bw * 0.27f
                val ly = top + bh * 0.54f
                drawCircle(Color(0xFF0A0F14), radius = bh * 0.34f, center = Offset(lx, ly))
                drawCircle(StageBrass, radius = bh * 0.29f, center = Offset(lx, ly), style = Stroke(3.5f))
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF2C6B73), Color(0xFF0D1D24)), Offset(lx - 8f, ly - 8f), bh * 0.25f),
                    radius = bh * 0.24f,
                    center = Offset(lx, ly)
                )
                drawCircle(Color.White.copy(alpha = 0.55f), radius = bh * 0.06f, center = Offset(lx - bh * 0.08f, ly - bh * 0.08f))
            }
            "vector_bicycle" -> {
                shadow(w * 0.50f, h * 0.76f, w * 0.36f, h * 0.045f)
                val wy = h * 0.60f
                val r = h * 0.165f
                val lx = w * 0.31f
                val rx = w * 0.69f
                // Wheels
                listOf(lx, rx).forEach { cx ->
                    drawCircle(StageSlate, r, Offset(cx, wy), style = Stroke(8f))
                    drawCircle(Color(0xFF9EA5AB), r * 0.86f, Offset(cx, wy), style = Stroke(2.5f))
                    for (a in 0 until 8) {
                        val rad = Math.toRadians(a * 45.0)
                        drawLine(
                            Color(0xFF8A9197).copy(alpha = 0.65f),
                            Offset(cx, wy),
                            Offset(cx + (kotlin.math.cos(rad) * r * 0.86).toFloat(), wy + (kotlin.math.sin(rad) * r * 0.86).toFloat()),
                            strokeWidth = 1.5f
                        )
                    }
                    drawCircle(StageSlate, 6f, Offset(cx, wy))
                }
                // Emerald-teal frame geometry
                val bb = Offset(w * 0.47f, wy + r * 0.08f)
                val seatTop = Offset(w * 0.42f, wy - r * 1.12f)
                val headTop = Offset(w * 0.62f, wy - r * 1.12f)
                val rearHub = Offset(lx, wy)
                val frontHub = Offset(rx, wy)
                val stroke = 7.5f
                drawLine(AccentEmerald, rearHub, bb, stroke, StrokeCap.Round)
                drawLine(AccentEmerald, rearHub, seatTop, stroke * 0.85f, StrokeCap.Round)
                drawLine(AccentEmerald, bb, seatTop, stroke, StrokeCap.Round)
                drawLine(AccentEmerald, bb, headTop, stroke, StrokeCap.Round)
                drawLine(AccentEmerald, seatTop, headTop, stroke * 0.9f, StrokeCap.Round)
                drawLine(StageSlate, headTop, frontHub, stroke * 0.9f, StrokeCap.Round)
                // Saddle & handlebar
                drawLine(StageWalnut, Offset(seatTop.x - 24f, seatTop.y - 16f), Offset(seatTop.x + 22f, seatTop.y - 16f), 9f, StrokeCap.Round)
                drawLine(StageSlate, seatTop, Offset(seatTop.x, seatTop.y - 16f), 5f)
                drawLine(StageSlate, headTop, Offset(headTop.x + 26f, headTop.y - 20f), 6f, StrokeCap.Round)
                drawCircle(StageSlate, 14f, bb, style = Stroke(4f))
            }
            "vector_espresso" -> {
                shadow(w * 0.50f, h * 0.74f, w * 0.24f, h * 0.05f)
                // Base plate
                drawRoundRect(StageSlate, Offset(w * 0.34f, h * 0.67f), Size(w * 0.32f, h * 0.055f), CornerRadius(10f, 10f))
                // Vertical post & arch
                drawRoundRect(Color(0xFF28323B), Offset(w * 0.56f, h * 0.34f), Size(w * 0.05f, h * 0.34f), CornerRadius(8f, 8f))
                drawRoundRect(Color(0xFF28323B), Offset(w * 0.40f, h * 0.34f), Size(w * 0.21f, h * 0.055f), CornerRadius(8f, 8f))
                // Lever handle with walnut grip
                drawLine(Color(0xFFA2A9AF), Offset(w * 0.44f, h * 0.35f), Offset(w * 0.27f, h * 0.21f), 7f, StrokeCap.Round)
                drawLine(StageWalnut, Offset(w * 0.32f, h * 0.25f), Offset(w * 0.24f, h * 0.19f), 14f, StrokeCap.Round)
                // Brew chamber & brass gauge
                drawRoundRect(Color(0xFFBDC3C7), Offset(w * 0.405f, h * 0.39f), Size(w * 0.095f, h * 0.13f), CornerRadius(6f, 6f))
                drawCircle(StageBrass, 14f, Offset(w * 0.452f, h * 0.33f))
                drawCircle(Color(0xFFF5F3EC), 9f, Offset(w * 0.452f, h * 0.33f))
                // Ceramic espresso cup
                drawRoundRect(Color(0xFFF8F6F1), Offset(w * 0.415f, h * 0.58f), Size(w * 0.075f, h * 0.09f), CornerRadius(8f, 8f))
                drawLine(StageWalnut, Offset(w * 0.452f, h * 0.52f), Offset(w * 0.452f, h * 0.58f), 3.5f)
                // Companion hand grinder
                drawRoundRect(Color(0xFF424B54), Offset(w * 0.66f, h * 0.49f), Size(w * 0.075f, h * 0.19f), CornerRadius(10f, 10f))
                drawRoundRect(StageWalnut, Offset(w * 0.66f, h * 0.54f), Size(w * 0.075f, h * 0.08f), CornerRadius(2f, 2f))
            }
            "vector_sports" -> {
                shadow(w * 0.50f, h * 0.75f, w * 0.32f, h * 0.05f)
                // Two crossed graphite racquets
                fun drawRacquet(headCx: Float, headCy: Float, gripX: Float, gripY: Float, frameColor: Color) {
                    drawLine(StageSlate, Offset(headCx, headCy + h * 0.14f), Offset(gripX, gripY), 6f, StrokeCap.Round)
                    drawLine(StageWalnut, Offset((headCx + gripX * 2f) / 3f, (headCy + h * 0.14f + gripY * 2f) / 3f), Offset(gripX, gripY), 12f, StrokeCap.Round)
                    drawOval(
                        frameColor,
                        Offset(headCx - w * 0.105f, headCy - h * 0.17f),
                        Size(w * 0.21f, h * 0.34f),
                        style = Stroke(7.5f)
                    )
                    // Minimal string mesh
                    for (i in -2..2) {
                        drawLine(
                            Color.White.copy(alpha = 0.65f),
                            Offset(headCx + i * w * 0.032f, headCy - h * 0.14f),
                            Offset(headCx + i * w * 0.032f, headCy + h * 0.14f),
                            1.5f
                        )
                    }
                    for (j in -3..3) {
                        drawLine(
                            Color.White.copy(alpha = 0.65f),
                            Offset(headCx - w * 0.085f, headCy + j * h * 0.038f),
                            Offset(headCx + w * 0.085f, headCy + j * h * 0.038f),
                            1.5f
                        )
                    }
                }
                drawRacquet(w * 0.42f, h * 0.37f, w * 0.58f, h * 0.72f, StageSlate)
                drawRacquet(w * 0.58f, h * 0.38f, w * 0.42f, h * 0.72f, AccentEmerald)
                // Shuttlecock accent
                drawCircle(Color(0xFFF7F6F3), 10f, Offset(w * 0.74f, h * 0.68f))
                drawCircle(StageOlive, 4f, Offset(w * 0.74f, h * 0.68f))
            }
            else -> {
                // Architectural oak folding table / furniture
                shadow(w * 0.50f, h * 0.75f, w * 0.35f, h * 0.045f)
                val topY = h * 0.43f
                // Powder-coated charcoal steel folding legs
                drawLine(StageSlate, Offset(w * 0.26f, topY + 14f), Offset(w * 0.22f, h * 0.74f), 7f, StrokeCap.Round)
                drawLine(StageSlate, Offset(w * 0.74f, topY + 14f), Offset(w * 0.78f, h * 0.74f), 7f, StrokeCap.Round)
                drawLine(StageSlate.copy(alpha = 0.65f), Offset(w * 0.31f, topY + 14f), Offset(w * 0.28f, h * 0.70f), 5.5f, StrokeCap.Round)
                drawLine(StageSlate.copy(alpha = 0.65f), Offset(w * 0.69f, topY + 14f), Offset(w * 0.72f, h * 0.70f), 5.5f, StrokeCap.Round)
                drawLine(StageSlate, Offset(w * 0.24f, h * 0.58f), Offset(w * 0.76f, h * 0.58f), 4f)
                // Perspective solid oak top
                val slab = Path().apply {
                    moveTo(w * 0.21f, topY)
                    lineTo(w * 0.79f, topY)
                    lineTo(w * 0.84f, topY + h * 0.08f)
                    lineTo(w * 0.16f, topY + h * 0.08f)
                    close()
                }
                drawPath(slab, Color(0xFFC4A882))
                drawRect(Color(0xFF9E815D), Offset(w * 0.16f, topY + h * 0.08f), Size(w * 0.68f, h * 0.032f))
                // Small ceramic vessel accent
                drawRoundRect(StageOlive, Offset(w * 0.46f, topY - h * 0.09f), Size(w * 0.08f, h * 0.11f), CornerRadius(12f, 12f))
            }
        }
    }
}

// ── Clean Editorial Listing Card (Zero Pill Sandwich, Unboxed Metadata with ·) ──────────────────

@Composable
fun ListingCard(
    listing: ListingEntity,
    owner: UserEntity?,
    categoryName: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val colors = SSTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = tween(140),
        label = "card_press"
    )

    Surface(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(ShareSpaceTokens.RadiusMd))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.borderSubtle),
        shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(4f / 3f)
            ) {
                ListingMedia(
                    imageKey = listing.imageKey,
                    contentDescription = listing.itemName,
                    modifier = Modifier.fillMaxSize()
                )
                // Single minimal bookmark affordance (44dp touch target)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10151A).copy(alpha = 0.52f))
                        .clickable(onClick = onToggleFavorite),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (isFavorite) "Remove favorite" else "Save favorite",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(if (compact) 11.dp else 14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Unboxed single-line kicker metadata (NO pills!)
                Text(
                    text = "$categoryName · ${if (listing.sharingType == SharingType.FREE.name) "Free share" else "Rental"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (listing.sharingType == SharingType.FREE.name) colors.accent else colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = listing.itemName,
                    style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                    color = colors.inkPrimary,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = listing.approxLocation,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height(2.dp))
                HorizontalDivider(color = colors.borderSubtle)
                Spacer(Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = listing.primaryPriceLabel(),
                        style = PriceStyleMedium,
                        color = if (listing.sharingType == SharingType.FREE.name) colors.accent else colors.inkPrimary,
                        maxLines = 1
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (owner != null && owner.rating > 0) {
                            Icon(Icons.Rounded.Star, contentDescription = null, tint = StageBrass, modifier = Modifier.size(13.dp))
                            Text(
                                text = String.format("%.1f", owner.rating),
                                style = MetricStyleSmall,
                                color = colors.inkSecondary
                            )
                        } else {
                            Text(
                                text = if (listing.isAvailableNow) "Available" else "Booked",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (listing.isAvailableNow) colors.success else colors.inkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

// ── Top Bar & Thumb-Zone Bottom Navigation Bar ──────────────────────────────────────────────────

@Composable
fun ShareSpaceTopBar(
    title: String? = null,
    isBrandHome: Boolean = false,
    showBack: Boolean = false,
    onBack: () -> Unit = {},
    unreadNotifications: Int = 0,
    onOpenNotifications: (() -> Unit)? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = SSTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.canvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = if (showBack) 8.dp else ShareSpaceTokens.PagePadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (showBack) {
                    IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = colors.inkPrimary)
                    }
                }
                if (isBrandHome) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ShareSpaceLogoMark(size = 28.dp)
                        Text(
                            text = "SHARESPACE",
                            style = MaterialTheme.typography.titleLarge.copy(
                                letterSpacing = 1.6.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else if (title != null) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.inkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onOpenNotifications != null) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenNotifications),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", tint = colors.inkPrimary, modifier = Modifier.size(21.dp))
                        if (unreadNotifications > 0) {
                            Text(
                                text = if (unreadNotifications > 9) "9+" else unreadNotifications.toString(),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 7.dp, end = 6.dp)
                                    .background(colors.accent, CircleShape)
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                if (actionLabel != null && onAction != null) {
                    Surface(
                        onClick = onAction,
                        color = colors.inkPrimary,
                        shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm)
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.canvas,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = colors.borderSubtle)
    }
}

@Composable
fun ShareSpaceBottomBar(
    currentRoute: AppRoute,
    unreadBookingsOrMessages: Int,
    onNavigate: (AppRoute) -> Unit
) {
    val colors = SSTheme.colors
    data class TabSpec(val label: String, val selected: Boolean, val icon: ImageVector, val activeIcon: ImageVector, val route: AppRoute, val badge: Int = 0)

    val tabs = listOf(
        TabSpec("Home", currentRoute is AppRoute.Home, Icons.Outlined.Home, Icons.Rounded.Home, AppRoute.Home),
        TabSpec("Discover", currentRoute is AppRoute.Discover || currentRoute is AppRoute.Categories, Icons.Outlined.Explore, Icons.Rounded.Explore, AppRoute.Discover()),
        TabSpec("List", currentRoute is AppRoute.ListingForm, Icons.Outlined.AddBox, Icons.Outlined.AddBox, AppRoute.ListingForm()),
        TabSpec("Bookings", currentRoute is AppRoute.Bookings || currentRoute is AppRoute.BookingDetail || currentRoute is AppRoute.Negotiation, Icons.Outlined.CalendarToday, Icons.Rounded.CalendarToday, AppRoute.Bookings(), unreadBookingsOrMessages),
        TabSpec("Profile", currentRoute is AppRoute.Dashboard || currentRoute is AppRoute.Profile || currentRoute is AppRoute.Settings || currentRoute is AppRoute.MyListings || currentRoute is AppRoute.Favorites, Icons.Outlined.Person, Icons.Rounded.Person, AppRoute.Dashboard)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
    ) {
        HorizontalDivider(color = colors.borderSubtle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val tint = if (tab.selected) colors.accent else colors.inkMuted
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp)
                        .clickable { onNavigate(tab.route) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box {
                            Icon(
                                imageVector = if (tab.selected) tab.activeIcon else tab.icon,
                                contentDescription = tab.label,
                                tint = tint,
                                modifier = Modifier.size(21.dp)
                            )
                            if (tab.badge > 0) {
                                Text(
                                    text = if (tab.badge > 9) "9+" else tab.badge.toString(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .background(colors.accent, CircleShape)
                                        .padding(horizontal = 3.dp)
                                )
                            }
                        }
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = if (tab.selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = tint,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

// ── Reusable Primitives (Clean Editorial Hierarchy, No Candy Pills) ─────────────────────────────

@Composable
fun SectionHeading(
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    useSerif: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = SSTheme.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = if (useSerif) {
                    MaterialTheme.typography.displayMedium.copy(fontFamily = DisplaySerifFamily)
                } else {
                    MaterialTheme.typography.headlineMedium
                },
                color = colors.inkPrimary
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.inkMuted
                )
            }
        }
        if (actionText != null && onAction != null) {
            Text(
                text = actionText,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.accent,
                maxLines = 1,
                modifier = Modifier
                    .clickable(onClick = onAction)
                    .padding(start = 12.dp, top = 6.dp, bottom = 2.dp)
            )
        }
    }
}

enum class StatusTone { NEUTRAL, SUCCESS, WARNING, DANGER, INFO }

/** Accessible inline status text paired with an explicit icon (never hue-only, never a pill bubble). */
@Composable
fun InlineStatusText(
    label: String,
    tone: StatusTone,
    modifier: Modifier = Modifier
) {
    val colors = SSTheme.colors
    val (tint, icon) = when (tone) {
        StatusTone.SUCCESS -> colors.success to Icons.Rounded.CheckCircle
        StatusTone.WARNING -> colors.warning to Icons.Rounded.Schedule
        StatusTone.DANGER -> colors.danger to Icons.Rounded.ErrorOutline
        StatusTone.INFO -> colors.info to Icons.Rounded.Info
        StatusTone.NEUTRAL -> colors.inkMuted to Icons.Rounded.Info
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    useAccent: Boolean = false
) {
    val colors = SSTheme.colors
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (useAccent) colors.accent else colors.inkPrimary,
            contentColor = if (useAccent) colors.onAccent else colors.canvas,
            disabledContainerColor = colors.surfaceMuted,
            disabledContentColor = colors.inkMuted
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val colors = SSTheme.colors
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(48.dp),
        shape = RoundedCornerShape(ShareSpaceTokens.RadiusSm),
        border = BorderStroke(1.dp, colors.border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.inkPrimary),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SSTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceSubtle, RoundedCornerShape(ShareSpaceTokens.RadiusSm))
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(ShareSpaceTokens.RadiusSm))
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val active = idx == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (active) colors.surface else Color.Transparent)
                    .clickable { onSelect(idx) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = if (active) colors.inkPrimary else colors.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateBlock(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = SSTheme.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(ShareSpaceTokens.RadiusMd),
        border = BorderStroke(1.dp, colors.borderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = colors.inkPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.inkMuted)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(8.dp))
                SecondaryButton(text = actionLabel, onClick = onAction)
            }
        }
    }
}

// ── Neighborhood Coordinate Map Visualization (Privacy Radius vs Exact Handover Route) ──────────

@Composable
fun NeighborhoodMapCanvas(
    approxLabel: String,
    exactAddress: String?,
    itemLat: Double,
    itemLng: Double,
    peerLat: Double? = null,
    peerLng: Double? = null,
    revealExact: Boolean = false,
    height: Dp = 156.dp,
    modifier: Modifier = Modifier
) {
    val colors = SSTheme.colors
    val distanceKm = if (peerLat != null && peerLng != null) haversineKm(itemLat, itemLng, peerLat, peerLng) else null
    val etaMin = distanceKm?.let { estimateTravelMinutes(it) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(ShareSpaceTokens.RadiusMd))
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(ShareSpaceTokens.RadiusMd))
            .background(colors.surface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bg = if (colors.isDark) Color(0xFF172027) else Color(0xFFECEAE3)
                val grid = if (colors.isDark) Color(0xFF23303A) else Color(0xFFDCD8CE)
                val road = if (colors.isDark) Color(0xFF2D3C48) else Color(0xFFFFFFFF)
                drawRect(bg)

                // Architectural street grid
                val stepX = size.width / 8f
                val stepY = size.height / 5f
                for (i in 1..7) {
                    drawLine(grid, Offset(stepX * i, 0f), Offset(stepX * i, size.height), 1.5f)
                }
                for (j in 1..4) {
                    drawLine(grid, Offset(0f, stepY * j), Offset(size.width, stepY * j), 1.5f)
                }
                // Primary arterial roads
                drawLine(road, Offset(0f, size.height * 0.62f), Offset(size.width, size.height * 0.34f), 8f)
                drawLine(road, Offset(size.width * 0.28f, 0f), Offset(size.width * 0.44f, size.height), 7f)
                drawLine(road, Offset(size.width * 0.72f, 0f), Offset(size.width * 0.64f, size.height), 5f)

                // Park block subtle tint
                drawRoundRect(
                    color = AccentEmerald.copy(alpha = 0.11f),
                    topLeft = Offset(size.width * 0.08f, size.height * 0.14f),
                    size = Size(size.width * 0.17f, size.height * 0.34f),
                    cornerRadius = CornerRadius(8f, 8f)
                )

                val center = Offset(size.width * if (revealExact && peerLat != null) 0.34f else 0.52f, size.height * 0.50f)

                if (!revealExact) {
                    // Approximate privacy zone (~600m radius)
                    drawCircle(AccentEmerald.copy(alpha = 0.16f), radius = size.minDimension * 0.32f, center = center)
                    drawCircle(
                        AccentEmerald.copy(alpha = 0.7f),
                        radius = size.minDimension * 0.32f,
                        center = center,
                        style = Stroke(width = 2.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
                    )
                    drawCircle(AccentEmerald, radius = 7f, center = center)
                } else {
                    // Exact pickup pin & optional peer/return route line
                    if (peerLat != null && peerLng != null) {
                        val dest = Offset(size.width * 0.72f, size.height * 0.40f)
                        drawLine(
                            AccentEmerald,
                            center,
                            dest,
                            strokeWidth = 3.5f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                        )
                        drawCircle(Color(0xFF10151A), radius = 10f, center = dest)
                        drawCircle(Color.White, radius = 4f, center = dest)
                    }
                    drawCircle(AccentEmerald.copy(alpha = 0.22f), radius = 20f, center = center)
                    drawCircle(AccentEmerald, radius = 9f, center = center)
                    drawCircle(Color.White, radius = 3.5f, center = center)
                }
            }

            // Quiet bottom-left coordinate readout
            Text(
                text = if (revealExact) {
                    String.format("%.4f° N, %.4f° E", itemLat, itemLng)
                } else {
                    "Approximate zone · ~600m privacy radius"
                },
                style = MetricStyleSmall.copy(fontSize = 10.sp),
                color = colors.inkPrimary,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
                    .background(colors.surface.copy(alpha = 0.90f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = if (revealExact && !exactAddress.isNullOrBlank()) exactAddress else approxLabel,
                style = MaterialTheme.typography.titleSmall,
                color = colors.inkPrimary
            )
            Text(
                text = when {
                    revealExact && distanceKm != null -> "Exact handover unlocked · Est. $distanceKm km (~$etaMin min city travel)"
                    revealExact -> "Exact handover address visible only to booking participants."
                    else -> "Exact street address is shared privately after both parties confirm the booking."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkMuted
            )
        }
    }
}

// ── Clean Compose Canvas Analytics Charts (Admin Control Center) ────────────────────────────────

data class ChartDatum(val label: String, val value: Float, val valueText: String, val color: Color? = null)

@Composable
fun HorizontalBarChart(
    items: List<ChartDatum>,
    modifier: Modifier = Modifier
) {
    val colors = SSTheme.colors
    val maxVal = (items.maxOfOrNull { it.value } ?: 1f).coerceAtLeast(1f)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEach { datum ->
            val ratio = (datum.value / maxVal).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        datum.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(datum.valueText, style = MetricStyleSmall, color = colors.inkPrimary)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.surfaceSubtle)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio.coerceAtLeast(if (datum.value > 0f) 0.04f else 0f))
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(datum.color ?: colors.accent)
                    )
                }
            }
        }
    }
}

@Composable
fun DonutSplitChart(
    segments: List<ChartDatum>,
    centerLabel: String,
    centerValue: String,
    modifier: Modifier = Modifier
) {
    val colors = SSTheme.colors
    val total = segments.sumOf { it.value.toDouble() }.toFloat().coerceAtLeast(1f)
    val palette = listOf(colors.accent, colors.inkPrimary, StageBrass, colors.info, colors.warning)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Box(modifier = Modifier.size(112.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                var startAngle = -90f
                val stroke = 20.dp.toPx()
                val inset = stroke / 2f
                segments.forEachIndexed { idx, seg ->
                    val sweep = (seg.value / total) * 360f
                    if (sweep > 0f) {
                        drawArc(
                            color = seg.color ?: palette[idx % palette.size],
                            startAngle = startAngle,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - stroke, size.height - stroke),
                            style = Stroke(width = stroke, cap = StrokeCap.Butt)
                        )
                        startAngle += sweep
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(centerValue, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = colors.inkPrimary)
                Text(centerLabel, style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            segments.forEachIndexed { idx, seg ->
                val c = seg.color ?: palette[idx % palette.size]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(modifier = Modifier.size(10.dp).background(c, RoundedCornerShape(2.dp)))
                        Text(seg.label, style = MaterialTheme.typography.bodySmall, color = colors.inkSecondary)
                    }
                    Text(seg.valueText, style = MetricStyleSmall, color = colors.inkPrimary)
                }
            }
        }
    }
}
