package com.azimulkabir.actua.tile

import com.azimulkabir.actua.widget.WidgetActions
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/** "Say it" (#2470) starts from a tile, a launcher shortcut and the Quick transaction widget. */
class SayItEntryPointsTest {
    private val manifest = File("src/main/AndroidManifest.xml").readText()

    @Test
    fun theTileIsBoundOnlyBySystemUi() {
        val start = manifest.indexOf("android:name=\".tile.SayItTileService\"")
        assertTrue("the tile service is declared", start >= 0)
        val service = manifest.substring(manifest.lastIndexOf("<service", start), manifest.indexOf("</service>", start))
        assertTrue(service.contains("android:permission=\"android.permission.BIND_QUICK_SETTINGS_TILE\""))
        assertTrue(service.contains("<action android:name=\"android.service.quicksettings.action.QS_TILE\" />"))
        assertTrue(service.contains("android:label=\"@string/voice_say_it\""))
    }

    @Test
    fun thePhonesSpeechScreenIsUsedWithoutAMicrophonePermission() {
        assertTrue(manifest.contains("<action android:name=\"android.speech.action.RECOGNIZE_SPEECH\" />"))
        assertFalse(manifest.contains("android.permission.RECORD_AUDIO"))
    }

    @Test
    fun theShortcutSendsTheSameActionAsTheTile() {
        val shortcuts = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/shortcuts/shortcuts.xml")).documentElement.getElementsByTagName("shortcut")
        val shortcut = (0 until shortcuts.length).map { shortcuts.item(it) as Element }
            .single { it.getAttribute("android:shortcutId") == "say_it" }
        val intent = shortcut.getElementsByTagName("intent").item(0) as Element
        assertEquals(WidgetActions.SAY_IT, intent.getAttribute("android:action"))
        assertEquals("com.azimulkabir.actua.MainActivity", intent.getAttribute("android:targetClass"))
    }

    @Test
    fun theWidgetShowsTheMicrophoneWhereverThereIsRoom() {
        for (layout in listOf("widget_quick_transaction", "widget_quick_transaction_row")) {
            assertTrue(layout, File("src/main/res/layout/$layout.xml").readText().contains("@+id/widget_say_it"))
        }
    }
}
