package com.bennybar.luli_for_reddit.feature.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bennybar.luli_for_reddit.app
import com.bennybar.luli_for_reddit.feature.home.icon
import com.bennybar.luli_for_reddit.settings.SideBarItem
import com.bennybar.luli_for_reddit.ui.Overlays
import com.bennybar.luli_for_reddit.ui.switchThumb

/**
 * Settings › Side bar entries (#109): which entries show under the side bar's
 * tabs, and in what order. Each change applies at once. Settings can't be
 * switched off: the side bar may be the only way back to it.
 */
internal fun showSideBarItems() {
    Overlays.launch { dismiss ->
        OverlaySheet<Unit>(done = { dismiss() }) { _ ->
            val s by app.settings.state.collectAsStateWithLifecycle()
            val items = s.sideBarItems
            SectionHeader("Side bar entries", "Shown under the tabs, in this order")
            Spacer(Modifier.height(8.dp))
            ReorderGroup(items, { it.item }, app.settings::setSideBarItems) { entry, handle ->
                val locked = entry.item == SideBarItem.SETTINGS
                SettingTile(
                    entry.item.label,
                    subtitle = when {
                        locked -> "Always shown"
                        entry.item == SideBarItem.RECENTLY_VISITED && !s.showRecentlyVisited ->
                            "Hidden everywhere while Data & storage › Recently visited is off"
                        else -> null
                    },
                    icon = entry.item.icon,
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = entry.shown,
                                onCheckedChange = { v -> app.settings.setSideBarItems(items.map { if (it.item == entry.item) it.copy(shown = v) else it }) },
                                enabled = !locked,
                                thumbContent = switchThumb(entry.shown),
                            )
                            handle()
                        }
                    },
                )
            }
            TextButton(onClick = { app.settings.setSideBarItems(null) }, Modifier.padding(start = 12.dp)) { Text("Reset to default") }
            Spacer(Modifier.height(12.dp))
        }
    }
}
