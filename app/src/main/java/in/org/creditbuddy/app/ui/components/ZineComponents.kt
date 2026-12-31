package `in`.org.creditbuddy.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.creditbuddy.app.theme.*
import kotlinx.coroutines.delay

/** Shared flagship deceleration curve (snappy start, velvety settle). */
val SmoothDecelEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Tactile spring press scale (0.97f) with snappy physical rebound.
 */
fun Modifier.pressScale(
    enabled: Boolean = true,
    scaleDown: Float = 0.965f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "PressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            onClick = onClick
        )
}

/**
 * Subtle staggered fade + GPU translateY entrance animation.
 * Runs quickly (260ms, 35ms stagger cap) so screens feel crisp immediately.
 */
@Composable
fun StaggeredEntrance(
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay((index.coerceAtMost(6) * 35L))
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 260, easing = SmoothDecelEasing)
        )
    }
    Box(
        modifier = modifier.graphicsLayer {
            alpha = progress.value
            translationY = (1f - progress.value) * 20f
        }
    ) {
        content()
    }
}

/**
 * Signature editorial headline pairing heavy Bricolage Grotesque
 * with an italic Instrument Serif flourish word in Electric Purple.
 */
@Composable
fun EditorialHeadline(
    mainText: String,
    accentItalic: String,
    mainColor: Color,
    accentColor: Color = BrandPurple,
    fontSize: TextUnit = 38.sp,
    lineHeight: TextUnit = 40.sp,
    textAlign: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier
) {
    Text(
        text = buildAnnotatedString {
            withStyle(
                SpanStyle(
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = mainColor,
                    letterSpacing = (-1.2).sp
                )
            ) {
                append(mainText)
                append(" ")
            }
            withStyle(
                SpanStyle(
                    fontFamily = AccentItalicFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontStyle = FontStyle.Italic,
                    color = accentColor,
                    fontSize = (fontSize.value * 1.18f).sp,
                    letterSpacing = (-0.2).sp
                )
            ) {
                append(accentItalic)
            }
        },
        fontSize = fontSize,
        lineHeight = lineHeight,
        textAlign = textAlign,
        modifier = modifier
    )
}

/**
 * Crisp circular white/themed top-bar button with optional purple indicator dot.
 */
@Composable
fun CircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    containerColor: Color = BrandWhite,
    iconTint: Color = BrandCarbon,
    borderColor: Color? = null,
    showDot: Boolean = false,
    dotColor: Color = BrandPurple,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .pressScale(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(containerColor)
                .then(
                    if (borderColor != null) Modifier.border(1.dp, borderColor, CircleShape)
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
        if (showDot) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = (-1).dp, y = 1.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(1.5.dp, containerColor, CircleShape)
            )
        }
    }
}

/**
 * Rotated solid tape/sticker label matching the zine aesthetic.
 */
@Composable
fun StickerTag(
    text: String,
    backgroundColor: Color,
    textColor: Color,
    rotation: Float = -6f,
    fontSize: TextUnit = 10.sp,
    cornerRadius: Dp = 4.dp,
    horizontalPadding: Dp = 10.dp,
    verticalPadding: Dp = 5.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .rotate(rotation)
            .clip(RoundedCornerShape(cornerRadius))
            .background(backgroundColor)
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSize,
            lineHeight = (fontSize.value * 1.15f).sp,
            letterSpacing = 0.2.sp,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Pill badge with solid flat fill (never neon/gradient).
 */
@Composable
fun StatusPill(
    text: String,
    backgroundColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(backgroundColor)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(12.dp)
            )
        }
        Text(
            text = text,
            color = textColor,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            letterSpacing = 0.2.sp,
            maxLines = 1
        )
    }
}

/**
 * Stacked ultra-rounded action card matching the left reference phone.
 */
@Composable
fun ActionPillCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    backgroundColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = BrandCarbon,
    subtitleColor: Color = BrandCarbon.copy(alpha = 0.72f),
    iconCircleColor: Color = BrandCarbon,
    iconTint: Color = backgroundColor.let { if (it == BrandCarbon) BrandLime else BrandWhite },
    borderColor: Color? = null,
    trailingGraphic: (@Composable BoxScope.() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(onClick = onClick)
            .clip(RoundedCornerShape(26.dp))
            .background(backgroundColor)
            .then(
                if (borderColor != null) Modifier.border(1.dp, borderColor, RoundedCornerShape(26.dp))
                else Modifier
            )
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(iconCircleColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = contentColor,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                lineHeight = 21.sp,
                letterSpacing = (-0.3).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = subtitleColor,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingGraphic != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                modifier = Modifier.size(width = 76.dp, height = 56.dp),
                contentAlignment = Alignment.CenterEnd,
                content = trailingGraphic
            )
        }
    }
}

