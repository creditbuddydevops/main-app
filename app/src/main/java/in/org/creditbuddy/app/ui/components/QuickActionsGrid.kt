package `in`.org.creditbuddy.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.creditbuddy.app.theme.*

@Composable
fun QuickActionsGrid(
    onActionClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current

    val actions = listOf(
        QuickActionItem("Scan & Pay", Icons.Rounded.QrCodeScanner, ChartLime, "scan"),
        QuickActionItem("Transfer", Icons.Rounded.AccountBalance, ChartPurple, "transfer"),
        QuickActionItem("CIBIL", Icons.Rounded.Shield, ChartOrange, "cibil"),
        QuickActionItem("Coins", Icons.Rounded.AutoAwesome, ChartPink, "coins")
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        actions.forEach { item ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .pressScale { onActionClick(item.id) }
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (palette.isDark) SurfaceDark else BrandWhite)
                    .border(1.dp, palette.border, RoundedCornerShape(20.dp))
                    .padding(vertical = 14.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(item.badgeColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = BrandCarbon,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = item.title,
                    color = palette.textPrimary,
                    fontFamily = BodyFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private data class QuickActionItem(
    val title: String,
    val icon: ImageVector,
    val badgeColor: Color,
    val id: String
)
