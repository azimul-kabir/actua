package com.azimulkabir.actua.data.receipts

import android.content.Context
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeParseException
import org.json.JSONException
import org.json.JSONObject

/** Until when a purchase can be returned, and until when it is under warranty. */
data class ReceiptDates(val returnBy: LocalDate? = null, val warrantyUntil: LocalDate? = null) {
    val isEmpty: Boolean get() = returnBy == null && warrantyUntil == null

    /** The next date on or after [today], or null when every date has passed. */
    fun next(today: LocalDate): LocalDate? = listOfNotNull(returnBy, warrantyUntil).filterNot { it < today }.minOrNull()

    /** The last of the dates, which orders receipts whose dates have all passed. */
    val last: LocalDate? get() = listOfNotNull(returnBy, warrantyUntil).maxOrNull()
}

/**
 * The [ReceiptDates] of kept receipts, by transaction id. One small file per budget, in the private folder of
 * that budget's receipt photos, so the dates are protected, excluded from Android backup and removed along with
 * them. They never enter Actual sync, standard exports, or local and Google Drive backups. Encrypted WebDAV
 * backups carry them next to the photos.
 */
class ReceiptDateStore(context: Context) {
    private val root = File(context.applicationContext.filesDir, ReceiptPhotoStore.DIRECTORY)

    fun dates(budgetId: String, transactionId: String): ReceiptDates? = all(budgetId)[transactionId]

    fun all(budgetId: String): Map<String, ReceiptDates> {
        val directory = directoryFor(budgetId) ?: return emptyMap()
        return synchronized(lock) { read(directory) }
    }

    /** The budgets on this device that have dates. */
    fun budgetIds(): List<String> = root.listFiles().orEmpty()
        .filter { ReceiptPhotoStore.isSafeName(it.name) && !it.name.startsWith(".") && File(it, FILE).isFile }
        .map(File::getName)

    /** Saves [dates] for [transactionId], or removes them when null or empty. False when they could not be written. */
    fun set(budgetId: String, transactionId: String, dates: ReceiptDates?): Boolean {
        val directory = directoryFor(budgetId) ?: return false
        if (!ReceiptPhotoStore.isSafeName(transactionId)) return false
        return synchronized(lock) {
            val current = read(directory)
            val updated = if (dates == null || dates.isEmpty) current - transactionId else current + (transactionId to dates)
            updated == current || runCatching { write(directory, updated) }.isSuccess
        }
    }

    private fun directoryFor(budgetId: String): File? =
        if (ReceiptPhotoStore.isSafeName(budgetId)) File(root, budgetId) else null

    internal companion object {
        const val FILE = "dates.json"
        private const val RETURN_BY = "returnBy"
        private const val WARRANTY_UNTIL = "warrantyUntil"
        private val lock = Any()

        fun read(directory: File): Map<String, ReceiptDates> =
            File(directory, FILE).takeIf(File::isFile)?.let { decode(it.readText()) }.orEmpty()

        /** Replaces the file in one step, so an interrupted write leaves the earlier dates. */
        fun write(directory: File, dates: Map<String, ReceiptDates>) {
            val file = File(directory, FILE)
            if (dates.isEmpty()) {
                check(!file.exists() || file.delete()) { "Cannot remove receipt dates" }
                return
            }
            check(directory.mkdirs() || directory.isDirectory) { "Cannot create the receipt folder" }
            val pending = File(directory, "$FILE.new")
            pending.writeText(encode(dates))
            check(pending.renameTo(file)) { "Cannot save receipt dates" }
        }

        fun encode(dates: Map<String, ReceiptDates>): String = JSONObject().apply {
            dates.forEach { (id, value) ->
                put(id, JSONObject().apply {
                    value.returnBy?.let { put(RETURN_BY, it.toString()) }
                    value.warrantyUntil?.let { put(WARRANTY_UNTIL, it.toString()) }
                })
            }
        }.toString()

        /** Reads [encode]'s text. Anything it can't read is left out, so a damaged file never blocks a receipt. */
        fun decode(text: String): Map<String, ReceiptDates> {
            val json = try {
                JSONObject(text)
            } catch (_: JSONException) {
                return emptyMap()
            }
            return json.keys().asSequence().mapNotNull { id ->
                val entry = json.optJSONObject(id) ?: return@mapNotNull null
                val dates = ReceiptDates(entry.date(RETURN_BY), entry.date(WARRANTY_UNTIL))
                if (dates.isEmpty || !ReceiptPhotoStore.isSafeName(id)) null else id to dates
            }.toMap()
        }

        private fun JSONObject.date(key: String): LocalDate? = optString(key).takeIf(String::isNotEmpty)?.let {
            try {
                LocalDate.parse(it)
            } catch (_: DateTimeParseException) {
                null
            }
        }
    }
}
