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
    subtitle: String = "Manage live sponsor cards & links directly from Creditbuddy Control",
    ctaLabel: String = "Explore",
    mediaUrl: String = ""
) {
    val palette = LocalAppPalette.current
    val safeImage = mediaUrl.trim().takeIf {
        it.startsWith("https://") && !it.endsWith(".mp4", true) && !it.endsWith(".webm", true)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(onClick = onAdClick)
            .clip(RoundedCornerShape(22.dp))
            .background(if (palette.isDark) SurfaceDark else BrandWhite)
            .border(1.dp, palette.border, RoundedCornerShape(22.dp))
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (safeImage != null) {
            AsyncImage(
                model = safeImage,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(BrandPurple)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(BrandPurple),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = sponsorLabel,
                    tint = BrandCarbon,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    text = sponsorLabel,
                    backgroundColor = BrandLime,
                    textColor = BrandCarbon
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = title,
                color = palette.textPrimary,
                fontFamily = DisplayFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontFamily = BodyFontFamily,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (palette.isDark) SurfaceDarkAlt else BrandCarbon)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = ctaLabel,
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
}
