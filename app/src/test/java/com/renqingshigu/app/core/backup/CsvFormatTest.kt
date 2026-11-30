package com.renqingshigu.app.core.backup

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CsvFormatTest {

    @Test
    fun escapesQuotesCommasAndNewlines() {
        assertThat(csvEscape("普通")).isEqualTo("\"普通\"")
        assertThat(csvEscape("张,伟")).isEqualTo("\"张,伟\"")
        assertThat(csvEscape("他说\"好\"")).isEqualTo("\"他说\"\"好\"\"\"")
        assertThat(csvEscape("第一行\n第二行")).isEqualTo("\"第一行\n第二行\"")
    }

    @Test
    fun formatsCentsAsYuanWithTwoDecimals() {
        assertThat(centsToYuan(60_000)).isEqualTo("600.00")
        assertThat(centsToYuan(605)).isEqualTo("6.05")
        assertThat(centsToYuan(0)).isEqualTo("0.00")
    }
}
