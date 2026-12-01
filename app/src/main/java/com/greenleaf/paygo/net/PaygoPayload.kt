package com.greenleaf.paygo.net

/**
 * Builds the JSON body the app POSTs to the Paygo backend (the token service)
 * for every payment it detects. Kept as a pure string builder with no Android
 * or org.json dependency so it can be unit-tested on the plain JVM and so the
 * exact wire format is explicit and stable.
 *
 * Numbers and booleans are emitted unquoted; strings are JSON-escaped; null
 * fields are emitted as JSON null so the backend always sees the same keys.
 */
object PaygoPayload {

    @Suppress("LongParameterList")
    fun build(
        event: String = "payment_received",
        parsed: Boolean,
        provider: String?,
        amount: Double?,
        currency: String = "TZS",
        senderName: String?,
        senderNumber: String?,
        customerId: String?,
        reference: String?,
        balanceAfter: Double?,
        smsSender: String,
        smsBody: String,
        timestamp: Long,
        messageId: Long,
        simSubscriptionId: Int
    ): String {
        val sb = StringBuilder(256)
        sb.append('{')
        str(sb, "event", event); sb.append(',')
        str(sb, "source", "autosms"); sb.append(',')
        bool(sb, "parsed", parsed); sb.append(',')
        strOrNull(sb, "provider", provider); sb.append(',')
        numOrNull(sb, "amount", amount); sb.append(',')
        str(sb, "currency", currency); sb.append(',')
        strOrNull(sb, "senderName", senderName); sb.append(',')
        strOrNull(sb, "senderNumber", senderNumber); sb.append(',')
        strOrNull(sb, "customerId", customerId); sb.append(',')
        strOrNull(sb, "reference", reference); sb.append(',')
        numOrNull(sb, "balanceAfter", balanceAfter); sb.append(',')
        str(sb, "smsSender", smsSender); sb.append(',')
        str(sb, "smsBody", smsBody); sb.append(',')
        rawNum(sb, "timestamp", timestamp.toString()); sb.append(',')
        rawNum(sb, "messageId", messageId.toString()); sb.append(',')
        rawNum(sb, "simSubscriptionId", simSubscriptionId.toString())
        sb.append('}')
        return sb.toString()
    }

    /** A small sample payload used by the in-app "Send test to Paygo" button. */
    fun sample(): String = build(
        event = "test",
        parsed = true,
        provider = "mixx",
        amount = 1000.0,
        senderName = "TEST SENDER",
        senderNumber = "+255700000000",
        customerId = "CUST-0000",
        reference = "TESTREF123",
        balanceAfter = null,
        smsSender = "MIXX BY YAS",
        smsBody = "AutoSMS connectivity test to Paygo backend.",
        timestamp = System.currentTimeMillis(),
        messageId = -1,
        simSubscriptionId = -1
    )

    private fun str(sb: StringBuilder, key: String, value: String) {
        sb.append('"').append(key).append("\":").append(quote(value))
    }

    private fun strOrNull(sb: StringBuilder, key: String, value: String?) {
        sb.append('"').append(key).append("\":")
        if (value == null) sb.append("null") else sb.append(quote(value))
    }

    private fun numOrNull(sb: StringBuilder, key: String, value: Double?) {
        sb.append('"').append(key).append("\":")
        if (value == null) sb.append("null") else sb.append(trimNumber(value))
    }

    private fun rawNum(sb: StringBuilder, key: String, value: String) {
        sb.append('"').append(key).append("\":").append(value)
    }

    private fun bool(sb: StringBuilder, key: String, value: Boolean) {
        sb.append('"').append(key).append("\":").append(if (value) "true" else "false")
    }

    /** 1000.0 -> "1000", 1500.5 -> "1500.5" (avoid a trailing .0 for whole amounts). */
    private fun trimNumber(value: Double): String {
        return if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()
    }

    private fun quote(s: String): String {
        val sb = StringBuilder(s.length + 2)
        sb.append('"')
        for (c in s) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '\b' -> sb.append("\\b")
                '\u000C' -> sb.append("\\f")
                else -> if (c < ' ') sb.append("\\u%04x".format(c.code)) else sb.append(c)
            }
        }
        sb.append('"')
        return sb.toString()
    }
}