/**
 * Flagship stacked wallet debit card: a tilted Electric Purple backing card
 * peeks behind the Acid Lime front card, which features bespoke flat geometric
 * Canvas linework, a matte-black lime-trace EMV chip, intersecting network mark,
 * contactless wave, personalized Wallet ID, cardholder name, valid thru & CIBIL chip.
 */
@Composable
fun HeroCreditCard(
    userName: String,
    cibilScore: Int,
    creditLimit: Double,
    activeBalance: Double,
    isDarkSurface: Boolean,
    onCardClick: () -> Unit,
    userId: String = "",
    userPhone: String = "",
    walletValidThru: String = "12/29",
    walletTag: String = "",
    walletAccentColor: Color = BrandLime,
    modifier: Modifier = Modifier
) {
    val utilizationPct = if (creditLimit > 0) ((activeBalance / creditLimit) * 100).toInt().coerceIn(0, 100) else 0
    val walletIdGroups = remember(userId, userPhone) {
        val seed = (userPhone.filter { it.isDigit() }.ifBlank { userId.ifBlank { "creditbuddy" } })
        val digits = seed.filter { it.isDigit() }
        val last4 = if (digits.length >= 4) digits.takeLast(4) else "%04d".format((seed.hashCode() and 0x7FFFFFFF) % 10000)
        val first2 = "%02d".format(((seed.hashCode() ushr 4) and 0x7FFFFFFF) % 90 + 10)
        Triple("CB$first2", "••••  ••••", last4)
    }
    val displayName = remember(userName) {
        userName.trim().ifBlank { "Creditbuddy Member" }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 10.dp)
    ) {
        // Backing stacked Electric Purple wallet card (flat depth, zero blur/glow)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(206.dp)
                .padding(horizontal = 8.dp)
                .offset(y = 6.dp)
                .rotate(2.4f)
                .clip(RoundedCornerShape(24.dp))
                .background(BrandPurple)
        )

        // Main Acid Lime Debit / Wallet card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(208.dp)
                .padding(horizontal = 4.dp)
                .rotate(-1.4f)
                .pressScale(onClick = onCardClick)
                .clip(RoundedCornerShape(24.dp))
                .background(BrandLime)
                .border(
                    width = 1.dp,
                    color = if (isDarkSurface) BrandCarbon.copy(alpha = 0.25f) else BrandCarbon.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(24.dp)
                )
        ) {
            // Bespoke flat geometric card artwork (guilloché arcs, diagonal cuts & corner motif)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Electric purple bold quarter-circle sweeping off bottom-right corner
                drawCircle(
                    color = BrandPurple.copy(alpha = 0.9f),
                    radius = h * 0.56f,
                    center = Offset(w * 0.96f, h * 0.96f)
                )
                // Dark carbon counter-ring slicing across the purple corner
                drawCircle(
                    color = BrandCarbon,
                    radius = h * 0.56f,
                    center = Offset(w * 0.96f, h * 0.96f),
                    style = Stroke(width = 1.6.dp.toPx())
                )

                // Interlocking minimalist security rings (metal-card motif)
                val ringStroke = Stroke(width = 1.1.dp.toPx())
                drawCircle(
                    color = BrandCarbon.copy(alpha = 0.08f),
                    radius = h * 0.72f,
                    center = Offset(w * 0.88f, h * 0.18f),
                    style = ringStroke
                )
                drawCircle(
                    color = BrandCarbon.copy(alpha = 0.06f),
                    radius = h * 0.52f,
                    center = Offset(w * 0.88f, h * 0.18f),
                    style = ringStroke
                )
                drawCircle(
                    color = BrandCarbon.copy(alpha = 0.05f),
                    radius = h * 0.34f,
                    center = Offset(w * 0.88f, h * 0.18f),
                    style = ringStroke
                )

                // Crisp parallel diagonal hairline speed cuts on lower-left
                val lineStroke = 1.dp.toPx()
                for (i in 0..4) {
                    val startX = w * (0.04f + i * 0.05f)
                    drawLine(
                        color = BrandCarbon.copy(alpha = 0.055f),
                        start = Offset(startX, h),
                        end = Offset(startX + h * 0.42f, 0f),
                        strokeWidth = lineStroke
                    )
                }

                // Subtle slanted solid accent bars near top-center edge
                for (i in 0..2) {
                    val bx = w * (0.40f + i * 0.032f)
                    drawLine(
                        color = BrandCarbon.copy(alpha = 0.12f),
                        start = Offset(bx, 0f),
                        end = Offset(bx - 10.dp.toPx(), 18.dp.toPx()),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Butt
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top row: Matte-black EMV chip + Contactless | CREDBUD WALLET + dual-ring mark
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DarkLimeChipGraphic(modifier = Modifier.size(width = 42.dp, height = 30.dp))
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = "Contactless",
                            tint = BrandCarbon.copy(alpha = 0.8f),
                            modifier = Modifier
                                .size(20.dp)
                                .rotate(90f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (walletTag.isNotBlank()) "CREDBUD • $walletTag" else "CREDBUD",
                                color = BrandCarbon,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                lineHeight = 17.sp,
                                letterSpacing = (-0.6).sp
                            )
                            Text(
                                text = "WALLET",
                                color = BrandCarbon.copy(alpha = 0.62f),
                                fontFamily = BodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 8.sp,
                                letterSpacing = 1.4.sp
                            )
                        }
                        // Iconic intersecting dual-circle network mark (flat carbon + purple)
                        Canvas(modifier = Modifier.size(width = 30.dp, height = 20.dp)) {
                            val r = size.height / 2f
                            drawCircle(color = BrandCarbon, radius = r, center = Offset(r, r))
                            drawCircle(color = BrandPurple, radius = r, center = Offset(size.width - r, r))
                            drawCircle(
                                color = BrandLime,
                                radius = r,
                                center = Offset(size.width - r, r),
                                style = Stroke(width = 1.4.dp.toPx())
                            )
                        }
                    }
                }

                // Middle: Embossed-feel Wallet Member ID number
                Column {
                    Text(
                        text = "MEMBER WALLET ID",
                        color = BrandCarbon.copy(alpha = 0.56f),
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.5.sp,
                        letterSpacing = 1.1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${walletIdGroups.first}   ${walletIdGroups.second}   ${walletIdGroups.third}",
                        color = BrandCarbon,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                        letterSpacing = 1.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Bottom row: Cardholder name | Valid Thru | CIBIL badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CARDHOLDER",
                            color = BrandCarbon.copy(alpha = 0.56f),
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp,
                            letterSpacing = 0.8.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = displayName.uppercase(),
                            color = BrandCarbon,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            letterSpacing = 0.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "VALID THRU",
                            color = BrandCarbon.copy(alpha = 0.56f),
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp,
                            letterSpacing = 0.7.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = walletValidThru.ifBlank { "12/29" },
                            color = BrandCarbon,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            letterSpacing = 0.6.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        val hasRealCibil = cibilScore in 300..900
                        Text(
                            text = when {
                                utilizationPct > 0 -> "$utilizationPct% USED"
                                hasRealCibil -> "CIBIL"
                                else -> "STATUS"
                            },
                            color = BrandCarbon.copy(alpha = 0.82f),
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp,
                            letterSpacing = 0.6.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(BrandCarbon)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (hasRealCibil) "$cibilScore" else "EARLY ACCESS",
                                color = BrandLime,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = if (hasRealCibil) 12.sp else 9.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Matte-black EMV chip with crisp Acid Lime circuit pads for the wallet card.
 */
@Composable
private fun DarkLimeChipGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cr = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        drawRoundRect(color = BrandCarbon, topLeft = Offset.Zero, size = size, cornerRadius = cr)
        val trace = 1.4.dp.toPx()
        drawLine(BrandLime, Offset(w * 0.34f, 0f), Offset(w * 0.34f, h), strokeWidth = trace)
        drawLine(BrandLime, Offset(w * 0.66f, 0f), Offset(w * 0.66f, h), strokeWidth = trace)
        drawLine(BrandLime, Offset(0f, h * 0.36f), Offset(w * 0.34f, h * 0.36f), strokeWidth = trace)
        drawLine(BrandLime, Offset(0f, h * 0.66f), Offset(w * 0.34f, h * 0.66f), strokeWidth = trace)
        drawLine(BrandLime, Offset(w * 0.66f, h * 0.36f), Offset(w, h * 0.36f), strokeWidth = trace)
        drawLine(BrandLime, Offset(w * 0.66f, h * 0.66f), Offset(w, h * 0.66f), strokeWidth = trace)
        drawRoundRect(
            color = BrandLime,
            topLeft = Offset(w * 0.34f, h * 0.30f),
            size = Size(w * 0.32f, h * 0.40f),
            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            style = Stroke(width = trace)
        )
    }
}

/**
 * Category breakdown row matching the right reference phone ("Your Spending").
 */
@Composable
fun BreakdownCategoryRow(
    title: String,
    amountText: String,
    percentText: String,
    icon: ImageVector,
    badgeColor: Color,
    iconTint: Color = BrandCarbon,
    titleColor: Color = BrandWhite,
    subColor: Color = TextMutedDark,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressScale(onClick = onClick) else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            color = titleColor,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = amountText,
            color = titleColor,
            fontFamily = DisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = percentText,
            color = subColor,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            modifier = Modifier.widthIn(min = 34.dp),
            textAlign = TextAlign.End
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = subColor,
            modifier = Modifier.size(18.dp)
        )
    }
}

