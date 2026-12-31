package com.azimulkabir.actua.data.share

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.core.content.FileProvider
import com.azimulkabir.actua.MainActivity
import com.azimulkabir.actua.R
import java.io.File

/** Serves the image being shared. A class of its own, as the receipt camera's provider already uses the plain one. */
class ShareFileProvider : FileProvider(R.xml.share_paths)

/** Hands an image the user chose to share to the app they pick. */
object ShareImage {
    private const val DIRECTORY = "shared"

    /** Writes [bitmap] over the last shared image, in the cache, and returns the system's share sheet for it. */
    fun intent(context: Context, bitmap: Bitmap, name: String, title: String): Intent {
        val directory = File(context.cacheDir, DIRECTORY)
        directory.deleteRecursively()
        check(directory.mkdirs()) { "Cannot create the share folder" }
        val file = File(directory, "$name.png")
        file.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) { "Cannot write the image" } }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(null, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        // Actua itself accepts shared images as receipts, which makes no sense here.
        return Intent.createChooser(send, title)
            .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(context, MainActivity::class.java)))
    }
}
