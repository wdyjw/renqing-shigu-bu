package com.renqingshigu.app.ui.common

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FormattersTest {

    @Test
    fun moneyDescriptionUsesReadableYuan() {
        assertThat(moneyDescription(60_000)).isEqualTo("600 元")
        assertThat(moneyDescription(605)).isEqualTo("6.05 元")
        assertThat(moneyDescription(0)).isEqualTo("0 元")
        assertThat(moneyDescription(-1_200)).isEqualTo("负12 元")
    }

    @Test
    fun compactMoneyUsesWan() {
        assertThat(formatCompactMoney(480_000)).isEqualTo("4,800")
        assertThat(formatCompactMoney(1_000_000)).isEqualTo("1万")
        assertThat(formatCompactMoney(1_250_000)).isEqualTo("1.3万")
    }

    @Test
    fun moneyFormattingGroupsAndKeepsCents() {
        assertThat(formatMoney(0)).isEqualTo("¥0")
        assertThat(formatMoney(60_000)).isEqualTo("¥600")
        assertThat(formatMoney(60_550)).isEqualTo("¥605.50")
        assertThat(signedMoney(60_000)).isEqualTo("+¥600")
        assertThat(signedMoney(-60_000)).isEqualTo("-¥600")
    }
}
