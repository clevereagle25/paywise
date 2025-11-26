package com.example.spendtracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.spendtracker.ui.theme.PrimaryGreen

@Composable
fun BarChartPlaceholder(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        repeat(7) {
            Box(
                modifier = Modifier
                    .width(12.dp)
                    .height((40..100).random().dp)
                    .background(PrimaryGreen.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
            )
        }
    }
}

@Composable
fun DonutChartPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.size(100.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .background(Color.LightGray, CircleShape)
        )
        Box(
            modifier = Modifier
                .size(60.dp)
                .background(Color.White, CircleShape)
        )
        Text("Chart")
    }
}
