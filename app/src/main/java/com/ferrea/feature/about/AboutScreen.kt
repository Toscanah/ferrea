package com.ferrea.feature.about

import com.ferrea.core.designsystem.AppSpacing
import com.ferrea.core.designsystem.ScreenPadding
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.ferrea.core.ui.components.FullscreenScaffold
import com.ferrea.core.ui.components.SectionHeader
import com.ferrea.core.ui.components.rows.SegmentedRowContent
import com.ferrea.core.ui.components.rows.SegmentedRowPosition
import com.ferrea.core.ui.components.rows.SegmentedRowSurface
import com.ferrea.core.ui.components.rows.segmentedRowPosition
import androidx.compose.ui.res.stringResource
import com.ferrea.R

// Placeholder: replace with a real contact address before release.
private const val CONTACT_EMAIL = "contact@example.com"

// Placeholder: replace with the published policy before release.
private const val PRIVACY_POLICY_URL = "https://example.com/ferrea/privacy"

private val OpenSourceLibraries = listOf(
    "AndroidX and Jetpack Compose" to "Apache License 2.0",
    "Dagger Hilt" to "Apache License 2.0",
    "Kotlin and kotlinx.serialization" to "Apache License 2.0",
    "Material Icons" to "Apache License 2.0",
    "MaterialKolor" to "MIT License",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val versionName = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    val scrollState = rememberScrollState()

    FullscreenScaffold(
        title = stringResource(R.string.sidebar_about),
        onBack = onBack,
        scrollState = scrollState
    ) { bottomInset ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp)
                .padding(bottom = ScreenPadding.ListBottom + bottomInset),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.RowGap)
        ) {
            SectionHeader(title = stringResource(R.string.about_app), isFirst = true)
            SegmentedRowSurface(position = SegmentedRowPosition.SINGLE) {
                SegmentedRowContent(title = stringResource(R.string.about_version), description = versionName)
            }

            SectionHeader(title = stringResource(R.string.about_contact_privacy))
            SegmentedRowSurface(
                position = SegmentedRowPosition.FIRST,
                onClick = {
                    context.openIntent(Intent(Intent.ACTION_SENDTO, "mailto:$CONTACT_EMAIL".toUri()))
                }
            ) {
                SegmentedRowContent(title = stringResource(R.string.about_email), description = CONTACT_EMAIL)
            }
            SegmentedRowSurface(
                position = SegmentedRowPosition.LAST,
                onClick = {
                    context.openIntent(Intent(Intent.ACTION_VIEW, PRIVACY_POLICY_URL.toUri()))
                }
            ) {
                SegmentedRowContent(title = stringResource(R.string.about_privacy))
            }

            SectionHeader(title = stringResource(R.string.about_licenses))
            OpenSourceLibraries.forEachIndexed { index, (library, license) ->
                SegmentedRowSurface(
                    position = segmentedRowPosition(index, OpenSourceLibraries.size)
                ) {
                    SegmentedRowContent(title = library, description = license)
                }
            }
        }
    }
}

/** The row text stays readable when no app can handle the intent. */
private fun Context.openIntent(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
    }
}
