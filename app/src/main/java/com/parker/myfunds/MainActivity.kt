package com.parker.myfunds

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parker.myfunds.ui.theme.MyFundsTheme
import java.text.NumberFormat
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MyFundsTheme {
                MyFundsApp()
            }
        }
    }
}

private data class AppDestination(
    val label: String,
    val icon: ImageVector
)

private val destinations = listOf(
    AppDestination("Home", Icons.Default.Home),
    AppDestination("Activity", Icons.Default.ReceiptLong),
    AppDestination("Budgets", Icons.Default.AccountBalanceWallet),
    AppDestination("Savings", Icons.Default.Savings),
    AppDestination("Reports", Icons.Default.Analytics)
)

@Composable
private fun MyFundsApp() {
    var selectedTab by remember { mutableIntStateOf(0) }

    Scaffold(
        containerColor = AppBackground,
        bottomBar = {
            NavigationBar(
                containerColor = AppSurface,
                contentColor = AppText
            ) {
                destinations.forEachIndexed { index, destination ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            Icon(
                                imageVector = destination.icon,
                                contentDescription = destination.label
                            )
                        },
                        label = { Text(destination.label, fontSize = 10.sp) },
                        alwaysShowLabel = true
                    )
                }
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> DashboardScreen(innerPadding)
            else -> PlaceholderScreen(
                title = destinations[selectedTab].label,
                padding = innerPadding
            )
        }
    }
}

@Composable
private fun DashboardScreen(padding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "YOUR MONEY, IN ONE PLACE",
                    color = AppMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )
                Spacer(Modifier.height(7.dp))
                Text(
                    text = "Good day ✦",
                    color = AppText,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Here’s a clear picture of how your money is doing.",
                    color = AppMuted,
                    fontSize = 12.sp
                )
            }
        }

        BalanceCard()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SummaryCard(
                modifier = Modifier.weight(1f),
                title = "Total income",
                amount = 0.0,
                accent = IncomeGreen
            )
            SummaryCard(
                modifier = Modifier.weight(1f),
                title = "Total expenses",
                amount = 0.0,
                accent = ExpenseRed
            )
        }

        SectionHeading(
            title = "Spending overview",
            subtitle = "YOUR ACTIVITY"
        )
        EmptyPanel(
            title = "Your spending chart will appear here",
            description = "Add a few expenses to see your activity."
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeading(
                title = "Budget limits",
                subtitle = "SPENDING PLAN"
            )
            Text("Manage", color = AccentGreen, fontSize = 12.sp)
        }
        EmptyPanel(
            title = "No budgets set yet",
            description = "Create category limits to keep your spending on track."
        )

        SectionHeading(
            title = "Recent transactions",
            subtitle = "THE LATEST"
        )
        EmptyPanel(
            title = "No transactions yet",
            description = "Your income and expenses will show up here."
        )

        SectionHeading(
            title = "Savings goals",
            subtitle = "YOUR NEXT MILESTONE"
        )
        EmptyPanel(
            title = "Give your savings a purpose",
            description = "Set a target and track your progress along the way."
        )

        Button(
            onClick = { /* Transaction flow will be added in the next stage. */ },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentGreen,
                contentColor = Color(0xFF07110A)
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Text(
                text = "Add transaction",
                modifier = Modifier.padding(start = 8.dp),
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun BalanceCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B2B20))
    ) {
        Column(Modifier.padding(20.dp)) {
            Text("TOTAL BALANCE", color = Color(0xFFB6C9BA), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
            Spacer(Modifier.height(10.dp))
            Text(
                text = formatCedis(0.0),
                color = Color.White,
                fontSize = 31.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(7.dp))
            Text("Your current available balance", color = Color(0xFFB6C9BA), fontSize = 11.sp)
        }
    }
}

@Composable
private fun SummaryCard(
    modifier: Modifier = Modifier,
    title: String,
    amount: Double,
    accent: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = AppSurface)
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(title, color = AppMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Text(
                text = formatCedis(amount),
                color = accent,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun SectionHeading(
    title: String,
    subtitle: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = subtitle,
            color = AppMuted,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.3.sp
        )
        Text(
            text = title,
            color = AppText,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun EmptyPanel(
    title: String,
    description: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppSurface,
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(19.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(title, color = AppText, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(description, color = AppMuted, fontSize = 11.sp, lineHeight = 17.sp)
        }
    }
}

@Composable
private fun PlaceholderScreen(
    title: String,
    padding: PaddingValues
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
            .padding(padding)
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = AppText, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "This section is part of the native rebuild and is coming next.",
            color = AppMuted,
            fontSize = 13.sp
        )
    }
}

private fun formatCedis(amount: Double): String {
    return NumberFormat.getCurrencyInstance(Locale("en", "GH")).format(amount)
}

private val AppBackground = Color(0xFF0D120F)
private val AppSurface = Color(0xFF141B17)
private val AppText = Color(0xFFF1F5F1)
private val AppMuted = Color(0xFF91A096)
private val AccentGreen = Color(0xFF83D49A)
private val IncomeGreen = Color(0xFF83D49A)
private val ExpenseRed = Color(0xFFF09A9A)
