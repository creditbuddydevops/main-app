package `in`.org.creditbuddy.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.creditbuddy.app.theme.*

@Composable
fun RadialArcGauge(
    creditLimit: Double,
    activeBalance: Double,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    val availableCredit = (creditLimit - activeBalance).coerceAtLeast(0.0)
    val availPct = if (creditLimit > 0) ((availableCredit / creditLimit) * 100).toInt().coerceIn(0, 100) else 100

    val segments = listOf(
        DonutSegment("Available", availableCredit, ChartLime),
        DonutSegment("Used", activeBalance, ChartPurple)
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(if (palette.isDark) SurfaceDark else BrandCarbon)
            .border(
                width = if (palette.isDark) 1.dp else 0.dp,
                color = if (palette.isDark) BorderDark else SurfaceDark,
                shape = RoundedCornerShape(26.dp)
            )
            .padding(22.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Credit utilization",
                color = BrandWhite,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            StatusPill(
                text = "$availPct% free",
                backgroundColor = BrandLime,
                textColor = BrandCarbon
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        SegmentedDonutChart(
            segments = segments,
            centerLabel = "Available",
            centerValue = "₹${availableCredit.toInt()}",
            pillText = "Limit ₹${creditLimit.toInt()}",
            pillBg = BrandPurple,
            pillTextColor = BrandCarbon,
            trackColor = SurfaceDarkAlt,
            textPrimary = BrandWhite,
            textMuted = TextMutedDark,
            size = 200.dp,
            strokeWidth = 28.dp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            LegendDot("Available ₹${availableCredit.toInt()}", ChartLime)
            LegendDot("Used ₹${activeBalance.toInt()}", ChartPurple)
        }
    }
}

@Composable
private fun LegendDot(label: String, color: androidx.compose.ui.graphics.Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = TextMutedDark,
            fontFamily = BodyFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp
        )
    }
}
