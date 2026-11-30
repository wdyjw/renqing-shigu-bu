package com.renqingshigu.app.ui.common

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

/** 让 TalkBack 把 “¥600” 读成 “600 元”，而不是符号和数字拼读。 */
fun Modifier.moneySemantics(cents: Long): Modifier = semantics {
    contentDescription = moneyDescription(cents)
}
