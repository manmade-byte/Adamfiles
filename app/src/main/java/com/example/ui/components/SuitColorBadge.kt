package com.example.ui.components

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GoldPrimary

fun getSuitColorSwatch(colorName: String): Color {
    val lower = colorName.lowercase()
    return when {
        lower.contains("black") -> Color(0xFF1E293B)
        lower.contains("navy") || lower.contains("ink") || lower.contains("airforce") -> Color(0xFF1E3A8A)
        lower.contains("royal blue") || lower.contains("blue") -> Color(0xFF2563EB)
        lower.contains("anthracite") || lower.contains("charcoal") -> Color(0xFF334155)
        lower.contains("grey") || lower.contains("gray") -> Color(0xFF64748B)
        lower.contains("beige") || lower.contains("tan") -> Color(0xFFD97706)
        lower.contains("green") || lower.contains("forest") -> Color(0xFF15803D)
        lower.contains("white") -> Color(0xFFF8FAFC)
        lower.contains("teal") -> Color(0xFF0D9488)
        lower.contains("burgundy") || lower.contains("wine") || lower.contains("red") -> Color(0xFF991B1B)
        else -> GoldPrimary
    }
}

@Composable
fun SuitColorBadge(
    colorName: String,
    modifier: Modifier = Modifier,
    badgeBg: Color = Color(0xFFF1F5F9),
    textColor: Color = Color(0xFF0F172A),
    dotSize: Dp = 8.dp,
    fontSizeInt: Int = 11
) {
    if (colorName.isBlank()) return
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(badgeBg)
            .border(0.5.dp, Color(0xFFCBD5E1), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(dotSize)
                .clip(CircleShape)
                .background(getSuitColorSwatch(colorName))
                .border(0.5.dp, Color.White, CircleShape)
        )
        Text(
            text = colorName,
            fontSize = fontSizeInt.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}
