package com.ferrea.feature.onboarding

import com.ferrea.core.ui.components.sheets.rememberAppSheetState
import com.ferrea.core.designsystem.AppTextSizes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.geometry.Size
import com.ferrea.core.designsystem.AppAlpha
import com.ferrea.core.ui.utils.AppMotion
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ferrea.core.designsystem.shapes.SegmentedShapes
import com.ferrea.domain.units.UnitSystem
import com.ferrea.feature.onboarding.components.WelcomePageIntro
import com.ferrea.feature.onboarding.components.WelcomePageSettings
import com.ferrea.feature.onboarding.components.WelcomePageTarget
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import com.ferrea.R

private const val PAGE_COUNT = 3

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeSheet(
    unitSystem: UnitSystem,
    onDismiss: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { PAGE_COUNT })
    val scope = rememberCoroutineScope()

    fun <T> spatialSpec(): FiniteAnimationSpec<T> =
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )

    fun <T> effectsSpec(): FiniteAnimationSpec<T> = AppMotion.mediumSpec()

    val currentPage = pagerState.currentPage
    val isFirstPage = currentPage == 0
    val isLastPage = currentPage == PAGE_COUNT - 1

    var isDismissingProgrammatically by remember { mutableStateOf(false) }

    val sheetState = rememberAppSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { targetValue ->
            isDismissingProgrammatically || targetValue != SheetValue.Hidden
        }
    )

    fun goToPage(page: Int) {
        scope.launch {
            pagerState.animateScrollToPage(page)
        }
    }

    fun dismissSheet() {
        scope.launch {
            isDismissingProgrammatically = true
            try {
                sheetState.hide()
            } finally {
                onDismiss()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (isDismissingProgrammatically) onDismiss() },
        sheetState = sheetState,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(460.dp)
            ) { page ->
                when (page) {
                    0 -> WelcomePageIntro()
                    1 -> WelcomePageTarget(unitSystem)
                    2 -> WelcomePageSettings()
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val pageDescription = stringResource(R.string.welcome_page, currentPage + 1, PAGE_COUNT)
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .semantics {
                        contentDescription = pageDescription
                        liveRegion = LiveRegionMode.Polite
                    }
            ) {
                repeat(PAGE_COUNT) { index ->
                    val isSelected = currentPage == index
                    val dotSize by animateDpAsState(
                        targetValue = if (isSelected) 10.dp else 8.dp,
                        animationSpec = spatialSpec(),
                        label = "dotSize$index"
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = AppAlpha.Disabled)
                        },
                        animationSpec = effectsSpec(),
                        label = "dotColor$index"
                    )
                    Spacer(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(dotSize.coerceAtLeast(0.dp))
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            val density = LocalDensity.current
            val buttonSize = remember { Size(200f, 200f) }

            val extraSmallShape = MaterialTheme.shapes.extraSmall
            val largeShape = MaterialTheme.shapes.large

            val innerCornerDp = remember(density, extraSmallShape) {
                with(density) {
                    extraSmallShape.topStart.toPx(buttonSize, density).toDp()
                }
            }
            val outerCornerDp = remember(density, largeShape) {
                with(density) {
                    largeShape.topStart.toPx(buttonSize, density).toDp()
                }
            }

            val nextLeftCornerAnim by animateDpAsState(
                targetValue = if (isFirstPage) outerCornerDp else innerCornerDp,
                animationSpec = spatialSpec(),
                label = "nextLeftCornerAnim"
            )

            val backAlpha by animateFloatAsState(
                targetValue = if (isFirstPage) 0f else 1f,
                animationSpec = effectsSpec(),
                label = "backAlpha"
            )
            val backWeight by animateFloatAsState(
                targetValue = if (isFirstPage) 0.001f else 1f,
                animationSpec = spatialSpec(),
                label = "backWeight"
            )
            val backFraction = backWeight.coerceIn(0.001f, 1f)

            val backButtonShape = SegmentedShapes.segmentedShape(
                exposedTop = true,
                exposedBottom = true,
                exposedLeft = true
            )

            val nextLeftCorner = nextLeftCornerAnim.coerceAtLeast(0.dp)
            val nextButtonShape = RoundedCornerShape(
                topStart = nextLeftCorner,
                bottomStart = nextLeftCorner,
                topEnd = outerCornerDp,
                bottomEnd = outerCornerDp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = { if (!isFirstPage) goToPage(currentPage - 1) },
                    modifier = Modifier
                        .weight(backFraction)
                        .height(56.dp)
                        .graphicsLayer { alpha = backAlpha }
                        .then(if (isFirstPage) Modifier.clearAndSetSemantics { } else Modifier),
                    shape = backButtonShape
                ) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    WelcomeButtonText(stringResource(R.string.welcome_back))
                }

                Spacer(Modifier.width(2.dp * backFraction))

                Button(
                    onClick = {
                        if (isLastPage) dismissSheet() else goToPage(currentPage + 1)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = nextButtonShape,
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    AnimatedContent(
                        targetState = isLastPage,
                        transitionSpec = {
                            fadeIn(animationSpec = effectsSpec()) togetherWith fadeOut(animationSpec = effectsSpec())
                        },
                        label = "nextButtonText"
                    ) { lastPage ->
                        WelcomeButtonText(stringResource(if (lastPage) R.string.welcome_start else R.string.welcome_next))
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeButtonText(text: String) {
    val style = MaterialTheme.typography.titleMedium
    Text(
        text = text,
        style = style.copy(lineHeight = TextUnit.Unspecified),
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(
            minFontSize = AppTextSizes.AutoSizeMin,
            maxFontSize = style.fontSize
        )
    )
}
