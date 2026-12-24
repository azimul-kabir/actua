package com.azimulkabir.actua.data.preferences

import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import com.azimulkabir.actua.data.receipts.ReceiptAiConfig
import com.azimulkabir.actua.data.receipts.ReceiptAiProvider
import com.azimulkabir.actua.data.security.CredentialStore
import com.azimulkabir.actua.data.settingsbackup.SettingsBackupPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AiAssistantPreferencesTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val stored = context.getSharedPreferences(AiAssistantPreferences.PREFERENCES_NAME, Context.MODE_PRIVATE)

    @Before
    @After
    fun reset() {
        stored.edit().clear().commit()
        CredentialStore(context).removeReceiptAi()
    }

    @Test
    fun aNewInstallStartsOffAndStaysOffAfterAnUpdate() {
        AiAssistantPreferences(context) { true }.recordInitialChoice()
        assertFalse(AiAssistantPreferences(context) { false }.enabled)
    }

    @Test
    fun anUpdatedInstallStartsOn() {
        assertTrue(AiAssistantPreferences(context) { false }.enabled)
    }

    @Test
    fun anUpdatedInstallKeepsItsSetupOnOrOff() {
        val setup = context.getSharedPreferences(AiAssistantPreferences.SETUP_PREFERENCES_NAME, Context.MODE_PRIVATE)
        setup.edit().putString(AiAssistantPreferences.SETUP_CONFIG, "synthetic").commit()
        assertFalse(AiAssistantPreferences(context) { false }.enabled)

        stored.edit().clear().commit()
        setup.edit().putBoolean(AiAssistantPreferences.SETUP_ENABLED, true).commit()
        assertTrue(AiAssistantPreferences(context) { false }.enabled)
    }

    @Test
    fun aStoredChoiceIsKept() {
        AiAssistantPreferences(context) { false }.enabled = false
        val later = AiAssistantPreferences(context) { false }
        later.recordInitialChoice()
        assertFalse(later.enabled)
    }

    @Test
    fun turningItOffHidesAiAndKeepsTheSetup() {
        val store = CredentialStore(context)
        val config = ReceiptAiConfig(ReceiptAiProvider.OPENAI, "", "gpt-4.1-mini", "synthetic-provider-test-key", true)
        store.enableReceiptAi(config)
        assertTrue(store.receiptAiEnabled)

        val assistant = AiAssistantPreferences(context)
        assistant.enabled = false
        assertFalse(store.receiptAiEnabled)
        assertEquals(config.apiKey, store.receiptAiConfig()?.apiKey)

        assistant.enabled = true
        assertTrue(store.receiptAiEnabled)
    }

    @Test
    fun theSwitchIsLeftOutOfSettingsBackups() {
        assertTrue(AiAssistantPreferences.PREFERENCES_NAME in SettingsBackupPolicy.excluded)
    }
}
