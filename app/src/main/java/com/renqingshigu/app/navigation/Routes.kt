package com.renqingshigu.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.ui.graphics.vector.ImageVector
import com.renqingshigu.app.core.model.Direction

enum class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    HOME("home", "首页", Icons.Filled.Home),
    EVENTS("events", "事件", Icons.Filled.DateRange),
    PEOPLE("people", "人员", Icons.Filled.Person),
    STATS("stats", "统计", Icons.AutoMirrored.Filled.List),
    SETTINGS("settings", "设置", Icons.Filled.Settings)
}

object AppRoutes {
    const val EVENT_DETAIL = "event/{eventId}"
    const val EVENT_CREATE = "event-create?direction={direction}&personId={personId}"
    private const val EVENT_CREATE_BASE = "event-create"

    const val PERSON_DETAIL = "person/{personId}"
    const val PERSON_CREATE = "person-create"

    const val ENTRY = "entry/{eventId}?personId={personId}"
    const val SEARCH = "search"
    const val PERMISSIONS = "permissions"
    const val BACKUP = "backup"
    const val TRASH = "trash"

    fun eventDetail(eventId: String): String = "event/$eventId"

    /**
     * 新建事件。[direction] 非空时，保存后直接进入该事件的快速录入；
     * [personId] 非空时，保存后带着该人员进入录入。
     */
    fun eventCreate(
        direction: Direction? = null,
        personId: String? = null
    ): String {
        val params = buildList {
            direction?.let { add("direction=${it.wire}") }
            personId?.takeIf { it.isNotBlank() }?.let { add("personId=$it") }
        }
        return if (params.isEmpty()) {
            EVENT_CREATE_BASE
        } else {
            "$EVENT_CREATE_BASE?${params.joinToString("&")}"
        }
    }

    fun personDetail(personId: String): String = "person/$personId"

    fun entry(eventId: String, personId: String? = null): String =
        if (personId.isNullOrBlank()) {
            "entry/$eventId"
        } else {
            "entry/$eventId?personId=$personId"
        }

    val TOP_LEVEL_ROUTES: Set<String> =
        TopLevelDestination.entries.map { it.route }.toSet()
}
