package com.ferrea.core.ui.components.nav

import com.ferrea.core.designsystem.AppSizes
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DrawerValue
import com.ferrea.core.ui.utils.AppMotion
import kotlinx.coroutines.delay
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@Composable
fun AppSidebar(
    drawerState: DrawerState,
    scope: CoroutineScope,
    onSettingsClick: () -> Unit,
    onExerciseLibraryClick: () -> Unit,
    onTutorialClick: () -> Unit,
    onSupportClick: () -> Unit,
    onAboutClick: () -> Unit,
    onBackupClick: () -> Unit,
    isSupporter: Boolean = false,
    showSupport: Boolean = true,
) {
    val navigateAndClose: (() -> Unit) -> Unit = { navigate ->
        navigate()
        scope.launch {
            delay(AppMotion.DrawerSnapDelayMs)
            drawerState.snapTo(DrawerValue.Closed)
        }
    }

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surface,
    ) {
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Ferrea",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )

            if (isSupporter) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Handshake,
                            contentDescription = null,
                            modifier = Modifier.size(AppSizes.IconInline)
                        )
                        Text(
                            text = stringResource(R.string.sidebar_supporter),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        NavigationDrawerItem(
            label = { Text(stringResource(R.string.sidebar_library)) },
            selected = false,
            icon = {
                Icon(
                    Icons.Default.FitnessCenter,
                    contentDescription = stringResource(R.string.sidebar_library)
                )
            },
            onClick = { navigateAndClose(onExerciseLibraryClick) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        NavigationDrawerItem(
            label = { Text(stringResource(R.string.sidebar_guide)) },
            selected = false,
            icon = { Icon(Icons.AutoMirrored.Filled.Help, contentDescription = stringResource(R.string.sidebar_guide)) },
            onClick = {
                scope.launch { drawerState.close() }
                onTutorialClick()
            },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        NavigationDrawerItem(
            label = { Text(stringResource(R.string.sidebar_backup)) },
            selected = false,
            icon = { Icon(Icons.Default.Backup, contentDescription = stringResource(R.string.sidebar_backup)) },
            onClick = { navigateAndClose(onBackupClick) },
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        Spacer(modifier = Modifier.weight(1f))

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 28.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        if (showSupport) {
            NavigationDrawerItem(
                label = { Text(stringResource(R.string.sidebar_support)) },
                selected = false,
                icon = { Icon(Icons.Default.Handshake, contentDescription = null) },
                onClick = { navigateAndClose(onSupportClick) },
                modifier = Modifier
                    .padding(NavigationDrawerItemDefaults.ItemPadding)
            )
        }

        NavigationDrawerItem(
            label = { Text(stringResource(R.string.sidebar_about)) },
            selected = false,
            icon = { Icon(Icons.Default.Info, contentDescription = stringResource(R.string.sidebar_about)) },
            onClick = { navigateAndClose(onAboutClick) },
            modifier = Modifier
                .padding(NavigationDrawerItemDefaults.ItemPadding)
        )

        NavigationDrawerItem(
            label = { Text(stringResource(R.string.settings_title)) },
            selected = false,
            icon = { Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings_title)) },
            onClick = { navigateAndClose(onSettingsClick) },
            modifier = Modifier
                .padding(NavigationDrawerItemDefaults.ItemPadding)
                .padding(bottom = 12.dp)
        )
    }
}
