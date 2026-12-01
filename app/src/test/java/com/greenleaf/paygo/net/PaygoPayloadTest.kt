package com.greenleaf.paygo.net

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaygoPayloadTest {

    @Test fun `includes core payment fields with whole amount`() {
        val json = PaygoPayload.build(
            parsed = true,
            provider = "mixx",
            amount = 50000.0,
            senderName = "JOHN DOE",
            senderNumber = "+255712345678",
            customerId = "CUST-0001",
            reference = "AB12CD34",
            balanceAfter = 120000.0,
            smsSender = "MIXX BY YAS",
            smsBody = "Umepokea TZS 50,000",
            timestamp = 1700000000000L,
            messageId = 42L,
            simSubscriptionId = 1
        )
        assertTrue(json.contains("\"event\":\"payment_received\""))
        assertTrue(json.contains("\"source\":\"autosms\""))
        assertTrue(json.contains("\"provider\":\"mixx\""))
        assertTrue(json.contains("\"amount\":50000"))          // whole number, no .0
        assertTrue(json.contains("\"currency\":\"TZS\""))
        assertTrue(json.contains("\"customerId\":\"CUST-0001\""))
        assertTrue(json.contains("\"senderNumber\":\"+255712345678\""))
        assertTrue(json.contains("\"timestamp\":1700000000000"))
        assertTrue(json.contains("\"messageId\":42"))
        assertTrue(json.startsWith("{") && json.endsWith("}"))
    }

    @Test fun `nulls are emitted as json null and decimals preserved`() {
        val json = PaygoPayload.build(
            parsed = false,
            provider = null,
            amount = 1500.5,
            senderName = null,
            senderNumber = null,
            customerId = null,
            reference = null,
            balanceAfter = null,
            smsSender = "M-PESA",
            smsBody = "x",
            timestamp = 1L,
            messageId = -1L,
            simSubscriptionId = -1
        )
        assertTrue(json.contains("\"parsed\":false"))
        assertTrue(json.contains("\"provider\":null"))
        assertTrue(json.contains("\"senderName\":null"))
        assertTrue(json.contains("\"balanceAfter\":null"))
        assertTrue(json.contains("\"amount\":1500.5"))
    }

    @Test fun `escapes quotes newlines and backslashes in the body`() {
        val json = PaygoPayload.build(
            parsed = true,
            provider = "mpesa",
            amount = 10.0,
            senderName = "A \"B\" \\ C",
            senderNumber = null,
            customerId = null,
            reference = null,
            balanceAfter = null,
            smsSender = "M-PESA",
            smsBody = "line1\nline2\ttab",
            timestamp = 1L,
            messageId = 1L,
            simSubscriptionId = 0
        )
        assertTrue(json.contains("""\"B\""""))
        assertTrue(json.contains("""\\"""))
        assertTrue(json.contains("""line1\nline2\ttab"""))
    }

    @Test fun `sample payload is a test event`() {
        val json = PaygoPayload.sample()
        assertTrue(json.contains("\"event\":\"test\""))
        assertEquals('{', json.first())
    }
}
