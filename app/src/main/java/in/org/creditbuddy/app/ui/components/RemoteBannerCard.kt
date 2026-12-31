package `in`.org.creditbuddy.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import `in`.org.creditbuddy.app.data.RemoteBanner
import `in`.org.creditbuddy.app.theme.*

private fun bannerColors(tone: String): Pair<Color, Color> {
    val bg = when (tone.lowercase()) {
        "lime" -> BrandLime
        "red" -> EmergencyRed
        "carbon" -> BrandCarbon
        "white" -> BrandWhite
        else -> BrandPurple
    }
    val ink = if (tone.lowercase() == "red" || tone.lowercase() == "carbon") BrandWhite else BrandCarbon
    return bg to ink
}

@Composable
fun RemoteBannerCard(
    banner: RemoteBanner,
    onAction: (String) -> Unit,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val (bg, ink) = bannerColors(banner.tone)
    val safeImg = banner.imageUrl.trim().takeIf { it.startsWith("https://") }
    val hasAction = banner.ctaLink.isNotBlank()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(1.dp, ink.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .clickable(enabled = hasAction) { onAction(banner.ctaLink.trim()) }
    ) {
        if (safeImg != null) {
            AsyncImage(
                model = safeImg,
                contentDescription = banner.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (banner.badgeText.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ink.copy(alpha = 0.14f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = banner.badgeText,
                            color = ink,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.sp
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                if (banner.dismissible) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(ink.copy(alpha = 0.12f))
                            .clickable { onDismiss(banner.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Dismiss banner",
                            tint = ink,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Text(
                text = banner.title,
                color = ink,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                lineHeight = 19.sp
            )

            if (banner.body.isNotBlank()) {
                Text(
                    text = banner.body,
                    color = ink.copy(alpha = 0.82f),
                    fontFamily = BodyFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
            }

            if (banner.ctaText.isNotBlank() && hasAction) {
                val btnBg = if (ink == BrandWhite) BrandWhite else BrandCarbon
                val btnFg = if (ink == BrandWhite) BrandCarbon else BrandWhite
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(btnBg)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = banner.ctaText,
                        color = btnFg,
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun LaunchPopupDialog(
    popup: RemoteBanner,
    onPrimaryAction: () -> Unit,
    onDismiss: () -> Unit
) {
    val (bg, ink) = bannerColors(popup.tone)
    val safeImg = popup.imageUrl.trim().takeIf { it.startsWith("https://") }
    val primaryBg = if (ink == BrandWhite) BrandWhite else BrandCarbon
    val primaryFg = if (ink == BrandWhite) BrandCarbon else BrandWhite

    Dialog(
        onDismissRequest = { if (popup.dismissible) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = popup.dismissible,
            dismissOnClickOutside = popup.dismissible,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(bg)
                    .border(1.dp, ink.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
            ) {
                if (safeImg != null) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AsyncImage(
                            model = safeImg,
                            contentDescription = popup.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(172.dp)
                        )
                        if (popup.dismissible) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(12.dp)
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(BrandCarbon.copy(alpha = 0.72f))
                                    .clickable { onDismiss() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close popup",
                                    tint = BrandWhite,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (popup.badgeText.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ink.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = popup.badgeText,
                                    color = ink,
                                    fontFamily = BodyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(1.dp))
                        }

                        if (safeImg == null && popup.dismissible) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(ink.copy(alpha = 0.12f))
                                    .clickable { onDismiss() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close popup",
                                    tint = ink,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = popup.title,
                        color = ink,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                        lineHeight = 25.sp
                    )

                    if (popup.body.isNotBlank()) {
                        Text(
                            text = popup.body,
                            color = ink.copy(alpha = 0.85f),
                            fontFamily = BodyFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(primaryBg)
                                .clickable { onPrimaryAction() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = popup.ctaText.ifBlank { "Got it" },
                                color = primaryFg,
                                fontFamily = DisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        if (popup.dismissible) {
                            Box(
                                modifier = Modifier
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .border(1.dp, ink.copy(alpha = 0.3f), RoundedCornerShape(999.dp))
                                    .clickable { onDismiss() }
                                    .padding(horizontal = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = popup.secondaryCtaText.ifBlank { "Close" },
                                    color = ink,
                                    fontFamily = BodyFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
