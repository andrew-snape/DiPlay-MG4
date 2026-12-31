package com.shilapi.xcertplay.mfi

import java.io.ByteArrayInputStream
import java.math.BigInteger
import java.security.Signature
import java.security.cert.CertificateFactory
import java.security.cert.X509Certificate
import java.security.interfaces.ECPublicKey

/**
 * Checks a signature from the car's MFi chip against the chip's own certificate, which is what the
 * iPhone does. A chip can answer with the right number of bytes and still be wrong.
 */
internal object MfiSignatureCheck {
    /** True or false when it could be checked; null when the certificate or key type isn't one we know. */
    fun matches(certificate: ByteArray, digest: ByteArray, signature: ByteArray): Boolean? {
        val key = runCatching { signingKey(certificate) }.getOrNull() as? ECPublicKey ?: return null
        if (signature.size != RAW_BYTES) return false
        return runCatching {
            Signature.getInstance("NONEwithECDSA").run {
                initVerify(key)
                update(digest)
                verify(toDer(signature))
            }
        }.getOrNull()
    }

    /** MFi chips hand over a PKCS#7 bundle; some hand over the bare certificate. */
    private fun signingKey(bytes: ByteArray) = CertificateFactory.getInstance("X.509").run {
        val all = runCatching { generateCertificates(ByteArrayInputStream(bytes)) }.getOrNull().orEmpty()
            .ifEmpty { listOf(generateCertificate(ByteArrayInputStream(bytes))) }
            .filterIsInstance<X509Certificate>()
        // The accessory's certificate is the one that didn't sign another in the bundle.
        (all.firstOrNull { it.basicConstraints < 0 } ?: all.first()).publicKey
    }

    /** The chip answers r then s, 32 bytes each; Java wants them as a DER sequence. */
    internal fun toDer(raw: ByteArray): ByteArray {
        fun integer(from: Int): ByteArray {
            val value = BigInteger(1, raw.copyOfRange(from, from + RAW_BYTES / 2)).toByteArray()
            return byteArrayOf(0x02, value.size.toByte()) + value
        }
        val body = integer(0) + integer(RAW_BYTES / 2)
        return byteArrayOf(0x30, body.size.toByte()) + body
    }

    private const val RAW_BYTES = 64
}
