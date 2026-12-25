package com.azimulkabir.actua.data.preferences

import android.app.Dialog
import android.content.Context
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.azimulkabir.actua.DisconnectResetActivity
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** #2375: the app's own display size reaches every window of an activity, and nothing outside it. */
@RunWith(AndroidJUnit4::class)
class DisplaySizeContextTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val phoneDensity get() = context.resources.displayMetrics.densityDpi

    @Before @After fun clearDisplaySize() {
        context.getSharedPreferences("display_preferences", Context.MODE_PRIVATE).edit().remove("display_size").commit()
    }

    @Test fun theChoiceIsSavedAndStartsAtTheDefault() {
        assertEquals(DisplaySize.Default, DisplayPreferences(context).displaySize)
        DisplayPreferences(context).displaySize = DisplaySize.Smaller
        assertEquals(DisplaySize.Smaller, DisplayPreferences(context).displaySize)
    }

    @Test fun theDefaultSizeLeavesActivitiesAtThePhonesDensity() {
        ActivityScenario.launch(DisconnectResetActivity::class.java).use { scenario ->
            scenario.onActivity { assertEquals(phoneDensity, it.resources.displayMetrics.densityDpi) }
        }
    }

    @Test fun activitiesAndTheirDialogsAreScaledButTheApplicationIsNot() {
        val before = phoneDensity
        DisplayPreferences(context).displaySize = DisplaySize.Smaller
        val expected = DisplaySize.Smaller.scaledDensity(before)
        ActivityScenario.launch(DisconnectResetActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertEquals(expected, activity.resources.displayMetrics.densityDpi)
                assertEquals(expected, Dialog(activity).context.resources.displayMetrics.densityDpi)
                assertEquals(before, activity.applicationContext.resources.displayMetrics.densityDpi)
                assertEquals(context.resources.configuration.fontScale, activity.resources.configuration.fontScale, 0f)
            }
        }
    }

    @Test fun aNewChoiceAppliesWhenTheActivityIsOpenedAgain() {
        ActivityScenario.launch(DisconnectResetActivity::class.java).use { scenario ->
            DisplayPreferences(context).displaySize = DisplaySize.Large
            scenario.recreate()
            scenario.onActivity {
                assertEquals(DisplaySize.Large.scaledDensity(phoneDensity), it.resources.displayMetrics.densityDpi)
            }
        }
    }
}
