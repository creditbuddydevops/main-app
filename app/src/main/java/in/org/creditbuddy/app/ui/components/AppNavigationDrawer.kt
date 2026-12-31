package `in`.org.creditbuddy.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.org.creditbuddy.app.Screen
import `in`.org.creditbuddy.app.data.UserEntity
import `in`.org.creditbuddy.app.theme.*

@Composable
fun AppNavigationDrawer(
    user: UserEntity,
    isDarkTheme: Boolean,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onResetData: () -> Unit,
    onSignOut: () -> Unit,
    onCloseDrawer: () -> Unit
) {
    val palette = paletteFor(isDarkTheme)

    ModalDrawerSheet(
        drawerContainerColor = palette.background,
        drawerContentColor = palette.textPrimary,
        modifier = Modifier.width(308.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                // Header Profile Card in Acid Lime
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(BrandLime)
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(BrandCarbon),
                            contentAlignment = Alignment.Center
                        ) {
                            val initials = if (user.name.isNotBlank()) {
                                user.name.split(" ").mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }.take(2).joinToString("")
                            } else "CB"
                            Text(
                                text = initials,
                                color = BrandLime,
                                fontFamily = DisplayFontFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column {
                            Text(
                                text = user.name.ifBlank { "Creditbuddy Member" },
                                color = BrandCarbon,
                                fontFamily = DisplayFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = user.phone.ifBlank { user.email.ifBlank { "Verified Account" } },
                                color = BrandCarbon.copy(alpha = 0.72f),
                                fontFamily = BodyFontFamily,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill("CIBIL ${user.cibilScore}", BrandCarbon, BrandLime)
                        StatusPill("KYC Verified", BrandPurple, BrandCarbon)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pressScale(onClick = onToggleTheme)
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.DarkMode else Icons.Rounded.LightMode,
                            contentDescription = "Theme Toggle",
                            tint = palette.purpleTextOnSurface
                        )
                        Text(
                            text = if (isDarkTheme) "Dark theme" else "Light theme",
                            color = palette.textPrimary,
                            fontFamily = BodyFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Switch(
                        checked = isDarkTheme,
                        onCheckedChange = { onToggleTheme() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = BrandCarbon,
                            checkedTrackColor = BrandLime,
                            uncheckedThumbColor = BrandWhite,
                            uncheckedTrackColor = BrandPurple
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                val navItems = listOf(
                    Screen.Home, Screen.Borrow, Screen.Earn,
                    Screen.Learn, Screen.Transactions, Screen.Profile
                )

                navItems.forEach { screen ->
                    val isSelected = currentRoute == screen.route
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = screen.icon,
                                contentDescription = screen.title,
                                tint = if (isSelected) BrandCarbon else palette.textSecondary
                            )
                        },
                        label = {
                            Text(
                                text = screen.title,
                                color = if (isSelected) BrandCarbon else palette.textPrimary,
                                fontFamily = BodyFontFamily,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        selected = isSelected,
                        onClick = {
                            onNavigate(screen.route)
                            onCloseDrawer()
                        },
                        modifier = Modifier.padding(vertical = 2.dp),
                        shape = RoundedCornerShape(999.dp),
                        colors = NavigationDrawerItemDefaults.colors(
                            selectedContainerColor = BrandLime,
                            unselectedContainerColor = Color.Transparent
                        )
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .pressScale(onClick = onResetData)
                        .clip(RoundedCornerShape(999.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(999.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Reset local state",
                        color = palette.textPrimary,
                        fontFamily = BodyFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .pressScale(onClick = onSignOut)
                        .clip(RoundedCornerShape(999.dp))
                        .background(SemanticDangerSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Sign out",
                        color = BrandCarbon,
                        fontFamily = BodyFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
