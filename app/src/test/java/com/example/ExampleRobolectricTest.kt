package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.protocol.WakeOnLanClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("TV Remote", appName)
  }

  @Test
  fun `wake on lan validates mac addresses`() {
    assertTrue(WakeOnLanClient.isValidMac("AA:BB:CC:DD:EE:FF"))
    assertTrue(WakeOnLanClient.isValidMac("00-11-22-33-44-55"))
    assertFalse(WakeOnLanClient.isValidMac("invalid-mac"))
  }
}
