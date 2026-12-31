package `in`.org.creditbuddy.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.creditbuddy.app.theme.*
import kotlin.math.roundToInt

@Composable
fun SwipeToDisburseSlider(
    onSwipeComplete: () -> Unit,
    modifier: Modifier = Modifier,
    text: String = "Swipe to disburse money"
) {
    var widthPx by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val thumbSizeDp = 52.dp
    val thumbWidthPx = with(density) { (thumbSizeDp + 8.dp).toPx() }
    val maxDragPx = (widthPx - thumbWidthPx).coerceAtLeast(1f)

    var offsetX by remember { mutableFloatStateOf(0f) }
    var isCompleted by remember { mutableStateOf(false) }

    val animatedOffsetX by animateFloatAsState(
        targetValue = if (isCompleted) maxDragPx else offsetX,
        label = "SwipeOffset"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(BrandCarbon)
            .border(
                width = 1.dp,
                color = if (isCompleted) BrandLime else BorderDark,
                shape = RoundedCornerShape(999.dp)
            )
            .padding(4.dp)
            .onSizeChanged { widthPx = it.width.toFloat() },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(with(density) { (animatedOffsetX + thumbWidthPx).toDp() })
                .clip(RoundedCornerShape(999.dp))
                .background(BrandLime.copy(alpha = 0.22f))
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isCompleted) "Transferring to bank..." else text,
                color = if (isCompleted) BrandLime else BrandWhite,
                fontFamily = DisplayFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(animatedOffsetX.roundToInt(), 0) }
                .size(thumbSizeDp)
                .clip(CircleShape)
                .background(BrandLime)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        if (!isCompleted) {
                            offsetX = (offsetX + delta).coerceIn(0f, maxDragPx)
                            if (offsetX / maxDragPx >= 0.96f) {
                                isCompleted = true
                                onSwipeComplete()
                            }
                        }
                    },
                    onDragStopped = {
                        if (!isCompleted && offsetX / maxDragPx < 0.96f) {
                            offsetX = 0f
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isCompleted) Icons.Rounded.Check else Icons.Rounded.ArrowForward,
                contentDescription = null,
                tint = BrandCarbon,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
