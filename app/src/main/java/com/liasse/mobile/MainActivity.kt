package com.liasse.mobile

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.liasse.mobile.session.ReadingSessionNotificationController
import com.liasse.mobile.core.navigation.EntryProviderInstaller
import com.liasse.mobile.core.navigation.INavigation
import com.liasse.mobile.core.theme.MaterialAppTheme
import com.liasse.mobile.core.theme.isDark
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var navigation: INavigation

    @Inject
    lateinit var entryProviderInstallers:
            Set<@JvmSuppressWildcards EntryProviderInstaller>

    @Inject
    lateinit var sessionNotifications: ReadingSessionNotificationController


    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)

        splashScreen.setKeepOnScreenCondition { viewModel.settings.value == null }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isSyncingPillVisible by viewModel.isSyncingPillVisible.collectAsStateWithLifecycle()

            settings?.let { current ->
                val darkTheme = current.themeMode.isDark()

                DisposableEffect(darkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.auto(
                            Color.TRANSPARENT,
                            Color.TRANSPARENT,
                        ) { darkTheme },
                        navigationBarStyle = SystemBarStyle.auto(
                            lightScrim = Color.argb(0xe6, 0xFF, 0xFF, 0xFF),
                            darkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b),
                        ) { darkTheme },
                    )
                    onDispose {}
                }

                MaterialAppTheme(
                    themeMode = current.themeMode,
                    accent = current.accentColor,
                    fontScale = current.fontScale,
                ) {
                    LiasseApp(
                        navigation = navigation,
                        entryProviderInstallers = entryProviderInstallers,
                        isSyncingPillVisible = isSyncingPillVisible,
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            sessionNotifications.refresh()
        }
    }
}
