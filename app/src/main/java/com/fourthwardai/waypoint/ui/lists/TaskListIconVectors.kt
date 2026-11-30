package com.fourthwardai.waypoint.ui.lists

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.HomeRepairService
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.ui.graphics.vector.ImageVector
import com.fourthwardai.waypoint.domain.TaskListIcon

val TaskListIcon.imageVector: ImageVector
    get() = when (this) {
        TaskListIcon.Checklist -> Icons.Outlined.Checklist
        TaskListIcon.Shopping -> Icons.Outlined.ShoppingBag
        TaskListIcon.HomeRepair -> Icons.Outlined.HomeRepairService
        TaskListIcon.Car -> Icons.Outlined.DirectionsCar
        TaskListIcon.Work -> Icons.Outlined.WorkOutline
        TaskListIcon.Book -> Icons.AutoMirrored.Outlined.MenuBook
    }
