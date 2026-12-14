package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

data class NavItem(
    val title: String,
    val icon: ImageVector,
    val badgeCount: Int = 0,
    val isAlertBadge: Boolean = false
)

@Composable
fun SidebarNavigation(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
    unreturnedCount: Int = 0,
    overdueCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    val topNavItems = listOf(
        NavItem(
            title = "UNRETURNED",
            icon = Icons.Default.HourglassTop,
            badgeCount = unreturnedCount,
            isAlertBadge = overdueCount > 0
        ),
        NavItem("HOME", Icons.Default.Home),
        NavItem("RETAIL SALES", Icons.Default.ShoppingCart),
        NavItem("SUIT HIRE", Icons.Default.CalendarMonth),
        NavItem("TAILOR MADE SUITS", Icons.Default.Checkroom),
        NavItem("REPAIRS & ALTERATIONS", Icons.Default.ContentCut),
        NavItem("DRY CLEANING", Icons.Default.LocalLaundryService),
        NavItem("HOUSEHOLD", Icons.Default.OtherHouses),
        NavItem("CUSTOMERS", Icons.Default.PersonOutline),
        NavItem("LOYALTY RE-ENGAGEMENT", Icons.Default.Loyalty),
        NavItem("ORDER HISTORY", Icons.Default.ReceiptLong)
    )

    val bottomNavItems = listOf(
        NavItem("INVENTORY", Icons.Default.Inventory2),
        NavItem("REPORTS", Icons.AutoMirrored.Filled.Article)
    )

    Box(
        modifier = modifier
            .width(112.dp)
            .fillMaxHeight()
            .background(DarkSidebarBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            topNavItems.forEach { item ->
                NavTileItem(item = item, selectedTab = selectedTab, onTabSelected = onTabSelected)
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 14.dp),
                thickness = 1.dp,
                color = Color(0xFF2A2A2A)
            )
            Spacer(modifier = Modifier.height(6.dp))

            bottomNavItems.forEach { item ->
                NavTileItem(item = item, selectedTab = selectedTab, onTabSelected = onTabSelected)
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun NavTileItem(
    item: NavItem,
    selectedTab: String,
    onTabSelected: (String) -> Unit
) {
    val isSelected = item.title == selectedTab ||
            (item.title == "UNRETURNED" && (selectedTab == "UNRETURNED" || selectedTab == "UNRETURNED SUITS")) ||
            (item.title == "UNRETURNED SUITS" && (selectedTab == "UNRETURNED" || selectedTab == "UNRETURNED SUITS")) ||
            (item.title == "SUIT HIRE" && selectedTab == "RENTALS") ||
            (item.title == "RENTALS" && selectedTab == "SUIT HIRE")
    val animatedBgColor by animateColorAsState(
        targetValue = if (isSelected) DarkSidebarSelected else Color.Transparent,
        label = "navBgColor"
    )
    val contentColor = if (isSelected) GoldPrimary else TextGrayMuted

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .background(animatedBgColor, RoundedCornerShape(6.dp))
            .clickable { onTabSelected(item.title) }
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag("nav_item_${item.title.lowercase().replace(" ", "_").replace("&", "and")}"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(28.dp)
                        .background(GoldPrimary, RoundedCornerShape(2.dp))
                )
            } else {
                Spacer(modifier = Modifier.width(3.dp))
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(contentAlignment = Alignment.TopEnd) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )

                    if (item.badgeCount > 0) {
                        Box(
                            modifier = Modifier
                                .offset(x = 10.dp, y = (-6).dp)
                                .background(
                                    if (item.isAlertBadge) Color(0xFFDC2626) else GoldPrimary,
                                    RoundedCornerShape(8.dp)
                                )
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = if (item.badgeCount > 99) "99+" else "${item.badgeCount}",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                color = if (item.isAlertBadge) Color.White else GoldOnPrimary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.title,
                    color = contentColor,
                    fontSize = 9.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    lineHeight = 11.sp,
                    maxLines = 2
                )
            }
            
            Spacer(modifier = Modifier.width(3.dp))
        }
    }
}
