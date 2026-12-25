package com.azimulkabir.actua.ui.transactions

import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

/** #2322: Samsung's camera app is asked for the rear camera; other phones get the plain photo request. */
@RunWith(AndroidJUnit4::class)
class TakeReceiptPhotoTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val target = Uri.parse("content://com.azimulkabir.actua.test/scan.jpg")

    @Test
    fun samsungIsAskedForTheRearCamera() {
        val intent = TakeReceiptPhoto("samsung").createIntent(context, target)
        assertEquals(MediaStore.ACTION_IMAGE_CAPTURE, intent.action)
        assertEquals("back", intent.getStringExtra("camerafacing"))
        assertEquals(target.toString(), intent.extras?.get(MediaStore.EXTRA_OUTPUT).toString())
    }

    @Test
    fun otherPhonesGetThePlainRequest() {
        val intent = TakeReceiptPhoto("Google").createIntent(context, target)
        assertEquals(MediaStore.ACTION_IMAGE_CAPTURE, intent.action)
        assertFalse(intent.hasExtra("camerafacing"))
    }
}
