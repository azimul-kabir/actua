package com.azimulkabir.actua.screenshots

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.rules.ActivityScenarioRule
import com.azimulkabir.actua.ui.theme.ActuaLayoutShapes
import com.azimulkabir.actua.ui.theme.ActuaTheme
import com.azimulkabir.actua.ui.theme.CategoryStatusColorState
import com.azimulkabir.actua.ui.theme.DesignStyle
import com.azimulkabir.actua.ui.theme.LayoutStyle
import com.azimulkabir.actua.ui.theme.LocalCategoryStatusColors
import com.azimulkabir.actua.ui.theme.LocalLayoutStyle
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.io.File
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import org.robolectric.RuntimeEnvironment

private const val REFERENCE_IMAGES = "src/test/screenshots"

/** The phone the pictures are taken on. */
const val SCREENSHOT_DEVICE = "en-rUS-w411dp-h891dp-hdpi"

/** One way the app can look. Every screenshot is taken in each of [all]. */
data class ScreenshotLook(val design: DesignStyle, val layout: LayoutStyle, val dark: Boolean, val fontScale: Float) {
    /** The reference image's file name, e.g. `card-light` or `flat-light-200`. */
    val fileName = buildString {
        append(layout.stored)
        append(if (dark) "-dark" else "-light")
        if (fontScale != 1f) append("-${(fontScale * 100).toInt()}")
    }

    override fun toString() = "${design.stored}-$fileName"

    companion object {
        /**
         * The designs to draw. Expressive changes with nearly every pull request while it is being built, so its
         * reference images are only added once it settles; until then it is recorded for review but not compared.
         */
        private fun designs(): List<DesignStyle> {
            val comparing = System.getProperty("roborazzi.test.verify") == "true"
            return DesignStyle.entries.filter { !comparing || File("$REFERENCE_IMAGES/${it.stored}").isDirectory }
        }

        /** Light, dark and 200% text in both designs and both layouts. Text size doesn't depend on the theme, so 200% is light only. */
        fun all(): List<Array<Any>> = designs().flatMap { design ->
            LayoutStyle.entries.flatMap { layout ->
                listOf(
                    ScreenshotLook(design, layout, dark = false, fontScale = 1f),
                    ScreenshotLook(design, layout, dark = true, fontScale = 1f),
                    ScreenshotLook(design, layout, dark = false, fontScale = 2f),
                )
            }
        }.map { arrayOf(it) }
    }
}

/**
 * Draws a screen as [look] and compares it with its reference image, at
 * `src/test/screenshots/<design>/<name>/<look>.png`. See docs/SCREENSHOT_TESTS.md.
 */
class ScreenshotRule(private val look: ScreenshotLook) : TestRule {
    val compose: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity> =
        createAndroidComposeRule<ComponentActivity>()

    /** The device settings must be in place before the activity starts, so its windows and dialogs get them too. */
    private val device = object : ExternalResource() {
        override fun before() {
            RuntimeEnvironment.setQualifiers(if (look.dark) "+night" else "+notnight")
            RuntimeEnvironment.setFontScale(look.fontScale)
        }
    }

    override fun apply(base: Statement, description: Description): Statement =
        RuleChain.outerRule(device).around(compose).apply(base, description)

    fun setContent(content: @Composable () -> Unit) {
        compose.setContent {
            val context = LocalContext.current
            ActuaTheme(design = look.design) {
                CompositionLocalProvider(
                    LocalLayoutStyle provides look.layout,
                    LocalCategoryStatusColors provides remember { CategoryStatusColorState(context) },
                ) {
                    ActuaLayoutShapes {
                        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background, content = content)
                    }
                }
            }
        }
        // Runs every finite animation to its end, so the picture is the settled screen.
        compose.waitForIdle()
    }

    /** The screen itself. */
    fun capture(name: String) = compose.onRoot().captureRoboImage(path(name))

    /** Everything on the display, for sheets, dialogs and menus, which have windows of their own. */
    @OptIn(ExperimentalRoborazziApi::class)
    fun captureWithDialogs(name: String) = captureScreenRoboImage(path(name))

    private fun path(name: String) = "$REFERENCE_IMAGES/${look.design.stored}/$name/${look.fileName}.png"
}
