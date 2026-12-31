package com.azimulkabir.actua.ui.year

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.core.content.IntentCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.insights.YearCard
import com.azimulkabir.actua.data.insights.YearStory
import com.azimulkabir.actua.data.share.ShareImage
import com.azimulkabir.actua.ui.components.BalanceVisibility
import com.azimulkabir.actua.ui.components.formatMoneyCents
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class YearInMoneyScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val payee = YearCard.FavoritePayee("Corner shop", visits = 40, cents = 123_400)
    private val story = YearStory(2026, listOf(YearCard.Glance(500, 12), payee))
    private val spent get() = text(R.string.year_total_spent, formatMoneyCents(payee.cents, hideDecimalPlaces = false))

    private fun text(id: Int, vararg values: Any) = compose.activity.getString(id, *values)

    @After fun showBalances() {
        BalanceVisibility.hidden = false
    }

    @Test fun theButtonsMoveThroughTheCards() {
        val shared = mutableListOf<Int>()
        compose.setContent { MaterialTheme { YearStoryPages(story, hideDecimals = false, onShare = { shared += it }) } }
        compose.onNodeWithText(text(R.string.year_glance, "2026")).assertExists()
        compose.onNodeWithContentDescription(text(R.string.year_previous)).assertIsNotEnabled()
        compose.onNodeWithContentDescription(text(R.string.year_next)).performClick()
        compose.waitForIdle()
        compose.onNodeWithText(text(R.string.year_position, 2, 2)).assertExists()
        compose.onNodeWithText("Corner shop").assertExists()
        compose.onNodeWithText(spent).assertExists()
        compose.onNodeWithText(text(R.string.year_share)).performClick()
        assertEquals(listOf(1), shared)
    }

    @Test fun aSharedCardHidesAmountsAndPayeesUntilTurnedOn() {
        compose.setContent { MaterialTheme { ShareYearCard(payee, story, hideDecimals = false) } }
        compose.onNodeWithText("Corner shop").assertDoesNotExist()
        compose.onNodeWithText(spent).assertDoesNotExist()
        compose.onNodeWithText(text(R.string.year_share_amounts)).performScrollTo().performClick()
        compose.onNodeWithText(spent).assertExists()
        compose.onNodeWithText("Corner shop").assertDoesNotExist()
        compose.onNodeWithText(text(R.string.year_share_payee)).performScrollTo().performClick()
        compose.onNodeWithText("Corner shop").assertExists()
    }

    @Test fun hiddenBalancesStayHiddenInASharedCard() {
        BalanceVisibility.hidden = true
        compose.setContent { MaterialTheme { ShareYearCard(payee, story, hideDecimals = false) } }
        compose.onNodeWithText(text(R.string.year_share_amounts_hidden)).assertExists()
        compose.onNodeWithText(text(R.string.year_total_spent, "••••")).assertExists()
    }

    @Test fun theSharedImageCanBeReadThroughItsAddress() {
        val bitmap = Bitmap.createBitmap(8, 6, Bitmap.Config.ARGB_8888)
        val chooser = ShareImage.intent(compose.activity, bitmap, "Actua-2026", "Share")
        val send = IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java)!!
        val uri = IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java)!!
        val read = compose.activity.contentResolver.openInputStream(uri)!!.use(BitmapFactory::decodeStream)
        assertEquals(8 to 6, read.width to read.height)
    }
}
