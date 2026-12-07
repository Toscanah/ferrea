package com.ghisa.app

import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.ghisa.core.datetime.AppDateFormatter
import com.ghisa.core.datetime.LocalAppDateFormatter
import com.ghisa.data.local.datastore.ThemeMode
import com.ghisa.feature.onboarding.WelcomeSheet
import com.ghisa.ui.theme.AppTheme
import com.ghisa.feature.backup.AutoBackupManager
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val mainViewModel: MainViewModel by viewModels()

    @Inject
    lateinit var autoBackupManager: AutoBackupManager

    // The data only changes while the app is open, so leaving it is when a due backup has news.
    override fun onStop() {
        super.onStop()
        autoBackupManager.runIfDue()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        splashScreen.setKeepOnScreenCondition {
            !mainViewModel.isSettingsLoaded.value
        }

        setContent {
            val settings by mainViewModel.settings.collectAsStateWithLifecycle()

            val isDarkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            AppTheme(
                darkTheme = isDarkTheme,
                dynamicColor = settings.useDynamicColors,
                seedColor = settings.themeSeedColor
            ) {
                val appState by mainViewModel.appState.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val locale = LocalLocale.current.platformLocale
                val is24Hour = android.text.format.DateFormat.is24HourFormat(context)

                val appDateFormatter = remember(settings.dateFormat, settings.timeFormat, locale, is24Hour) {
                    AppDateFormatter(
                        dateFormat = settings.dateFormat,
                        timeFormat = settings.timeFormat,
                        locale = locale,
                        is24HourSystem = is24Hour
                    )
                }

                CompositionLocalProvider(
                    LocalAppDateFormatter provides appDateFormatter
                ) {
                    var showManualGuideSheet by rememberSaveable { mutableStateOf(false) }
                    var devOnboardingDismissed by rememberSaveable { mutableStateOf(false) }

                    if (appState != null) {
                        val forceOnboarding = DevFlags.FORCE_ONBOARDING && !devOnboardingDismissed
                        val showSheet = !appState!!.hasCompletedOnboarding || showManualGuideSheet || forceOnboarding

                        if (showSheet) {
                            WelcomeSheet(
                                unitSystem = settings.unitSystem,
                                onDismiss = {
                                    if (!appState!!.hasCompletedOnboarding) {
                                        mainViewModel.updateAppState { it.copy(hasCompletedOnboarding = true) }
                                    }
                                    showManualGuideSheet = false
                                    devOnboardingDismissed = true
                                }
                            )
                        }
                    }

                    AppNavHost(
                        onTutorialClick = { showManualGuideSheet = true }
                    )
                }
            }
        }
    }
}
