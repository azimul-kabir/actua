package com.azimulkabir.actua.data.ai

import com.azimulkabir.actua.data.receipts.ReceiptAiConfig
import com.azimulkabir.actua.data.receipts.ReceiptAiProvider
import com.azimulkabir.actua.model.PickerChoices
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionTextDraftTest {
    @Test
    fun parsesExactStoredCentsAndAnExplicitDate() {
        val draft = requireNotNull(TransactionTextDraftClient.parse(
            """{"amount":"1500","currency":"JPY","direction":"outflow","date":"2026-12-05","payee":"Market"}""",
            "JPY",
        ))

        assertEquals(150000L, draft.amountCents)
        assertEquals(false, draft.incoming)
        assertEquals(LocalDate.of(2026, 12, 5), draft.date)
        assertEquals("Market", draft.payee)
        assertNull(draft.account)
    }

    @Test
    fun ignoresInvalidFieldsWhileRetainingUsableOnes() {
        val draft = requireNotNull(TransactionTextDraftClient.parse(
            """{"amount":"42.501","direction":"transfer","date":"2026-02-30","payee":"Transfer: Checking","notes":"Gift"}""",
            "USD",
        ))

        assertNull(draft.amountCents)
        assertNull(draft.incoming)
        assertNull(draft.date)
        assertNull(draft.payee)
        assertEquals("Gift", draft.notes)
        assertNull(TransactionTextDraftClient.parse("""{"amount":"42.50","currency":"EUR"}""", "USD"))
        assertNull(TransactionTextDraftClient.parse("""{"date":"tomorrow"}""", "USD"))
        assertNull(TransactionTextDraftClient.parse("""{"amount":"42.50"} more text""", "USD"))
    }

    @Test
    fun matchesVisibleChoicesLocallyWithoutGuessingDuplicateNames() {
        val accounts = PickerChoices.accounts(listOf("one" to "Visa", "two" to "Visa"))
        assertNull(resolveTransactionDraftChoice("visa", accounts, accounts.labels))
        assertEquals("Visa (2)", resolveTransactionDraftChoice("visa (2)", accounts, accounts.labels))

        val categories = PickerChoices.categories(
            listOf("Food" to ("food" to "Groceries"), "Other" to ("hidden" to "Other")),
            hiddenIds = setOf("hidden"),
        )
        assertEquals("Groceries", resolveTransactionDraftChoice("groceries", categories, categories.labels))
        assertNull(resolveTransactionDraftChoice("Other", categories, categories.labels))
        assertNull(resolveTransactionDraftChoice("Grocer", categories, categories.labels))
    }

    @Test
    fun sendsDescriptionAndReferenceDateAsTextAndCanRetryAfterFailure() = runBlocking {
        MockWebServer().use { server ->
            val config = ReceiptAiConfig(ReceiptAiProvider.CUSTOM, server.url("/v1").toString(), "test-model", "", true)
            val today = LocalDate.of(2026, 12, 8)
            val input = "Paid 42.50 at the market yesterday"
            server.enqueue(MockResponse().setResponseCode(503))
            server.enqueue(MockResponse().setBody(
                """{"choices":[{"message":{"content":${JSONObject.quote(
                    """{"amount":"42.50","direction":"outflow","date":"2026-12-07","payee":"Market"}""",
                )}}}]}""",
            ))

            assertNull(TransactionTextDraftClient.generate(config, input, today, "USD"))
            val draft = requireNotNull(TransactionTextDraftClient.generate(config, input, today, "USD"))
            assertEquals(4250L, draft.amountCents)
            assertEquals(LocalDate.of(2026, 12, 7), draft.date)
            val failed = requireNotNull(server.takeRequest(5, TimeUnit.SECONDS)).body.readUtf8()
            val retried = requireNotNull(server.takeRequest(5, TimeUnit.SECONDS)).body.readUtf8()
            assertEquals(failed, retried)
            val content = JSONObject(retried).getJSONArray("messages").getJSONObject(0).getJSONArray("content")
            assertEquals(1, content.length())
            val prompt = content.getJSONObject(0).getString("text")
            assertTrue(prompt.contains(input))
            assertTrue(prompt.contains(today.toString()))
            assertFalse(prompt.contains("USD"))
        }
    }
}
