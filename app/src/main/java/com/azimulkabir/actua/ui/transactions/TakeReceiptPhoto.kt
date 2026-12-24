package com.azimulkabir.actua.ui.transactions

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.result.contract.ActivityResultContracts

/**
 * Takes a photo with the camera app, asking Samsung's for the rear camera, as it can open with the front one.
 * Android has no official way to choose, so this uses the extra Samsung's camera reads; it is undocumented and
 * may be ignored. Other camera apps get the plain request.
 */
internal class TakeReceiptPhoto(
    private val manufacturer: String = Build.MANUFACTURER,
) : ActivityResultContracts.TakePicture() {
    override fun createIntent(context: Context, input: Uri): Intent = super.createIntent(context, input).apply {
        if (manufacturer.equals("samsung", ignoreCase = true)) putExtra(SAMSUNG_CAMERA_FACING, "back")
    }

    companion object {
        const val SAMSUNG_CAMERA_FACING = "camerafacing"
    }
}
