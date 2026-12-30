package com.azimulkabir.actua.screenshots

import android.app.Application
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import com.azimulkabir.actua.ui.settings.FontSettings
import com.azimulkabir.actua.ui.settings.HeaderArtSettings
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The pages of the Supporter extras, in every [ScreenshotLook]. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = SCREENSHOT_DEVICE)
class SupporterScreenshotTest(look: ScreenshotLook) {
    @get:Rule val screen = ScreenshotRule(look)

    @Test fun fonts() {
        screen.setContent {
            FontSettings(
                isSupporter = false, useDynamicColor = false, onOpenSupport = {},
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        }
        screen.capture("fonts")
    }

    @Test fun homeCards() {
        screen.setContent {
            HeaderArtSettings(isSupporter = false, onOpenSupport = {}, modifier = Modifier.verticalScroll(rememberScrollState()))
        }
        screen.capture("home-card-backgrounds")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun looks() = ScreenshotLook.all()
    }
}
