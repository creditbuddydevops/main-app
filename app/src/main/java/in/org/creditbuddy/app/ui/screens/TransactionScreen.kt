package `in`.org.creditbuddy.app.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import `in`.org.creditbuddy.app.data.TransactionEntity
import `in`.org.creditbuddy.app.data.UserEntity
import `in`.org.creditbuddy.app.theme.*
import `in`.org.creditbuddy.app.ui.components.*
import java.io.File
import java.io.FileOutputStream

private data class ActivityCategory(
    val title: String,
    val amount: Double,
    val color: Color,
    val icon: ImageVector,
    val filterKey: String
)

@Composable
fun TransactionScreen(
    user: UserEntity,
    transactions: List<TransactionEntity>,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf("all") } // 'all', 'disbursal', 'repayment'

    val totalDisbursed = transactions.filter { it.type == "disbursal" }.sumOf { it.amount }
    val totalRepaid = transactions.filter { it.type == "repayment" }.sumOf { it.amount }
    val totalExtensions = transactions.filter { it.type == "extension" }.sumOf { it.amount }

    val oneDaySum = transactions.filter { it.type == "disbursal" && it.title.contains("One Day", true) }.sumOf { it.amount }
    val emergencySum = transactions.filter { it.type == "disbursal" && it.title.contains("Emergency", true) }.sumOf { it.amount }
    val personalSum = (totalDisbursed - oneDaySum - emergencySum).coerceAtLeast(0.0)

    val hasTxActivity = (totalDisbursed + totalRepaid + totalExtensions) > 0.0

    val categories = remember(transactions, user) {
        if (hasTxActivity) {
            listOf(
                ActivityCategory("Repayments", totalRepaid, ChartLime, Icons.Rounded.ArrowUpward, "repayment"),
                ActivityCategory("Personal Loans", personalSum, ChartPurple, Icons.Rounded.AccountBalanceWallet, "disbursal"),
                ActivityCategory("One Day Cash", oneDaySum, ChartPink, Icons.Rounded.Bolt, "disbursal"),
                ActivityCategory("Emergency", emergencySum, ChartOrange, Icons.Rounded.MedicalServices, "disbursal"),
                ActivityCategory("Extensions", totalExtensions, ChartBlue, Icons.Rounded.MoreHoriz, "all")
            ).filter { it.amount > 0.0 }
        } else {
            val available = (user.creditLimit - user.activeBalance).coerceAtLeast(0.0)
            listOf(
                ActivityCategory("Available Limit", available, ChartLime, Icons.Rounded.AccountBalanceWallet, "all"),
                ActivityCategory("One Day Line", user.oneDayLimit, ChartPurple, Icons.Rounded.Bolt, "all"),
                ActivityCategory("Emergency Line", user.emergencyLimit, ChartOrange, Icons.Rounded.MedicalServices, "all"),
                ActivityCategory("Buddy Coins", user.coins, ChartPink, Icons.Rounded.AutoAwesome, "all"),
                ActivityCategory("Active Balance", user.activeBalance, ChartBlue, Icons.Rounded.MoreHoriz, "all")
            ).filter { it.amount > 0.0 }
        }
    }

    val chartTotal = categories.sumOf { it.amount }.coerceAtLeast(1.0)
    val donutSegments = categories.map { DonutSegment(it.title, it.amount, it.color) }
    val repaidRatio = if (totalDisbursed > 0.0) ((totalRepaid / totalDisbursed) * 100).toInt().coerceIn(0, 999) else 0

    val filteredTransactions = when (selectedFilter) {
        "disbursal" -> transactions.filter { it.type == "disbursal" }
        "repayment" -> transactions.filter { it.type == "repayment" }
        else -> transactions
    }

    // Exact mirror of Right Reference Phone ("Your Spending" on pure #181818 dark canvas)
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BrandCarbon)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Top bar: White circular Back button | Centered title | White circular Download button
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircleIconButton(
                    icon = Icons.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                    containerColor = BrandWhite,
                    iconTint = BrandCarbon
                )
                Text(
                    text = if (hasTxActivity) "Your Activity" else "Your Credit Mix",
                    color = BrandWhite,
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = (-0.3).sp
                )
                CircleIconButton(
                    icon = Icons.Rounded.Download,
                    contentDescription = "Download CSV Statement",
                    onClick = { downloadCsvStatement(context, transactions) },
                    containerColor = BrandWhite,
                    iconTint = BrandCarbon
                )
            }
        }

        // 2. Hero Animated Segmented Donut Chart
        item {
            StaggeredEntrance(index = 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    SegmentedDonutChart(
                        segments = donutSegments,
                        centerLabel = if (hasTxActivity) "Total" else "Pool Value",
                        centerValue = "₹${chartTotal.toInt()}",
                        pillText = if (hasTxActivity) "Repaid $repaidRatio%" else "CIBIL ${user.cibilScore}",
                        pillBg = BrandLime,
                        pillTextColor = BrandCarbon,
                        trackColor = SurfaceDarkAlt,
                        textPrimary = BrandWhite,
                        textMuted = TextMutedDark,
                        size = 256.dp,
                        strokeWidth = 38.dp
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // 3. Category Breakdown Rows (exact match to right reference phone)
        items(categories) { cat ->
            val pct = ((cat.amount / chartTotal) * 100.0).toInt().coerceIn(0, 100)
            BreakdownCategoryRow(
                title = cat.title,
                amountText = "₹${cat.amount.toInt()}",
                percentText = "$pct%",
                icon = cat.icon,
                badgeColor = cat.color,
                iconTint = BrandCarbon,
                titleColor = BrandWhite,
                subColor = TextMutedDark,
                onClick = { selectedFilter = cat.filterKey }
            )
        }

        // 4. Filter Pills Row
        item {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("all" to "All", "disbursal" to "Disbursals", "repayment" to "Repayments").forEach { (key, label) ->
                    val selected = selectedFilter == key
                    Box(
                        modifier = Modifier
                            .pressScale { selectedFilter = key }
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) BrandLime else SurfaceDark)
                            .border(
                                width = 1.dp,
                                color = if (selected) BrandLime else BorderDark,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 9.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) BrandCarbon else TextMutedDark,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // 5. Recorded Ledger Rows or Clean Empty Hint
        if (filteredTransactions.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(SurfaceDark)
                        .border(1.dp, BorderDark, RoundedCornerShape(22.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(SurfaceDarkAlt),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = BrandPurple,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "No transactions recorded yet",
                        color = BrandWhite,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Your chart above reflects your live credit limits & coins.",
                        color = TextMutedDark,
                        fontFamily = BodyFontFamily,
                        fontSize = 12.sp
                    )
                }
            }
        } else {
            items(filteredTransactions) { tx ->
                val isRepayment = tx.type == "repayment"
                val isExtension = tx.type == "extension"
                val badgeCol = when {
                    isRepayment -> ChartLime
                    isExtension -> ChartBlue
                    else -> ChartPurple
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(SurfaceDark)
                        .border(1.dp, BorderDark, RoundedCornerShape(20.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(badgeCol),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = when {
                                isRepayment -> Icons.Rounded.ArrowUpward
                                isExtension -> Icons.Rounded.Update
                                else -> Icons.Rounded.ArrowDownward
                            },
                            contentDescription = null,
                            tint = BrandCarbon,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tx.title,
                            color = BrandWhite,
                            fontFamily = BodyFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tx.date,
                            color = TextMutedDark,
                            fontFamily = BodyFontFamily,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "${if (isRepayment) "+" else "-"}₹${tx.amount.toInt()}",
                        color = if (isRepayment) BrandLime else BrandWhite,
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }

        // 6. Bottom underlined link (exact mirror of "View activity details")
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Download CSV statement",
                    color = BrandWhite,
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable { downloadCsvStatement(context, transactions) }
                )
            }
        }
    }
}

private fun csvCell(value: String): String {
    // M-10 fix: guard against spreadsheet formula injection and escape embedded quotes
    val guarded = if (value.isNotEmpty() && value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
        "'$value"
    } else {
        value
    }
    return "\"${guarded.replace("\"", "\"\"")}\""
}

private fun downloadCsvStatement(context: Context, transactions: List<TransactionEntity>) {
    try {
        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportsDir, "Creditbuddy_Statement.csv")
        val stream = FileOutputStream(file)
        val sb = java.lang.StringBuilder()
        sb.append("ID,Date,Title,Type,Amount\n")
        transactions.forEach { tx ->
            sb.append(
                listOf(
                    csvCell(tx.id),
                    csvCell(tx.date),
                    csvCell(tx.title),
                    csvCell(tx.type),
                    csvCell(tx.amount.toString())
                ).joinToString(",")
            ).append("\n")
        }
        stream.write(sb.toString().toByteArray(Charsets.UTF_8))
        stream.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "text/csv")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share Transaction Statement"))
    } catch (_: Exception) {
        // Ignore export failure without logging sensitive statement contents
    }
}
