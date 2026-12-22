package io.bullx.console

import org.web3j.crypto.Credentials

object LocalWallet {
    fun normalizePrivateKey(raw: String): String {
        val value = raw.trim().removePrefix("0x").removePrefix("0X")
        require(value.length == 64 && value.all { it in "0123456789abcdefABCDEF" }) {
            "کلید خصوصی باید دقیقاً ۶۴ رقم هگزادسیمال باشد."
        }
        // Credentials validates the secp256k1 scalar range as well.
        Credentials.create(value)
        return value.lowercase()
    }

    fun address(privateKey: String): String =
        Credentials.create(normalizePrivateKey(privateKey)).address
}
