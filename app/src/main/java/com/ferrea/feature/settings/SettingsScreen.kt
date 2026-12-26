package com.ferrea.feature.settings

import com.ferrea.core.ui.components.AppLoadingIndicator
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferrea.core.ui.components.FullscreenScaffold
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.feature.settings.components.SettingDetailSheet
import com.ferrea.feature.settings.components.SettingsList
import com.ferrea.feature.settings.components.ThemeColorSheet
import com.ferrea.feature.settings.model.SettingId
import com.ferrea.feature.settings.model.settingsCatalog
import androidx.compose.ui.res.stringResource
import com.ferrea.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var openedSettingIdName by rememberSaveable { mutableStateOf<String?>(null) }
    var showThemeColorSheet by rememberSaveable { mutableStateOf(false) }
    var showResetConfirmation by rememberSaveable { mutableStateOf(false) }

    val applySettings: ((AppSettings) -> AppSettings) -> Unit = { transform ->
        viewModel.updateSettings(transform)
    }

    val listState = rememberLazyListState()

    FullscreenScaffold(
        title = stringResource(R.string.settings_title),
        onBack = { onBack?.invoke() },
        scrollState = listState,
        modifier = modifier
    ) { bottomInset ->
        when (val state = uiState) {
            is SettingsUiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AppLoadingIndicator()
                }
            }
            is SettingsUiState.Success -> {
                val settings = state.settings

                SettingsList(
                    listState = listState,
                    bottomInset = bottomInset,
                    sections = settingsCatalog,
                    settings = settings,
                    onUpdate = applySettings,
                    onOpen = { id ->
                        when (id) {
                            SettingId.THEME_COLORS -> showThemeColorSheet = true
                            SettingId.RESET_ADVANCED -> showResetConfirmation = true
                            else -> openedSettingIdName = id.name
                        }
                    }
                )

                openedSettingIdName?.let { idName ->
                    val id = SettingId.valueOf(idName)
                    val setting = settingsCatalog.flatMap { it.settings }.firstOrNull { it.id == id }

                    if (setting != null) {
                        SettingDetailSheet(
                            setting = setting,
                            settings = settings,
                            onUpdate = applySettings,
                            onDismiss = { openedSettingIdName = null }
                        )
                    } else {
                        openedSettingIdName = null
                    }
                }

                if (showThemeColorSheet) {
                    ThemeColorSheet(
                        settings = settings,
                        onSettingsChange = { updatedSettings -> applySettings { updatedSettings } },
                        onDismissRequest = { showThemeColorSheet = false }
                    )
                }

                if (showResetConfirmation) {
                    AlertDialog(
                        onDismissRequest = { showResetConfirmation = false },
                        title = { Text(stringResource(R.string.settings_reset_title)) },
                        text = { Text(stringResource(R.string.settings_reset_body)) },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val defaults = AppSettings()
                                    applySettings { current ->
                                        current.copy(
                                            formulaModel = defaults.formulaModel,
                                            plateauThreshold = defaults.plateauThreshold,
                                            matrixSpread = defaults.matrixSpread,
                                            backOffLevel = defaults.backOffLevel,
                                            graphDepth = defaults.graphDepth,
                                            suggestedLimit = defaults.suggestedLimit
                                        )
                                    }
                                    showResetConfirmation = false
                                }
                            ) {
                                Text(stringResource(R.string.settings_reset_action))
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showResetConfirmation = false }) {
                                Text(stringResource(R.string.common_cancel))
                            }
                        }
                    )
                }
            }
        }
    }
}
