package com.lumenote.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lumenote.app.R
import com.lumenote.app.ui.components.LumeBackground
import com.lumenote.app.ui.components.lumeGlassSource
import com.lumenote.app.ui.components.PageHeader
import com.lumenote.app.ui.components.SettingsRow
import com.lumenote.app.ui.components.ThinDivider
import com.lumenote.app.ui.theme.LumeBlue

@Composable
fun MyScreen(
    onOpenRecords: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LumeBackground(modifier = modifier.lumeGlassSource("my-content")) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            PageHeader(
                title = stringResource(R.string.my_heading),
                subtitle = stringResource(R.string.product_name),
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 0.dp,
            ) {
                Column {
                    SettingsRow(
                        title = stringResource(R.string.records),
                        icon = Icons.Outlined.BarChart,
                        iconColor = LumeBlue,
                        onClick = onOpenRecords,
                    ) {
                        Icon(
                            Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ThinDivider()
                    SettingsRow(
                        title = stringResource(R.string.settings),
                        icon = Icons.Outlined.Settings,
                        iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onOpenSettings,
                    ) {
                        Icon(
                            Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
