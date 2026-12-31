package `in`.org.creditbuddy.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.creditbuddy.app.data.LoanEntity
import `in`.org.creditbuddy.app.data.UserEntity
import `in`.org.creditbuddy.app.theme.*
import `in`.org.creditbuddy.app.ui.components.CircleIconButton
import `in`.org.creditbuddy.app.ui.components.pressScale
import `in`.org.creditbuddy.app.utils.LoanMath

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RepaymentModalSheet(
    loan: LoanEntity,
    user: UserEntity,
    initialIsExtend: Boolean = false,
    onDismiss: () -> Unit,
    onRepayLoan: (loanId: String, amount: Double) -> Unit,
    onExtendLoan: (loanId: String, extendDays: Int, useCoins: Boolean) -> Unit
) {
    val palette = LocalAppPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(if (initialIsExtend) 1 else 0) }

    var customAmountText by remember { mutableStateOf(loan.remainingAmount.toInt().toString()) }
    var selectedPaymentMode by remember { mutableStateOf("UPI") }
    var useCoinsForPenalty by remember { mutableStateOf(false) }
    val extensionPenalty = LoanMath.calculateExtensionPenalty(loan.remainingAmount, 10)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = if (palette.isDark) BrandCarbon else CanvasLight,
        contentColor = palette.textPrimary,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = loan.title,
                    color = palette.textPrimary,
                    fontFamily = DisplayFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                CircleIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close",
                    onClick = onDismiss,
                    containerColor = if (palette.isDark) SurfaceDark else BrandWhite,
                    iconTint = palette.textPrimary,
                    borderColor = palette.border,
                    size = 38.dp,
                    iconSize = 18.dp
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Pill Segmented Control (Repay in Acid Lime / Extend in Electric Purple)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (palette.isDark) SurfaceDark else BrandWhite)
                    .border(1.dp, palette.border, RoundedCornerShape(999.dp))
                    .padding(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .pressScale { selectedTab = 0 }
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selectedTab == 0) BrandLime else Color.Transparent)
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Repay loan",
                        color = if (selectedTab == 0) BrandCarbon else palette.textSecondary,
                        fontFamily = BodyFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .pressScale { selectedTab = 1 }
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (selectedTab == 1) BrandPurple else Color.Transparent)
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Extend 10 days",
                        color = if (selectedTab == 1) BrandCarbon else palette.textSecondary,
                        fontFamily = BodyFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            if (selectedTab == 0) {
                Text(
                    text = "Repayment amount",
                    color = palette.textSecondary,
                    fontFamily = BodyFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = customAmountText,
                    onValueChange = { customAmountText = it.filter { c -> c.isDigit() } },
                    prefix = {
                        Text(
                            "₹ ",
                            color = palette.limeTextOnSurface,
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.ExtraBold
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = if (palette.isDark) BrandLime else BrandCarbon,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.textPrimary,
                        unfocusedTextColor = palette.textPrimary
                    )
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Payment method",
                    color = palette.textSecondary,
                    fontFamily = BodyFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("UPI", "Net Banking", "Debit Card").forEach { mode ->
                        val selected = selectedPaymentMode == mode
                        Box(
                            modifier = Modifier
                                .pressScale { selectedPaymentMode = mode }
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (selected) BrandLime
                                    else (if (palette.isDark) SurfaceDark else BrandWhite)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) BrandLime else palette.border,
                                    shape = RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 9.dp)
                        ) {
                            Text(
                                text = mode,
                                color = if (selected) BrandCarbon else palette.textPrimary,
                                fontFamily = BodyFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                val amountToPay = customAmountText.toDoubleOrNull() ?: 0.0
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .pressScale(enabled = amountToPay > 0) {
                            onRepayLoan(loan.id, amountToPay)
                            onDismiss()
                        }
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (amountToPay > 0) BrandLime else SurfaceDarkAlt),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Pay ₹${amountToPay.toInt()} now",
                        color = if (amountToPay > 0) BrandCarbon else TextMutedDark,
                        fontFamily = DisplayFontFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                if (loan.extendCount >= 2) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(SemanticDangerSoft.copy(alpha = 0.16f))
                            .border(1.dp, SemanticDangerSoft, RoundedCornerShape(20.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Maximum limit of 2 extensions reached for this loan. Please repay the remaining amount.",
                            color = SemanticDangerSoft,
                            fontFamily = BodyFontFamily,
                            fontSize = 13.sp,
                            lineHeight = 19.sp
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (palette.isDark) SurfaceDark else BrandWhite)
                            .border(1.dp, palette.border, RoundedCornerShape(22.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SheetInfoRow("Extension duration", "+10 days", palette.textPrimary, palette.textSecondary)
                        SheetInfoRow("Penalty (2% / 7 days)", "₹${extensionPenalty.toInt()}", SemanticDangerSoft, palette.textSecondary)
                        SheetInfoRow("Extensions used", "${loan.extendCount} / 2", palette.purpleTextOnSurface, palette.textSecondary)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressScale { useCoinsForPenalty = !useCoinsForPenalty }
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (palette.isDark) SurfaceDark else BrandWhite)
                            .border(
                                width = 1.dp,
                                color = if (useCoinsForPenalty) BrandLime else palette.border,
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = useCoinsForPenalty,
                            onCheckedChange = { useCoinsForPenalty = it },
                            colors = CheckboxDefaults.colors(checkedColor = BrandLime, checkmarkColor = BrandCarbon)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = palette.purpleTextOnSurface,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Waive fee with Buddy Coins",
                                    color = palette.textPrimary,
                                    fontFamily = BodyFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Spend ${extensionPenalty.toInt()} coins (Available: ${user.coins.toInt()})",
                                color = palette.textSecondary,
                                fontFamily = BodyFontFamily,
                                fontSize = 11.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .pressScale {
                                onExtendLoan(loan.id, 10, useCoinsForPenalty)
                                onDismiss()
                            }
                            .clip(RoundedCornerShape(999.dp))
                            .background(BrandPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Confirm 10-day extension",
                            color = BrandCarbon,
                            fontFamily = DisplayFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetInfoRow(
    label: String,
    value: String,
    valueColor: Color,
    labelColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = labelColor, fontFamily = BodyFontFamily, fontSize = 13.sp)
        Text(text = value, color = valueColor, fontFamily = DisplayFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}
