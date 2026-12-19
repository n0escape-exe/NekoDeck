/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package com.noescape.nekodeck.ui.screens.settings

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter

@Immutable
internal data class SettingsGroup(
    val key: String,
    val title: String,
    val items: List<SettingsItem>,
    val quickAccessItems: List<SettingsItem> = emptyList(),
)

@Immutable
internal data class SettingsItem(
    val key: String,
    val icon: Painter,
    val title: String,
    val subtitle: String,
    val accentColor: Color,
    val badge: String? = null,
    val showUpdateIndicator: Boolean = false,
    val onClick: () -> Unit,
)
