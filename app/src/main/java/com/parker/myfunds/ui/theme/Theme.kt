package com.parker.myfunds.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val MyFundsColorScheme = darkColorScheme(
    primary = MyFundsGreen,
    onPrimary = MyFundsDark,
    background = MyFundsDark,
    onBackground = MyFundsText,
    surface = MyFundsSurface,
    onSurface = MyFundsText,
    secondary = MyFundsMuted
)

@Composable
fun MyFundsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MyFundsColorScheme,
        content = content
    )
}