data class DonutSegment(
    val label: String,
    val value: Double,
    val color: Color
)

/**
 * Animated thick segmented donut chart matching the right reference phone.
 */
@Composable
fun SegmentedDonutChart(
    segments: List<DonutSegment>,
    centerLabel: String,
    centerValue: String,
    pillText: String,
    pillBg: Color = BrandLime,
    pillTextColor: Color = BrandCarbon,
    trackColor: Color = SurfaceDarkAlt,
    textPrimary: Color = BrandWhite,
    textMuted: Color = TextMutedDark,
    size: Dp = 248.dp,
    strokeWidth: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val sweepAnim = remember { Animatable(0f) }
    val totalKey = segments.sumOf { it.value }
    LaunchedEffect(totalKey) {
        sweepAnim.snapTo(0f)
        sweepAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing)
        )
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 2.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Base neutral track
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
            )

            val activeSegments = segments.filter { it.value > 0.0 }
            val sum = activeSegments.sumOf { it.value }
            if (sum > 0.0) {
                var currentStart = -90f
                val maxSweep = 360f * sweepAnim.value
                var drawnSoFar = 0f
                activeSegments.forEach { seg ->
                    val rawSweep = ((seg.value / sum) * 360.0).toFloat()
                    val clampedSweep = rawSweep.coerceAtMost((maxSweep - drawnSoFar).coerceAtLeast(0f))
                    if (clampedSweep > 0.5f) {
                        drawArc(
                            color = seg.color,
                            startAngle = currentStart,
                            sweepAngle = clampedSweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                        )
                    }
                    currentStart += rawSweep
                    drawnSoFar += rawSweep
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 44.dp)
        ) {
            Text(
                text = centerLabel,
                color = textMuted,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = centerValue,
                color = textPrimary,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 30.sp,
                letterSpacing = (-0.8).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            StatusPill(
                text = pillText,
                backgroundColor = pillBg,
                textColor = pillTextColor
            )
        }
    }
}

