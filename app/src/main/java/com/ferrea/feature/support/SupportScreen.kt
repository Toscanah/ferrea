package com.ferrea.feature.support

import com.ferrea.core.ui.components.AppLoadingIndicator
import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.designsystem.ScreenPadding
import com.ferrea.core.ui.components.ScreenIntro
import com.ferrea.core.ui.components.SectionHeader
import com.ferrea.app.DevFlags
import com.ferrea.core.ui.utils.AppMotion
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferrea.core.ui.components.FullscreenScaffold
import com.ferrea.core.ui.components.rows.SegmentedRowPosition
import com.ferrea.core.ui.components.rows.SegmentedRowSurface
import com.ferrea.core.ui.components.rows.segmentedRowPosition
import com.ferrea.data.billing.TipOption
import androidx.compose.ui.res.stringResource
import com.ferrea.R
import com.ferrea.core.locale.appString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportScreen(
    onBack: () -> Unit,
    viewModel: SupportViewModel = hiltViewModel()
) {
    val isSupporter by viewModel.isSupporter.collectAsStateWithLifecycle()
    val ownedTipIds by viewModel.ownedTipIds.collectAsStateWithLifecycle()
    val availableTips by viewModel.availableTips.collectAsStateWithLifecycle()
    val tipsUnavailable by viewModel.tipsUnavailable.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val scrollState = rememberScrollState()

    FullscreenScaffold(
        title = stringResource(R.string.sidebar_support),
        onBack = onBack,
        scrollState = scrollState
    ) { bottomInset ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp)
                .padding(bottom = bottomInset),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
        ) {
            ScreenIntro(
                title = stringResource(if (isSupporter) R.string.support_thanks else R.string.support_free),
                description = if (isSupporter) {
                    stringResource(R.string.support_thanks_body)
                } else {
                    stringResource(R.string.support_free_body)
                }
            )

            SectionHeader(title = stringResource(R.string.support_tips))

            AnimatedContent(
                targetState = availableTips.isEmpty(),
                transitionSpec = { AppMotion.FadeInMedium togetherWith AppMotion.FadeOutMedium },
                label = "TipsContent"
            ) { isEmpty ->
                if (isEmpty) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (tipsUnavailable) {
                            Text(
                                text = stringResource(R.string.support_unavailable),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            AppLoadingIndicator()
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)) {
                        availableTips.forEachIndexed { index, tip ->
                            TipRow(
                                tip = tip,
                                isOwned = tip.id in ownedTipIds,
                                position = segmentedRowPosition(index, availableTips.size),
                                onBuy = { activity?.let { viewModel.buyTip(it, tip.id) } }
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class TipTier(val icon: ImageVector, val title: String, val subtitle: String)

private fun tierFor(tipId: String): TipTier {
    val useDiscs = DevFlags.USE_DISC_TIP_ICONS

    return when (tipId) {
        "tip_warmup" -> TipTier(
            if (useDiscs) TipIcons.DiscSmall else TipIcons.ChevronOne,
            appString(R.string.tip_warmup_title),
            appString(R.string.tip_warmup_desc)
        )
        "tip_working" -> TipTier(
            if (useDiscs) TipIcons.DiscMedium else TipIcons.ChevronTwo,
            appString(R.string.tip_working_title),
            appString(R.string.tip_working_desc)
        )
        else -> TipTier(
            if (useDiscs) TipIcons.DiscLarge else TipIcons.ChevronThree,
            appString(R.string.tip_top_title),
            appString(R.string.tip_top_desc)
        )
    }
}

@Composable
private fun TipRow(
    tip: TipOption,
    isOwned: Boolean,
    position: SegmentedRowPosition,
    onBuy: () -> Unit
) {
    val tier = tierFor(tip.id)

    SegmentedRowSurface(position = position) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = tier.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = tier.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = tier.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isOwned) {
                Text(
                    text = stringResource(R.string.support_tipped),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Button(onClick = onBuy) {
                    Text(tip.price, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
