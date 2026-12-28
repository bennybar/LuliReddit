package com.bennybar.luli_for_reddit.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

/**
 * Material Symbols' rounded "home", outlined and filled, in place of the older Material
 * Icons house (#518), as [SearchIcon]. Paths in the symbols' 960-unit grid, from -960.
 */
val HomeOutlinedIcon: ImageVector = symbol(
    "HomeOutlinedRounded",
    "M240-200h120v-200q0-17 11.5-28.5T400-440h160q17 0 28.5 11.5T600-400v200h120v-360L480-740 240-560v360Zm-80 0v-360q0-19 8.5-36t23.5-28l240-180q21-16 48-16t48 16l240 180q15 11 23.5 28t8.5 36v360q0 33-23.5 56.5T720-120H560q-17 0-28.5-11.5T520-160v-200h-80v200q0 17-11.5 28.5T400-120H240q-33 0-56.5-23.5T160-200Zm320-270Z",
)

val HomeFilledIcon: ImageVector = symbol(
    "HomeFilledRounded",
    "M160-200v-360q0-19 8.5-36t23.5-28l240-180q21-16 48-16t48 16l240 180q15 11 23.5 28t8.5 36v360q0 33-23.5 56.5T720-120H600q-17 0-28.5-11.5T560-160v-200q0-17-11.5-28.5T520-400h-80q-17 0-28.5 11.5T400-360v200q0 17-11.5 28.5T360-120H240q-33 0-56.5-23.5T160-200Z",
)

/** Three rows in a box, outlined as the other category icons in Settings (#541): Material Symbols' "data table". */
val DataTableIcon: ImageVector = symbol(
    "DataTableRounded",
    "M200-120q-33 0-56.5-23.5T120-200v-560q0-33 23.5-56.5T200-840h560q33 0 56.5 23.5T840-760v560q0 33-23.5 56.5T760-120H200Z" +
        "M200-760v133h560v-133H200ZM200-547v134h560v-134H200ZM200-333v133h560v-133H200Z" +
        "M240-733h80v80h-80v-80ZM240-520h80v80h-80v-80ZM240-307h80v80h-80v-80Z",
)

private fun symbol(name: String, path: String): ImageVector = ImageVector.Builder(name, 24.dp, 24.dp, 960f, 960f).apply {
    group(translationY = 960f) {
        addPath(PathParser().parsePathString(path).toNodes(), fill = SolidColor(Color.Black))
    }
}.build()
