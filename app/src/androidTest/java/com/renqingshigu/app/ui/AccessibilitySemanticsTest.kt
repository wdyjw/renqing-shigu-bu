package com.renqingshigu.app.ui

import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.renqingshigu.app.core.model.Direction
import com.renqingshigu.app.ui.common.moneySemantics
import com.renqingshigu.app.ui.components.DirectionBadge
import com.renqingshigu.app.ui.theme.RenqingTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccessibilitySemanticsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun directionBadgeReadsAsFullWord() {
        composeRule.setContent {
            RenqingTheme {
                DirectionBadge(Direction.IN)
            }
        }

        composeRule.onNodeWithContentDescription("收礼").assertExists()
    }

    @Test
    fun moneyReadsAsYuanNotSymbol() {
        composeRule.setContent {
            RenqingTheme {
                Text("¥600", modifier = Modifier.moneySemantics(60_000))
            }
        }

        composeRule.onNodeWithContentDescription("600 元").assertExists()
    }
}
