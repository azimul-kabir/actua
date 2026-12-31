package com.azimulkabir.actua.ui.purchase

import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.azimulkabir.actua.R
import com.azimulkabir.actua.data.diagnostics.DiagnosticsLog
import com.azimulkabir.actua.data.receipts.PriceTagParser
import com.azimulkabir.actua.data.receipts.ReceiptScanner
import com.azimulkabir.actua.ui.components.CurrencyDisplay
import com.azimulkabir.actua.ui.transactions.TakeReceiptPhoto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Takes or picks a photo of a price tag. [reading] is true while its text is being recognized. */
internal class PriceTagReader(val reading: Boolean, val takePhoto: () -> Unit, val chooseImage: () -> Unit)

/**
 * Reads the prices on a photo with [scanner], on this device only, and hands them to [onPrices], most likely first.
 * A taken photo is deleted as soon as it is read. When there is nothing to read it says so and [onNoPrice] is called.
 */
@Composable
internal fun rememberPriceTagReader(
    scanner: ReceiptScanner,
    onPrices: (List<Long>) -> Unit,
    onNoPrice: () -> Unit,
): PriceTagReader {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reading by remember { mutableStateOf(false) }
    var pendingCapture by rememberSaveable { mutableStateOf<Uri?>(null) }
    val currentOnPrices by rememberUpdatedState(onPrices)
    val currentOnNoPrice by rememberUpdatedState(onNoPrice)

    fun toast(messageRes: Int) = Toast.makeText(context, messageRes, Toast.LENGTH_LONG).show()

    fun failed(error: Throwable) {
        DiagnosticsLog.actionFailed("Read price tag", error)
        toast(R.string.purchase_photo_failed)
        currentOnNoPrice()
    }

    fun read(image: Uri) {
        scope.launch {
            reading = true
            try {
                val prices = PriceTagParser.prices(scanner.recognize(image), CurrencyDisplay.decimalPlaces)
                if (prices.isEmpty()) {
                    toast(R.string.purchase_no_price)
                    currentOnNoPrice()
                } else {
                    currentOnPrices(prices)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                failed(error)
            } catch (error: OutOfMemoryError) {
                failed(error)
            } catch (error: LinkageError) {
                failed(error)
            } finally {
                scanner.discard(image)
                reading = false
            }
        }
    }

    val takePicture = rememberLauncherForActivityResult(remember { TakeReceiptPhoto() }) { saved ->
        val image = pendingCapture
        pendingCapture = null
        if (image != null) {
            if (saved) read(image) else scanner.discard(image)
        }
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { image ->
        if (image != null) read(image)
    }
    return PriceTagReader(
        reading = reading,
        takePhoto = {
            try {
                val target = scanner.newCaptureUri()
                pendingCapture = target
                takePicture.launch(target)
            } catch (_: ActivityNotFoundException) {
                pendingCapture?.let(scanner::discard)
                pendingCapture = null
                toast(R.string.purchase_no_camera)
            } catch (error: Exception) {
                failed(error)
            }
        },
        chooseImage = {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
    )
}
