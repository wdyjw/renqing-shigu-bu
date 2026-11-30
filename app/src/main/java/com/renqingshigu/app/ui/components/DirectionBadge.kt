package com.renqingshigu.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.ui.theme.BlueInk
import com.renqingshigu.app.ui.theme.BlueTint
import com.renqingshigu.app.ui.theme.OrangeInk
import com.renqingshigu.app.ui.theme.OrangeTint

@Composable
fun DirectionBadge(
    direction: Direction,
    modifier: Modifier = Modifier
) {
    val isIn = direction == Direction.IN
    Surface(
        modifier = modifier.clearAndSetSemantics {
            contentDescription = if (isIn) "收礼" else "送礼"
        },
        shape = RoundedCornerShape(percent = 50),
        color = if (isIn) BlueTint else OrangeTint
    ) {
        Text(
            text = if (isIn) "收" else "送",
            color = if (isIn) BlueInk else OrangeInk,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
