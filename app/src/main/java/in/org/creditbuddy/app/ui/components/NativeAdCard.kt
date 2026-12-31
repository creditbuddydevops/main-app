package `in`.org.creditbuddy.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import `in`.org.creditbuddy.app.theme.*

@Composable
fun NativeAdCard(
    onAdClick: () -> Unit,
    modifier: Modifier = Modifier,
    sponsorLabel: String = "SPONSORED",
    title: String = "Partner offers opening soon",
    subtitle: String = "",
    ctaLabel: String = "View",
    mediaUrl: String = ""
) {
    val palette = LocalAppPalette.current
    val safeImage = mediaUrl.trim().takeIf {
        it.startsWith("https://") && !it.endsWith(".mp4", true) && !it.endsWith(".webm", true)
    }
    val cleanBadge = sponsorLabel.trim().trimEnd('·', '-', '•').trim().ifBlank { "SPONSORED" }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(onClick = onAdClick)
            .clip(RoundedCornerShape(22.dp))
            .background(if (palette.isDark) SurfaceDark else BrandWhite)
            .border(1.dp, palette.border, RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Top row: icon/thumbnail + clean sponsor pill on left | CTA pill button on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (safeImage != null) {
                    AsyncImage(
                        model = safeImage,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(BrandPurple)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(BrandPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = cleanBadge,
                            tint = BrandCarbon,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                StatusPill(
                    text = cleanBadge,
                    backgroundColor = BrandLime,
                    textColor = BrandCarbon
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (palette.isDark) SurfaceDarkAlt else BrandCarbon)
                    .padding(horizontal = 13.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = ctaLabel.ifBlank { "View" },
                        color = BrandLime,
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = ctaLabel,
                        tint = BrandLime,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        // Full-width readable title & description (never crushed beside CTA)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontFamily = DisplayFontFamily,
                fontSize = 16.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontFamily = BodyFontFamily,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
