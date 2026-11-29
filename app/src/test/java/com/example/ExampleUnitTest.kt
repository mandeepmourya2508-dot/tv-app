package com.example

import com.example.data.protocol.WakeOnLanClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun wakeOnLan_validatesMacAddresses() {
    assertTrue(WakeOnLanClient.isValidMac("AA:BB:CC:DD:EE:FF"))
    assertTrue(WakeOnLanClient.isValidMac("00-11-22-33-44-55"))
    assertFalse(WakeOnLanClient.isValidMac("invalid-mac"))
  }
}
