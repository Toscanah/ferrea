package com.ferrea.feature.settings.components

import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.designsystem.ScreenPadding
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.foundation.lazy.LazyListState
import com.ferrea.core.ui.components.SectionHeader
import com.ferrea.core.ui.components.rows.SegmentedRowPosition
import com.ferrea.core.ui.components.rows.segmentedRowPosition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ferrea.data.local.datastore.AppSettings
import com.ferrea.feature.settings.model.LabelContext
import com.ferrea.feature.settings.model.Setting
import com.ferrea.feature.settings.model.SettingId
import com.ferrea.feature.settings.model.SettingsSection
import androidx.compose.ui.res.stringResource
import com.ferrea.R
import com.ferrea.core.locale.AppLocale
import com.ferrea.core.locale.LanguageFade

@Composable
fun SettingsList(
    sections: List<SettingsSection>,
    settings: AppSettings,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    onOpen: (SettingId) -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    /** Height of the system gesture bar the list runs behind, added at the end of the list. */
    bottomInset: Dp = 0.dp
) {
    val context = LocalContext.current
    val now = remember { System.currentTimeMillis() }
    val labelContext = remember(context, now) { LabelContext(context, now) }

    // Rechecked on resume, because the user changes this in system settings.
    var notificationsAllowed by remember { mutableStateOf(true) }
    LifecycleResumeEffect(context) {
        notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose { }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = ScreenPadding.ListBottom + bottomInset),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
    ) {
        sections.forEachIndexed { sectionIndex, section ->
            item(key = "header_${section.title}") {
                SectionHeader(title = stringResource(section.title), isFirst = sectionIndex == 0)
            }

            itemsIndexed(section.settings, key = { _, setting -> setting.id.name }) { index, setting ->
                val position = segmentedRowPosition(index, section.settings.size)
                val title = stringResource(setting.title)
                val description = setting.description?.let { stringResource(it) }
                when (setting) {
                    is Setting.LanguageSetting -> {
                        SettingDropdownRow(
                            title = title,
                            description = description,
                            selectedOption = setting.label(AppLocale.language, labelContext),
                            options = setting.options,
                            labelForOption = { setting.label(it, labelContext) },
                            onOptionSelected = { LanguageFade.change(it) },
                            position = position
                        )
                    }
                    is Setting.ChoiceSetting<*> -> {
                        // A choice with an explanation opens its sheet (where the text is); a plain one is a menu.
                        if (setting.explanationBlocks.isNotEmpty()) {
                            @Suppress("UNCHECKED_CAST")
                            SettingExplainedRow(
                                title = title,
                                description = description,
                                value = (setting as Setting.ChoiceSetting<Any>).label(setting.getValue(settings), labelContext),
                                onClick = { onOpen(setting.id) },
                                position = position
                            )
                        } else {
                            RenderChoiceSetting(setting, settings, labelContext, onUpdate, position)
                        }
                    }
                    is Setting.ToggleSetting -> {
                        val isBlocked = setting.id == SettingId.ACTIVE_SESSION_NOTIFICATION &&
                            setting.getValue(settings) && !notificationsAllowed

                        SettingSwitchRow(
                            title = title,
                            description = if (isBlocked) {
                                stringResource(R.string.settings_notifications_blocked)
                            } else {
                                description
                            },
                            checked = setting.getValue(settings) && !isBlocked,
                            onCheckedChange = { checked ->
                                if (isBlocked) {
                                    openNotificationSettings(context)
                                } else {
                                    onUpdate { setting.transform(it, checked) }
                                }
                            },
                            position = position
                        )
                    }
                    is Setting.IntSliderSetting -> {
                        SettingExplainedRow(
                            title = title,
                            description = description,
                            value = setting.label(setting.getValue(settings), labelContext),
                            onClick = { onOpen(setting.id) },
                            position = position
                        )
                    }
                    is Setting.ActionSetting -> {
                        if (setting.id == SettingId.RESET_ADVANCED) {
                            SettingButtonRow(
                                title = title,
                                onClick = { onOpen(setting.id) },
                                position = position
                            )
                        } else {
                            SettingActionRow(
                                title = title,
                                description = description,
                                actionLabel = setting.label(settings, labelContext),
                                onClick = { onOpen(setting.id) },
                                position = position
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun openNotificationSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
    )
}

@Composable
private fun <T> RenderChoiceSetting(
    setting: Setting.ChoiceSetting<T>,
    settings: AppSettings,
    labelContext: LabelContext,
    onUpdate: ((AppSettings) -> AppSettings) -> Unit,
    position: SegmentedRowPosition
) {
    SettingDropdownRow(
        title = stringResource(setting.title),
        description = setting.description?.let { stringResource(it) },
        selectedOption = setting.label(setting.getValue(settings), labelContext),
        options = setting.options,
        labelForOption = { setting.label(it, labelContext) },
        onOptionSelected = { selected -> onUpdate { setting.transform(it, selected) } },
        position = position
    )
}
