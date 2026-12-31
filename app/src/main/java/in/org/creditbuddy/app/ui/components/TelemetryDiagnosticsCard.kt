package `in`.org.creditbuddy.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.creditbuddy.app.telemetry.Telemetry
import `in`.org.creditbuddy.app.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TelemetryDiagnosticsCard(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalAppPalette.current
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showCrashConfirmDialog by remember { mutableStateOf(false) }
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(if (palette.isDark) SurfaceDark else BrandWhite)
            .border(1.dp, palette.border, RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Telemetry Diagnostics",
                    color = palette.textPrimary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Single-click logs for dashboard testing",
                    color = palette.textSecondary,
                    fontFamily = BodyFontFamily,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusPill(
                text = Telemetry.sessionId.take(8),
                backgroundColor = if (palette.isDark) SurfaceDarkAlt else CanvasLight,
                textColor = palette.textSecondary
            )
        }

        if (statusMessage != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(BrandLime)
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = statusMessage!!,
                    color = BrandCarbon,
                    fontFamily = BodyFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DiagnosticPillButton("API 500", palette, Modifier.weight(1f)) {
                Telemetry.triggerTestApiError("api.creditbuddy.in/loans/{id}/disburse", 500)
                statusMessage = "Logged API 500 Error at ${timeFormatter.format(Date())}"
            }
            DiagnosticPillButton("Payment Err", palette, Modifier.weight(1f)) {
                Telemetry.triggerTestHandledError("PAYMENT", "Checkout verification timeout")
                statusMessage = "Logged Payment Error at ${timeFormatter.format(Date())}"
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DiagnosticPillButton("Warning", palette, Modifier.weight(1f)) {
                Telemetry.triggerTestWarning("NETWORK", "High latency detected on gateway")
                statusMessage = "Logged Warning Event at ${timeFormatter.format(Date())}"
            }
            DiagnosticPillButton("Custom Event", palette, Modifier.weight(1f)) {
                Telemetry.triggerTestCustomEvent("diagnostic_action_clicked")
                statusMessage = "Logged Custom Event at ${timeFormatter.format(Date())}"
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .pressScale {
                        Telemetry.flush()
                        statusMessage = "Batches flushed to Firestore at ${timeFormatter.format(Date())}"
                    }
                    .clip(RoundedCornerShape(999.dp))
                    .background(BrandPurple),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Flush queue",
                    color = BrandCarbon,
                    fontFamily = BodyFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .pressScale { showCrashConfirmDialog = true }
                    .clip(RoundedCornerShape(999.dp))
                    .background(SemanticDangerSoft),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Fatal crash",
                    color = BrandCarbon,
                    fontFamily = BodyFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    if (showCrashConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showCrashConfirmDialog = false },
            title = {
                Text(
                    text = "Trigger fatal crash",
                    color = palette.textPrimary,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Text(
                    text = "This throws an unhandled exception to test CrashHandler. The report uploads on next app launch.",
                    color = palette.textSecondary,
                    fontFamily = BodyFontFamily,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCrashConfirmDialog = false
                        Telemetry.triggerFatalCrash()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SemanticDangerSoft,
                        contentColor = BrandCarbon
                    ),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text("Crash now", fontFamily = BodyFontFamily, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCrashConfirmDialog = false }) {
                    Text("Cancel", color = palette.textSecondary, fontFamily = BodyFontFamily)
                }
            },
            containerColor = if (palette.isDark) SurfaceDark else BrandWhite,
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
private fun DiagnosticPillButton(
    text: String,
    palette: AppPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .pressScale(onClick = onClick)
            .clip(RoundedCornerShape(999.dp))
            .background(if (palette.isDark) SurfaceDarkAlt else CanvasLight)
            .border(1.dp, palette.border, RoundedCornerShape(999.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = palette.textPrimary,
            fontFamily = BodyFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
