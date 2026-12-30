package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppPreferences
import com.example.data.AspectPreset
import com.example.data.GridStyle
import com.example.ui.theme.ChalkText
import com.example.ui.theme.EditorialSerif
import com.example.ui.theme.ElevatedGraphite
import com.example.ui.theme.HairlineDark
import com.example.ui.theme.MatteCarbon
import com.example.ui.theme.ObsidianStage
import com.example.ui.theme.OpticalVermilion
import com.example.ui.theme.PewterMeta

@Composable
fun SettingsSheetContent(
    preferences: AppPreferences,
    onClose: () -> Unit,
    onOpenPaywall: (String) -> Unit,
    onUpdateAspect: (AspectPreset) -> Unit,
    onUpdateGrid: (GridStyle) -> Unit,
    onUpdateHaptics: (Boolean) -> Unit,
    onUpdateSaveOriginal: (Boolean) -> Unit,
    onResetSamples: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MatteCarbon)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("STUDIO", style = MaterialTheme.typography.labelSmall, color = PewterMeta)
                Text(
                    text = "Settings",
                    fontFamily = EditorialSerif,
                    fontSize = 28.sp,
                    color = ChalkText
                )
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Outlined.Close, contentDescription = "Close settings", tint = ChalkText)
            }
        }

        // Pro membership card
        Surface(
            onClick = {
                onClose()
                onOpenPaywall("Viewfinder Pro")
            },
            color = ElevatedGraphite,
            shape = RoundedCornerShape(4.dp),
            border = BorderStroke(
                1.dp,
                if (preferences.isPro) ChalkText.copy(alpha = 0.55f) else OpticalVermilion.copy(alpha = 0.7f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_pro_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .background(OpticalVermilion, CircleShape)
                        )
                        Text(
                            text = if (preferences.isPro) "Viewfinder Pro Active" else "Upgrade to Viewfinder Pro",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ChalkText
                        )
                    }
                    Text(
                        text = if (preferences.isPro) {
                            "${preferences.subscriptionTier.label} · ${preferences.subscriptionTier.priceText}"
                        } else {
                            "Yearly $29.99/yr · Monthly $6.99/mo"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = PewterMeta
                    )
                }
                Text(
                    text = if (preferences.isPro) "MANAGE" else "VIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChalkText
                )
            }
        }

        HorizontalDivider(color = HairlineDark)

        // Default aspect ratio
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("DEFAULT ASPECT RATIO", style = MaterialTheme.typography.labelSmall, color = PewterMeta)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    AspectPreset.RATIO_4_5,
                    AspectPreset.RATIO_3_4,
                    AspectPreset.RATIO_1_1,
                    AspectPreset.RATIO_3_2
                ).forEach { aspect ->
                    val selected = preferences.defaultAspect == aspect
                    Surface(
                        onClick = { onUpdateAspect(aspect) },
                        color = if (selected) ChalkText else Color.Transparent,
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, if (selected) ChalkText else HairlineDark),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = aspect.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) ObsidianStage else PewterMeta
                            )
                        }
                    }
                }
            }
        }

        // Default grid style
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("DEFAULT GRID OVERLAY", style = MaterialTheme.typography.labelSmall, color = PewterMeta)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GridStyle.entries.forEach { grid ->
                    val selected = preferences.defaultGrid == grid
                    Surface(
                        onClick = { onUpdateGrid(grid) },
                        color = if (selected) ChalkText else Color.Transparent,
                        shape = RoundedCornerShape(3.dp),
                        border = BorderStroke(1.dp, if (selected) ChalkText else HairlineDark),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = grid.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) ObsidianStage else PewterMeta
                            )
                        }
                    }
                }
            }
        }

        // Toggles
        SettingToggleRow(
            title = "Shutter Haptics",
            subtitle = "Subtle tactile tick when firing shutter",
            checked = preferences.hapticsEnabled,
            onCheckedChange = onUpdateHaptics
        )

        SettingToggleRow(
            title = "Preserve Original Frame",
            subtitle = "Keep unedited master copy for non-destructive edits",
            checked = preferences.saveOriginalCopy,
            onCheckedChange = onUpdateSaveOriginal
        )

        HorizontalDivider(color = HairlineDark)

        OutlinedButton(
            onClick = {
                onResetSamples()
                onClose()
            },
            border = BorderStroke(1.dp, HairlineDark),
            shape = RoundedCornerShape(3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("settings_reset_samples_button")
        ) {
            Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = PewterMeta, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(8.dp))
            Text("RESET ARCHIVE TO SAMPLE FRAMES", style = MaterialTheme.typography.labelSmall, color = PewterMeta)
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, color = ChalkText)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = PewterMeta)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianStage,
                checkedTrackColor = ChalkText,
                uncheckedThumbColor = PewterMeta,
                uncheckedTrackColor = ElevatedGraphite
            )
        )
    }
}
