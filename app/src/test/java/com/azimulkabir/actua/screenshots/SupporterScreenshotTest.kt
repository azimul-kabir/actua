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
import com.azimulkabir.actua.data.preferences.AppIcon
import com.azimulkabir.actua.data.preferences.LookParts
import com.azimulkabir.actua.data.preferences.SavedLook
import com.azimulkabir.actua.ui.settings.AppIconSettings
import com.azimulkabir.actua.ui.settings.FontSettings
import com.azimulkabir.actua.ui.settings.HeaderArtSettings
import com.azimulkabir.actua.ui.settings.SavedLooksContent
import com.azimulkabir.actua.ui.settings.SupporterBadge
import com.azimulkabir.actua.ui.settings.SupporterBadgeCard
import com.azimulkabir.actua.ui.settings.SupporterBadgeDesign
import com.azimulkabir.actua.ui.theme.AccentPalette
import com.azimulkabir.actua.ui.theme.AppFont
import com.azimulkabir.actua.ui.theme.AppTheme
import com.azimulkabir.actua.ui.theme.HeaderArt
import com.azimulkabir.actua.ui.theme.LookChoice
import com.azimulkabir.actua.widget.WidgetCornerRadius
import com.azimulkabir.actua.widget.WidgetLook
import com.azimulkabir.actua.widget.WidgetStyle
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

    @Test fun savedLooks() {
        val evening = LookParts(
            LookChoice(AppTheme.RosePine, font = AppFont.Serif), AppIcon.Midnight,
            WidgetLook(WidgetStyle.GradientAccent, WidgetCornerRadius.Large, 100), HeaderArt.Waves,
        )
        screen.setContent {
            SavedLooksContent(
                looks = listOf(
                    SavedLook("1", "Evening", evening),
                    SavedLook("2", "Forest", LookParts(LookChoice(accent = AccentPalette.Forest), AppIcon.Forest)),
                ),
                current = evening, isSupporter = true, onSave = {}, onApply = {}, onRename = {}, onReplace = {}, onDelete = {},
                modifier = Modifier.verticalScroll(rememberScrollState()),
            )
        }
        screen.capture("saved-looks")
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
