package com.azimulkabir.actua.screenshots

import android.app.Application
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.azimulkabir.actua.R
import com.azimulkabir.actua.billing.SupportProduct
import com.azimulkabir.actua.billing.SupportPurchaseState
import com.azimulkabir.actua.ui.settings.AppIconSettings
import com.azimulkabir.actua.ui.settings.FontSettings
import com.azimulkabir.actua.ui.settings.HeaderArtSettings
import com.azimulkabir.actua.ui.settings.SupporterBadge
import com.azimulkabir.actua.ui.settings.SupporterBadgeCard
import com.azimulkabir.actua.ui.settings.SupporterBadgeDesign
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

    @Test fun appIcons() {
        screen.setContent {
            AppIconSettings(isSupporter = false, onOpenSupport = {}, modifier = Modifier.verticalScroll(rememberScrollState()))
        }
        screen.capture("app-icons")
    }

    @Test fun badge() {
        val owned = SupportProduct.SupporterBadge
        screen.setContent {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                SupporterBadgeCard(
                    SupportPurchaseState(ownedProducts = setOf(owned), purchaseTimes = mapOf(owned to 1_750_000_000_000L)),
                    thanks = screen.compose.activity.getString(R.string.settings_supporter_thanks),
                )
                SupporterBadgeCard(SupportPurchaseState(), thanks = "")
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    SupporterBadgeDesign.entries.forEach { SupporterBadge(it, 96.dp) }
                }
            }
        }
        screen.capture("supporter-badge")
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun looks() = ScreenshotLook.all()
    }
}
