package com.jadwalstudio.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class BottomNavTab {
    DASHBOARD,
    TUGAS,
    JADWAL
}

private val NavDockBg = Color(0xFFF0ECE5)
private val NavDockBorder = Color(0xFFDFD9CE)
private val NavActiveBg = Color(0xFF4F7366)
private val NavInactiveContent = Color(0xFF5C5648)
private val NavActiveContent = Color.White
private val NavBadgeColor = Color(0xFFD9534F)

/**
 * Bottom Navigation Bar dengan Animasi Sliding Pill (Modern App Transition)
 * - Pil hijau meluncur mulus (spring physics) antar tab seperti aplikasi modern.
 * - Sesuai dengan Figma Smart Animate.
 */
@Composable
fun AppBottomNavigationBar(
    selectedTab: BottomNavTab,
    onNavigateToDashboard: () -> Unit,
    onNavigateToTasks: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    modifier: Modifier = Modifier,
    hasTaskBadge: Boolean = false,
    hasScheduleBadge: Boolean = false,
    isTeacher: Boolean = false
) {
    // Animasi pergeseran posisi X pil hijau aktif (Sliding Indicator Motion)
    val pillOffsetXDp by animateDpAsState(
        targetValue = when (selectedTab) {
            BottomNavTab.DASHBOARD -> 6.dp
            BottomNavTab.TUGAS -> 104.dp
            BottomNavTab.JADWAL -> 202.dp
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "sliding_pill_offset_x"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .width(300.dp)
                .height(58.dp)
                .shadow(
                    elevation = 6.dp,
                    shape = RoundedCornerShape(26.dp),
                    spotColor = Color(0x2B1A201C)
                )
                .border(
                    width = 1.dp,
                    color = NavDockBorder,
                    shape = RoundedCornerShape(26.dp)
                ),
            color = NavDockBg,
            shape = RoundedCornerShape(26.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth().height(58.dp)) {
                // 1. Sliding Green Indicator Pill (Meluncur halus antar tab)
                Box(
                    modifier = Modifier
                        .offset(x = pillOffsetXDp, y = 5.dp)
                        .size(width = 92.dp, height = 48.dp)
                        .background(color = NavActiveBg, shape = RoundedCornerShape(16.dp))
                )

                // 2. Row Interaktif 3 Tab
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .selectableGroup()
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SlidingNavItem(
                        icon = Icons.Rounded.GridView,
                        label = if (isTeacher) "Beranda" else "Dashboard",
                        isSelected = selectedTab == BottomNavTab.DASHBOARD,
                        onClick = onNavigateToDashboard
                    )
                    SlidingNavItem(
                        icon = if (isTeacher) Icons.Rounded.MenuBook else Icons.Rounded.Timer,
                        label = if (isTeacher) "Kelas" else "Tugas",
                        isSelected = selectedTab == BottomNavTab.TUGAS,
                        onClick = onNavigateToTasks,
                        hasBadge = hasTaskBadge
                    )
                    SlidingNavItem(
                        icon = Icons.Rounded.CalendarMonth,
                        label = "Jadwal",
                        isSelected = selectedTab == BottomNavTab.JADWAL,
                        onClick = onNavigateToSchedule,
                        hasBadge = hasScheduleBadge
                    )
                }
            }
        }
    }
}

@Composable
private fun SlidingNavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasBadge: Boolean = false
) {
    val contentColor by animateColorAsState(
        targetValue = if (isSelected) NavActiveContent else NavInactiveContent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_content_color"
    )

    Column(
        modifier = modifier
            .width(92.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .selectable(
                selected = isSelected,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            if (hasBadge && !isSelected) {
                Box(
                    modifier = Modifier
                        .offset(x = 4.dp, y = (-2).dp)
                        .size(7.dp)
                        .background(color = NavBadgeColor, shape = CircleShape)
                )
            }
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            color = contentColor,
            fontSize = 11.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}
