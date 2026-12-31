package com.shilapi.xcertplay.mfi

import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** A throwaway P-256 certificate made for this test, and its signature on [CarMfiProbe.TEST_DIGEST_3]. */
class MfiSignatureCheckTest {
    private val certificate = Base64.getDecoder().decode(
        "MIIBhTCCASygAwIBAgIUHgmvgbrqJQRm64XWtY1Hc1blMIQwCgYIKoZIzj0EAwIwGTEXMBUGA1UEAwwOVGVzdCBhY2Nlc3NvcnkwIBcN" +
            "MjYxMjMxMjAyNTI2WhgPMjEyNjEyMDcyMDI1MjZaMBkxFzAVBgNVBAMMDlRlc3QgYWNjZXNzb3J5MFkwEwYHKoZIzj0CAQYIKoZI" +
            "zj0DAQcDQgAE+O2blwT/cU3kembsmRj0RPLY7kovZu6imkqKFUaaUkiJlx0M+fwM7Aw+5HqAeda9eUZHl5y0Aw7cv40tPoEzQ6NQ" +
            "ME4wHQYDVR0OBBYEFAYEBpmUW2q7Mxvr+L7dcc8DzOHIMB8GA1UdIwQYMBaAFAYEBpmUW2q7Mxvr+L7dcc8DzOHIMAwGA1UdEwEB" +
            "/wQCMAAwCgYIKoZIzj0EAwIDRwAwRAIgCK8d0bQn3qy+o3FDEx0N0TI9W+ZICNwX6eu6HyKAW6kCIBZWQWutNjvY3eOSfc3rzcRd" +
            "HEuzwfcPhDi8/BtaQgkF",
    )
    private val signature = (
        "0514c0e46c6f413dc71d1c8d131a19d6bf4aea183a4f99f394e7c7e627e69ab6" +
            "b8ad653338bd6d70536fb06f223d2750412bd2e1a283bb0d9d1486ad00a14191"
        ).chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    /** The same certificate the way MFi chips send it: inside a PKCS#7 bundle. */
    private val bundle: ByteArray
        get() {
            fun der(tag: Int, body: ByteArray) =
                byteArrayOf(tag.toByte(), 0x82.toByte(), (body.size shr 8).toByte(), body.size.toByte()) + body
            fun hex(text: String) = text.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
            val signedData = der(0x30, hex("0201013100300b06092a864886f70d010701") + der(0xa0, certificate) + hex("3100"))
            return der(0x30, hex("06092a864886f70d010702") + der(0xa0, signedData))
        }

    @Test fun acceptsTheChipsOwnSignature() {
        assertEquals(true, MfiSignatureCheck.matches(certificate, CarMfiProbe.TEST_DIGEST_3, signature))
        assertEquals(true, MfiSignatureCheck.matches(bundle, CarMfiProbe.TEST_DIGEST_3, signature))
    }

    @Test fun refusesAWrongOne() {
        assertEquals(false, MfiSignatureCheck.matches(certificate, ByteArray(32), signature))
        assertEquals(false, MfiSignatureCheck.matches(certificate, CarMfiProbe.TEST_DIGEST_3, signature.copyOf(63)))
    }

    @Test fun saysNothingWithoutAUsableCertificate() {
        assertNull(MfiSignatureCheck.matches(byteArrayOf(1, 2, 3), CarMfiProbe.TEST_DIGEST_3, signature))
        assertNull(MfiSignatureCheck.matches(ByteArray(0), CarMfiProbe.TEST_DIGEST_3, signature))
    }
}
