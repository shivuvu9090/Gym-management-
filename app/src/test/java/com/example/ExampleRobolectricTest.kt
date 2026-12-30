package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun app_resources_and_support_overrides_are_configured() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("GymChief", context.getString(R.string.app_name))
        assertEquals("6366675503", context.getString(R.string.support_phone_raw))
        assertEquals("+91 63666 75503", context.getString(R.string.support_phone_display))
        assertEquals("shivarajbiradar656@gmail.com", context.getString(R.string.support_email))
        assertTrue(context.getString(R.string.whatsapp_help_subtitle).contains("63666"))
    }
}