/* ==================== Custom Crisp Vector Illustrations ==================== */

@Composable
fun CardChipGraphic(
    color: Color = BrandCarbon,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawRoundRect(
            color = color.copy(alpha = 0.2f),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
        )
        drawRoundRect(
            color = color,
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            style = stroke
        )
        drawLine(color, Offset(w * 0.34f, 0f), Offset(w * 0.34f, h), strokeWidth = 1.5.dp.toPx())
        drawLine(color, Offset(w * 0.66f, 0f), Offset(w * 0.66f, h), strokeWidth = 1.5.dp.toPx())
        drawLine(color, Offset(0f, h * 0.5f), Offset(w * 0.34f, h * 0.5f), strokeWidth = 1.5.dp.toPx())
        drawLine(color, Offset(w * 0.66f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 1.5.dp.toPx())
    }
}

@Composable
fun SmileyStickerGraphic(
    bgColor: Color = BrandWhite,
    strokeColor: Color = BrandCarbon,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(color = bgColor)
        drawCircle(
            color = strokeColor.copy(alpha = 0.14f),
            style = Stroke(width = 1.5.dp.toPx())
        )
        // Eyes
        drawLine(
            color = strokeColor,
            start = Offset(w * 0.38f, h * 0.28f),
            end = Offset(w * 0.36f, h * 0.44f),
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = strokeColor,
            start = Offset(w * 0.62f, h * 0.28f),
            end = Offset(w * 0.60f, h * 0.44f),
            strokeWidth = 3.2.dp.toPx(),
            cap = StrokeCap.Round
        )
        // Smile curve
        val path = Path().apply {
            moveTo(w * 0.26f, h * 0.57f)
            quadraticTo(w * 0.50f, h * 0.80f, w * 0.74f, h * 0.56f)
        }
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
fun InkMarksGraphic(
    color: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawLine(color, Offset(w * 0.1f, h * 0.85f), Offset(w * 0.45f, h * 0.15f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
        drawLine(color, Offset(w * 0.55f, h * 0.90f), Offset(w * 0.92f, h * 0.35f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
fun CoinStackGraphic(
    primary: Color = BrandLime,
    secondary: Color = BrandCarbon,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 2.dp.toPx())
        // Back coin
        drawCircle(color = primary, radius = w * 0.28f, center = Offset(w * 0.36f, h * 0.58f))
        drawCircle(color = secondary, radius = w * 0.28f, center = Offset(w * 0.36f, h * 0.58f), style = stroke)
        // Front coin
        drawCircle(color = BrandWhite, radius = w * 0.28f, center = Offset(w * 0.62f, h * 0.42f))
        drawCircle(color = secondary, radius = w * 0.28f, center = Offset(w * 0.62f, h * 0.42f), style = stroke)
        // Inner ring on front coin
        drawCircle(color = secondary, radius = w * 0.14f, center = Offset(w * 0.62f, h * 0.42f), style = Stroke(width = 1.6.dp.toPx()))
    }
}

@Composable
fun CardFanGraphic(
    accent: Color = BrandLime,
    ink: Color = BrandCarbon,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Back card
        drawRoundRect(
            color = BrandPurple,
            topLeft = Offset(w * 0.08f, h * 0.18f),
            size = Size(w * 0.62f, h * 0.56f),
            cornerRadius = CornerRadius(7.dp.toPx())
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(w * 0.08f, h * 0.18f),
            size = Size(w * 0.62f, h * 0.56f),
            cornerRadius = CornerRadius(7.dp.toPx()),
            style = Stroke(width = 1.8.dp.toPx())
        )
        // Front card
        drawRoundRect(
            color = accent,
            topLeft = Offset(w * 0.28f, h * 0.30f),
            size = Size(w * 0.62f, h * 0.56f),
            cornerRadius = CornerRadius(7.dp.toPx())
        )
        drawRoundRect(
            color = ink,
            topLeft = Offset(w * 0.28f, h * 0.30f),
            size = Size(w * 0.62f, h * 0.56f),
            cornerRadius = CornerRadius(7.dp.toPx()),
            style = Stroke(width = 1.8.dp.toPx())
        )
        drawLine(ink, Offset(w * 0.36f, h * 0.52f), Offset(w * 0.66f, h * 0.52f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
    }
}

@Composable
fun CrownBadgeGraphic(
    crownColor: Color = BrandLime,
    inkColor: Color = BrandCarbon,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Base circle badge
        drawCircle(
            color = inkColor,
            radius = w * 0.44f,
            center = Offset(w * 0.5f, h * 0.55f)
        )
        // Crown silhouette above
        val crown = Path().apply {
            moveTo(w * 0.22f, h * 0.68f)
            lineTo(w * 0.16f, h * 0.30f)
            lineTo(w * 0.38f, h * 0.46f)
            lineTo(w * 0.50f, h * 0.18f)
            lineTo(w * 0.62f, h * 0.46f)
            lineTo(w * 0.84f, h * 0.30f)
            lineTo(w * 0.78f, h * 0.68f)
            close()
        }
        drawPath(crown, color = crownColor)
        drawPath(crown, color = inkColor, style = Stroke(width = 2.2.dp.toPx(), join = StrokeJoin.Round))
        // Dots on crown tips
        drawCircle(color = BrandWhite, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.18f))
        drawCircle(color = inkColor, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.18f), style = Stroke(width = 1.5.dp.toPx()))
    }
}

@Composable
fun CurvedArrowGraphic(
    color: Color = BrandLime,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.04f, h * 0.62f)
            quadraticTo(w * 0.48f, h * 0.28f, w * 0.90f, h * 0.50f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
        // Arrow head
        val head = Path().apply {
            moveTo(w * 0.76f, h * 0.24f)
            lineTo(w * 0.94f, h * 0.51f)
            lineTo(w * 0.74f, h * 0.78f)
        }
        drawPath(
            path = head,
            color = color,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}
